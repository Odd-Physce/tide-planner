# TIDE ProGuard rules
-keepattributes *Annotation*
-keepattributes Signature

# Gson models for JSON backup/restore
-keep class com.tide.app.core.backup.** { *; }
-keep class com.tide.app.core.model.** { *; }

# Room entities
-keep class com.tide.app.data.local.entity.** { *; }

# Parser models
-keep class com.tide.parser.** { *; }

# Hilt & WorkManager
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.tide.app.auth.**$$serializer { *; }
-keepclassmembers class com.tide.app.auth.** { *** Companion; }

# supabase-kt & Ktor
-keep class io.github.jan.supabase.** { *; }
-dontwarn io.ktor.**
-keep class io.ktor.** { *; }
-keep class okhttp3.** { *; }
-dontwarn okhttp3.**
