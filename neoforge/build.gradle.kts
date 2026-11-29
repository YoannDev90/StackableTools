import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("net.neoforged.moddev")
    id("org.jetbrains.kotlin.jvm")
}

evaluationDependsOn(":core")


val modVersion: String = providers.gradleProperty("mod_version").get()
val minecraftVersion: String = providers.gradleProperty("neoforge_minecraft_version").get()
val neoForgeVersion: String = providers.gradleProperty("neoforge_version").get()
val sourceVersion: String = providers.gradleProperty("neoforgeSourceVersion").orElse("26").get()
val metadata: String = providers.gradleProperty("neoforgeMetadata")
    .orElse(if (sourceVersion == "1.20") "mods" else "neoforge")
    .get()
val minecraftDependency: String = providers.gradleProperty("neoforge_minecraft_dependency")
    .orElse(minecraftVersion)
    .get()
val neoForgeDependency: String = providers.gradleProperty("neoforge_dependency")
    .orElse(
        when {
            sourceVersion == "1.20" -> "[20.2,)"
            sourceVersion == "1.21" -> "[21.1,)"
            sourceVersion.startsWith("1.21.9") -> "[21.9,)"
            else -> "[26.1,)"
        }
    )
    .get()
val javaVersion = when {
    minecraftVersion.startsWith("1.20.6") -> 21
    sourceVersion == "1.20" -> 17
    sourceVersion == "1.21" -> 21
    sourceVersion.startsWith("1.21.9") -> 21
    else -> 25
}
val enableGameTests = providers.gradleProperty("enableGameTests").map(String::toBoolean).orElse(false)

version = modVersion
group = providers.gradleProperty("maven_group").get()

base {
    archivesName = providers.gradleProperty("archives_base_name").get()
}

sourceSets {
    main {
        java.srcDirs(
            "src/main/kotlin",
            "mc-$sourceVersion/kotlin"
        )
        resources.srcDirs(
            "src/main/resources",
            "mc-$sourceVersion/resources",
            rootProject.file("fabric/main/resources"),
            rootProject.file("fabric/mc-gen-$sourceVersion/resources")
        )
        resources.exclude("fabric.mod.json")
        resources.exclude("stackabletools.default.toml")
        resources.exclude("stackabletools-*.mixins.json")
        if (metadata == "mods") {
            resources.exclude("META-INF/neoforge.mods.toml")
        } else {
            resources.exclude("META-INF/mods.toml")
        }
    }
}

neoForge {
    version = neoForgeVersion

    runs {
        register("client") {
            client()
        }
        register("server") {
            server()
        }
        register("gameTestServer") {
            type.set("gameTestServer")
            gameDirectory.set(file("run-gametest"))
        }
    }

    mods {
        register("stackabletools") {
            sourceSet(sourceSets.main.get())
            sourceSet(project(":core").extensions.getByType(org.gradle.api.tasks.SourceSetContainer::class.java)["main"])
        }
    }
}

dependencies {
    implementation(project(":core"))
    implementation(kotlin("stdlib"))
    implementation("com.moandjiezana.toml:toml4j:0.7.2")
}

tasks.processResources {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    inputs.property("version", modVersion)
    inputs.property("minecraft_version", minecraftVersion)
    inputs.property("minecraft_dependency", minecraftDependency)
    inputs.property("neoforge_dependency", neoForgeDependency)

    filesMatching(listOf("META-INF/neoforge.mods.toml", "META-INF/mods.toml")) {
        expand(
            "version" to modVersion,
            "minecraft_version" to minecraftVersion,
            "minecraft_dependency" to minecraftDependency,
            "neoforge_dependency" to neoForgeDependency
        )
    }
}

tasks.jar {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE

    if (!enableGameTests.get()) {
        exclude("stackabletools/StackableToolsNeoForgeGameTests*.class")
    }

    from(project(":core").extensions.getByType(org.gradle.api.tasks.SourceSetContainer::class.java)["main"].output)

    from({
        configurations.runtimeClasspath.get()
            .filter { it.name.endsWith(".jar") }
            .filter { it.name.contains("kotlin-stdlib") || it.name.contains("toml4j") }
            .map { zipTree(it) }
    }) {
        exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
        exclude("module-info.class", "META-INF/versions/**")
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.fromTarget("$javaVersion")
    }
}

java {
    sourceCompatibility = JavaVersion.toVersion(javaVersion)
    targetCompatibility = JavaVersion.toVersion(javaVersion)
}

val devRuntimeLibraries = listOf(
    "org.jetbrains.kotlin:kotlin-stdlib:2.3.20",
    "com.moandjiezana.toml:toml4j:0.7.2",
)
val devRuntimeConfigurations = setOf(
    "clientLegacyClasspath",
    "serverLegacyClasspath",
    "gameTestServerLegacyClasspath",
)
configurations.matching { it.name in devRuntimeConfigurations }.configureEach {
    devRuntimeLibraries.forEach { dependency ->
        this.dependencies.add(project.dependencies.create(dependency))
    }
}
