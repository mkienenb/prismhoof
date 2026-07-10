plugins {
    id("fabric-loom") version "1.17.13"
    kotlin("jvm") version "2.4.0"
}

version = "${property("mod_version")}"
group = "${property("maven_group")}"

base {
    archivesName.set("${property("archives_base_name")}")
}

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/") { name = "Fabric" }
}

dependencies {
    minecraft("com.mojang:minecraft:${property("minecraft_version")}")
    mappings("net.fabricmc:yarn:${property("yarn_mappings")}:v2")
    modImplementation("net.fabricmc:fabric-loader:${property("loader_version")}")

    modImplementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_version")}")
    modImplementation("net.fabricmc:fabric-language-kotlin:${property("fabric_kotlin_version")}")

    // Kotest brings its own JUnit Platform engine; the specs never import JUnit.
    testImplementation("io.kotest:kotest-runner-junit5:${property("kotest_version")}")
}

// MC 1.21.1 runs on Java 21.
java {
    toolchain { languageVersion.set(JavaLanguageVersion.of(21)) }
    withSourcesJar()
}

kotlin {
    jvmToolchain(21)
}

// Kotest runs on the JUnit Platform and Gradle will silently find no tests without this.
tasks.test {
    useJUnitPlatform()
}

/**
 * In-world tests, run headless on a dedicated server against a generated empty world.
 *
 * `-Dfabric-api.gametest` is what makes the server run the tests and exit rather than
 * accept players; without it the entrypoint is never called at all, which is also why
 * the gametest class can live in the main source set without affecting a normal launch.
 */
loom {
    runs {
        create("gametest") {
            server()
            name = "Game Test"
            source("main")
            vmArg("-Dfabric-api.gametest")
            vmArg("-Dfabric-api.gametest.report-file=${layout.buildDirectory.get()}/gametest-report.xml")
            runDir("build/run/gametest")
        }
    }
}

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("fabric.mod.json") {
        expand("version" to project.version)
    }
}
