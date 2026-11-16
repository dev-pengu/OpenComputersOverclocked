plugins {
    java
    id("net.neoforged.moddev.legacyforge")
}

val slimJar = tasks.register<Jar>("slimJar") {
    archiveClassifier = "dev-slim"
    from(sourceSets.main.get().output)
}

val reobfSlimJar = obfuscation.reobfuscate(slimJar, sourceSets.main.get()) {
    archiveClassifier = "slim"
}

// Add slim and sources jar to components.java
artifacts.add("archives", reobfSlimJar)
java {
    withSourcesJar()
}

// Use delombok'd files for sources
tasks.named<Jar>("sourcesJar") {
    exclude {
        sourceSets.main.get().allSource.contains(it.file)
    }
    from(tasks.named("delombok"))
}

tasks.jar {
    archiveClassifier = "dev"
}

base {
    archivesName = "${project.name}-${libsCatalog.version("minecraft")}"
}

afterEvaluate {
    tasks.named<Jar>("reobfJar") {
        archiveClassifier = ""
    }
    tasks.withType<Jar>().configureEach {
        destinationDirectory = file("build/libs/")
        manifest.attributes(
            mapOf(
                "MixinConfigs" to "open_computers_rebooted.mixins.json",
                "Specification-Title" to project.name,
                "Specification-Version" to project.property("mod_version"),
                "Specification-Vendor" to "Open Computers Team",
                "Implementation-Title" to base.archivesName.get(),
                "Implementation-Version" to project.version,
                "Implementation-Vendor" to "Open Computers Team",
            ),
        )
    }
}
