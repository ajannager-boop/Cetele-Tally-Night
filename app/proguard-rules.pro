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

# Uygulama tarafındaki @Serializable sınıflar (Navigation3 NavKey'leri):
# Navigation3, back stack'i kaydederken her NavKey'in serializer'ını
# yansıma ile (Companion.serializer() / $$serializer) bulur; R8 full-mode
# bunları silerse/yeniden adlandırırsa release'de çökme olur.
-keep class * extends androidx.navigation3.runtime.NavKey { *; }
-keep,includedescriptorclasses class **$$serializer { *; }
-keepclassmembers class ** {
    *** Companion;
}
-keepclasseswithmembers class ** {
    kotlinx.serialization.KSerializer serializer(...);
}
