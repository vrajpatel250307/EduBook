# ── EduBook ProGuard / R8 Rules ───────────────────────────────────────────────
# Applied to release builds only (isMinifyEnabled = true in build.gradle.kts).

# ── General ───────────────────────────────────────────────────────────────────

# Preserve source file names and line numbers in stack traces (crash reporting).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep all annotations (required by many reflection-based libraries).
-keepattributes *Annotation*

# Keep generic type signatures (required by Retrofit + Gson).
-keepattributes Signature

# ── Firebase Firestore / Auth ──────────────────────────────────────────────────

-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**

# ── Room ──────────────────────────────────────────────────────────────────────

# Keep Room entity classes and their fields intact.
-keep class com.vraj.edubook.data.local.entity.** { *; }
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# ── Hilt / Dagger ────────────────────────────────────────────────────────────

-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.lifecycle.HiltViewModel
-keepclassmembers class * {
    @javax.inject.Inject <init>(...);
}
-keepclassmembers class * {
    @javax.inject.Inject <fields>;
}
-dontwarn dagger.**
-dontwarn hilt_aggregated_deps.**

# ── WorkManager ───────────────────────────────────────────────────────────────

-keep class com.vraj.edubook.worker.** { *; }
-keep class androidx.work.** { *; }
-dontwarn androidx.work.**

# ── Coil ─────────────────────────────────────────────────────────────────────

-dontwarn coil.**

# ── AndroidPdfViewer (barteksc) ───────────────────────────────────────────────

-keep class com.shockwave.** { *; }
-keep class com.github.barteksc.** { *; }
-dontwarn com.shockwave.**

# ── Kotlin coroutines ─────────────────────────────────────────────────────────

-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.**

# ── Jetpack Compose ───────────────────────────────────────────────────────────

# Compose reflection is minimal; keep lambda classes to avoid runtime errors.
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# ── DataStore ─────────────────────────────────────────────────────────────────

-keep class androidx.datastore.** { *; }
-dontwarn androidx.datastore.**
