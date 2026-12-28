# PieLab R8 Full Mode Rules

# Kotlin Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.northfield.pielab.**$$serializer { *; }
-keepclassmembers class com.northfield.pielab.** {
    *** Companion;
}
-keepclasseswithmembers class com.northfield.pielab.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers enum com.northfield.pielab.domain.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Room & SQLite
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }

# Play Billing v8
-keep class com.android.billingclient.api.** { *; }

# Credential Manager & Google ID
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
-keepclassmembers class * implements androidx.credentials.CredentialProvider { *; }

# Firebase AI Logic, Auth & Firestore
-keepattributes Signature
-keepattributes Exceptions
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.auth.** { *; }
-keep class com.google.firebase.firestore.** { *; }

# Jetpack Glance
-keep class com.northfield.pielab.widget.** { *; }
