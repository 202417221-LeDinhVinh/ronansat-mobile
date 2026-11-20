cmake_minimum_required(VERSION 3.22.1)

project(RonanSatNative)

add_library(
        ronansat-native
        SHARED
        native-lib.c
)

find_library(log-lib log)
find_library(m-lib m)

target_link_libraries(
        ronansat-native
        ${log-lib}
        ${m-lib}
)
