plugins {
    id("net.fabricmc.fabric-loom") version "1.19-SNAPSHOT"
    id("xyz.jpenilla.resource-factory-fabric-convention") version "1.5.0"
    `maven-publish`
}

group = "vistack"
version = property("project_version")!!

repositories {
    mavenCentral()
}

dependencies {
    minecraft("com.mojang:minecraft:26.3")
    implementation("net.fabricmc:fabric-loader:0.20.1")
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    withSourcesJar()
    withJavadocJar()
}
fabricModJson {
    id = "entityvisibility"
    name = project.name
    environment = xyz.jpenilla.resourcefactory.fabric.Environment.SERVER
    mitLicense()
    mixin("entityvisibility.mixins.json")
    depends("minecraft", "26.3")
    depends("fabricloader", ">=0.20.1")
    depends("java", ">=25")
}
tasks.jar { from("LICENSE") }
tasks.javadoc { include("**/api/**") }
publishing.publications.create<MavenPublication>("library") { from(components["java"]) }

tasks.test {
    useJUnitPlatform()
}

// Loom 1.19 exposes GameTest setup through this experimental DSL.
@Suppress("UnstableApiUsage")
fabricApi.configureTests {
    createSourceSet = true
    modId = "entityvisibility_test"
    enableGameTests = true
    enableClientGameTests = providers.gradleProperty("testClient").isPresent
    eula = false
}
sourceSets.named("gametest") {
    resourceFactory.fabricModJson {
        id = "entityvisibility_test"
        val testPackage = "io.github.toxicity188.entityvisibility"
        entrypoints = listOf(
            serverEntrypoint("$testPackage.VisibilityCommands"),
            entrypoint("fabric-gametest", "$testPackage.VisibilityGameTest"),
            entrypoint("fabric-client-gametest", "$testPackage.VisibilityClientTest")
        )
    }
}
loom.runs.create("manualServer") {
    server()
    sourceSet.set("gametest")
    runDirectory.set(layout.projectDirectory.dir("run/manual-server"))
    programArguments.add("nogui")
}
tasks.named("runManualServer") {
    val settings = layout.projectDirectory.file("run/manual-server/server.properties")
    doFirst {
        val file = settings.asFile
        if (!file.exists()) {
            file.parentFile.mkdirs()
            file.writeText("server-ip=127.0.0.1\nserver-port=25566\nonline-mode=false\nwhite-list=false\n")
        }
    }
}
dependencies {
    "gametestImplementation"("net.fabricmc.fabric-api:fabric-api:0.169.0+26.3")
    providers.gradleProperty("compatDirectory").orNull?.let {
        "gametestRuntimeOnly"(fileTree(it) { include("*.jar") })
    }
}
