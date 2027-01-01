// Top-level build file. Module configuration lives in app/build.gradle.kts,
// dependency versions in gradle/libs.versions.toml.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.baselineprofile) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.versions)
    jacoco
}

// Test coverage of all the code: ./gradlew coverageReport. The tests of the shared modules run on the JVM and the app's
// tests, which also render every screen, on Android's classes. These are two builds of the same code, and JaCoCo can't
// have both in one report, so there are two; .github/scripts/coverage-summary.py adds them up.
val jvmModules = mapOf(
    "core" to "jvmTest", "shared" to "jvmTest", "ui" to "jvmTest", "server" to "test", "desktopApp" to "test",
)
subprojects {
    if (name in jvmModules) apply(plugin = "jacoco")
}

fun classesOf(module: String, target: String) = layout.projectDirectory.dir("$module/build/classes/kotlin/$target")

val jvmCoverageReport = tasks.register<JacocoReport>("jvmCoverageReport") {
    jvmModules.forEach { (module, test) ->
        dependsOn(":$module:$test")
        executionData.from("$module/build/jacoco/$test.exec")
        classDirectories.from(classesOf(module, if (test == "jvmTest") "jvm/main" else "main"))
    }
    reports.xml.required = true
}
val androidCoverageReport = tasks.register<JacocoReport>("androidCoverageReport") {
    dependsOn(":app:testDebugUnitTest")
    executionData.from("app/build/outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec")
    classDirectories.from(
        "app/build/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes",
        classesOf("shared", "android/main"),
        classesOf("ui", "android/main"),
    )
    reports.xml.required = true
}
tasks.register<Exec>("coverageReport") {
    group = "verification"
    description = "Runs the unit tests and prints how much of the code they cover, per module."
    dependsOn(jvmCoverageReport, androidCoverageReport)
    commandLine("python3", ".github/scripts/coverage-summary.py", "build/reports/jacoco")
}
