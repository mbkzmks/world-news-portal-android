# ==============================================================================
# World News Portal Android - R8 / ProGuard Rules (AGP 9.0 / R8 Full Mode)
# ==============================================================================

# Keep Kotlin metadata and attributes required for serialization & reflection
-keepattributes *Annotation*, InnerClasses, EnclosingMethod, Signature

# ------------------------------------------------------------------------------
# 1. Kotlinx Serialization (JSON DTOs & Type-Safe Navigation Compose Routes)
# ------------------------------------------------------------------------------
-keep,includedescriptorclasses class jp.aipopcorn.worldnewsportal.data.model.** { *; }
-keep,includedescriptorclasses class jp.aipopcorn.worldnewsportal.data.model.**$$serializer { *; }
-keepclassmembers class jp.aipopcorn.worldnewsportal.data.model.** {
    *** Companion;
}

# Keep @Serializable classes & objects across app (e.g. NewsFeedDestination, BookmarksDestination, SettingsDestination)
-if @kotlinx.serialization.Serializable class jp.aipopcorn.worldnewsportal.**
-keep,includedescriptorclasses class <1> {
    static <1> INSTANCE;
    *** Companion;
    public *** serializer(...);
}
-if @kotlinx.serialization.Serializable class jp.aipopcorn.worldnewsportal.**
-keep,includedescriptorclasses class <1>$Companion {
    public *** serializer(...);
}
-if @kotlinx.serialization.Serializable class jp.aipopcorn.worldnewsportal.**
-keep,includedescriptorclasses class <1>$$serializer { *; }

-dontwarn kotlinx.serialization.**

# ------------------------------------------------------------------------------
# 2. Ktor Client (OkHttp Engine) & Kotlin Coroutines
# ------------------------------------------------------------------------------
-dontwarn io.ktor.**
-dontwarn kotlinx.coroutines.**
-dontwarn org.slf4j.**
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# ------------------------------------------------------------------------------
# 3. Jetpack Room Database (Entities, DAOs & Generated Implementations)
# ------------------------------------------------------------------------------
-keep class jp.aipopcorn.worldnewsportal.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase {
    public <init>();
}
-keep class * extends androidx.room.RoomDatabase {
    <init>(...);
}
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# ------------------------------------------------------------------------------
# 4. Koin DI & Coil 3
# ------------------------------------------------------------------------------
-keep class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}
-keepclassmembers class jp.aipopcorn.worldnewsportal.** {
    public <init>(...);
}
-dontwarn org.koin.**
-dontwarn coil3.**

# ------------------------------------------------------------------------------
# 5. Strip Debug / Verbose / Info Logs in Release Builds
# ------------------------------------------------------------------------------
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}
