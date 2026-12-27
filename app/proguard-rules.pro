# Loom R8 / ProGuard Rules

# Preserve Android entry points (activities, services, receivers, providers)
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider
-keep public class * extends android.service.notification.NotificationListenerService
-keep public class * extends android.accessibilityservice.AccessibilityService
-keep public class * extends android.service.quicksettings.TileService
-keep public class * extends android.service.voice.VoiceInteractionService
-keep public class * extends android.service.voice.VoiceInteractionSessionService

# Preserve app model/data/protocol classes serialized via JSON or reflection
-keep class com.chevi.app.data.** { *; }
-keep class com.chevi.app.interview.** { *; }
-keep class com.chevi.app.learn.** { *; }
-keep class com.chevi.app.brain.** { *; }
-keep class com.chevi.app.speech.** { *; }
-keep class com.chevi.app.security.** { *; }

# Keep Kotlin metadata & coroutines
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keepclassmembers class kotlinx.coroutines.** { *; }
-dontwarn kotlinx.coroutines.**

# OkHttp / Okio optional platform classes
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn javax.annotation.**

# AndroidX Security Crypto / Tink
-keep class com.google.crypto.tink.** { *; }
-dontwarn com.google.crypto.tink.**
-dontwarn androidx.security.crypto.**

# Keep source file names and line numbers for readable redacted crash diagnostics
-keepattributes SourceFile,LineNumberTable
