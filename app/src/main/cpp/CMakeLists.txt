cmake_minimum_required(VERSION 3.18.1)
project(timelapse)

get_filename_component(OPENCV_ROOT "${CMAKE_CURRENT_LIST_DIR}/../../../../opencv/src/main" ABSOLUTE)
# The :opencv AAR already packages the binary. Link it without importing a second copy.
add_library(opencv INTERFACE)
target_include_directories(opencv INTERFACE "${OPENCV_ROOT}/cpp/include")
target_link_directories(opencv INTERFACE "${OPENCV_ROOT}/jniLibs/${ANDROID_ABI}")
target_link_libraries(opencv INTERFACE opencv_java4)

add_library(timelapse SHARED timelapse.cpp)
find_library(android_log log REQUIRED)
target_link_libraries(timelapse PRIVATE opencv "${android_log}")
