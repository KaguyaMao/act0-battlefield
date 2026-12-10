// Rebuild of ACT0-Battlefield 0.2.48 from decompiled sources.
// Sources were remapped from SRG member names to Mojang official names
// (tools/remap_srg_to_official.py); the access transformer keeps SRG names, as Forge expects.
plugins {
    idea
    id("net.neoforged.moddev.legacyforge") version "2.0.91"
}

version = project.property("mod_version").toString()
group = "org.shee33.act0.battlefield"

base {
    archivesName.set(project.property("mod_id").toString())
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(17))
}

legacyForge {
    version = "${project.property("minecraft_version")}-${project.property("forge_version")}"
    parchment {
        minecraftVersion = project.property("minecraft_version").toString()
        mappingsVersion = project.property("parchment_mappings_version").toString()
    }

    mods {
        create(project.property("mod_id").toString()) {
            sourceSet(sourceSets.main.get())
        }
    }

    // Puts the game classes on the unit-test classpath (no FML bootstrap): network codec tests
    // encode real FriendlyByteBufs.
    addModdingDependenciesTo(sourceSets.test.get())

    runs {
        configureEach {
            gameDirectory = project.file("run")
            jvmArguments.add("-Xmx1800m")
            systemProperty("forge.logging.console.level", "info")
        }
        create("client") {
            client()
        }
        create("server") {
            server()
            programArguments.add("--nogui")
        }
    }
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testImplementation("com.google.code.gson:gson:2.10.1")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(17)
}

tasks.test {
    useJUnitPlatform()
    maxHeapSize = "768m"
    // Forge's log4j config on the test classpath writes logs/ into the working directory.
    val testWorkDir = layout.buildDirectory.dir("test-work").get().asFile
    workingDir = testWorkDir
    doFirst { testWorkDir.mkdirs() }
}
