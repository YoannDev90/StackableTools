import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("net.neoforged.moddev")
    id("org.jetbrains.kotlin.jvm")
}

evaluationDependsOn(":core")

val modVersion: String = providers.gradleProperty("mod_version").get()
val minecraftVersion: String = providers.gradleProperty("neoforge_minecraft_version").get()
val enableGameTests = providers.gradleProperty("enableGameTests").map(String::toBoolean).orElse(false)

version = modVersion
group = providers.gradleProperty("maven_group").get()

base {
    archivesName = providers.gradleProperty("archives_base_name").get()
}

sourceSets {
    main {
        java.srcDirs(
            rootProject.file("fabric/mc-gen-26/kotlin"),
            "fabric/main/kotlin"
        )
        java.exclude("stackabletools/StackableTools.kt")
        resources.srcDirs(
            "fabric/main/resources",
            rootProject.file("fabric/main/resources")
        )
        resources.exclude("fabric.mod.json")
    }
}

neoForge {
    version = providers.gradleProperty("neoforge_version").get()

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

    filesMatching("META-INF/neoforge.mods.toml") {
        expand(
            "version" to modVersion,
            "minecraft_version" to minecraftVersion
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
        jvmTarget = JvmTarget.JVM_25
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}
