# What shrinking the package must keep, on top of Compose's own rules: code that is only found by its name while
# the app runs, which ProGuard can't see. mac-package-check.sh starts the shrunk app to see that nothing is missing.

# The database class that Room generates, AppDatabase_Impl.
-keep class * extends androidx.room.RoomDatabase { <init>(); }

# SQLite is written in C, and looks its classes up by name.
-keep class androidx.sqlite.driver.bundled.** { *; }

# The settings file's format, whose fields are looked up by name.
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite { <fields>; }

# Fields that are changed atomically by name.
-keepclassmembers class io.ktor.** { volatile <fields>; }

# Found through META-INF/services.
-keep class org.slf4j.nop.NOPServiceProvider { *; }

# Optional security libraries and GraalVM, which OkHttp supports and the app doesn't have.
-dontwarn okhttp3.internal.platform.**
-dontwarn okhttp3.internal.graal.**
-dontnote **

# This class of the chart names an interface that it also inherits from another one. ProGuard drops the name as
# unneeded, but the class calls that interface's methods, which Java then refuses to run.
-keep class com.patrykandpatrick.vico.compose.cartesian.MutableCartesianMeasuringContext { *; }
