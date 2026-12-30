import com.vanniktech.maven.publish.JavaLibrary
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.SourcesJar

plugins {
    id("net.fabricmc.fabric-loom") version "1.20-SNAPSHOT"
    id("xyz.jpenilla.resource-factory-fabric-convention") version "1.5.0"
    id("com.vanniktech.maven.publish") version "0.37.0"
    id("dev.yumi.gradle.licenser") version "4.0.0"
}

group = "vistack"
version = property("project_version")!!

repositories {
    mavenCentral()
}

dependencies {
    minecraft("com.mojang:minecraft:26.4.1")
    implementation("net.fabricmc:fabric-loader:0.20.1")
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    withJavadocJar()
}
fabricModJson {
    id = "entityvisibility"
    name = project.name
    environment = xyz.jpenilla.resourcefactory.fabric.Environment.SERVER
    mitLicense()
    mixin("entityvisibility.mixins.json")
    depends("minecraft", ">=26.4 <26.5-")
    depends("fabricloader", ">=0.20.1")
    depends("java", ">=25")
}
tasks.withType<Jar>().configureEach { from(rootProject.file("LICENSE")) }
tasks.javadoc { include("**/api/**") }
license {
    rule(file("LICENSE_HEADER"))
    include("**/*.java")
}
publishing {
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/toxicity188/vistack")
            credentials {
                username = providers.environmentVariable("GITHUB_ACTOR").orNull
                password = providers.environmentVariable("PACKAGES_API_TOKEN").orNull
            }
        }
    }
}

mavenPublishing {
    coordinates("io.github.toxicity188.vistack", project.name, project.version.toString())
    publishToMavenCentral()
    if (providers.gradleProperty("signingInMemoryKey").isPresent) signAllPublications()
    configure(JavaLibrary(JavadocJar.None(), SourcesJar.Sources()))

    pom {
        name.set("vistack")
        description.set("A server-side Fabric API for per-player entity visibility.")
        inceptionYear.set("2026")
        url.set("https://github.com/toxicity188/vistack")
        licenses {
            license {
                name.set("MIT License")
                url.set("https://opensource.org/license/mit")
            }
        }
        developers {
            developer {
                id.set("toxicity188")
                name.set("toxicity188")
                url.set("https://github.com/toxicity188")
            }
        }
        scm {
            url.set("https://github.com/toxicity188/vistack")
            connection.set("scm:git:https://github.com/toxicity188/vistack.git")
            developerConnection.set("scm:git:ssh://git@github.com/toxicity188/vistack.git")
        }
    }
}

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
    runDirectory.set(layout.projectDirectory.dir("run/manual-server-26.4"))
    programArguments.add("nogui")
}
tasks.named("runManualServer") {
    val settings = layout.projectDirectory.file("run/manual-server-26.4/server.properties")
    doFirst {
        val file = settings.asFile
        if (!file.exists()) {
            file.parentFile.mkdirs()
            file.writeText("server-ip=127.0.0.1\nserver-port=25566\nonline-mode=false\nwhite-list=false\n")
        }
    }
}
dependencies {
    "gametestImplementation"("net.fabricmc.fabric-api:fabric-api:0.170.1+26.4.1")
    providers.gradleProperty("compatDirectory").orNull?.let {
        "gametestRuntimeOnly"(fileTree(it) { include("*.jar") })
    }
}
