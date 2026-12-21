// The Forge jar for one Minecraft version from 1.21.1 on (versions/<mc>-forge; 1.20.1 is forge/legacy.gradle.kts).
plugins {
    id("bookrooms")
    id("bookrooms-forge")
    id("net.minecraftforge.gradle")
}

sourceSets.main {
    java.setSrcDirs(listOf("src", "client", "forge/src"))
    resources.setSrcDirs(emptyList<String>())
}

minecraft {
    mappings("official", sc.current.version)
}

repositories {
    minecraft.mavenizer(this)
    maven("https://maven.minecraftforge.net/") { name = "MinecraftForge" }
    maven("https://libraries.minecraft.net/") { name = "Mojang" }
}

dependencies {
    implementation(minecraft.dependency("net.minecraftforge:forge:${sc.properties["deps.forge"]}"))
}

// Forge's own major version (52 for 1.21.1-52.1.22), the lowest this jar takes.
extra["forgeMajor"] = sc.properties["deps.forge"].toString().substringAfter('-').substringBefore('.')
extra["packFormats"] = sc.properties["pack.resource"].toString() to sc.properties["pack.data"].toString()
// 1.21.9 changed pack.mcmeta: a range of major versions instead of one format and its supported ones.
extra["packRange"] = sc.current.parsed >= "1.21.9"
