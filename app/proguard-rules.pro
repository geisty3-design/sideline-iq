# Keep Kotlinx Serialization generated serializers for Gemini Helium JSON & Madden Webhook DTOs
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.sidelineiq.app.**$$serializer { *; }
-keepclassmembers class com.sidelineiq.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.sidelineiq.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
