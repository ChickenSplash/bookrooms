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
// loader (0.19.0+neoforge), so CurseForge does not take one loader's jar for a copy of another's.
@Suppress("UNCHECKED_CAST")
val meta = JsonSlurper().parse(repo.resolve("fabric/fabric.mod.json")) as Map<String, Any>
val modVersion = meta["version"] as String
version = "$modVersion+$loader"
extra["modDescription"] = meta["description"] as String
// Fabric's "~26.4" is NeoForge's and Forge's "[26.4,26.5)".
val range = ((meta["depends"] as Map<*, *>)["minecraft"] as String).removePrefix("~")
extra["forgeRange"] = "[$range,${range.substringBeforeLast('.')}.${range.substringAfterLast('.').toInt() + 1})"
base.archivesName = "bookrooms-$loader"

java {
    toolchain.languageVersion = JavaLanguageVersion.of(javaVersion)
}

tasks.withType<JavaCompile>().configureEach {
    options.release = javaVersion
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xlint:all,-classfile,-processing,-options", "-Werror"))
    // NeoForge and Forge deprecate some vanilla methods in favour of their own (getSounds(level) for
    // getSounds(level, pos, entity)); the mod keeps to vanilla's, which the Fabric build still checks.
    if (loader != "fabric") options.compilerArgs.add("-Xlint:-deprecation")
}

tasks.named<ProcessResources>("processResources") {
    from(repo.resolve("data")) { into("data") }
    from(repo.resolve("assets")) { into("assets") }
    // Forge's Mixin (0.8.7) knows no Java level above 21, and refuses a config that names one.
    val mixinJava = if (loader == "forge") minOf(javaVersion, 21) else javaVersion
    inputs.property("mixinJava", mixinJava)
    from(repo.resolve("src/bookrooms.mixins.json")) {
        filter { it.replace("\"JAVA_25\"", "\"JAVA_$mixinJava\"") }
    }
}

tasks.named<Jar>("jar") {
    archiveVersion = modVersion
    // Same bytes for the same input, wherever and whenever it is built.
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

// ./gradlew :26.4-fabric:collectJar (or jars at the root for all): the mod's jar in build/jar/<loader>/.
tasks.register<Copy>("collectJar") {
    group = "build"
    from(tasks.named("jar"))
    into(repo.resolve("build/jar/$loader"))
}
