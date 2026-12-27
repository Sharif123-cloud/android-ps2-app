cmake_minimum_required(VERSION 3.22)
project(ps2app LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

include(FetchContent)

FetchContent_Declare(oboe
    GIT_REPOSITORY https://github.com/google/oboe.git
    GIT_TAG 1.9.0)
FetchContent_MakeAvailable(oboe)

# Build the static lib only: the programs target would create an executable
# named "zstd", which libchdr then tries to link against (target name clash).
set(ZSTD_BUILD_PROGRAMS OFF CACHE BOOL "" FORCE)
set(ZSTD_BUILD_SHARED OFF CACHE BOOL "" FORCE)
set(ZSTD_BUILD_STATIC ON CACHE BOOL "" FORCE)
FetchContent_Declare(zstd
    GIT_REPOSITORY https://github.com/facebook/zstd.git
    GIT_TAG v1.5.6
    SOURCE_SUBDIR build/cmake)
FetchContent_MakeAvailable(zstd)

FetchContent_Declare(libchdr
    GIT_REPOSITORY https://github.com/rtissera/libchdr.git
    GIT_TAG master)
FetchContent_MakeAvailable(libchdr)

add_library(ps2app SHARED
    jni_bridge.cpp
    audio_engine.cpp
    input_shared.cpp
    save_state.cpp
    disc_stream.cpp
    vulkan_cache.cpp)

target_include_directories(ps2app PRIVATE
    ${libchdr_SOURCE_DIR}/include)

target_link_libraries(ps2app
    oboe
    libzstd_static
    chdr-static
    vulkan
    log
    android
    dl)
