# Çetele / Tally Night — Play Store release korumaları
-keepattributes Signature, *Annotation*, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeInvisibleAnnotations

# kotlinx.serialization (Navigation3 NavKey'leri dahil) — serializer'lar isimle bulunuyor
-keep class kotlinx.serialization.** { *; }
-keepclassmembers class kotlinx.serialization.** { *; }
-dontwarn kotlinx.serialization.**
-dontwarn kotlinx.coroutines.**

# Room tarafından üretilen impl sınıfları
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class * extends androidx.room.Database { *; }
-dontwarn androidx.room.**
