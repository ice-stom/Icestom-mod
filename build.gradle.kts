plugins {
	id("net.fabricmc.fabric-loom")
	id("com.gradleup.shadow") version("9.4.3")
}

version = property("mod_version") as String
group = property("maven_group") as String

repositories {
	mavenLocal()

	maven("https://pkgs.dev.azure.com/djtheredstoner/DevAuth/_packaging/public/maven/v1") {
		content {
			includeGroup("me.djtheredstoner")
		}
	}

	maven("https://maven.isxander.dev/releases")
	maven("https://maven.terraformersmc.com/releases/")

	exclusiveContent {
		forRepository {
			maven( "https://api.modrinth.com/maven")
		}
		filter {
			includeGroup("maven.modrinth")
		}
	}
}

dependencies {
	minecraft("com.mojang:minecraft:${property("minecraft_version")}")

	implementation("net.fabricmc:fabric-loader:${property("loader_version")}")

	implementation("io.gitlab.icestom:stomtrack:0.0.24")
	implementation("io.gitlab.icestom:protocol:0.0.1")
	implementation("io.gitlab.icestom:linefold:0.0.1")

	implementation("dev.isxander:yet-another-config-lib:${property("yacl_version")}")
	implementation("com.terraformersmc:modmenu:${property("modmenu_version")}")

	implementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api_version")}")

	runtimeOnly("me.djtheredstoner:DevAuth-fabric:1.2.2")

	implementation("maven.modrinth:openboatutils:0.5.1c+1.21.9-1.21.11")
}
java {
	withSourcesJar()
}

tasks {
	withType<JavaCompile>().configureEach {
		options.release.set(25)
	}

	jar {
		archiveClassifier.set("slim")
		val projectName = project.name
		inputs.property("projectName", projectName)
		from("LICENSE") {
			rename { "${it}_$projectName" }
		}
	}

	shadowJar {
		isZip64 = true
		archiveClassifier.set("")
		from(sourceSets.main.get().output)
		configurations = listOf(project.configurations.runtimeClasspath.get())

		dependencies {
			include(dependency("io.gitlab.icestom:.*"))
		}

		val projectName = project.name
		from("LICENSE") {
			rename { "${it}_$projectName" }
		}

		exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
		duplicatesStrategy = DuplicatesStrategy.EXCLUDE
	}

	assemble {
		dependsOn(shadowJar)
	}

	processResources {
		val version = project.version
		inputs.property("version", version)
		filesMatching("fabric.mod.json") {
			expand("version" to version)
		}

		dependsOn(":export-worker:shadowJar")
		from(project(":export-worker").tasks.named("shadowJar").map { it.outputs.files.singleFile }) {
			into("/")
		}
	}
}
