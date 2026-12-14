# Truckie release R8 — lean app rules.
# Prefer library consumer ProGuard (MapLibre, Room, WorkManager, Cars App) over
# blanket -keep. Extend only when assembleRelease / dogfood shows a real strip.

# Readable crash stacks after rename.
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile

# --- MapLibre Native (org.maplibre.gl) ---
# Consumer rules already keep GeoJSON + native bridge types. Keep enums used from JNI
# if a future MapLibre bump drops them from the AAR consumer file.
-keepclassmembers class org.maplibre.android.** extends java.lang.Enum {
    <fields>;
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# --- Room ---
# Consumer rules keep RoomDatabase <init>. Entities / DAOs are referenced from
# KSP-generated code; do not blanket-keep the whole profiles package.

# --- WorkManager (when present; PR #115+) ---
# work-runtime consumer rules keep ListenableWorker constructors. Safety net for
# app Worker subclasses registered by class name:
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# --- Kotlin / reflection ---
# No kotlinx.serialization models today. Keep metadata used by Room / Compose.
-dontwarn kotlin.reflect.jvm.internal.**

# Android Auto CarAppService is manifest-registered; Cars App library consumer
# rules cover Session/Screen. No extra keep unless Auto dogfood breaks.
