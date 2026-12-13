plugins {
    java
    id("net.neoforged.moddev.legacyforge")
}

val apiSourceSet = sourceSets["api"]
val apiVersion = project.property("api_version") as String

// Plain libraries merged into the mod jars (like the original did with its Lua libraries), so they live in the
// mod's module and class loader. Dependencies are added in dependencies.gradle.kts.
val shade = configurations.maybeCreate("shade").apply {
    isCanBeConsumed = false
    isTransitive = false
}

// The license (with the original's asset credits) goes into every jar that's handed out.
val licenseFile = rootProject.file("LICENSE.txt")

fun Jar.shadeLibraries() {
    dependsOn(shade)
    from(shade.elements.map { files -> files.map { zipTree(it.asFile) } }) {
        exclude("META-INF", "META-INF/**")
    }
}

// The mod jars bundle the API classes, so players only ever install one jar.
tasks.jar {
    archiveClassifier = "dev"
    from(licenseFile)
    from(apiSourceSet.output)
    shadeLibraries()
}

val slimJar = tasks.register<Jar>("slimJar") {
    archiveClassifier = "dev-slim"
    from(licenseFile)
    from(sourceSets.main.get().output)
    from(apiSourceSet.output)
    shadeLibraries()
}

val reobfSlimJar = obfuscation.reobfuscate(slimJar, sourceSets.main.get()) {
    archiveClassifier = "slim"
}

artifacts.add("archives", reobfSlimJar)

// ---- Addon API -------------------------------------------------------------------------------------------------
// Only the api source set is published with sources/javadoc. The rest of the mod is published as a binary only.

val apiJar = tasks.register<Jar>("apiJar") {
    archiveClassifier = "api-dev"
    from(licenseFile)
    archiveVersion = apiVersion
    from(apiSourceSet.output)
}

val reobfApiJar = obfuscation.reobfuscate(apiJar, apiSourceSet) {
    archiveClassifier = "api"
    archiveVersion = apiVersion
    // MDG passes the main mixin mappings (written by compileJava) to every reobf task, this one included.
    dependsOn(tasks.compileJava)
}

// delombok'd so the published sources and javadoc match the compiled classes
val delombokApi = tasks.named("delombokApi")

val apiSourcesJar = tasks.register<Jar>("apiSourcesJar") {
    archiveClassifier = "api-sources"
    from(licenseFile)
    archiveVersion = apiVersion
    from(delombokApi)
    from(apiSourceSet.resources)
}

val apiJavadoc = tasks.register<Javadoc>("apiJavadoc") {
    description = "Generates Javadoc for the addon API."
    source(delombokApi)
    classpath = apiSourceSet.compileClasspath + apiSourceSet.output
    setDestinationDir(layout.buildDirectory.dir("docs/apiJavadoc").get().asFile)
    (options as StandardJavadocDocletOptions).apply {
        // Minecraft/Forge classes have no javadoc to link against; don't fail on their missing references.
        addStringOption("Xdoclint:none", "-quiet")
        windowTitle = "${project.property("mod_name")} API $apiVersion"
        docTitle = windowTitle
    }
}

val apiJavadocJar = tasks.register<Jar>("apiJavadocJar") {
    archiveClassifier = "api-javadoc"
    archiveVersion = apiVersion
    from(apiJavadoc)
}

tasks.assemble {
    dependsOn(reobfApiJar, apiSourcesJar, apiJavadocJar)
}

// ---------------------------------------------------------------------------------------------------------------

base {
    archivesName = "${project.name}-${libsCatalog.version("minecraft")}"
}

val apiJarNames = setOf("apiJar", "reobfApiJar", "apiSourcesJar", "apiJavadocJar")

afterEvaluate {
    tasks.named<Jar>("reobfJar") {
        archiveClassifier = ""
    }
    tasks.withType<Jar>().configureEach {
        destinationDirectory = file("build/libs/")
        val isApiJar = name in apiJarNames
        val attributes = mutableMapOf<String, Any>(
            "Specification-Title" to if (isApiJar) "${project.name}-api" else project.name,
            "Specification-Version" to if (isApiJar) apiVersion else project.property("mod_version")!!,
            "Specification-Vendor" to "Open Computers Team",
            "Implementation-Title" to base.archivesName.get(),
            "Implementation-Version" to project.version,
            "Implementation-Vendor" to "Open Computers Team",
        )
        // The API jar is a compile-time library, not a mod, so it must not declare the mod's mixins.
        if (!isApiJar) {
            attributes["MixinConfigs"] = "oc_overclocked.mixins.json"
        }
        manifest.attributes(attributes)
    }
}
