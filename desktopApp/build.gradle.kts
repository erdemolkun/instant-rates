plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

// The app in a window of its own, made for the Mac; it also runs on Linux and Windows. The app itself is in ui,
// the same as on Android and iOS: this starts it, and has what only a computer has. See docs/desktop.md.

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":ui"))
    // Also brings the window and its drawing library, for every system.
    implementation(libs.compose.multiplatform.foundation)
    implementation(libs.koin.compose.viewmodel)
    // Dispatchers.Main, which the shared code uses, for a desktop window.
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.compose.multiplatform.resources)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.kermit)
    implementation(libs.okio)
    implementation(libs.androidx.lifecycle.runtime.compose)
    // Ktor logs through it, and complains when there is nothing to log to.
    runtimeOnly(libs.slf4j.nop)
    testImplementation(project(":testing"))
    testImplementation(kotlin("test-junit"))
    testImplementation(libs.compose.multiplatform.ui.test.junit4)
    testImplementation(libs.ktor.client.mock)
}

compose.resources {
    packageOfResClass = "dynoapps.exchange_rates.desktop.resources"
}

/** The version in gradle.properties, as in app/build.gradle.kts, without the build number. */
val versionName = listOf("versionMajor", "versionMinor", "versionPatch").map { property(it).toString() }
    .let { (major, minor, patch) -> if (patch == "0") "$major.$minor" else "$major.$minor.$patch" }

compose.desktop {
    application {
        mainClass = "dynoapps.exchange_rates.MainKt"
        jvmArgs += listOf("-Dapp.version=$versionName", "-Drates.server.url=${property("ratesServerUrl")}")
        nativeDistributions {
            macOS {
                dockName = "Instant Currencies"
            }
        }
    }
}
