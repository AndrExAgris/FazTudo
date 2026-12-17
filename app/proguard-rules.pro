# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keep,includedescriptorclasses class io.github.andrexagris.faztudo.**$$serializer { *; }
-keepclassmembers class io.github.andrexagris.faztudo.** {
    *** Companion;
}
-keepclasseswithmembers class io.github.andrexagris.faztudo.** {
    kotlinx.serialization.KSerializer serializer(...);
}
