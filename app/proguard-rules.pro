# Reglas de R8/ProGuard para EduTrack
# El código de Firebase, Hilt, Compose, Retrofit-like y POI usa reflexión;
# conservamos las anotaciones y los modelos que se serializan.

# --- Kotlin / coroutines ---
-dontwarn kotlinx.coroutines.**
-keepclassmembers class kotlinx.coroutines.** { *; }

# --- Firebase (Auth / Firestore / Storage / Messaging) ---
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# --- DTOs de Firestore (anotados con @PropertyName) ---
-keep class com.edutrack.data.model.** { *; }
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes RuntimeVisibleAnnotations

# --- Hilt / Dagger ---
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-dontwarn dagger.hilt.**

# --- Compose ---
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# --- Apache POI (exportación Excel; usa reflexión y javax/xml) ---
-keep class org.apache.poi.** { *; }
-keep class org.openxmlformats.schemas.** { *; }
-dontwarn org.apache.poi.**
-dontwarn org.openxmlformats.schemas.**
-dontwarn javax.xml.**
# Dependencias opcionales de POI/Log4j que no existen en Android.
-dontwarn aQute.bnd.**
-dontwarn com.github.luben.zstd.**
-dontwarn edu.umd.cs.findbugs.**
-dontwarn java.awt.**
-dontwarn net.sf.saxon.**
-dontwarn org.apache.logging.log4j.**
-dontwarn org.apache.xmlbeans.**
-dontwarn org.osgi.framework.**
-dontwarn org.tukaani.xz.**
-dontwarn com.graphbuilder.**

# --- ZXing / ML Kit (escáner QR) ---
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**
-keep class com.google.android.gms.vision.** { *; }
