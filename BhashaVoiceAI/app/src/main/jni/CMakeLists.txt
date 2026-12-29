cmake_minimum_required(VERSION 3.18.1)
project("bhashavoiceai_asr")

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Locate whisper.cpp source. Place whisper.cpp source tree under src/main/jni/whisper/
# e.g. git submodule: https://github.com/ggerganov/whisper.cpp
set(WHISPER_DIR "${CMAKE_CURRENT_SOURCE_DIR}/whisper" CACHE PATH "Path to whisper.cpp source")
set(WHISPER_INCLUDE "${WHISPER_DIR}" "${WHISPER_DIR}/include" "${WHISPER_DIR}/examples")

# Android NDK: find OpenSLES for audio (optional) and log
find_library(log-lib log)
find_library(OpenSLES-lib OpenSLES)

include_directories(${CMAKE_CURRENT_SOURCE_DIR})

# Collect whisper.cpp source files if present, otherwise build fallback stub
if(EXISTS "${WHISPER_DIR}/whisper.cpp")
    message(STATUS "whisper.cpp found at ${WHISPER_DIR} — building real engine")
    file(GLOB WHISPER_SRC "${WHISPER_DIR}/*.cpp")
    add_library(whisper STATIC ${WHISPER_SRC})
    target_include_directories(whisper PRIVATE ${WHISPER_INCLUDE})
    target_compile_definitions(whisper PRIVATE WHISPER_USE_CPP)
else()
    message(STATUS "whisper.cpp NOT found — building fallback stub ASR (for offline compilation only)")
    add_library(whisper STATIC "${CMAKE_CURRENT_SOURCE_DIR}/whisper/stub_whisper.cpp")
    target_include_directories(whisper PRIVATE "${CMAKE_CURRENT_SOURCE_DIR}/whisper")
endif()

add_library(bhashavoiceai_asr SHARED
    whisper_jni.cpp
)

target_link_libraries(bhashavoiceai_asr
    whisper
    android
    log
    ${OpenSLES-lib}
)

target_compile_definitions(bhashavoiceai_asr PRIVATE
    ANDROID_NDK
)

# Enable NEON on ARM for whisper performance
if(ANDROID_ABI STREQUAL "arm64-v8a" OR ANDROID_ABI STREQUAL "armeabi-v7a")
    target_compile_options(bhashavoiceai_asr PRIVATE -mfpu=neon)
endif()
