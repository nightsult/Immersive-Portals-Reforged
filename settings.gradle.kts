pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        maven("https://maven.fabricmc.net/")
        maven("https://maven.architectury.dev/")
        maven("https://maven.minecraftforge.net/")
        maven("https://maven.neoforged.net/releases/")
        maven("https://maven.kikugie.dev/releases")
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10"
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
    centralScript = "build.gradle.kts"
    kotlinController = true
    create(rootProject) {
        versions("1.20.1", "1.21.1", "26.1.2", "26.3")
        vcsVersion = "1.21.1"
        branch("fabric") { versions("1.20.1", "1.21.1", "26.1.2", "26.3") }
        branch("forge") { versions("1.20.1") }
        branch("neoforge") { versions("1.21.1", "26.1.2", "26.3") }
    }
}

include("core")

rootProject.name = "ipreforged"
