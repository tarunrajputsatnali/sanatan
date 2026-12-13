# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class org.sanatan.app.** {
    *** Companion;
}
-keepclasseswithmembers class org.sanatan.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Credential Manager finds its Google Play services provider by reflection (Google sign-in for backup).
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** { *; }
