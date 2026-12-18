# DARK-PLAYER Release R8 / ProGuard Rules

# Keep line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room Database & Entities
-keep class androidx.room.** { *; }
-keep class * extends androidx.room.RoomDatabase
-keep class com.example.data.local.** { *; }
-dontwarn androidx.room.paging.**

# AndroidX Media3 (ExoPlayer, MediaSessionService, AudioProcessor)
-keep class androidx.media3.common.** { *; }
-keep class androidx.media3.exoplayer.** { *; }
-keep class androidx.media3.session.** { *; }
-keep class com.example.service.DarkPlayerMediaService { *; }
-keep class com.example.audio.PowerampDspAudioProcessor { *; }
-dontwarn androidx.media3.**

# DataStore Preferences
-keep class androidx.datastore.** { *; }
-dontwarn androidx.datastore.**

# Jetpack Glance AppWidget & Receivers
-keep class androidx.glance.** { *; }
-keep class com.example.widget.** { *; }

# JSON backup/restore
-keep class org.json.** { *; }

# Preserve enum reflection used by DataStore/JSON preference serialization
-keepclassmembers enum com.example.domain.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
    public static kotlin.enums.EnumEntries getEntries();
}

# Preserve Parcelable creators and Coil internals
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}
-dontwarn coil.**
-dontwarn okio.**
