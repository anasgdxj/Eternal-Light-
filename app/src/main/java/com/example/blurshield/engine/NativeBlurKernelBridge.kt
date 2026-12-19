package com.example.blurshield.engine

/**
 * Polyglot acceleration bridge for Smart Blur Shield:
 * - Uses the native C++20 JNI library (`libnoor_blur_kernel.so`) when compiled with Android NDK.
 * - Automatically falls back to an identical pure-Kotlin integer kernel when NDK is absent
 *   (such as cloud preview builds or local JVM unit tests).
 *
 * Privacy guarantee: operates strictly on transient in-memory ARGB_8888 pixel arrays with zero
 * disk writes or network transmission.
 */
object NativeBlurKernelBridge {

    @Volatile
    var isNativeLoaded: Boolean = false
        private set

    init {
        isNativeLoaded = runCatching {
            System.loadLibrary("noor_blur_kernel")
            true
        }.getOrDefault(false)
    }

    fun estimateSkinExposureRatio(
        argbPixels: IntArray,
        width: Int,
        height: Int,
        stride: Int = 2
    ): Float {
        if (argbPixels.isEmpty() || width <= 0 || height <= 0) return 0f
        if (isNativeLoaded) {
            return runCatching {
                nativeEstimateSkinExposureRatio(argbPixels, width, height, stride.coerceAtLeast(1))
            }.getOrElse {
                estimateSkinExposureRatioFallback(argbPixels, width, height, stride)
            }
        }
        return estimateSkinExposureRatioFallback(argbPixels, width, height, stride)
    }

    fun pixelateRegionInPlace(
        argbPixels: IntArray,
        width: Int,
        height: Int,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        blockSize: Int = 12
    ) {
        if (argbPixels.isEmpty() || width <= 0 || height <= 0) return
        if (isNativeLoaded) {
            val handled = runCatching {
                nativePixelateRegionInPlace(
                    argbPixels, width, height, left, top, right, bottom, blockSize.coerceAtLeast(2)
                )
                true
            }.getOrDefault(false)
            if (handled) return
        }
        pixelateRegionFallback(argbPixels, width, height, left, top, right, bottom, blockSize)
    }

    internal fun estimateSkinExposureRatioFallback(
        argbPixels: IntArray,
        width: Int,
        height: Int,
        stride: Int
    ): Float {
        val safeStride = stride.coerceAtLeast(1)
        val maxPixels = argbPixels.size
        var sampled = 0L
        var matched = 0L

        var y = 0
        while (y < height) {
            val rowOffset = y * width
            var x = 0
            while (x < width) {
                val index = rowOffset + x
                if (index >= maxPixels) break
                val px = argbPixels[index]
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF

                val yVal = 0.299f * r + 0.587f * g + 0.114f * b
                val cb = 128f - 0.168736f * r - 0.331264f * g + 0.5f * b
                val cr = 128f + 0.5f * r - 0.418688f * g - 0.081312f * b

                sampled++
                if (yVal > 45f && cb in 77f..127f && cr in 133f..173f) {
                    matched++
                }
                x += safeStride
            }
            y += safeStride
        }

        return if (sampled == 0L) 0f else matched.toFloat() / sampled.toFloat()
    }

    internal fun pixelateRegionFallback(
        argbPixels: IntArray,
        width: Int,
        height: Int,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        blockSize: Int
    ) {
        val safeBlock = blockSize.coerceAtLeast(2)
        val xStart = left.coerceIn(0, width)
        val yStart = top.coerceIn(0, height)
        val xEnd = right.coerceIn(xStart, width)
        val yEnd = bottom.coerceIn(yStart, height)
        val maxPixels = argbPixels.size

        var by = yStart
        while (by < yEnd) {
            val cellYEnd = (by + safeBlock).coerceAtMost(yEnd)
            var bx = xStart
            while (bx < xEnd) {
                val cellXEnd = (bx + safeBlock).coerceAtMost(xEnd)
                var sumA = 0L
                var sumR = 0L
                var sumG = 0L
                var sumB = 0L
                var count = 0L

                for (y in by until cellYEnd) {
                    val row = y * width
                    for (x in bx until cellXEnd) {
                        val idx = row + x
                        if (idx >= maxPixels) continue
                        val px = argbPixels[idx]
                        sumA += (px ushr 24) and 0xFF
                        sumR += (px ushr 16) and 0xFF
                        sumG += (px ushr 8) and 0xFF
                        sumB += px and 0xFF
                        count++
                    }
                }

                if (count > 0L) {
                    val avg = ((sumA / count).toInt() shl 24) or
                        ((sumR / count).toInt() shl 16) or
                        ((sumG / count).toInt() shl 8) or
                        (sumB / count).toInt()

                    for (y in by until cellYEnd) {
                        val row = y * width
                        for (x in bx until cellXEnd) {
                            val idx = row + x
                            if (idx < maxPixels) argbPixels[idx] = avg
                        }
                    }
                }
                bx += safeBlock
            }
            by += safeBlock
        }
    }

    private external fun nativeEstimateSkinExposureRatio(
        argbPixels: IntArray,
        width: Int,
        height: Int,
        stride: Int
    ): Float

    private external fun nativePixelateRegionInPlace(
        argbPixels: IntArray,
        width: Int,
        height: Int,
        left: Int,
        top: Int,
        right: Int,
        bottom: Int,
        blockSize: Int
    )
}
