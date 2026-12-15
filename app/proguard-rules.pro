# Preserve line numbers for readable crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Kotlin & Kotlinx Serialization
-keepattributes *Annotation*,InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.example.**$$serializer { *; }
-keepclassmembers class com.example.** { *** Companion; }
-keepclasseswithmembers class com.example.** { kotlinx.serialization.KSerializer serializer(...); }

# Firestore POJO serialization/deserialization & models
-keepclassmembers class com.example.model.** { *; }
-keep class com.example.model.** { *; }

# Firebase & Google Play Services / Credential Manager
-keepattributes Signature,Exceptions
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.IgnoreJRERequirement
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# Keep Coil / Android ImageDecoder components
-keep class coil.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**

# gRPC / Conscrypt / Reflection classes referenced optionally by Firebase & Coroutines
-dontwarn io.grpc.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.naming.**
-dontwarn sun.misc.Unsafe
-dontwarn java.lang.instrument.**
-dontwarn kotlinx.coroutines.debug.**
-dontwarn java.lang.invoke.StringConcatFactory
