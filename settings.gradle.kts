pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "instant-rates"
include(":app")
include(":desktopApp")
include(":core")
include(":shared")
include(":ui")
include(":testing")
include(":server")
include(":baselineprofile")
