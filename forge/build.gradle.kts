// The Forge jar for one Minecraft version (versions/<mc>-forge).
plugins {
    id("bookrooms")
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

// Forge wants a pack.mcmeta in the jar (the other two make their own), or it loads neither data/ nor
// assets/. One file serves both, so it spans the game's resource and data pack formats.
val forgePack = tasks.register("forgePack") {
    val (resource, data) = sc.properties["pack.resource"] to sc.properties["pack.data"]
    // 1.21.9 changed the format: a range of major versions instead of one format and its supported ones.
    val formats = if (sc.current.parsed >= "1.21.9") "\"min_format\": $resource,\n    \"max_format\": $data"
        else "\"pack_format\": $data,\n    \"supported_formats\": [$resource, $data]"
    val pack = "{\n  \"pack\": {\n    \"description\": \"Bookrooms\",\n    $formats\n  }\n}"
    val out = layout.buildDirectory.file("pack/pack.mcmeta")
    inputs.property("pack", pack)
    outputs.file(out)
    doLast { out.get().asFile.writeText(pack) }
}

tasks.processResources {
    // Forge's own major version (52 for 1.21.1-52.1.22), the lowest this jar takes.
    val forgeMajor = sc.properties["deps.forge"].toString().substringAfter('-').substringBefore('.')
    val values = mapOf("version" to project.version.toString(), "minecraft" to project.extra["forgeRange"].toString(),
        "description" to project.extra["modDescription"].toString(), "forge" to "[$forgeMajor,)")
    inputs.properties(values)
    from(rootProject.file("forge/mods.toml")) {
        into("META-INF")
        filter { line -> values.entries.fold(line) { l, (k, v) -> l.replace("\${$k}", v) } }
    }
    from(forgePack)
}

// Forge finds the mixins through the jar's manifest.
tasks.jar {
    manifest.attributes("MixinConfigs" to "bookrooms.mixins.json")
}
