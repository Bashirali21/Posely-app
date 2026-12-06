rootProject.name = "Posely"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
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

include(":app")
include(":nsfwpack")
include(":core:mvi")
include(":core:error")
include(":core:analytics")
include(":core:remoteconfig")
include(":core:designsystem")
include(":data:settings")
include(":data:poses")
include(":data:monetization")
include(":data:photos")
include(":data:templates")
include(":feature:onboarding")
include(":feature:home")
include(":feature:poses")
include(":feature:camera")
include(":feature:paywall")
include(":feature:photos")
include(":feature:settings")
include(":feature:templates")
