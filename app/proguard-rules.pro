# FetchUp ProGuard / R8 Rules

# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.tombytee.fetchup.**$$serializer { *; }
-keepclassmembers class com.tombytee.fetchup.** {
    *** Companion;
}
-keepclasseswithmembers class com.tombytee.fetchup.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Room Entities & Database
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Coil
-dontwarn coil.**

# Coroutines
-dontwarn kotlinx.coroutines.**

# Keep BuildConfig
-keep class com.tombytee.fetchup.BuildConfig { *; }
