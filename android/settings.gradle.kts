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
        // Plaid's Android Link SDK ships on Maven Central as of recent versions.
        // If Android Studio can't resolve com.plaid.link:sdk-core, check
        // https://plaid.com/docs/link/android/#add-the-sdk-dependency for the
        // current distribution channel and add it here.
    }
}

rootProject.name = "Budget App"
include(":app")
