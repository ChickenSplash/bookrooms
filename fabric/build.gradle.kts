// The Fabric jar for one Minecraft version (versions/<mc>-fabric). Loom keeps the client-only part
// (client/) apart from the rest, so src/ cannot use a class the dedicated server lacks.
plugins {
    id("bookrooms")
    id("dev.kikugie.loom-back-compat")
}

loom {
    splitEnvironmentSourceSets()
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
    from(rootProject.file("fabric/fabric.mod.json")) {
        filter { it.replace(Regex("(\"version\":\\s*\")[^\"]+"), "$1$version") }
    }
}
