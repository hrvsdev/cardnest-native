-keep class com.lambdapioneer.argon2kt.** { *; }

-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt

-keepclassmembers class kotlinx.serialization.json.** {
  *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
  kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class app.cardnest.**$$serializer { *; }
-keepclassmembers class app.cardnest.** {
  *** Companion;
}
-keepclasseswithmembers class app.cardnest.** {
  kotlinx.serialization.KSerializer serializer(...);
}
