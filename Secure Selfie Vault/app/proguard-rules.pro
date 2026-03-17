# Keep biometric classes
-keep class androidx.biometric.** { *; }

# Keep security crypto classes
-keep class androidx.security.crypto.** { *; }

# Keep CameraX
-keep class androidx.camera.** { *; }

# Keep app models
-keep class com.example.secureselfievault.data.** { *; }
-keep class com.example.secureselfievault.domain.** { *; }

# General Android rules
-keepattributes *Annotation*
-keepattributes SourceFile,LineNumberTable
-dontwarn kotlin.**
