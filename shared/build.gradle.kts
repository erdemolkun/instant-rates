plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.ksp)
}

// The app's data layer and ViewModels, for Android, iOS and the desktop: the settings, the list of sources,
// polling their rates, the alarms with their database, and what the screens show of it all. What only one
// platform has comes in through constructors: the platform's Koin module passes it.

kotlin {
    compilerOptions {
        // The database's constructor and the number format are declared here and written per platform,
        // which Kotlin still calls beta.
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
    android {
        namespace = "dynoapps.exchange_rates.shared"
        compileSdk {
            version = release(libs.versions.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.minSdk.get().toInt()
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
        withHostTest {
            // Android's Log, which Kermit writes to, does nothing in the tests.
            isReturnDefaultValues = true
        }
    }
    // For desktopApp.
    jvm {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            api(libs.androidx.datastore.preferences.core)
            api(libs.androidx.room.runtime)
            api(libs.androidx.lifecycle.viewmodel)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kermit)
            // Only the @Immutable annotation, which tells Compose in the app what it can skip.
            implementation(project.dependencies.platform(libs.androidx.compose.bom))
            implementation(libs.androidx.compose.runtime.annotation)
        }
        jvmMain.dependencies {
            implementation(libs.androidx.sqlite.bundled)
        }
        iosMain.dependencies {
            // Not on Android, where it would make the app half as big again: the phone has one.
            implementation(libs.androidx.sqlite.bundled)
        }
        // The same test for the platforms whose database is a file that the app opens by its path. Android's is
        // tested in the app.
        listOf(jvmTest, iosTest).forEach { it { kotlin.srcDir("src/fileDatabaseTest/kotlin") } }
        commonTest.dependencies {
            implementation(project(":testing"))
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.ktor.client.mock)
            implementation(libs.okio)
        }
    }
}

// Room generates the database's code for each platform.
dependencies {
    add("kspJvm", libs.androidx.room.compiler)
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspIosArm64", libs.androidx.room.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room.compiler)
}
