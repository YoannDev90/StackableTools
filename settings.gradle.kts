pluginManagement {
	repositories {
		maven {
			name = "Fabric"
			url = uri("https://maven.fabricmc.net/")
		}
		mavenCentral()
		gradlePluginPortal()
	}

	plugins {
		id("net.fabricmc.fabric-loom-remap") version providers.gradleProperty("loom_version")
		id("net.fabricmc.fabric-loom") version providers.gradleProperty("loom_version_26x")
	}
}

// The build script's plugins {} block can only read system properties, so mirror -PmcVersion there.
providers.gradleProperty("mcVersion").orNull?.let { System.setProperty("mcVersion", it) }
