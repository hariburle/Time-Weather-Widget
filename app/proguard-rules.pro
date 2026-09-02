# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Keep Moshi @JsonClass and all generated adapters
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class *JsonAdapter { *; }

# Keep domain models to ensure they aren't stripped or obfuscated
-keep class com.example.data.model.** { *; }

# Keep Room database & entities
-keep class com.example.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }

# Keep WorkManager worker
-keep class com.example.worker.** { *; }

# Preserve line numbers for diagnostic trace mapping if needed
-keepattributes SourceFile,LineNumberTable
