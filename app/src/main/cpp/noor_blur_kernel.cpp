#include "noor_blur_kernel.h"

#include <algorithm>
#include <jni.h>

namespace noor::blur {

float estimateSkinExposureRatio(
    const uint32_t* argbPixels,
    int32_t width,
    int32_t height,
    int32_t stride
) {
    if (argbPixels == nullptr || width <= 0 || height <= 0) {
        return 0.0f;
    }
    const int32_t safeStride = std::max(1, stride);
    int64_t sampled = 0;
    int64_t matched = 0;

    for (int32_t y = 0; y < height; y += safeStride) {
        const int64_t rowOffset = static_cast<int64_t>(y) * width;
        for (int32_t x = 0; x < width; x += safeStride) {
            const uint32_t px = argbPixels[rowOffset + x];
            const int32_t r = static_cast<int32_t>((px >> 16) & 0xFF);
            const int32_t g = static_cast<int32_t>((px >> 8) & 0xFF);
            const int32_t b = static_cast<int32_t>(px & 0xFF);

            // Standard BT.601 integer-friendly YCbCr conversion
            const float yVal = 0.299f * r + 0.587f * g + 0.114f * b;
            const float cb = 128.0f - 0.168736f * r - 0.331264f * g + 0.5f * b;
            const float cr = 128.0f + 0.5f * r - 0.418688f * g - 0.081312f * b;

            ++sampled;
            if (yVal > 45.0f && cb >= 77.0f && cb <= 127.0f && cr >= 133.0f && cr <= 173.0f) {
                ++matched;
            }
        }
    }

    if (sampled <= 0) {
        return 0.0f;
    }
    return static_cast<float>(matched) / static_cast<float>(sampled);
}

void pixelateRegionInPlace(
    uint32_t* argbPixels,
    int32_t width,
    int32_t height,
    int32_t left,
    int32_t top,
    int32_t right,
    int32_t bottom,
    int32_t blockSize
) {
    if (argbPixels == nullptr || width <= 0 || height <= 0) {
        return;
    }
    const int32_t safeBlock = std::max(2, blockSize);
    const int32_t xStart = std::clamp(left, 0, width);
    const int32_t yStart = std::clamp(top, 0, height);
    const int32_t xEnd = std::clamp(right, xStart, width);
    const int32_t yEnd = std::clamp(bottom, yStart, height);

    for (int32_t by = yStart; by < yEnd; by += safeBlock) {
        const int32_t cellYEnd = std::min(by + safeBlock, yEnd);
        for (int32_t bx = xStart; bx < xEnd; bx += safeBlock) {
            const int32_t cellXEnd = std::min(bx + safeBlock, xEnd);

            uint64_t sumA = 0;
            uint64_t sumR = 0;
            uint64_t sumG = 0;
            uint64_t sumB = 0;
            uint64_t count = 0;

            for (int32_t y = by; y < cellYEnd; ++y) {
                const int64_t row = static_cast<int64_t>(y) * width;
                for (int32_t x = bx; x < cellXEnd; ++x) {
                    const uint32_t px = argbPixels[row + x];
                    sumA += (px >> 24) & 0xFF;
                    sumR += (px >> 16) & 0xFF;
                    sumG += (px >> 8) & 0xFF;
                    sumB += px & 0xFF;
                    ++count;
                }
            }

            if (count == 0) continue;
            const uint32_t avgColor =
                (static_cast<uint32_t>(sumA / count) << 24) |
                (static_cast<uint32_t>(sumR / count) << 16) |
                (static_cast<uint32_t>(sumG / count) << 8) |
                static_cast<uint32_t>(sumB / count);

            for (int32_t y = by; y < cellYEnd; ++y) {
                const int64_t row = static_cast<int64_t>(y) * width;
                for (int32_t x = bx; x < cellXEnd; ++x) {
                    argbPixels[row + x] = avgColor;
                }
            }
        }
    }
}

}  // namespace noor::blur

extern "C" {

JNIEXPORT jfloat JNICALL
Java_com_example_blurshield_engine_NativeBlurKernelBridge_nativeEstimateSkinExposureRatio(
    JNIEnv* env,
    jobject /* thiz */,
    jintArray argbPixels,
    jint width,
    jint height,
    jint stride
) {
    if (argbPixels == nullptr) return 0.0f;
    jint* ptr = env->GetIntArrayElements(argbPixels, nullptr);
    if (ptr == nullptr) return 0.0f;

    const float ratio = noor::blur::estimateSkinExposureRatio(
        reinterpret_cast<const uint32_t*>(ptr),
        static_cast<int32_t>(width),
        static_cast<int32_t>(height),
        static_cast<int32_t>(stride)
    );

    env->ReleaseIntArrayElements(argbPixels, ptr, JNI_ABORT);
    return static_cast<jfloat>(ratio);
}

JNIEXPORT void JNICALL
Java_com_example_blurshield_engine_NativeBlurKernelBridge_nativePixelateRegionInPlace(
    JNIEnv* env,
    jobject /* thiz */,
    jintArray argbPixels,
    jint width,
    jint height,
    jint left,
    jint top,
    jint right,
    jint bottom,
    jint blockSize
) {
    if (argbPixels == nullptr) return;
    jint* ptr = env->GetIntArrayElements(argbPixels, nullptr);
    if (ptr == nullptr) return;

    noor::blur::pixelateRegionInPlace(
        reinterpret_cast<uint32_t*>(ptr),
        static_cast<int32_t>(width),
        static_cast<int32_t>(height),
        static_cast<int32_t>(left),
        static_cast<int32_t>(top),
        static_cast<int32_t>(right),
        static_cast<int32_t>(bottom),
        static_cast<int32_t>(blockSize)
    );

    env->ReleaseIntArrayElements(argbPixels, ptr, 0);
}

}  // extern "C"
