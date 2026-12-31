cmake_minimum_required(VERSION 3.22.1)
project(falat_jni LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)

set(TRANSCRIBE_BUILD_SHARED OFF CACHE BOOL "" FORCE)
set(TRANSCRIBE_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(TRANSCRIBE_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(TRANSCRIBE_BUILD_TOOLS OFF CACHE BOOL "" FORCE)
set(TRANSCRIBE_INSTALL OFF CACHE BOOL "" FORCE)
set(TRANSCRIBE_USE_OPENMP OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
set(GGML_CPU_KLEIDIAI OFF CACHE BOOL "" FORCE)
set(GGML_LLAMAFILE ON CACHE BOOL "" FORCE)
set(GGML_CPU_REPACK ON CACHE BOOL "" FORCE)
set(GGML_METAL OFF CACHE BOOL "" FORCE)
set(GGML_VULKAN OFF CACHE BOOL "" FORCE)
set(GGML_CUDA OFF CACHE BOOL "" FORCE)
set(GGML_HIP OFF CACHE BOOL "" FORCE)

if(ANDROID_ABI STREQUAL "x86_64" OR ANDROID_ABI STREQUAL "x86")
    set(TRANSCRIBE_X86_CONSERVATIVE ON CACHE BOOL "" FORCE)
elseif(ANDROID_ABI STREQUAL "arm64-v8a")
    set(GGML_CPU_ARM_ARCH "armv8-a" CACHE STRING "" FORCE)
endif()

set(TRANSCRIBE_CPP_DIR "${CMAKE_CURRENT_LIST_DIR}/../../../../native-deps/transcribe.cpp")
if(NOT EXISTS "${TRANSCRIBE_CPP_DIR}/CMakeLists.txt")
    message(FATAL_ERROR "native-deps/transcribe.cpp not found at ${TRANSCRIBE_CPP_DIR}")
endif()

add_subdirectory("${TRANSCRIBE_CPP_DIR}" "${CMAKE_CURRENT_BINARY_DIR}/transcribe_build")
target_include_directories(transcribe PRIVATE "${TRANSCRIBE_CPP_DIR}/include")

add_library(falat_jni SHARED falat_jni.cpp)

target_include_directories(falat_jni PRIVATE
    "${TRANSCRIBE_CPP_DIR}/include"
)

target_link_libraries(falat_jni PRIVATE
    transcribe
    log
)

target_link_options(falat_jni PRIVATE
    "-Wl,-z,max-page-size=16384"
    "-Wl,-z,common-page-size=16384"
)
