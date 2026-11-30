#include <jni.h>

// 返回可直接从 Kotlin 验证的最小原生字符串。
extern "C" JNIEXPORT jstring JNICALL
Java_com_example_emby_NativeGreeting_message(JNIEnv* environment, jobject) {
    return environment->NewStringUTF("你好，来自 C++ / JNI");
}
