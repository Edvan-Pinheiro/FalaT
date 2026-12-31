# Pontos de entrada JNI carregados via System.loadLibrary("falat_jni")
-keepclasseswithmembers class com.edvan.falat.engine.NativeTranscribeEngine {
    native <methods>;
}
-keep class com.edvan.falat.engine.** { *; }
-dontwarn kotlin.annotations.jvm.**
