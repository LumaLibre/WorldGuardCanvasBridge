plugins {
    id("java-library")
    id("xyz.jpenilla.run-paper") version "3.0.2"
}

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://maven.enginehub.org/repo/")
    maven("https://maven.canvasmc.io/releases")
}

dependencies {
    compileOnly("io.canvasmc.canvas:canvas-api:26.4.1.build.+")
    compileOnly("com.sk89q.worldguard:worldguard-bukkit:7.0.17")
    compileOnly("com.sk89q.worldedit:worldedit-bukkit:7.3.18")

    constraints {
        compileOnly("com.google.guava:guava") {
            version { strictly("33.8.0-jre") }
        }
        compileOnly("com.google.code.gson:gson") {
            version { strictly("2.15.0") }
        }
        compileOnly("it.unimi.dsi:fastutil") {
            version { strictly("8.5.19") }
        }
    }
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

tasks {
    runServer {
        // Configure the Minecraft version for our task.
        // This is the only required configuration besides applying the plugin.
        // Your plugin's jar (or shadowJar if present) will be used automatically.
        minecraftVersion("26.1.2")
        jvmArgs("-Xms2G", "-Xmx2G")
    }

    processResources {
        val props = mapOf("version" to version)
        filesMatching("plugin.yml") {
            expand(props)
        }
    }
}
