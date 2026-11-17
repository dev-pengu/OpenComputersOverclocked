plugins {
    java
    `maven-publish`
}

val apiVersion = project.property("api_version") as String

publishing {
    publications {
        // The full mod, binary only (no sources). Addon developers use this as a runtime dependency.
        register<MavenPublication>("mavenJava") {
            artifactId = base.archivesName.get()
            artifact(tasks.named("reobfSlimJar"))
            from(components["java"])
        }

        // The addon API: what addon developers compile against. Versioned with api_version.
        register<MavenPublication>("api") {
            artifactId = "${base.archivesName.get()}-api"
            version = apiVersion
            artifact(tasks.named("reobfApiJar")) { classifier = null }
            artifact(tasks.named("apiSourcesJar")) { classifier = "sources" }
            artifact(tasks.named("apiJavadocJar")) { classifier = "javadoc" }
            pom {
                name = "${project.property("mod_name")} API"
                description = "API for building addons for ${project.property("mod_name")}."
            }
        }
    }
    repositories {
        maven {
            url = uri(layout.projectDirectory.dir("mcmodsrepo"))
        }
    }
}
