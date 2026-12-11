# Keep kotlinx.serialization routes and models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.studiodroid.ide.**$$serializer { *; }
-keepclassmembers class com.studiodroid.ide.** {
    *** Companion;
}
-keepclasseswithmembers class com.studiodroid.ide.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep Sora Editor JNI/reflection classes
-keep class io.github.rosemoe.sora.** { *; }
