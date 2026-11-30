package com.example.emby;

public final class Greeting {
    // 禁止实例化纯静态文本类。
    private Greeting() {
    }

    // 返回默认页面展示的 Java 文本。
    public static String message() {
        return "让 AI 修改 Kotlin 或 Java，开始构建你的 Compose 应用。";
    }
}
