package com.example.blurshield.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PointF
import android.media.FaceDetector
import com.example.blurshield.model.DetectionResult
import com.example.blurshield.model.NormalizedBlurRect
import com.example.blurshield.model.ProtectionMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Clean on-device detection contract.
 * Implementations inspect transient memory [Bitmap] frames locally without saving
 * screenshots to disk or transmitting data over the network.
 */
interface ContentDetectionEngine {
    val engineName: String

    suspend fun initialize()

    suspend fun analyzeFrame(
        frame: Bitmap,
        mode: ProtectionMode,
        activePackageName: String? = null
    ): DetectionResult

    fun release()
}

/**
 * Built-in 100% offline, on-device detection engine powered by Android's [FaceDetector].
 *
 * Integration point:
 * Replace or wrap [detectFaces] with ML Kit FaceDetection / MediaPipe Pose Landmarker /
 * LiteRT (TensorFlow Lite) scene classification interpreter inside this method while
 * keeping the same normalized [DetectionResult] contract.
 */
class OnDeviceFaceAndSceneDetectionEngine : ContentDetectionEngine {

    override val engineName: String = "On-Device Face & Modesty Guard"

    @Volatile
    private var initialized = false

    private var cachedWidth = 0
    private var cachedHeight = 0
    private var faceDetector: FaceDetector? = null
    private val maxFacesToTrack = 6

    override suspend fun initialize() {
        initialized = true
    }

    override suspend fun analyzeFrame(
        frame: Bitmap,
        mode: ProtectionMode,
        activePackageName: String?
    ): DetectionResult = withContext(Dispatchers.Default) {
        if (!initialized) {
            initialize()
        }
        val startNs = System.nanoTime()

        // Downscale for fast on-device CPU inference and minimal thermal impact
        val targetWidth = 240
        val aspect = frame.height.toFloat() / frame.width.coerceAtLeast(1).toFloat()
        val targetHeight = (targetWidth * aspect).toInt().coerceIn(120, 520)

        // FaceDetector requires even width and RGB_565 format
        val evenWidth = if (targetWidth % 2 == 0) targetWidth else targetWidth - 1
        val scaledRgb565 = Bitmap.createBitmap(evenWidth, targetHeight, Bitmap.Config.RGB_565)
        try {
            val canvas = Canvas(scaledRgb565)
            val srcRect = android.graphics.Rect(0, 0, frame.width, frame.height)
            val dstRect = android.graphics.Rect(0, 0, evenWidth, targetHeight)
            canvas.drawBitmap(frame, srcRect, dstRect, null)

            if (faceDetector == null || cachedWidth != evenWidth || cachedHeight != targetHeight) {
                cachedWidth = evenWidth
                cachedHeight = targetHeight
                faceDetector = FaceDetector(evenWidth, targetHeight, maxFacesToTrack)
            }

            val detectedFaces = arrayOfNulls<FaceDetector.Face>(maxFacesToTrack)
            val count = faceDetector?.findFaces(scaledRgb565, detectedFaces) ?: 0

            val regions = buildList {
                val midpoint = PointF()
                for (i in 0 until count) {
                    val face = detectedFaces[i] ?: continue
                    val confidence = face.confidence()
                    val minConfidence = when (mode) {
                        ProtectionMode.SMART -> 0.42f
                        ProtectionMode.STRICT -> 0.34f
                        ProtectionMode.KIDS_LOCK -> 0.30f
                    }
                    if (confidence < minConfidence) continue

                    face.getMidPoint(midpoint)
                    val eyeDist = face.eyesDistance().coerceAtLeast(8f)
                    val halfWidth = eyeDist * mode.regionPaddingFactor
                    val topOffset = eyeDist * (mode.regionPaddingFactor * 0.95f)
                    val bottomOffset = eyeDist * (mode.regionPaddingFactor * 1.55f)

                    val left = ((midpoint.x - halfWidth) / evenWidth.toFloat()).coerceIn(0f, 1f)
                    val top = ((midpoint.y - topOffset) / targetHeight.toFloat()).coerceIn(0f, 1f)
                    val right = ((midpoint.x + halfWidth) / evenWidth.toFloat()).coerceIn(0f, 1f)
                    val bottom = ((midpoint.y + bottomOffset) / targetHeight.toFloat()).coerceIn(0f, 1f)

                    val rect = NormalizedBlurRect(
                        leftFraction = left,
                        topFraction = top,
                        rightFraction = right,
                        bottomFraction = bottom,
                        confidence = confidence,
                        label = "person"
                    )
                    if (rect.isValid()) {
                        add(rect)
                    }
                }
            }

            val wholeScreenThreshold = when (mode) {
                ProtectionMode.SMART -> Int.MAX_VALUE
                ProtectionMode.STRICT -> 3
                ProtectionMode.KIDS_LOCK -> 2
            }

            val elevatedSkinExposure = if (mode.enableWholeScreenFallback) {
                val sampleW = 64
                val sampleH = (sampleW * aspect).toInt().coerceIn(32, 128)
                val sampleBmp = Bitmap.createScaledBitmap(frame, sampleW, sampleH, false)
                try {
                    val pixels = IntArray(sampleW * sampleH)
                    sampleBmp.getPixels(pixels, 0, sampleW, 0, 0, sampleW, sampleH)
                    val ratio = NativeBlurKernelBridge.estimateSkinExposureRatio(
                        argbPixels = pixels,
                        width = sampleW,
                        height = sampleH,
                        stride = 2
                    )
                    val threshold = if (mode == ProtectionMode.KIDS_LOCK) 0.48f else 0.62f
                    ratio >= threshold
                } finally {
                    if (sampleBmp !== frame) sampleBmp.recycle()
                }
            } else {
                false
            }

            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            DetectionResult(
                regions = regions,
                shouldMaskWholeScreen = mode.enableWholeScreenFallback &&
                    (regions.size >= wholeScreenThreshold || elevatedSkinExposure),
                activePackageName = activePackageName,
                inferenceTimeMs = elapsedMs
            )
        } finally {
            scaledRgb565.recycle()
        }
    }

    override fun release() {
        faceDetector = null
        cachedWidth = 0
        cachedHeight = 0
        initialized = false
    }
}
