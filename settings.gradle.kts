pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // Réplica CDN de Maven Central sin rate-limit (los runners de CI
        // sufren 429/404 intermitentes con mavenCentral directo).
        maven("https://cache-redirector.jetbrains.com/repo1.maven.org/maven2")
    }
}

rootProject.name = "Atril"
include(":app")
include(":core")
include(":desktop")
