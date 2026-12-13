plugins {
    `kotlin-dsl`
}

// Puts the third-party plugins on the buildSrc classpath so the precompiled script plugins in
// src/main/kotlin get type-safe accessors for them. Versions still come from gradle/libs.versions.toml.
fun pluginDependency(plugin: Provider<PluginDependency>) =
    plugin.map { "${it.pluginId}:${it.pluginId}.gradle.plugin:${it.version}" }

dependencies {
    implementation(pluginDependency(libs.plugins.modDevGradle))
    implementation(pluginDependency(libs.plugins.spotless))
    implementation(pluginDependency(libs.plugins.lombok))
    implementation(pluginDependency(libs.plugins.minotaur))
    implementation(pluginDependency(libs.plugins.curseForgeGradle))
}
