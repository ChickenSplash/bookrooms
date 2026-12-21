// What every version and loader's build shares: the Java version, the compiler's checks, the
// resources (data/, assets/, the mixin config) and the jar's name and copy in build/jar/<loader>/.
// The project's name is "<Minecraft version>-<loader>", e.g. 26.4-fabric.
import groovy.json.JsonSlurper

plugins {
    java
}

val mc = project.name.substringBefore('-')
val loader = project.name.substringAfter('-')
val repo: File = rootProject.projectDir

/** Whether this Minecraft version is at least [version] (both like 1.20.5 or 26.4). */
fun atLeast(version: String): Boolean {
    fun parts(v: String) = v.split('.').map(String::toInt)
    val (a, b) = parts(mc) to parts(version)
    for (i in 0 until maxOf(a.size, b.size)) {
        val d = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
        if (d != 0) return d > 0
    }
    return true
}

val javaVersion = when {
    atLeast("26") -> 25
    atLeast("1.20.5") -> 21
    else -> 17
}
extra["javaVersion"] = javaVersion

// The version and description live in fabric/fabric.mod.json; each jar's version carries its
// Minecraft version and loader (0.19.0+1.21.1-neoforge), so CurseForge does not take one jar for a
// copy of another.
@Suppress("UNCHECKED_CAST")
val meta = JsonSlurper().parse(repo.resolve("fabric/fabric.mod.json")) as Map<String, Any>
val modVersion = meta["version"] as String
version = "$modVersion+$mc-$loader"
extra["modDescription"] = meta["description"] as String
// The Minecraft versions a jar takes: this one and its patches, as Fabric's "~1.21.1", which is NeoForge's
// and Forge's "[1.21.1,1.21.2)". (fabric.mod.json in the repo says 26.4's; each Fabric jar gets its own.)
val next = mc.split('.').let { it.dropLast(1) + (it.last().toInt() + 1).toString() }.joinToString(".")
extra["fabricRange"] = "~$mc"
extra["forgeRange"] = "[$mc,$next)"
base.archivesName = "bookrooms"

java {
    toolchain.languageVersion = JavaLanguageVersion.of(javaVersion)
}

tasks.withType<JavaCompile>().configureEach {
    options.release = javaVersion
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xlint:all,-classfile,-processing,-options", "-Werror", "-Xmaxerrs", "10000"))
    // NeoForge and Forge deprecate some vanilla methods in favour of their own (getSounds(level) for
    // getSounds(level, pos, entity)); the mod keeps to vanilla's, which the Fabric build still checks.
    // 1.20.1 itself marks much of what a mod overrides as deprecated (a block's drops, its random ticks), and
    // particle options' deserializer, which it has no other way to give.
    if (loader != "fabric" || !atLeast("1.20.5")) options.compilerArgs.add("-Xlint:-deprecation")
}

// data/ and assets/ are written for the newest version. An older one that reads some of them in another
// shape has overlay/<version>/ (tools/overlay.py writes it): its files go in the jar in place of the same
// paths, and the paths its remove.txt lists stay out.
val overlay = repo.resolve("overlay/$mc").takeIf { it.isDirectory }
val replaced = overlay?.walkTopDown()?.filter { it.isFile && it.name != "remove.txt" }?.map { it.relativeTo(overlay).invariantSeparatorsPath }?.toSet().orEmpty()
val removed = overlay?.resolve("remove.txt")?.takeIf { it.isFile }?.readLines()?.map(String::trim)?.filter { it.isNotEmpty() && !it.startsWith("#") }.orEmpty()

tasks.named<ProcessResources>("processResources") {
    for (folder in listOf("data", "assets")) {
        from(repo.resolve(folder)) {
            into(folder)
            exclude { "$folder/${it.relativePath.pathString}" in replaced }
            exclude(removed.filter { it.startsWith("$folder/") }.map { it.removePrefix("$folder/") })
        }
    }
    if (overlay != null) {
        from(overlay) { exclude("remove.txt") }
        inputs.dir(overlay)
    }
    // Forge's Mixin (0.8.7) knows no Java level above 21, and refuses a config that names one.
    val mixinJava = if (loader == "forge") minOf(javaVersion, 21) else javaVersion
    inputs.property("mixinJava", mixinJava)
    // Mixins that are empty on this version (their whole body is in a //? if), which the config must not name.
    val emptyMixins = buildList {
        if (atLeast("1.21.2")) add("LibrarianTradesMixin")
        if (atLeast("1.21")) add("EntityPortalMixin")
        if (!atLeast("1.20.2")) addAll(listOf("client.ClientPacketListenerMixin", "client.PortalLoadingScreenMixin"))
    }
    inputs.property("emptyMixins", emptyMixins)
    from(repo.resolve("src/bookrooms.mixins.json")) {
        filter { it.replace("\"JAVA_25\"", "\"JAVA_$mixinJava\"") }
        filter { line -> if (emptyMixins.any { line.trim().trimEnd(',') == "\"$it\"" }) "" else line }
    }
}

tasks.withType<Jar>().configureEach {
    // Same bytes for the same input, wherever and whenever it is built.
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

// ./gradlew :26.4-fabric:collectJar (or jars at the root for all): the mod's jar in build/jar/.
// A loader whose finished jar comes from another task (Loom's remapJar) names it in extra["modJar"].
tasks.register<Copy>("collectJar") {
    group = "build"
    from(tasks.named(project.extra.properties["modJar"]?.toString() ?: "jar"))
    into(repo.resolve("build/jar"))
}
