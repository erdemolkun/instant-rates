plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    application
}

// The rates backend: fetches the rate sources, keeps the latest
// rates in memory and serves them as JSON. Run it with ./gradlew :server:run.

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

// The website, which the server serves next to its API: plain files, with nothing to build.
tasks.processResources {
    from(rootProject.layout.projectDirectory.dir("web/public")) { into("web") }
}

application {
    mainClass.set("dynoapps.exchange_rates.server.MainKt")
}

dependencies {
    implementation(project(":core"))
    implementation(libs.org.json)
    implementation(libs.retrofit)
    // Newer than the one Retrofit brings.
    implementation(libs.okhttp)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.server.call.logging)
    implementation(libs.ktor.server.conditional.headers)
    implementation(libs.ktor.server.rate.limit)
    implementation(libs.nimbus.jose.jwt)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.logback.classic)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.ktor.client.okhttp)
}
