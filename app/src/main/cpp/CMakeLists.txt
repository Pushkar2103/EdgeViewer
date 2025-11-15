cmake_minimum_required(VERSION 3.22.1)
project(edgeviewer)

set(OpenCV_DIR ${CMAKE_SOURCE_DIR}/../../opencv/libs/arm64-v8a)

add_library(edgeviewer SHARED native-lib.cpp)

add_library(opencv_java4 SHARED IMPORTED)
set_target_properties(opencv_java4 PROPERTIES
    IMPORTED_LOCATION ${CMAKE_SOURCE_DIR}/../../opencv/libs/arm64-v8a/libopencv_java4.so
)

target_include_directories(edgeviewer PRIVATE
    ${CMAKE_SOURCE_DIR}/../../opencv/include
)

find_library(log-lib log)

target_link_libraries(edgeviewer
    opencv_java4
    ${log-lib}
)
