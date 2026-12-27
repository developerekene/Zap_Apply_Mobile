# Keep line numbers & source file attributes for readable Google Play Console crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve Zap Apply domain models and enums
-keep class com.devekene.zapapply.domain.model.** { *; }

# Preserve Firebase AI Logic, App Check (reCAPTCHA & Debug), Auth, and Firestore
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.google.android.recaptcha.** { *; }
-keep class com.google.firebase.firestore.** { *; }
-keep class com.google.firebase.auth.** { *; }

# Preserve Jetpack Credential Manager & Google Identity Services
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
