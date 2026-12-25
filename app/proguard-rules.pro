# Keep Kotlinx Serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.widgetcraft.app.model.**$$serializer { *; }
-keepclassmembers class com.widgetcraft.app.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.widgetcraft.app.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
