cmake_minimum_required(VERSION 3.22.1)
project("noor_blur_kernel" LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(
    noor_blur_kernel
    SHARED
    noor_blur_kernel.cpp
)

target_compile_options(noor_blur_kernel PRIVATE -O3 -Wall -Wextra -fno-exceptions -fno-rtti)

find_library(log-lib log)

target_link_libraries(
    noor_blur_kernel
    ${log-lib}
)
