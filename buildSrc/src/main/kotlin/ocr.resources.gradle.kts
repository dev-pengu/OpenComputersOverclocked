plugins {
    java
    id("net.neoforged.moddev.legacyforge")
}

fun getConfig(key: String): String? = project.properties[key]?.toString()

val modId = getConfig("mod_id")
val modVersion = getConfig("version")
val modLicense = getConfig("mod_license")
val modName = getConfig("mod_name")
val modDescription = getConfig("mod_description")

val suffix: String? = System.getenv("VERSION_SUFFIX")
val versionToml = "$modVersion" + (if (!suffix.isNullOrEmpty()) "+$suffix" else "")

val printedVersion = getConfig("mod_version")
tasks.register("printVersion") {
    doLast {
        println(printedVersion)
    }
}

// Create run-folders for non-client configs to avoid pollution of dev envs
tasks.matching { it.name.startsWith("prepare") }.configureEach {
    doFirst {
        mkdir("run")
        mkdir("run/server")
        mkdir("run/gametest")
        mkdir("run/data")
    }
}

// This block of code expands all declared replace properties in the specified resource targets.
// A missing property will result in an error. Properties are expanded using ${} Groovy notation.
val generateModMetadata = tasks.register<ProcessResources>("generateModMetadata") {
    val forgeVers = libsCatalog.version("forge").split(".")[0]
    val replaceProperties = mapOf(
        "version" to versionToml,
        "mod_id" to modId,
        "minecraft_version" to libsCatalog.version("minecraft"),
        "loader_version" to forgeVers,
        "forge_version" to forgeVers, // only specify major version of forge
        "configuration_version" to forgeCatalog.version("configuration"),
        "ldlib_version" to forgeCatalog.version("ldlib"),
        "mod_license" to modLicense,
        "mod_name" to modName,
        "mod_description" to modDescription,
    )
    inputs.properties(replaceProperties)
    expand(replaceProperties)
    from("src/main/templates")
    into("build/generated/sources/modMetadata")
}
// Include the output of "generateModMetadata" as an input directory for the build
// this works with both building through Gradle and the IDE.
sourceSets.main {
    resources.srcDir(generateModMetadata)
}
// To avoid having to run "generateModMetadata" manually, make it run on every project reload
legacyForge.ideSyncTask(generateModMetadata)
