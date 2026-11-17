// Script plugins don't get generated accessors, so the catalogs and the plugin-created
// configurations (modApi, jarJar, ...) are referenced explicitly here.
val libs = the<org.gradle.accessors.dm.LibrariesForLibs>()
val forge = the<org.gradle.accessors.dm.LibrariesForForge>()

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

    "modCompileOnly"(forge.patchouli)

    // AE2
    "modCompileOnly"(forge.ae2)
    "modCompileOnly"(forge.ae2wtlib)

    // Recipe Viewers
    "modCompileOnly"(forge.bundles.jei)
    "modCompileOnly"(forge.bundles.rei)
    "modCompileOnly"(forge.emi)

    // WAILA-likes
    "modCompileOnly"(forge.theoneprobe)

    // Curios
    "modCompileOnly"(variantOf(forge.curios) { classifier("api") })

    "modLocalRuntime"(forge.ae2)
    "modLocalRuntime"(forge.theoneprobe)

    // Runtime Recipe Viewers - uncomment whichever one you want to use //
    "modLocalRuntime"(forge.emi)
//    "modLocalRuntime"(forge.jei.forge.impl)

    // Clean Client
    "modCleanLocalRuntime"(forge.ae2)
    "modCleanLocalRuntime"(forge.theoneprobe)
    "modCleanLocalRuntime"(forge.emi)

    "testImplementation"("org.jetbrains.kotlin:kotlin-stdlib-jdk8")
}
