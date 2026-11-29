import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    // -PmcVersion is mirrored to a system property by settings.gradle.kts.
    id(
        if ((System.getProperty("mcVersion") ?: "1.21.4").startsWith("26"))
            "net.fabricmc.fabric-loom"
        else
            "net.fabricmc.fabric-loom-remap"
    )
    `maven-publish`
    id("org.jetbrains.kotlin.jvm") version "2.3.20"
}

evaluationDependsOn(":core")

val sysMcVersion: String = System.getProperty("mcVersion") ?: "1.21.4"
val mcVersion: String = (project.findProperty("mcVersion") as? String) ?: sysMcVersion
// Optional shared source tree for generation builds; defaults to the per-version tree.
val sourceVersion: String = (project.findProperty("sourceVersion") as? String) ?: mcVersion
val testSourceVersion: String = (project.findProperty("testSourceVersion") as? String) ?: mcVersion
val minecraftDependency: String = (project.findProperty("minecraftDependency") as? String)
    ?: providers.gradleProperty("minecraft_version").get()
val is26x = mcVersion.startsWith("26")
val is120x = mcVersion.startsWith("1.20")
val javaVersion = when {
    is26x -> 25
    is120x -> 17
    else -> 21
}
val enableGameTests = project.hasProperty("enableGameTests") && project.property("enableGameTests") == "true"

version = providers.gradleProperty("mod_version").get()
group = providers.gradleProperty("maven_group").get()

base {
    archivesName = providers.gradleProperty("archives_base_name")
}

loom {
    splitEnvironmentSourceSets()

    mods {
        register("stackabletools") {
            sourceSet(sourceSets.main.get())
            sourceSet(sourceSets.getByName("client"))
        }
    }
}

if (enableGameTests) {
    fabricApi {
        configureTests {
            createSourceSet = true
            modId = "stackabletools-test"
            enableGameTests = true
            enableClientGameTests = false
            eula = true
        }
    }
}

sourceSets {
    named("main") {
        java.setSrcDirs(listOf("fabric/main/kotlin", "fabric/mc-$sourceVersion/kotlin"))
        resources.setSrcDirs(listOf("fabric/main/resources", "fabric/mc-$sourceVersion/resources"))
    }
    if (enableGameTests) {
        named("gametest") {
            java.setSrcDirs(listOf("fabric/mc-$testSourceVersion/gametest/kotlin"))
            resources.setSrcDirs(listOf("fabric/gametest/resources"))
        }
    }
}

dependencies {
    implementation(project(":core"))
    minecraft("com.mojang:minecraft:${providers.gradleProperty("minecraft_version").get()}")

    if (is26x) {
        implementation("net.fabricmc:fabric-loader:${providers.gradleProperty("loader_version").get()}")
        implementation("net.fabricmc.fabric-api:fabric-api:${providers.gradleProperty("fabric_api_version").get()}")
        implementation("net.fabricmc:fabric-language-kotlin:${providers.gradleProperty("fabric_kotlin_version").get()}")
    } else {
        project.dependencies.add("mappings", "net.fabricmc:yarn:${providers.gradleProperty("yarn_mappings").get()}:v2")
        project.dependencies.add("modImplementation", "net.fabricmc:fabric-loader:${providers.gradleProperty("loader_version").get()}")
        project.dependencies.add("modImplementation", "net.fabricmc.fabric-api:fabric-api:${providers.gradleProperty("fabric_api_version").get()}")
        project.dependencies.add("modImplementation", "net.fabricmc:fabric-language-kotlin:${providers.gradleProperty("fabric_kotlin_version").get()}")
    }

    implementation("com.moandjiezana.toml:toml4j:0.7.2")
    implementation("org.json:json:20240303")
}

tasks.processResources {
    val minecraftDep = minecraftDependency

    inputs.property("version", version)
    inputs.property("minecraft_dependency", minecraftDep)
    inputs.property("java_version", javaVersion.toString())

    filesMatching("fabric.mod.json") {
        expand(
            "version" to version,
            "minecraft_dependency" to minecraftDep,
            "java_version" to javaVersion.toString()
        )
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.release = javaVersion
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.fromTarget("$javaVersion")
    }
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.toVersion(javaVersion)
    targetCompatibility = JavaVersion.toVersion(javaVersion)
}

tasks.jar {
    inputs.property("archivesName", base.archivesName)
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE

    from(project(":core").extensions.getByType(org.gradle.api.tasks.SourceSetContainer::class.java)["main"].output)

    from("LICENSE") {
        rename { "${it}_${base.archivesName.get()}" }
    }

    from({
        configurations.runtimeClasspath.get()
            .filter { it.name.endsWith(".jar") }
            .filter { it.name.contains("toml4j") || it.name.contains("json") }
            .map { zipTree(it) }
    }) {
        exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
    }
}

publishing {
    publications {
        register<MavenPublication>("mavenJava") {
            artifactId = base.archivesName.get()
            from(components["java"])
        }
    }

    repositories {
    }
}

if (enableGameTests) {
    tasks.matching { it.name == "runGameTest" }.configureEach {
        onlyIf { enableGameTests }
    }
}
