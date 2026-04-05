pluginManagement {
    repositories {
        google()            // Standard Google repo
        mavenCentral()      // Required for Glide and most 3rd party libs
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()            // Standard Google repo
        mavenCentral()      // This is where Glide lives!
    }
}

// Make sure this name matches your project folder exactly
rootProject.name = "Smartclock"
include(":app")