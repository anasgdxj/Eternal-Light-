#ifndef NOOR_BLUR_KERNEL_H
#define NOOR_BLUR_KERNEL_H

#include <cstdint>

namespace noor::blur {

/**
 * Estimates the fraction of pixels in an ARGB_8888 frame whose YCbCr chrominance
 * falls within a conservative skin-tone envelope. Executes 100% on-device in memory
 * with zero disk writes or network access.
 *
 * @param argbPixels Pointer to ARGB_8888 packed pixels.
 * @param width      Frame width in pixels.
 * @param height     Frame height in pixels.
 * @param stride     Sampling stride (>= 1) to trade precision for battery efficiency.
 * @return Ratio in [0.0, 1.0].
 */
float estimateSkinExposureRatio(
    const uint32_t* argbPixels,
    int32_t width,
    int32_t height,
    int32_t stride
);

/**
 * Applies fast in-place mosaic pixelation to a rectangular region of an ARGB_8888 buffer.
 *
 * @param argbPixels Packed ARGB_8888 buffer to mutate.
 * @param width      Buffer width in pixels.
 * @param height     Buffer height in pixels.
 * @param left       Region left X (inclusive, clamped).
 * @param top        Region top Y (inclusive, clamped).
 * @param right      Region right X (exclusive, clamped).
 * @param bottom     Region bottom Y (exclusive, clamped).
 * @param blockSize  Mosaic cell dimension in pixels (>= 2).
 */
void pixelateRegionInPlace(
    uint32_t* argbPixels,
    int32_t width,
    int32_t height,
    int32_t left,
    int32_t top,
    int32_t right,
    int32_t bottom,
    int32_t blockSize
);

}  // namespace noor::blur

#endif  // NOOR_BLUR_KERNEL_H
