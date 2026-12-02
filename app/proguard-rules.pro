# Compose, DataStore and coroutines ship their own consumer rules.
# Add rules here only for code you load by reflection.

# FunPay module: jsoup and OkHttp reference optional classes that are not on Android.
-dontwarn org.jspecify.annotations.**
-dontwarn com.google.re2j.**
-dontwarn okhttp3.internal.platform.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# security-crypto (Tink) annotations that are compile-only.
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
