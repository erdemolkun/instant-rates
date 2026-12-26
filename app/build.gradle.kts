import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.baselineprofile)
    alias(libs.plugins.roborazzi)
}

// Set when running on a build server.
val isCi = System.getenv("CI") == "true"

/**
 * Version from gradle.properties: versionMajor.versionMinor[.versionPatch[.versionBuild]].
 * The patch is only shown when it isn't 0; the build only when it isn't 0, together with the patch.
 */
fun buildVersionName(): String {
    val major = property("versionMajor").toString()
    val minor = property("versionMinor").toString()
    val patch = property("versionPatch").toString()
    val build = property("versionBuild").toString()
    var version = "$major.$minor"
    if (build != "0") {
        version += ".$patch.$build"
    } else if (patch != "0") {
        version += ".$patch"
    }
    println("Version : $version")
    return version
}

/** major * 1000000 + minor * 10000 + patch * 100 + build, plus the number after the dot of versionSuffix. */
fun buildVersionCode(): Int {
    val major = property("versionMajor").toString().toInt()
    val minor = property("versionMinor").toString().toInt()
    val patch = property("versionPatch").toString().toInt()
    val build = property("versionBuild").toString().toInt()
    val suffix = findProperty("versionSuffix")?.toString().orEmpty()
    val suffixParts = suffix.split(".").filter { it.isNotEmpty() }
    val suffixInt = if (suffixParts.size > 1) suffixParts[1].toInt() else 0
    return major * 1_000_000 + minor * 10_000 + patch * 100 + build + suffixInt
}

android {
    namespace = "dynoapps.exchange_rates"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }

    signingConfigs {
        getByName("debug") {
            keyAlias = "androiddebugkey"
            keyPassword = "android"
            storeFile = rootProject.file("signing/debug.keystore")
            storePassword = "android"
        }
        create("release") {
            if (isCi) {
                // CI writes release.jks from a secret before building. Without it the
                // production bundle is built unsigned instead of failing the build.
                val ciKeystore = rootProject.file("release.jks")
                if (ciKeystore.exists()) {
                    storeFile = ciKeystore
                    storePassword = System.getenv("RELEASE_STORE_PASSWORD")
                    keyAlias = System.getenv("RELEASE_ALIAS")
                    keyPassword = System.getenv("RELEASE_PASSWORD")
                } else {
                    println("release.jks is missing; production build will be unsigned")
                }
            } else {
                val signingPropsFile = rootProject.file("signing/release.signing.properties")
                if (signingPropsFile.canRead()) {
                    val props = Properties().apply { signingPropsFile.inputStream().use { load(it) } }
                    val keys = listOf("STORE_FILE", "STORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD")
                    if (keys.all { props.containsKey(it) }) {
                        storeFile = file(props.getProperty("STORE_FILE"))
                        storePassword = props.getProperty("STORE_PASSWORD")
                        keyAlias = props.getProperty("KEY_ALIAS")
                        keyPassword = props.getProperty("KEY_PASSWORD")
                    } else {
                        println("release.signing.properties file found but some entries are missing")
                    }
                } else {
                    println("release.signing.properties file is missing")
                }
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    packaging {
        resources {
            excludes += listOf(
                "META-INF/DEPENDENCIES", "META-INF/LICENSE", "META-INF/LICENSE.txt",
                "META-INF/license.txt", "META-INF/NOTICE", "META-INF/NOTICE.txt",
                "META-INF/notice.txt", "META-INF/ASL2.0", "META-INF/*.version",
                "META-INF/proguard/*", "/*.properties", "META-INF/*.properties",
            )
        }
    }

    defaultConfig {
        applicationId = "dynoapps.exchange_rates"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = buildVersionCode()
        versionName = buildVersionName()
        // The rates server, where the app gets all its rates: the one deployed to Cloud Run
        // (docs/server.md). -PratesServerUrl=... builds the app for another one, e.g. a local server.
        val ratesServerUrl = findProperty("ratesServerUrl")?.toString() ?: "https://rates-1019368434528.europe-west1.run.app/"
        buildConfigField("String", "RATES_SERVER_URL", "\"$ratesServerUrl\"")
        // Firebase App Check; empty app IDs leave it off. See gradle.properties.
        buildConfigField("String", "FIREBASE_PROJECT_ID", "\"${property("firebaseProjectId")}\"")
        buildConfigField("String", "FIREBASE_PROJECT_NUMBER", "\"${property("firebaseProjectNumber")}\"")
        buildConfigField("String", "FIREBASE_API_KEY", "\"${property("firebaseApiKey")}\"")
        buildConfigField("String", "FIREBASE_APP_ID", "\"${property("firebaseAppId")}\"")
    }

    buildTypes {
        getByName("debug") {
            versionNameSuffix = " Debug"
            buildConfigField("String", "FIREBASE_APP_ID", "\"${property("firebaseAppIdDebug")}\"")
            applicationIdSuffix = ".debug"
            signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = false
            // JaCoCo coverage of the unit tests: ./gradlew createDebugUnitTestCoverageReport
            enableUnitTestCoverage = true
        }
        getByName("release") {
            // The production build, minified the same way, but signed with the debug key so anyone
            // can install it: CI uploads it, and the emulator job tests it. The baseline profile is
            // generated from it too (the plugin derives a non-minified copy). Not for Play.
            optimization {
                enable = true
            }
            proguardFiles("proguard-android-java.pro")
            signingConfig = signingConfigs.getByName("debug")
        }
        create("production") {
            // R8, resource shrinking and proguard-android-optimize.txt (AGP 9.3+).
            optimization {
                enable = true
            }
            proguardFiles("proguard-android-java.pro")
            val release = signingConfigs.getByName("release")
            signingConfig = if (release.storeFile != null) release else null
        }
    }

    bundle {
        density {
            enableSplit = true
        }
        abi {
            enableSplit = true
        }
        language {
            enableSplit = true
        }
    }

    lint {
        checkDependencies = true
        checkReleaseBuilds = false
        disable += listOf("StringFormatMatches", "Instantiatable")
        ignoreTestSources = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true

        // Roborazzi screenshot tests run on Robolectric, which needs the app's resources.
        unitTests.isIncludeAndroidResources = true
    }
}

// Screenshot tests (src/test/.../screenshots), compared with the images in src/test/screenshots:
//   ./gradlew recordRoborazziDebug   records the reference images after a deliberate UI change
//   ./gradlew verifyRoborazziDebug   checks against them (CI passes -Proborazzi.test.verify=true)
// A plain test run skips the captures.
roborazzi {
    outputDir.set(file("src/test/screenshots"))
}

baselineProfile {
    // The profile is generated on demand (see .github/workflows/baseline-profile.yml) and
    // committed to src/main/generated/baselineProfiles, where every variant picks it up.
    automaticGenerationDuringBuild = false
    mergeIntoMain = true
}

// The profile is generated from the release build type only (the generator module has no
// production build type); production ships the same merged profile. The plugin creates this
// configuration while configuring variants.
configurations.matching { it.name == "releaseBaselineProfile" }.configureEach {
    dependencies.add(project.dependencyFactory.createProjectDependency(":baselineprofile"))
}

base {
    archivesName.set(android.defaultConfig.versionName)
}

// Names each APK {variant}-{versionName}-{versionCode}.apk, e.g. release-0.5-50000.apk, leaving
// out a build type's version name suffix such as " Debug". AGP's public variant API can't rename
// outputs; VariantOutputImpl is internal but the usual way to.
androidComponents {
    // The baseline profile is recorded from this copy of the release build, which has to keep the real
    // class names. The plugin only turns off isMinifyEnabled, not the newer optimization setting.
    finalizeDsl { extension ->
        extension.buildTypes.named("nonMinifiedRelease") {
            optimization {
                enable = false
            }
        }
    }
    onVariants { variant ->
        variant.outputs.forEach { output ->
            (output as com.android.build.api.variant.impl.VariantOutputImpl).outputFileName.set(
                output.versionName.zip(output.versionCode) { name, code ->
                    "${variant.name}-${name.substringBefore(' ')}-$code.apk"
                },
            )
        }
    }
}

dependencies {
    implementation(project(":core"))
    implementation(project(":shared"))
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.appcheck.playintegrity)
    // The debug provider never ships: release builds use Play Integrity.
    debugImplementation(libs.firebase.appcheck.debug)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.kotlinx.serialization.core)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    implementation(libs.androidx.annotation)
    implementation(libs.androidx.core.ktx)
    // Installs the baseline profile on sideloaded installs too; Play does it on its own.
    implementation(libs.androidx.profileinstaller)

    implementation(libs.ktor.client.okhttp)

    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.kotlinx.datetime)

    implementation(libs.kermit)

    implementation(libs.vico.compose.m3)

    implementation(libs.androidx.datastore.preferences)

    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)

    implementation(libs.koin.android)
    implementation(libs.koin.compose.viewmodel)

    debugImplementation(libs.leakcanary)

    testImplementation(project(":testing"))
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.junit)
    testImplementation(libs.ktor.client.mock)
    testImplementation(libs.kotlinx.coroutines.test)

    // Compose's test library brings Espresso 3.5, whose input injection looks up a hidden
    // InputManager method that newer Android builds lack; 3.7 finds it either way.
    androidTestImplementation(libs.androidx.test.espresso.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
}
