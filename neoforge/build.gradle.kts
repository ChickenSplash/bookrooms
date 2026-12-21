// The NeoForge jar for one Minecraft version (versions/<mc>-neoforge).
plugins {
    id("bookrooms")
    id("net.neoforged.moddev")
}

sourceSets.main {
    java.setSrcDirs(listOf("src", "client", "neoforge/src"))
    resources.setSrcDirs(emptyList<String>())
}

neoForge {
    version = sc.properties["deps.neoforge"]
    mods {
        register("bookrooms") { sourceSet(sourceSets.main.get()) }
    }
}

tasks.processResources {
    val values = mapOf("version" to project.version.toString(), "minecraft" to project.extra["forgeRange"].toString(), "description" to project.extra["modDescription"].toString())
    inputs.properties(values)
    from(rootProject.file("neoforge/neoforge.mods.toml")) {
        into("META-INF")
        filter { line -> values.entries.fold(line) { l, (k, v) -> l.replace("\${$k}", v) } }
    }
}
