pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        // Réplicas sin rate-limit antes que Maven Central (los runners de CI
        // reciben 429/404 intermitentes en repo.maven.apache.org).
        maven("https://cache-redirector.jetbrains.com/repo1.maven.org/maven2")
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // Réplicas CDN de Maven Central sin rate-limit: primero las réplicas,
        // Maven Central directo solo como último recurso.
        maven("https://cache-redirector.jetbrains.com/repo1.maven.org/maven2")
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        google()
        mavenCentral()
    }
}

rootProject.name = "Atril"
include(":app")
include(":core")
include(":desktop")
