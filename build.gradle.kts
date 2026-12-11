plugins {
    java
    id("cc.polyfrost.loom") version "0.10.0.5"
    id("com.github.johnrengelman.shadow") version "8.1.1"
    id("net.kyori.blossom") version "1.3.1"
}

group = "com.thirdwick.chattweaks"
version = property("mod_version") as String

repositories {
    mavenCentral()
    maven("https://repo.polyfrost.org/releases")
    maven("https://repo.spongepowered.org/repository/maven-public")
}

val shade by configurations.creating {
    configurations.implementation.get().extendsFrom(this)
}

loom {
    runConfigs {
        named("client") {
            ideConfigGenerated(true)
            programArgs("--tweakClass", "cc.polyfrost.oneconfig.loader.stage0.LaunchWrapperTweaker")
        }
    }
    forge {
        mixinConfig("mixins.chattweaks.json")
    }
}

dependencies {
    minecraft("com.mojang:minecraft:1.8.9")
    mappings("de.oceanlabs.mcp:mcp_stable:22-1.8.9")
    add("forge", "net.minecraftforge:forge:1.8.9-11.15.1.2318-1.8.9")

    compileOnly("cc.polyfrost:oneconfig-1.8.9-forge:0.2.2-alpha230")
    shade("cc.polyfrost:oneconfig-wrapper-launchwrapper:1.0.0-beta17")
    compileOnly("org.spongepowered:mixin:0.7.11-SNAPSHOT")
    testImplementation("junit:junit:4.13.2")
}

tasks {
    test {
        useJUnit()
    }

    processResources {
        inputs.property("version", version)
        filesMatching("mcmod.info") {
            expand("version" to version)
        }
    }

    shadowJar {
        archiveClassifier.set("dev")
        configurations = listOf(shade)
        duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    }

    jar {
        manifest.attributes(
            "ModSide" to "CLIENT",
            "ForceLoadAsMod" to true,
            "TweakOrder" to "0",
            "TweakClass" to "cc.polyfrost.oneconfig.loader.stage0.LaunchWrapperTweaker",
            "MixinConfigs" to "mixins.chattweaks.json"
        )
        dependsOn(shadowJar)
        enabled = false
    }

    remapJar {
        input.set(shadowJar.get().archiveFile)
        archiveClassifier.set("")
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}
