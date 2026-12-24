# Keep kotlinx.serialization models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class pk.edu.nfc.staffregistry.data.seed.**$$serializer { *; }
-keepclassmembers class pk.edu.nfc.staffregistry.data.seed.** {
    *** Companion;
}
-keep,includedescriptorclasses class pk.edu.nfc.staffregistry.data.export.**$$serializer { *; }
-keepclassmembers class pk.edu.nfc.staffregistry.data.export.** {
    *** Companion;
}
