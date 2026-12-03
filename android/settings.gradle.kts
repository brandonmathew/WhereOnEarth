// WhereOnEarth Android app — root settings.
// Repositories are declared here only (FAIL_ON_PROJECT_REPOS) so dependency
// sources stay auditable in one place.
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

rootProject.name = "WhereOnEarth"
include(":app")
