package com.example

import com.example.blurshield.engine.NativeBlurKernelBridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeBlurKernelBridgeTest {

    @Test
    fun estimateSkinExposureRatio_distinguishesDarkFrameFromSkinToneFrame() {
        val width = 16
        val height = 16
        val darkPixels = IntArray(width * height) { 0xFF070A0E.toInt() }
        val skinPixels = IntArray(width * height) { 0xFFD9A27A.toInt() }

        val darkRatio = NativeBlurKernelBridge.estimateSkinExposureRatio(darkPixels, width, height, stride = 1)
        val skinRatio = NativeBlurKernelBridge.estimateSkinExposureRatio(skinPixels, width, height, stride = 1)

        assertEquals(0f, darkRatio, 0.01f)
        assertTrue("Expected skin-tone frame ratio to be high, got $skinRatio", skinRatio > 0.85f)
    }

    @Test
    fun pixelateRegionInPlace_averagesPixelsInsideRegionAndPreservesOutside() {
        val width = 8
        val height = 8
        val outsideColor = 0xFF070A0E.toInt()
        val pixels = IntArray(width * height) { outsideColor }

        // Put two contrasting colors inside [0..4, 0..4]
        for (y in 0 until 4) {
            for (x in 0 until 4) {
                pixels[y * width + x] = if ((x + y) % 2 == 0) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
            }
        }

        NativeBlurKernelBridge.pixelateRegionInPlace(
            argbPixels = pixels,
            width = width,
            height = height,
            left = 0,
            top = 0,
            right = 4,
            bottom = 4,
            blockSize = 4
        )

        val expectedAvg = 0xFF7F7F7F.toInt()
        assertEquals(expectedAvg, pixels[0])
        assertEquals(expectedAvg, pixels[3 * width + 3])
        // Outside region must remain untouched
        assertEquals(outsideColor, pixels[6 * width + 6])
    }
}
