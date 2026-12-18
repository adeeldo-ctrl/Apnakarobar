pluginManagement {
    includeBuild("frontend/node_modules/@react-native/gradle-plugin")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("com.facebook.react.settings")
}
extensions.configure<com.facebook.react.ReactSettingsExtension> {
    autolinkLibrariesFromCommand(
        workingDirectory = file("frontend"),
        lockFiles = files(
            "frontend/package.json",
            "frontend/package-lock.json",
            "frontend/react-native.config.js"
        )
    )
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "ApnaKarobar"
include(":app")
includeBuild("frontend/node_modules/@react-native/gradle-plugin")
