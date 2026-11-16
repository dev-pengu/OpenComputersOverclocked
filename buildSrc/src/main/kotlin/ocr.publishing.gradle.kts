plugins {
    java
    `maven-publish`
}

publishing {
    publications {
        register<MavenPublication>("mavenJava") {
            artifactId = base.archivesName.get()
            artifact(tasks.named("reobfSlimJar"))
            from(components["java"])
        }
    }
    repositories {
        maven {
            url = uri(layout.projectDirectory.dir("mcmodsrepo"))
        }
    }
}
