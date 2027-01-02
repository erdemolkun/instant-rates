import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import org.gradle.internal.os.OperatingSystem
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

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
    packageOfResClass = "com.dynoapps.currencies.desktop.resources"
}

/** The version in gradle.properties, as in app/build.gradle.kts, without the build number. */
val versionName = listOf("versionMajor", "versionMinor", "versionPatch").map { property(it).toString() }
    .let { (major, minor, patch) -> if (patch == "0") "$major.$minor" else "$major.$minor.$patch" }

compose.desktop {
    application {
        mainClass = "com.dynoapps.currencies.MainKt"
        jvmArgs += listOf("-Dapp.version=$versionName", "-Drates.server.url=${property("ratesServerUrl")}")
        // The release package leaves out the library code that the app doesn't use, which is most of it.
        buildTypes.release.proguard {
            configurationFiles.from(project.file("proguard-rules.pro"))
            // Crash reports stay readable.
            obfuscate.set(false)
            // Rewriting the code saves little more, and is what usually breaks an app.
            optimize.set(false)
        }
        nativeDistributions {
            targetFormats(TargetFormat.Dmg)
            packageName = "Instant Currencies"
            packageVersion = versionName
            // The package has only the parts of Java that it names. These are what suggestRuntimeModules says is
            // missing: saving the settings needs jdk.unsupported, for one.
            modules("java.instrument", "java.management", "jdk.unsupported")
            macOS {
                bundleID = "com.dynoapps.currencies.mac"
                dockName = "Instant Currencies"
                // Made from assets/art/orco_512.svg.
                iconFile.set(project.file("icon.icns"))
                // The languages it has, for macOS to choose from.
                infoPlist {
                    extraKeysRawXml = """
                        <key>CFBundleLocalizations</key>
                        <array>
                            <string>en</string>
                            <string>tr</string>
                        </array>
                    """.trimIndent()
                }
            }
        }
    }
}

// SQLite comes with a library for each system, and a package needs only its own.
val sqliteLibrary: String = OperatingSystem.current().let { os ->
    val name = if (os.isMacOsX) "osx" else if (os.isWindows) "windows" else "linux"
    val arch = if (System.getProperty("os.arch") in listOf("aarch64", "arm64")) "arm64" else "x64"
    "natives/${name}_$arch/"
}
tasks.matching { it.name == "proguardReleaseJars" }.configureEach {
    val library = sqliteLibrary
    doLast {
        val jar = outputs.files.asFileTree.single { it.name.startsWith("sqlite-bundled-jvm") }
        val smaller = File(temporaryDir, jar.name)
        ZipFile(jar).use { zip ->
            // Without it the app couldn't open its database.
            check(zip.entries().asSequence().any { it.name.startsWith(library) }) { "No $library in ${jar.name}" }
            ZipOutputStream(smaller.outputStream()).use { out ->
                zip.entries().asSequence().filter { !it.name.startsWith("natives/") || it.name.startsWith(library) }.forEach {
                    out.putNextEntry(ZipEntry(it.name))
                    zip.getInputStream(it).copyTo(out)
                    out.closeEntry()
                }
            }
        }
        smaller.copyTo(jar, overwrite = true)
    }
}
