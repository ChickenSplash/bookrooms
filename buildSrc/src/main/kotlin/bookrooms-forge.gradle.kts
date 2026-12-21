// What every Forge-API jar's build shares (forge/build.gradle.kts, and forge/legacy.gradle.kts for 1.20.1's
// Forge and NeoForge): META-INF/mods.toml, a pack.mcmeta and the mixin config in the manifest. The build script
// sets extra["forgeMajor"] (the lowest Forge major version the jar takes), extra["packFormats"] (the game's
// resource and data pack formats) and extra["packRange"] (whether pack.mcmeta gives them as a range, as
// from 1.21.9) before the resources are processed.
plugins {
    java
}

val repo: File = rootProject.projectDir

// Forge wants a pack.mcmeta in the jar (the other two make their own), or it loads neither data/ nor
// assets/. One file serves both, so it spans the game's resource and data pack formats.
val forgePack = tasks.register("forgePack") {
    val formats = provider {
        val (resource, data) = project.extra["packFormats"] as Pair<*, *>
        if (project.extra["packRange"] as Boolean) "\"min_format\": $resource,\n    \"max_format\": $data"
        else "\"pack_format\": $data,\n    \"supported_formats\": [$resource, $data]"
    }
    val pack = formats.map { "{\n  \"pack\": {\n    \"description\": \"Bookrooms\",\n    $it\n  }\n}" }
    val out = layout.buildDirectory.file("pack/pack.mcmeta")
    inputs.property("pack", pack)
    outputs.file(out)
    doLast { out.get().asFile.writeText(pack.get()) }
}

tasks.named<ProcessResources>("processResources") {
    val values = provider {
        mapOf("version" to project.version.toString(), "minecraft" to project.extra["forgeRange"].toString(),
            "description" to project.extra["modDescription"].toString(), "forge" to "[${project.extra["forgeMajor"]},)")
    }
    inputs.property("values", values)
    from(repo.resolve("forge/mods.toml")) {
        into("META-INF")
        filter { line -> values.get().entries.fold(line) { l, (k, v) -> l.replace("\${$k}", v) } }
    }
    from(forgePack)
}

// Forge finds the mixins through the jar's manifest.
tasks.named<Jar>("jar") {
    manifest.attributes("MixinConfigs" to "bookrooms.mixins.json")
}
