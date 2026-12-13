// Uploads the mod jar to Modrinth and CurseForge: `./gradlew publishMods`. Run by .github/workflows/release.yml.
//
// Needs the MODRINTH_TOKEN and CURSEFORGE_TOKEN environment variables and modrinth_project_id /
// curseforge_project_id in gradle.properties; Modrinth is skipped while its id is blank. RELEASE_TYPE (release, beta
// or alpha) defaults to release. The changelog is this version's entry in changelog.json (the Forge update file),
// which must exist.
// Set RELEASE_DRY_RUN to log what would be uploaded without uploading.
import groovy.json.JsonSlurper
import net.darkhax.curseforgegradle.TaskPublishCurseForge

plugins {
    java
    id("com.modrinth.minotaur")
    id("net.darkhax.curseforgegradle")
}

val minecraftVersion = libsCatalog.version("minecraft")
val modName = project.property("mod_name") as String
val releaseKind = providers.environmentVariable("RELEASE_TYPE").getOrElse("release")
val dryRun = !System.getenv("RELEASE_DRY_RUN").isNullOrBlank()
val modJar = tasks.named("reobfJar")
val releaseName = "$minecraftVersion-${project.version}"

/** This version's changelog entry, e.g. "1.20.1" → "1.20.1-1.0.0" in changelog.json. */
val changelogText: Provider<String> = providers.provider {
    @Suppress("UNCHECKED_CAST")
    val json = JsonSlurper().parse(file("changelog.json")) as Map<String, Any?>
    val entries = json[minecraftVersion] as? Map<String, Any?>
    entries?.get(releaseName) as? String
        ?: throw GradleException("changelog.json has no \"$minecraftVersion\" → \"$releaseName\" entry; add one.")
}

fun requireProperty(name: String): String =
    (project.findProperty(name) as String?)?.takeIf { it.isNotBlank() }
        ?: throw GradleException("Set $name in gradle.properties.")

fun requireEnv(name: String) {
    if (!dryRun && System.getenv(name).isNullOrBlank()) {
        throw GradleException("Set the $name environment variable (a repository secret in CI).")
    }
}

modrinth {
    // The token defaults to the MODRINTH_TOKEN environment variable.
    projectId = providers.gradleProperty("modrinth_project_id")
    versionNumber = releaseName
    versionName = "$modName ${project.version}"
    versionType = releaseKind
    uploadFile.set(modJar)
    gameVersions.add(minecraftVersion)
    loaders.add("forge")
    changelog.set(changelogText)
    debugMode = dryRun
}

// Skipped while modrinth_project_id is blank, so a CurseForge-only release still goes through.
val modrinthProjectId = providers.gradleProperty("modrinth_project_id").getOrElse("")

tasks.named("modrinth") {
    dependsOn(modJar)
    onlyIf("modrinth_project_id is set in gradle.properties") {
        if (modrinthProjectId.isBlank()) logger.lifecycle("Skipping Modrinth: modrinth_project_id is blank.")
        modrinthProjectId.isNotBlank()
    }
    doFirst { requireEnv("MODRINTH_TOKEN") }
}

val publishCurseForge = tasks.register<TaskPublishCurseForge>("publishCurseForge") {
    group = "publishing"
    description = "Uploads the mod jar to CurseForge."
    dependsOn(modJar)
    apiToken = System.getenv("CURSEFORGE_TOKEN").orEmpty()
    debugMode = dryRun
    // Configured when the task is first needed, so ordinary builds don't need the project id.
    val projectId = requireProperty("curseforge_project_id")
    upload(projectId, modJar) {
        displayName = "$modName ${project.version}"
        releaseType = releaseKind
        changelog = changelogText.get()
        changelogType = "markdown"
        addGameVersion(minecraftVersion)
        addModLoader("Forge")
        addJavaVersion("Java 17")
        addEnvironment("Client", "Server")
    }
    doFirst { requireEnv("CURSEFORGE_TOKEN") }
}

tasks.register("publishMods") {
    group = "publishing"
    description = "Uploads the mod jar to Modrinth and CurseForge."
    dependsOn("modrinth", publishCurseForge)
}
