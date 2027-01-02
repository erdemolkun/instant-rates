plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// The app's look, in Compose for Android, iOS and the desktop: the theme, the texts and icons, the
// screens and going from one to the other. RatesApp is all of it. The app's screenshot tests cover it.

kotlin {
    android {
        namespace = "com.dynoapps.currencies.ui"
        compileSdk {
            version = release(libs.versions.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.minSdk.get().toInt()
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
        // Without this the texts and icons aren't in the app.
        androidResources {
            enable = true
        }
        withHostTest {}
    }
    // For desktopApp.
    jvm {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    // What iosApp, the Xcode project, is linked with.
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Rates"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":shared"))
            api(libs.compose.multiplatform.resources)
            implementation(libs.compose.multiplatform.foundation)
            implementation(libs.compose.multiplatform.material3)
            implementation(libs.compose.multiplatform.material.ripple)
            implementation(libs.compose.multiplatform.ui.tooling.preview)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.androidx.lifecycle.viewmodel.navigation3)
            implementation(libs.androidx.navigation3.runtime)
            implementation(libs.navigation3.multiplatform.ui)
            implementation(libs.kermit)
            implementation(libs.kotlinx.datetime)
            // Part of RateChart's signature.
            api(libs.vico.compose.m3)
        }
        androidMain.dependencies {
            // Newer than the one the multiplatform library brings.
            implementation(libs.androidx.navigation3.ui)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.okio)
        }
        commonTest.dependencies {
            implementation(project(":testing"))
            implementation(kotlin("test"))
            implementation(libs.kotlinx.serialization.json)
        }
    }
}

compose.resources {
    packageOfResClass = "com.dynoapps.currencies.ui.resources"
    // The app uses them too.
    publicResClass = true
}
