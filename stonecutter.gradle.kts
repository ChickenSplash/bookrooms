// The Stonecutter controller: which version the sources in the repo are written for, and what the
// `//? if` comments in them can test.
plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "26.4-fabric"

stonecutter parameters {
    val loader = current.project.substringAfter('-')
    constants.match(loader, "fabric", "neoforge", "forge")
    properties { tags(current.version, loader) }
}

// ./gradlew jars: every version's jar, in build/jar/<loader>/.
tasks.register("jars") {
    group = "build"
    description = "Builds every version and loader and copies the jars to build/jar/<loader>/."
    dependsOn(stonecutter.tasks.named("collectJar").map { it.values })
}
