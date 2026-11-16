pluginManagement {
    repositories {
        maven { url = uri("https://maven.minecraftforge.net/") }
        gradlePluginPortal()
    }
    plugins {
        id("org.jetbrains.kotlin.jvm") version "2.0.21"
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
    versionCatalogs {
        create("forge") {
            from(files("gradle/forge.versions.toml"))
        }
    }
}

rootProject.name = providers.gradleProperty("mod_id").get()
