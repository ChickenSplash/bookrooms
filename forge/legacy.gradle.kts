// The Forge and NeoForge jars for Minecraft 1.20.1 (versions/1.20.1-forge, versions/1.20.1-neoforge). NeoForge
// was a fork of Forge then, with Forge's API and metadata, so both build from forge/ with ModDevGradle's legacy
// Forge plugin, against Forge or NeoForge. The game runs under other names (SRG) than the ones written here,
// so the jar is remapped to them (reobfJar), and the mixins find their targets through a refmap.
plugins {
    id("bookrooms")
    id("bookrooms-forge")
    id("net.neoforged.moddev.legacyforge")
}

val loader = project.name.substringAfter('-')

sourceSets.main {
    java.setSrcDirs(listOf("src", "client", "forge/src"))
    resources.setSrcDirs(emptyList<String>())
}

legacyForge {
    enable {
        if (loader == "neoforge") neoForgeVersion = sc.properties["deps.neoforge"].toString()
        else forgeVersion = sc.properties["deps.forge"].toString()
    }
    mods {
        register("bookrooms") { sourceSet(sourceSets.main.get()) }
    }
}

mixin {
    add(sourceSets.main.get(), "bookrooms.refmap.json")
    config("bookrooms.mixins.json")
}

dependencies {
    annotationProcessor("org.spongepowered:mixin:0.8.5:processor")
}

// Forge's own major version (47 for 1.20.1-47.4.32, and NeoForge's 47.1.106), the lowest this jar takes.
extra["forgeMajor"] = (sc.properties["deps.$loader"].toString().substringAfter('-')).substringBefore('.')
extra["packFormats"] = sc.properties["pack.resource"].toString() to sc.properties["pack.data"].toString()
extra["packRange"] = false
extra["modJar"] = "reobfJar"

tasks.processResources {
    filesMatching("bookrooms.mixins.json") {
        filter { it.replace("\"package\":", "\"refmap\": \"bookrooms.refmap.json\",\n  \"package\":") }
    }
}
