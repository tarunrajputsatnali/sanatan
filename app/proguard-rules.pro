# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class org.sanatan.app.** {
    *** Companion;
}
-keepclasseswithmembers class org.sanatan.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}
