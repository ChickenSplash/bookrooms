// One Gradle project per Minecraft version and loader (versions/26.4-fabric and so on), all built
// from the same folders: src/, client/ and each loader's folder. Stonecutter rewrites the sources
// for the versions that are not active (see stonecutter.gradle.kts).
pluginManagement {
    repositories {
        gradlePluginPortal()
        maven("https://maven.fabricmc.net/") { name = "FabricMC" }
        maven("https://maven.neoforged.net/releases/") { name = "NeoForged" }
        maven("https://maven.minecraftforge.net/") { name = "MinecraftForge" }
        maven("https://maven.kikugie.dev/releases") { name = "KikuGie" }
    }
    // The loader plugins, applied by each loader's build script (fabric/, neoforge/, forge/).
    plugins {
        id("net.neoforged.moddev") version "2.0.151"
        id("net.neoforged.moddev.legacyforge") version "2.0.151"
        id("net.minecraftforge.gradle") version "7.0.42"
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10.1"
    // Applies the remapping Loom on obfuscated versions and the plain one on 26.x.
    id("dev.kikugie.loom-back-compat") version "0.4.4"
    // Downloads the JDK each version needs (25, 21 or 17) when it is not installed.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

stonecutter {
    create(rootProject) {
        fun versions(mc: String, vararg loaders: String) {
            for (loader in loaders) {
                // 1.20.1's NeoForge was a fork of Forge: both build with forge/legacy.gradle.kts.
                val script = if (mc == "1.20.1" && loader != "fabric") "forge/legacy.gradle.kts" else "$loader/build.gradle.kts"
                version("$mc-$loader", mc).buildscript(script)
            }
        }
        versions("1.20.1", "fabric", "neoforge", "forge")
        versions("1.21.1", "fabric", "neoforge", "forge")
        versions("26.4", "fabric", "neoforge", "forge")
        vcsVersion = "26.4-fabric"
    }
}

rootProject.name = "bookrooms"
