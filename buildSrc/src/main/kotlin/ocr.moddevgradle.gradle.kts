plugins {
    java
    idea
    id("net.neoforged.moddev.legacyforge")
}

val modId = project.property("mod_id") as String

extra["isJetbrainsRuntime"] = System.getProperty("java.vm.vendor").contains("JetBrains")

mixin {
    val refmap = add(sourceSets.main.get(), "open_computers_rebooted.refmap.json")
    tasks.named<Jar>("slimJar") { from(refmap) }
    config("open_computers_rebooted.mixins.json")

    // The mixin annotation processor only writes the refmap and its "<refmap>.mappings.tsrg" when there is at
    // least one @Mixin class, but the reobf tasks always read the .tsrg. Write empty placeholders when they're
    // missing so the build works with no mixins (or none yet).
    tasks.named<JavaCompile>("compileJava") {
        val refmapFile = refmap.map { it.asFile }
        doLast {
            val refmapJson = refmapFile.get()
            val mappings = File("${refmapJson.path}.mappings.tsrg")
            if (!refmapJson.exists()) {
                refmapJson.parentFile.mkdirs()
                refmapJson.writeText("{\n  \"mappings\": {},\n  \"data\": {}\n}\n")
            }
            if (!mappings.exists()) {
                mappings.parentFile.mkdirs()
                mappings.writeText("")
            }
        }
    }
}

legacyForge {
    // Specify Forge version
    version = libsCatalog.version("minecraftForge")

    parchment {
        minecraftVersion = libsCatalog.version("minecraft")
        mappingsVersion = libsCatalog.version("parchment")
    }

    // This line is optional. Access Transformers are automatically detected
    setAccessTransformers(project.files("src/main/resources/META-INF/accesstransformer.cfg"))

//    setInterfaceInjectionData(project.files("injected_interfaces/interfaces.json"))

    addModdingDependenciesTo(sourceSets["api"])
    addModdingDependenciesTo(sourceSets["test"])
    addModdingDependenciesTo(sourceSets["clean"])
    addModdingDependenciesTo(sourceSets["gregtech"])

    mods {
        // define mod <-> source bindings
        create(modId) {
            sourceSet(sourceSets["api"])
            sourceSet(sourceSets["main"])
            sourceSet(sourceSets["extra"])
        }

        // The same mod with the test sources added, so that test recipes, portals and the like only load under
        // gameTestServer. The name only groups the folders for FML, the mod id still comes from main's mods.toml.
        create("${modId}_gametest") {
            sourceSet(sourceSets["api"])
            sourceSet(sourceSets["main"])
            sourceSet(sourceSets["test"])
            sourceSet(sourceSets["extra"])
        }
    }

    runs {
        create("client") {
            client()
            sourceSet = sourceSets["extra"]
            ideName = "Client 1"

            jvmArgument("-Xmx4G")
            systemProperty("forge.enabledGameTestNamespaces", modId)
        }

        create("client2") {
            client()
            sourceSet = sourceSets["extra"]
            ideName = "Client 2"

            programArguments.addAll("--username", "cmdrGentoo", "--uuid", "391e507c-1694-45f3-87de-452a6b9f9b65")
            jvmArgument("-Xmx4G")
            systemProperty("forge.enabledGameTestNamespaces", modId)
        }

        // Client with only TOP and EMI. It has its own game directory as opening a Client 1 world here
        // would delete everything from the mods that are missing.
        create("cleanClient") {
            client()
            sourceSet = sourceSets["clean"]
            ideName = "Clean Client"

            gameDirectory = file("run/clean")
            systemProperty("forge.enabledGameTestNamespaces", modId)
        }

        // Clean Client + GregTech CEu Modern, for testing the GREGTECH recipe set. Its gameplay config starts on
        // GREGTECH (see seedGregtechClientConfig).
        create("gregtechClient") {
            client()
            sourceSet = sourceSets["gregtech"]
            ideName = "GregTech Client"

            gameDirectory = file("run/gregtech")
            jvmArgument("-Xmx4G")
            systemProperty("forge.enabledGameTestNamespaces", modId)
        }

        create("server") {
            server()
            sourceSet = sourceSets["extra"]
            ideName = "Server"

            gameDirectory = file("run/server")
            programArgument("--nogui")
            systemProperty("forge.enabledGameTestNamespaces", modId)
        }

        // This run config launches GameTestServer and runs all registered gametests, then exits.
        // By default, the server will crash when no gametests are provided.
        // The gametest system is also enabled by default for other run configs under the /test command.
        create("gameTestServer") {
            type = "gameTestServer"
            sourceSet = sourceSets["test"]
            ideName = "Game Tests"

            gameDirectory = file("run/gametest")
            systemProperty("forge.enabledGameTestNamespaces", modId)
        }

        create("data") {
            data()
            sourceSet = sourceSets["main"]
            ideName = "Data Generation"

            gameDirectory = file("run/data")
            // Specify the modid for data generation, where to output the resulting resource, and where to look for existing resources.
            programArguments.addAll("--mod", modId)
            programArguments.addAll("--all")
            programArguments.addAll("--output", file("src/generated/resources/").absolutePath)
            programArguments.addAll("--existing", file("src/main/resources/").absolutePath)
        }

        // applies to all the run configs above
        configureEach {
            loadedMods = listOf(legacyForge.mods.getByName(if (name == "gameTestServer") "${modId}_gametest" else modId))

            // Recommended logging data for a userdev environment
            // The markers can be added/remove as needed separated by commas.
            // "SCAN": For mods scan.
            // "REGISTRIES": For firing of registry events.
            // "REGISTRYDUMP": For getting the contents of all registries.
            systemProperty("forge.logging.markers", "REGISTRIES")
            // Enable assertions for our classes in dev environment
            jvmArgument("-ea:io.pengudev.opencomputers...")

            // Recommended logging level for the console
            // You can set various levels here.
            // Please read: https://stackoverflow.com/questions/2031163/when-to-use-the-different-log-levels
            logLevel = org.slf4j.event.Level.INFO
        }
    }
}

// Starts GregTech Client on the GREGTECH recipe set. Only writes the gameplay config when there is none, so a set
// picked later in that run's config stays; the config library fills in the other options.
val seedGregtechClientConfig = tasks.register("seedGregtechClientConfig") {
    val config = file("run/gregtech/config/$modId/gameplay.yaml")
    outputs.upToDateWhen { config.exists() }
    doLast {
        if (!config.exists()) {
            config.parentFile.mkdirs()
            config.writeText("recipeSet: GREGTECH\n")
        }
    }
}
tasks.matching { it.name == "prepareGregtechClientRun" }.configureEach { dependsOn(seedGregtechClientConfig) }

// IDEA no longer automatically downloads sources/javadoc jars for dependencies, so we need to explicitly enable the behavior.
idea {
    module {
        isDownloadSources = true
        isDownloadJavadoc = true
    }
}
