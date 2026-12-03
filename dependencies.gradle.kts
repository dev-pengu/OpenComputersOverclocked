// Script plugins don't get generated accessors, so the catalogs and the plugin-created
// configurations (modApi, jarJar, ...) are referenced explicitly here.
val libs = the<org.gradle.accessors.dm.LibrariesForLibs>()
val forge = the<org.gradle.accessors.dm.LibrariesForForge>()

val luaNatives = configurations.create("luaNatives") {
    isCanBeConsumed = false
    isTransitive = false
}

dependencies {
    "compileOnly"(libs.jetbrains.annotations)
    "apiCompileOnly"(libs.jetbrains.annotations)

    // Registrate
    "jarJar"("modApi"(forge.registrate.get())!!)

    // Configuration
    "jarJar"("modApi"(forge.configuration.get())!!)

    // Mixin (& Extras)
    "annotationProcessor"(variantOf(libs.mixin) { classifier("processor") })
    "annotationProcessor"(forge.mixinExtras.common)
    "api"(forge.mixinExtras.common)
    "jarJar"(forge.mixinExtras.forge)

    // Patchouli: the in-game manual. Optional; the manual item says it's needed when it's missing.
    "modCompileOnly"(forge.patchouli)

    // Recipe Viewers
    "modCompileOnly"(forge.bundles.jei)
    "modCompileOnly"(forge.bundles.rei)
    "compileOnly"(forge.rei.math)
    "modCompileOnly"(forge.architectury)
    "modCompileOnly"(forge.emi)

    // WAILA-likes
    "modCompileOnly"(forge.theoneprobe)
    "modCompileOnly"(forge.jade)

    // Curios
    "modCompileOnly"(variantOf(forge.curios) { classifier("api") })

    // Content Integrations
    "modCompileOnly"(forge.cctweaked.api)
    "compileOnly"(forge.cctweaked.core.api)
    "modCompileOnly"(forge.cctweaked)
    "modCompileOnly"(forge.morered)
    "modCompileOnly"(forge.wirelessredstone)
    "modCompileOnly"(variantOf(forge.create) { classifier("slim") }) { isTransitive = false }
    "modCompileOnly"(forge.ponder) { isTransitive = false }
    "modCompileOnly"(forge.ae2)
    "modCompileOnly"(forge.ae2wtlib)
    "modCompileOnly"(forge.extendedae)
    "modCompileOnly"(variantOf(forge.gtceu) { classifier("slim") }) { isTransitive = false }
    "modCompileOnly"(forge.ldlib) { isTransitive = false }
    "modCompileOnly"(forge.forestry)
    "modCompileOnly"(forge.enderstorage)
    "modCompileOnly"(forge.codechickenlib)
    "modCompileOnly"(forge.bundles.adastra)
    "modCompileOnly"(forge.mekanism) { isTransitive = false }
    "modCompileOnly"(forge.agricraft)
    "modCompileOnly"(forge.cofhcore)
    "modCompileOnly"(forge.tconstruct) { isTransitive = false }
    "modCompileOnly"(forge.mantle) { isTransitive = false }
    "modCompileOnly"(forge.bloodmagic)
    "modCompileOnly"(forge.projectredcore)
    "modCompileOnly"(forge.projectredtransmission)
    "modCompileOnly"(forge.cbmultipart)
    "modCompileOnly"(forge.railcraft)
    "modCompileOnly"(forge.tis3d) { isTransitive = false }


    // Client Runtime
    "modLocalRuntime"(forge.ae2)
    "modLocalRuntime"(forge.bundles.extendedae.runtime)
    "modLocalRuntime"(forge.patchouli)
    "modLocalRuntime"(forge.cctweaked)
    "modLocalRuntime"(forge.morered)
    "modLocalRuntime"(forge.wirelessredstone)
    "modLocalRuntime"(variantOf(forge.create) { classifier("all") }) { isTransitive = false }
    "modLocalRuntime"(forge.gtceu) { isTransitive = false }
    "modExtraLocalRuntime"(forge.forestry)
    "modTestLocalRuntime"(forge.forestry)
    "modLocalRuntime"(forge.enderstorage)
    "modLocalRuntime"(forge.codechickenlib)
    "modLocalRuntime"(forge.bundles.adastra.runtime)
    "modLocalRuntime"(forge.mekanism) { isTransitive = false }
    "modLocalRuntime"(forge.agricraft)
    "modLocalRuntime"(forge.bundles.thermal.runtime)
    "modLocalRuntime"(forge.tconstruct) { isTransitive = false }
    "modLocalRuntime"(forge.mantle) { isTransitive = false }
    "modLocalRuntime"(forge.bloodmagic)
    "modLocalRuntime"(forge.projectredcore)
    "modLocalRuntime"(forge.projectredtransmission)
    "modLocalRuntime"(forge.cbmultipart)
    "modLocalRuntime"(forge.railcraft)
    // TIS-3D's client setup crashes datagen (no Minecraft instance), so it's kept off the data run's runtime.
    "modExtraLocalRuntime"(forge.tis3d) { isTransitive = false }
    "modTestLocalRuntime"(forge.tis3d) { isTransitive = false }
    "modExtraLocalRuntime"(forge.markdownmanual)
    "modTestLocalRuntime"(forge.markdownmanual)
    "modLocalRuntime"(forge.architectury)

    // WAILA likes - uncomment whichever one you want to use //
//    "modLocalRuntime"(forge.theoneprobe)
    "modLocalRuntime"(forge.jade)

    // Runtime Recipe Viewers - uncomment whichever one you want to use //
    "modLocalRuntime"(forge.emi)
//    "modLocalRuntime"(forge.jei.forge.impl)

    // Clean Client
    "modCleanLocalRuntime"(forge.theoneprobe)
    "modCleanLocalRuntime"(forge.patchouli)
    "modCleanLocalRuntime"(forge.emi)

    "testImplementation"("org.jetbrains.kotlin:kotlin-stdlib-jdk8")

    // Lua: LuaJ and JNLua
    for (library in listOf(libs.oc.luaj, libs.oc.jnlua)) {
        "compileOnly"(library)
        "shade"(library)
        "additionalRuntimeClasspath"(library)
        "testImplementation"(library)
    }
    "luaNatives"(libs.oc.jnlua.natives)

    // Unit tests (JUnit 5)
    "testImplementation"(platform(libs.junit.bom))
    "testImplementation"(libs.junit.jupiter)
    "testRuntimeOnly"(libs.junit.platform.launcher)
}

tasks.named<Test>("test") {
    useJUnitPlatform()
    // Game tests run in the game test server (runGameTestServer), against mods that aren't all on this classpath.
    exclude("**/*GameTests.class")
    // Minecraft's logging writes a logs/ folder into the working directory; keep it out of the project root.
    val testRunDir = layout.buildDirectory.dir("test-run").get().asFile
    workingDir = testRunDir
    doFirst { testRunDir.mkdirs() }
}

// ---- Lua libraries --------------------------------------------------------------------------------------------
// The mirror serving these isn't under our control, so the files are pinned: a changed file fails the build.
val luaLibraryChecksums = mapOf(
    "OC-LuaJ-20220907.1.jar" to "d80ce740d71953c917b168b822932c33aafef8ab737b193623f9c87254c1149f",
    "OC-JNLua-20230530.0.jar" to "41abce30160a8014abd34e885f0f073fb35c8d9e2f78d230b7b9e64a79ccedbb",
    "OC-JNLua-Natives-20220928.1.jar" to "43979d288fe06a8323fdf89e05bfec0448c64f026762b43ea1fa65bda3768a17",
)

val verifyLuaLibraries = tasks.register("verifyLuaLibraries") {
    description = "Verifies the SHA-256 checksums of the downloaded Lua libraries."
    val files = configurations.named("shade").get().incoming.artifactView { }.files + luaNatives
    inputs.files(files)
    doLast {
        val seen = mutableSetOf<String>()
        for (file in files) {
            val expected = luaLibraryChecksums[file.name] ?: continue
            val digest = java.security.MessageDigest.getInstance("SHA-256").digest(file.readBytes())
            val actual = digest.joinToString("") { "%02x".format(it) }
            if (actual != expected) {
                throw GradleException("Checksum mismatch for ${file.name}: expected $expected, got $actual")
            }
            seen += file.name
        }
        val missing = luaLibraryChecksums.keys - seen
        if (missing.isNotEmpty()) {
            throw GradleException("Lua libraries not resolved: $missing")
        }
    }
}

// Natives go into our own assets (assets/<mod id>/lib), where the native architecture looks for them.
val modId = project.property("mod_id") as String
val extractLuaNatives = tasks.register<Sync>("extractLuaNatives") {
    dependsOn(verifyLuaLibraries)
    from(luaNatives.elements.map { files -> files.map { zipTree(it.asFile) } }) {
        include("assets/opencomputers/lib/**")
        eachFile { path = path.replace("assets/opencomputers/lib/", "assets/$modId/lib/") }
        includeEmptyDirs = false
    }
    into(layout.buildDirectory.dir("generated/luaNatives"))
}
the<SourceSetContainer>()["main"].resources.srcDir(extractLuaNatives)

tasks.named("compileJava") { dependsOn(verifyLuaLibraries) }
