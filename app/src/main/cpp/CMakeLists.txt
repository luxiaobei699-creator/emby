cmake_minimum_required(VERSION 3.22.1)

project(native_greeting LANGUAGES CXX)

add_library(native_greeting SHARED native_greeting.cpp)
target_compile_features(native_greeting PRIVATE cxx_std_17)
