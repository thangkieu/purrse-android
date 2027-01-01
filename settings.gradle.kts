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
        // Shared Purr components (cover photos), published from github.com/thangkieu/purr-components.
        maven("https://raw.githubusercontent.com/thangkieu/purr-components/maven") {
            content { includeGroup("uk.purrspective") }
        }
    }
}
rootProject.name = "Purrse"
include(":app")
