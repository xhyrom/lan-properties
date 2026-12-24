pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://oss.sonatype.org/content/repositories/snapshots")
        maven("https://maven.architectury.dev/")
        maven("https://maven.fabricmc.net/")
        maven("https://maven.legacyfabric.net/")
        maven("https://maven.minecraftforge.net/")
        maven("https://repo.spongepowered.org/maven/")
        maven("https://maven.wagyourtail.xyz/releases")
        maven("https://maven.wagyourtail.xyz/snapshots")
        maven("https://maven.ornithemc.net/releases")
        maven("https://maven.ornithemc.net/snapshots")
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "lan-properties"

sequenceOf(
    "common",
    "fabric",
    "forge",
    "neoforge",
    "quilt",
    "ornithe"
).forEach {
    include(it)
}


val supported = mapOf(
    "v26_4" to listOf("common", "fabric", "forge", "neoforge", "quilt"),
    "v26_3" to listOf("common", "fabric", "forge", "neoforge", "quilt"),
    "v26_2" to listOf("common", "fabric", "forge", "neoforge", "quilt"),
    "v26_1" to listOf("common", "fabric", "forge", "neoforge", "quilt"),
    "v1_21_11" to listOf("common", "fabric", "forge", "neoforge", "quilt"),
    "v1_21_9" to listOf("common", "fabric", "forge", "neoforge", "quilt"),
    "v1_21_6" to listOf("common", "fabric", "forge", "neoforge", "quilt"),
    "v25w14craftmine" to listOf("common", "fabric"),
    "v1_21" to listOf("common", "fabric", "forge", "neoforge", "quilt"),
    "v1_20_3" to listOf("common", "fabric", "forge", "neoforge", "quilt"),
    "v1_20" to listOf("common", "fabric", "forge", "neoforge", "quilt"),
    "v1_19_4" to listOf("common", "fabric"),
    "v1_12" to listOf("common", "forge"),
)

val targets = providers.gradleProperty("targets").orNull?.split(",") ?: supported.keys
val platforms = providers.gradleProperty("loaders").orNull?.split(",")
targets.forEach { version ->
    val loaders = supported.getValue(version)
    loaders.filter { platforms == null || it == "common" || it in platforms }.forEach { loader ->
        include("$loader-$version")
        project(":$loader-$version").projectDir = file("$loader/$version")
    }
}
