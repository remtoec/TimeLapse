
# For more information about using CMake with Android Studio, read the
# documentation: https://d.android.com/studio/projects/add-native-code.html

# Sets the minimum version of CMake required to build the native library.

cmake_minimum_required(VERSION 3.18.1)

# Declares and names the project.

project("timelapse")

# Creates and names a library, sets it as either STATIC
# or SHARED, and provides the relative paths to its source code.
# You can define multiple libraries, and CMake builds them for you.
# Gradle automatically packages shared libraries with your APK.

add_library( # Sets the name of the library.
             timelapse

             # Sets the library as a shared library.
             SHARED

             # Provides a relative path to your source file(s).
             timelapse.cpp astro.cpp )

find_package(OpenCV REQUIRED CONFIG)
target_link_libraries(timelapse OpenCV::opencv_java4 log jnigraphics)
target_compile_features(timelapse PRIVATE cxx_std_17)
target_compile_options(timelapse PRIVATE -O3)
