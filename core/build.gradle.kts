plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

// What the app and the server share: the rate models, the server's API with its client, and the
// alarm rule. The app ships all of it, so which sources exist and how to fetch them is the server's
// alone.
//
// Common Kotlin, with nothing that is only in Java. The Android app, the desktop app and the
// server use the JVM build, and the iOS app the iOS ones. The iOS workflow tests those, which needs a Mac.

kotlin {
    jvm {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(libs.ktor.client.core)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.ktor.client.mock)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
