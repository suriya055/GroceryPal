# ====================================================================
# GroceryPal Proguard / R8 Configuration
# ====================================================================

-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# --------------------------------------------------------------------
# 1. Room Database & SQLite
# --------------------------------------------------------------------
-keep class androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class com.grocerypal.data.local.entity.** { *; }
-keep class com.grocerypal.data.local.dao.** { *; }
-keep class com.grocerypal.data.local.GroceryPalDatabase_Impl { *; }

# --------------------------------------------------------------------
# 2. Dagger Hilt & Dependency Injection
# --------------------------------------------------------------------
-dontwarn dagger.hilt.internal.**
-keep class * extends dagger.hilt.android.lifecycle.HiltViewModel { *; }
-keep @dagger.hilt.android.AndroidEntryPoint class * { *; }
-keep @dagger.hilt.android.HiltAndroidApp class * { *; }
-keep class dagger.hilt.internal.GeneratedComponent { *; }
-keep class * implements dagger.hilt.internal.GeneratedComponent { *; }
-keep class **_HiltModules* { *; }

# --------------------------------------------------------------------
# 3. WorkManager
# --------------------------------------------------------------------
-keep class * extends androidx.work.Worker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.grocerypal.service.ExpiryNotificationWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}

# --------------------------------------------------------------------
# 4. Deterministic Backup & JSON Serialization
# --------------------------------------------------------------------
-keep class com.grocerypal.data.backup.** { *; }
-keepclassmembers class com.grocerypal.data.backup.** { *; }

# --------------------------------------------------------------------
# 5. Core Engine Models & Calculators
# --------------------------------------------------------------------
-keep class com.grocerypal.core.engine.model.** { *; }
-keepclassmembers class com.grocerypal.core.engine.model.** { *; }
-keep class com.grocerypal.core.engine.calculator.** { *; }

# --------------------------------------------------------------------
# 6. ML Kit Barcode Scanning
# --------------------------------------------------------------------
-keep class com.google.mlkit.vision.barcode.** { *; }
-keep class com.google.android.gms.vision.** { *; }
-dontwarn com.google.mlkit.**
-dontwarn com.google.android.gms.**

# --------------------------------------------------------------------
# 7. Kotlin Coroutines & Reflection
# --------------------------------------------------------------------
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-dontwarn sun.misc.Unsafe
-dontwarn java.lang.invoke.**
