pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "HeritageStoriesAR"

include(":app")
include(":core:common")
include(":core:model")
include(":core:designsystem")
include(":core:ar")
include(":core:media")
include(":core:navigation")
include(":core:testing")
include(":data:content")
include(":data:assets")
include(":data:location")
include(":domain:recognition")
include(":domain:story")
include(":feature:home")
include(":feature:discover")
include(":feature:scanner")
include(":feature:arviewer")
include(":feature:story")
include(":feature:settings")
include(":sync")
include(":benchmark")
