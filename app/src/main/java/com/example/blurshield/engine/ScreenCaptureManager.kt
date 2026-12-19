package com.example.blurshield.engine

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.util.DisplayMetrics
import android.view.WindowManager
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * Manages [MediaProjection] + [VirtualDisplay] + [ImageReader] capture pipeline
 * with smart frame-rate throttling ([frameIntervalMs]) to preserve battery and thermals.
 *
 * All frames live transiently in RAM for on-device inference and are immediately recycled.
 */
class ScreenCaptureManager(
    private val context: Context,
    private val onFrameAvailable: (Bitmap) -> Unit,
    private val onProjectionStopped: () -> Unit
) {
    private val projectionManager: MediaProjectionManager? =
        context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var captureThread: HandlerThread? = null
    private var captureHandler: Handler? = null

    private val isCapturing = AtomicBoolean(false)
    private val isProcessingFrame = AtomicBoolean(false)
    private val lastFrameProcessedAtMs = AtomicLong(0L)

    @Volatile
    var frameIntervalMs: Long = 250L

    private var captureWidth: Int = 720
    private var captureHeight: Int = 1280
    private var densityDpi: Int = DisplayMetrics.DENSITY_DEFAULT

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stop()
            onProjectionStopped()
        }

        override fun onCapturedContentResize(width: Int, height: Int) {
            if (width <= 0 || height <= 0 || !isCapturing.get()) return
            val scaled = computeScaledBounds(width, height)
            if (scaled.first != captureWidth || scaled.second != captureHeight) {
                recreateSurface(scaled.first, scaled.second)
            }
        }
    }

    fun start(resultCode: Int, dataIntent: Intent): Boolean {
        if (isCapturing.get()) return true
        val manager = projectionManager ?: return false

        val projection = runCatching {
            manager.getMediaProjection(resultCode, dataIntent)
        }.getOrNull() ?: return false

        val thread = HandlerThread("BlurShieldCaptureThread").apply { start() }
        val handler = Handler(thread.looper)

        captureThread = thread
        captureHandler = handler
        mediaProjection = projection

        val (rawWidth, rawHeight, dpi) = resolveDisplayMetrics()
        densityDpi = dpi
        val (scaledW, scaledH) = computeScaledBounds(rawWidth, rawHeight)
        captureWidth = scaledW
        captureHeight = scaledH

        // Mandatory on Android 14+ before createVirtualDisplay()
        projection.registerCallback(projectionCallback, handler)

        val reader = ImageReader.newInstance(captureWidth, captureHeight, PixelFormat.RGBA_8888, 2)
        reader.setOnImageAvailableListener({ r -> processNextImage(r) }, handler)
        imageReader = reader

        virtualDisplay = projection.createVirtualDisplay(
            "NoorBlurShieldVirtualDisplay",
            captureWidth,
            captureHeight,
            densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            handler
        )

        isCapturing.set(true)
        return true
    }

    private fun recreateSurface(newWidth: Int, newHeight: Int) {
        val handler = captureHandler ?: return
        val display = virtualDisplay ?: return
        captureWidth = newWidth
        captureHeight = newHeight

        val oldReader = imageReader
        val newReader = ImageReader.newInstance(newWidth, newHeight, PixelFormat.RGBA_8888, 2)
        newReader.setOnImageAvailableListener({ r -> processNextImage(r) }, handler)
        imageReader = newReader
        display.resize(newWidth, newHeight, densityDpi)
        display.surface = newReader.surface
        oldReader?.setOnImageAvailableListener(null, null)
        oldReader?.close()
    }

    private fun processNextImage(reader: ImageReader) {
        var image: Image? = null
        try {
            image = reader.acquireLatestImage() ?: return
            if (!isCapturing.get()) return

            val now = System.currentTimeMillis()
            val interval = frameIntervalMs.coerceIn(100L, 1000L)
            if (now - lastFrameProcessedAtMs.get() < interval) return
            if (!isProcessingFrame.compareAndSet(false, true)) return

            lastFrameProcessedAtMs.set(now)
            val bitmap = imageToBitmap(image)
            if (bitmap != null) {
                try {
                    onFrameAvailable(bitmap)
                } finally {
                    if (!bitmap.isRecycled) {
                        bitmap.recycle()
                    }
                    isProcessingFrame.set(false)
                }
            } else {
                isProcessingFrame.set(false)
            }
        } catch (_: Throwable) {
            isProcessingFrame.set(false)
        } finally {
            image?.close()
        }
    }

    private fun imageToBitmap(image: Image): Bitmap? {
        val plane = image.planes.firstOrNull() ?: return null
        val buffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        val rowPadding = rowStride - pixelStride * image.width
        val paddedWidth = image.width + rowPadding / pixelStride
        if (paddedWidth <= 0 || image.height <= 0) return null

        val paddedBitmap = Bitmap.createBitmap(paddedWidth, image.height, Bitmap.Config.ARGB_8888)
        paddedBitmap.copyPixelsFromBuffer(buffer)
        return if (paddedWidth == image.width) {
            paddedBitmap
        } else {
            Bitmap.createBitmap(paddedBitmap, 0, 0, image.width, image.height).also {
                paddedBitmap.recycle()
            }
        }
    }

    private fun resolveDisplayMetrics(): Triple<Int, Int, Int> {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        val density = context.resources.displayMetrics.densityDpi
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wm != null) {
            val bounds = wm.maximumWindowMetrics.bounds
            Triple(bounds.width().coerceAtLeast(360), bounds.height().coerceAtLeast(640), density)
        } else {
            val dm = context.resources.displayMetrics
            Triple(dm.widthPixels.coerceAtLeast(360), dm.heightPixels.coerceAtLeast(640), density)
        }
    }

    private fun computeScaledBounds(width: Int, height: Int): Pair<Int, Int> {
        val maxDim = 480f
        val longest = maxOf(width, height).coerceAtLeast(1).toFloat()
        val scale = (maxDim / longest).coerceAtMost(1f)
        val w = (width * scale).toInt().coerceAtLeast(180)
        val h = (height * scale).toInt().coerceAtLeast(180)
        return Pair(if (w % 2 == 0) w else w - 1, if (h % 2 == 0) h else h - 1)
    }

    fun stop() {
        if (!isCapturing.getAndSet(false) && mediaProjection == null) return

        runCatching { mediaProjection?.unregisterCallback(projectionCallback) }
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null

        runCatching {
            imageReader?.setOnImageAvailableListener(null, null)
            imageReader?.close()
        }
        imageReader = null

        runCatching { mediaProjection?.stop() }
        mediaProjection = null

        captureThread?.quitSafely()
        captureThread = null
        captureHandler = null
        isProcessingFrame.set(false)
    }
}
