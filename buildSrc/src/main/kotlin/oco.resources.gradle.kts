import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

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
val modAuthors = getConfig("mod_authors")
val modUrl = getConfig("mod_url")

// The project version, which already carries VERSION_SUFFIX (see build.gradle.kts).
val versionToml = "$modVersion"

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
        "mod_authors" to modAuthors,
        "mod_url" to modUrl,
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

// Loot disks: each folder in src/main/lootdisks is zipped into data/<mod>/loot_disks/<folder>.zip, where datapacks
// provide them. Zips, because datapack paths can't hold every file name the disks have (like upper case letters).
val lootDisksSource: File = file("src/main/lootdisks")
val zipLootDisks = tasks.register("zipLootDisks") {
    val output = layout.buildDirectory.dir("generated/lootDisks")
    inputs.dir(lootDisksSource)
    outputs.dir(output)
    doLast {
        val target = output.get().asFile.resolve("data/$modId/loot_disks")
        target.deleteRecursively()
        target.mkdirs()
        lootDisksSource.listFiles()!!.filter { it.isDirectory }.forEach { disk ->
            ZipOutputStream(target.resolve("${disk.name}.zip").outputStream()).use { zip ->
                disk.walkTopDown()
                    .filter { it.isFile && it.name != ".DS_Store" }
                    .map { it.relativeTo(disk).invariantSeparatorsPath to it }
                    .sortedBy { it.first }
                    .forEach { (path, file) ->
                        val entry = ZipEntry(path)
                        // A fixed time, so the zips only change when the files do.
                        entry.time = 315532800000L
                        zip.putNextEntry(entry)
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
            }
        }
    }
}
sourceSets.main {
    resources.srcDir(zipLootDisks)
}
legacyForge.ideSyncTask(zipLootDisks)
