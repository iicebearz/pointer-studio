# libxposed API 102 (dari README libxposed/api): jaga kelas entry dan tulis ulang java_init.list bila dikaburkan.
-dontwarn io.github.libxposed.annotation.**
-adaptresourcefilecontents META-INF/xposed/java_init.list
-keep,allowoptimization,allowobfuscation public class * extends io.github.libxposed.api.XposedModule {
    public <init>();
}
# JNI Rust
-keep class com.iicebearz.pointerstudio.core.PointerCore { native <methods>; }
-keepnames class com.iicebearz.pointerstudio.core.PointerCore
