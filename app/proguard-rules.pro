# File: app/proguard-rules.pro
# kotlinx.serialization：保留產生的 serializer 與 Companion
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class app.everley.lifaos.**$$serializer { *; }
-keepclassmembers class app.everley.lifaos.** { *** Companion; }
-keepclasseswithmembers class app.everley.lifaos.** { kotlinx.serialization.KSerializer serializer(...); }

# Room：Entity 與產生的 _Impl
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { *; }
-keep class app.everley.lifaos.data.local.entity.** { *; }

# WorkManager Worker 以反射建立
-keep class * extends androidx.work.ListenableWorker { <init>(android.content.Context, androidx.work.WorkerParameters); }

# 桌面小工具與服務
-keep class app.everley.lifaos.widget.** { *; }
-keep class app.everley.lifaos.worker.** { *; }
