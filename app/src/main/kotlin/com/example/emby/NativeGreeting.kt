package com.example.emby

// 提供模板自带的最小 JNI 调用入口，用户可自由修改或删除。
object NativeGreeting {
    init {
        System.loadLibrary("native_greeting")
    }

    // 调用模板内的 C++ 原生实现。
    external fun message(): String
}
