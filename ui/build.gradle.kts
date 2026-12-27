plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

// The app's look, in Compose for Android and iOS: the theme, the texts and icons, and the
// screens. Going from one to the other is still the app's. The app's screenshot tests cover it.

kotlin {
    android {
        namespace = "dynoapps.exchange_rates.ui"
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
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(project(":shared"))
            api(libs.compose.multiplatform.resources)
            implementation(libs.compose.multiplatform.foundation)
            implementation(libs.compose.multiplatform.material3)
            implementation(libs.compose.multiplatform.material.ripple)
            implementation(libs.compose.multiplatform.ui.tooling.preview)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.kotlinx.datetime)
            // Part of RateChart's signature.
            api(libs.vico.compose.m3)
        }
        commonTest.dependencies {
            implementation(project(":testing"))
            implementation(kotlin("test"))
        }
    }
}

compose.resources {
    packageOfResClass = "dynoapps.exchange_rates.ui.resources"
    // The app uses them too.
    publicResClass = true
}
