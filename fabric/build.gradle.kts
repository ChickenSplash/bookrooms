// The Fabric jar for one Minecraft version (versions/<mc>-fabric). Loom keeps the client-only part
// (client/) apart from the rest, so src/ cannot use a class the dedicated server lacks.
plugins {
    id("bookrooms")
    id("dev.kikugie.loom-back-compat")
}

// On obfuscated versions the finished jar is the remapped one.
extra["modJar"] = loomx.modJar.get().name

// Before 1.21.2 the game keeps private what Content needs to make block entity types: the access widener
// opens it there (and only there, as fabric.mod.json names it only there).
val accessWidener = rootProject.file("fabric/bookrooms.accesswidener").takeIf { sc.current.parsed < "1.21.2" }

loom {
    splitEnvironmentSourceSets()
    if (accessWidener != null) accessWidenerPath = accessWidener
    fabricModJsonPath = rootProject.file("fabric/fabric.mod.json")
    mods {
        register("bookrooms") {
            sourceSet(sourceSets["main"])
            sourceSet(sourceSets["client"])
        }
    }
}

sourceSets {
    main {
        java.setSrcDirs(listOf("src", "fabric/src"))
        resources.setSrcDirs(emptyList<String>())
    }
    named("client") {
        java.setSrcDirs(listOf("client"))
        resources.setSrcDirs(emptyList<String>())
    }
}

dependencies {
    minecraft("com.mojang:minecraft:${sc.current.version}")
    loomx.applyMojangMappings()
    modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")
    for (module in listOf("fabric-api-base", "fabric-lifecycle-events-v1", "fabric-command-api-v2", "fabric-events-interaction-v0"))
        modImplementation(fabricApi.module(module, sc.properties["deps.fabric_api"]))
}

tasks.processResources {
    val version = project.version.toString()
    inputs.property("version", version)
    val widened = accessWidener != null
    inputs.property("widened", widened)
    val mcRange = project.extra["fabricRange"].toString()
    val java = project.extra["javaVersion"].toString()
    inputs.property("mcRange", mcRange)
    inputs.property("java", java)
    from(rootProject.file("fabric/fabric.mod.json")) {
        filter { it.replace(Regex("(\"version\":\\s*\")[^\"]+"), "$1$version") }
        filter { it.replace(Regex("(\"minecraft\":\\s*\")[^\"]+"), "$1$mcRange").replace(Regex("(\"java\":\\s*\")[^\"]+"), "$1>=$java") }
        if (widened) filter { it.replace("\"mixins\": [", "\"accessWidener\": \"bookrooms.accesswidener\",\n  \"mixins\": [") }
    }
    if (widened) from(accessWidener)
}
