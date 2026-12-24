import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import groovy.json.JsonSlurper
import xyz.wagyourtail.unimined.api.minecraft.task.RemapJarTask
import xyz.wagyourtail.unimined.api.unimined
import java.util.zip.ZipFile

plugins {
    id("java")
    id("idea")
    id("me.modmuss50.mod-publish-plugin") version "0.8.4"
    id("xyz.wagyourtail.unimined") version "1.4.2-SNAPSHOT" apply false
    id("com.github.johnrengelman.shadow") version "8.1.1" apply false
}

val baseName: String = property("archives_base_name") as String
val modName: String = property("mod_name") as String
val modDescription: String = property("mod_description") as String
val modId: String = property("mod_id") as String
val modVersion: String = property("mod_version") as String

val curseforgeToken = providers.gradleProperty("curseforge.token")
    .orElse(providers.environmentVariable("CURSEFORGE_TOKEN"))

val modrinthToken = providers.gradleProperty("modrinth.token")
    .orElse(providers.environmentVariable("MODRINTH_TOKEN"))

val curseforgeOptions = publishMods.curseforgeOptions {
    accessToken.set(curseforgeToken)
    projectId.set("1330710")
    clientRequired.set(true)
}

val modrinthOptions = publishMods.modrinthOptions {
    accessToken.set(modrinthToken)
    projectId.set("deYSo63V")
}

version = modVersion
group = "dev.xhyrom.lanprops"

val collectMods = tasks.register<Sync>("collectMods") {
    group = "distribution"
    description = "Collect the installable jars for the selected Minecraft versions and loaders."
    into(layout.buildDirectory.dir("distributions"))
    duplicatesStrategy = DuplicatesStrategy.FAIL
    doLast {
        destinationDir.listFiles()!!.forEach { file ->
            ZipFile(file).use { jar ->
                fun requireEntry(path: String) = checkNotNull(jar.getEntry(path)) { "$file is missing $path" }
                val mixins = jar.getInputStream(requireEntry("$modId.mixins.json")).use {
                    JsonSlurper().parse(it) as Map<*, *>
                }
                val pkg = mixins["package"].toString().replace('.', '/')
                val classes = listOf("client", "mixins").flatMap { mixins[it] as? List<*> ?: emptyList<Any>() }
                check(classes.isNotEmpty()) { "$file has no mixins" }
                classes.forEach { requireEntry("$pkg/$it.class") }
                // NeoForge and Forge 1.21+ run on Mojang names, so they ship no refmap.
                val officialNames = "_neoforge-" in file.name
                        || ("_forge-" in file.name && "+1.21" in file.name)
                if (!officialNames) mixins["refmap"]?.let { requireEntry(it.toString()) }
                requireEntry("assets/$modId/lang/en_us.json")
                if (jar.getEntry("mcmod.info") != null) {
                    requireEntry("org/spongepowered/asm/launch/MixinTweaker.class")
                }
            }
        }
    }
}

fun modern(forgeVersion: String, neoForgeVersion: String, vararg versions: String) = VersionConfig(
    minecraftVersion = versions.last(),
    supportedMinecraftVersions = versions.toList(),
    javaVersion = if (versions.last().startsWith("26.")) JavaVersion.toVersion(25) else JavaVersion.VERSION_21,
    mappings = MappingsConfig("mojmap"),
    fabricLoaderVersion = "0.20.1",
    forgeVersion = forgeVersion,
    neoForgeVersion = neoForgeVersion,
    quiltVersion = "0.30.1",
    modern = true
)

val versionConfigs = mapOf(
    // NeoForge 26.4.1.5-beta drops vanilla clients (duplicate neoforge:vanilla_filter), 4-beta works.
    "v26_4" to modern("68.0.2", "4-beta", "26.4", "26.4.1"),
    "v26_3" to modern("66.1.13", "119", "26.3"),
    "v26_2" to modern("65.1.10", "95", "26.2"),
    "v26_1" to modern("64.1.8", "130", "26.1", "26.1.1", "26.1.2"),
    "v1_21_11" to modern("61.2.6", "48", "1.21.11"),
    "v1_21_9" to modern("60.1.18", "64", "1.21.9", "1.21.10"),
    "v1_19_4" to VersionConfig(
        minecraftVersion = "1.19.4",
        supportedMinecraftVersions = listOf("1.19.4"),
        javaVersion = JavaVersion.VERSION_17,
        mappings = MappingsConfig("mojmap"),
        fabricLoaderVersion = "0.16.14"
    ),
    "v1_12" to VersionConfig(
        minecraftVersion = "1.12.2",
        supportedMinecraftVersions = listOf("1.12", "1.12.1", "1.12.2"),
        javaVersion = JavaVersion.VERSION_1_8,
        mappings = MappingsConfig("mcp", "39-1.12"),
        fabricLoaderVersion = "0.16.14",
        forgeVersion = "14.23.5.2847"
    ),
    "v1_21_6" to VersionConfig(
        minecraftVersion = "1.21.8",
        supportedMinecraftVersions = listOf("1.21.6", "1.21.7", "1.21.8"),
        javaVersion = JavaVersion.VERSION_21,
        mappings = MappingsConfig(
            provider = "mojmap"
        ),
        fabricLoaderVersion = "0.16.14",
        forgeVersion = "58.0.1",
        neoForgeVersion = "10",
        quiltVersion = "0.29.1"
    ),
    "v25w14craftmine" to VersionConfig(
        minecraftVersion = "25w14craftmine",
        supportedMinecraftVersions = listOf("25w14craftmine"),
        javaVersion = JavaVersion.VERSION_21,
        mappings = MappingsConfig(
            provider = "mojmap"
        ),
        fabricLoaderVersion = "0.16.14"
    ),
    "v1_21" to VersionConfig(
        minecraftVersion = "1.21.4",
        supportedMinecraftVersions = listOf("1.21", "1.21.1", "1.21.2", "1.21.3", "1.21.4", "1.21.5"),
        javaVersion = JavaVersion.VERSION_21,
        mappings = MappingsConfig(
            provider = "mojmap"
        ),
        fabricLoaderVersion = "0.16.14",
        forgeVersion = "54.1.6",
        neoForgeVersion = "151",
        quiltVersion = "0.29.1"
    ),
    "v1_20_3" to VersionConfig(
        minecraftVersion = "1.20.4",
        supportedMinecraftVersions = listOf("1.20.3", "1.20.4", "1.20.5", "1.20.6"),
        javaVersion = JavaVersion.VERSION_17,
        mappings = MappingsConfig(
            provider = "mojmap"
        ),
        fabricLoaderVersion = "0.16.14",
        forgeVersion = "49.2.0",
        neoForgeVersion = "251",
        quiltVersion = "0.29.1"
    ),
    "v1_20" to VersionConfig(
        minecraftVersion = "1.20.2",
        supportedMinecraftVersions = listOf("1.20", "1.20.1", "1.20.2"),
        javaVersion = JavaVersion.VERSION_17,
        mappings = MappingsConfig(
            provider = "mojmap"
        ),
        fabricLoaderVersion = "0.16.14",
        forgeVersion = "48.1.0",
        neoForgeVersion = "93",
        quiltVersion = "0.29.1"
    )
)

data class MappingsConfig(
    val provider: String,
    val version: String? = null
)

data class VersionConfig(
    val minecraftVersion: String,
    val supportedMinecraftVersions: List<String>,
    val javaVersion: JavaVersion,
    val mappings: MappingsConfig,
    val fabricLoaderVersion: String,
    val forgeVersion: String? = null,
    val neoForgeVersion: String? = null,
    val quiltVersion: String? = null,
    val ornitheVersion: String? = null,
    val modern: Boolean = false,
)

subprojects {
    apply(plugin = "java")
    apply(plugin = "me.modmuss50.mod-publish-plugin")
    apply(plugin = "com.github.johnrengelman.shadow")

    project.version = rootProject.version
    project.group = rootProject.group

    repositories {
        mavenCentral()
        maven("https://repo.spongepowered.org/maven/")
        maven("https://repo.sleeping.town/")
        maven("https://libraries.minecraft.net")
        maven("https://maven.fabricmc.net/")
        maven("https://maven.legacyfabric.net/")
        maven("https://maven.minecraftforge.net/")
        maven("https://jitpack.io")
    }

    tasks.withType(JavaCompile::class) {
        options.encoding = "UTF-8"
    }

    when {
        name in listOf("common", "fabric", "forge", "neoforge", "quilt", "ornithe") -> {
            return@subprojects
        }
        name.matches(Regex("(common|fabric|forge|neoforge|quilt|ornithe)-v[a-zA-Z0-9_]+")) -> {
            configureVersionSpecificModule()
        }
    }
}

publishMods {
    type = STABLE
    changelog = getLatestChangelog()
}

val packFormats = mapOf(
    "v1_21_9" to ("88" to "88"),
    "v1_21_11" to ("[94, 1]" to "94"),
    "v26_1" to ("[101, 1]" to "[101, 1]"),
    "v26_2" to ("[107, 1]" to "[107, 1]"),
    "v26_3" to ("121" to "121"),
    "v26_4" to ("129" to "129"),
)

val loaderVersionRanges = mapOf(
    "v1_21_9" to ("[59,61)" to "[21.9,21.11)"),
    "v1_21_11" to ("[61,62)" to "[21.11,21.12)"),
    "v26_1" to ("[62,65)" to "[26,26.2)"),
    "v26_2" to ("[65,66)" to "[26.2,26.3)"),
    "v26_3" to ("[66,67)" to "[26.3,26.4)"),
    "v26_4" to ("[67,69)" to "[26.4,26.5)"),
)

fun nextMinecraftVersion(version: String): String {
    val parts = version.split(".")
    return if (parts[0] == "1" && parts.size >= 3) {
        "${parts[0]}.${parts[1]}.${(parts[2].toIntOrNull() ?: 0) + 1}"
    } else if (parts.size >= 2) {
        "${parts[0]}.${(parts[1].toIntOrNull() ?: 0) + 1}"
    } else {
        version
    }
}

fun Project.configureVersionSpecificModule() {
    if (!name.matches(Regex("(common|fabric|forge|neoforge|quilt|ornithe)-v[a-zA-Z0-9_]+"))) {
        throw GradleException("Unknown project format: $name")
    }

    val parts = name.split("-", limit = 2)
    val loader = parts[0]
    val versionKey = parts[1]

    val baseConfig = versionConfigs.getValue(versionKey)
    // FML changed both the production namespace and descriptor format in 1.20.5.
    val config = when {
        versionKey == "v1_20_3" && loader in listOf("forge", "neoforge") ->
            baseConfig.copy(supportedMinecraftVersions = listOf("1.20.3", "1.20.4"))
        versionKey == "v1_20" && loader == "neoforge" ->
            baseConfig.copy(supportedMinecraftVersions = listOf("1.20.2"))
        else -> baseConfig
    }

    val loaderVersionMap = mapOf(
        "forge" to config.forgeVersion,
        "neoforge" to config.neoForgeVersion,
        "quilt" to config.quiltVersion,
        "ornithe" to config.ornitheVersion
    )

    if (loader in loaderVersionMap && loaderVersionMap[loader] == null) {
        println("Skipping $name: $loader not supported for $versionKey")
        return
    }

    base {
        archivesName.set("${baseName}_${loader}-${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}")
    }

    java {
        sourceCompatibility = config.javaVersion
        targetCompatibility = config.javaVersion
        toolchain.languageVersion = JavaLanguageVersion.of(config.javaVersion.majorVersion.toInt())
    }

    tasks.processResources {
        duplicatesStrategy = DuplicatesStrategy.INCLUDE

        inputs.property("mod_id", modId)
        inputs.property("mod_version", modVersion)
        inputs.property("mod_name", modName)
        inputs.property("mod_description", modDescription)
        inputs.property("minecraft_version", config.minecraftVersion)
        inputs.property("supported_versions", formatSupportedVersions(config.supportedMinecraftVersions))
        inputs.property("minecraft_min", config.supportedMinecraftVersions.first())
        inputs.property("minecraft_max", config.supportedMinecraftVersions.last())
        inputs.property("java_version", config.javaVersion.majorVersion)
        // Forge bundles Mixin 0.8.7 which only knows levels up to JAVA_21.
        inputs.property("mixin_compatibility", "JAVA_${minOf(config.javaVersion.majorVersion.toInt(), 21)}")
        inputs.property("fabric_loader", config.fabricLoaderVersion)
        inputs.property("lan_screen", when (versionKey) {
            "v26_2" -> "MultiplayerOptionsScreen"
            "v26_3", "v26_4" -> "WorldOptionsScreen"
            else -> "ShareToLanScreen"
        })
        inputs.property("minecraft_next", nextMinecraftVersion(config.supportedMinecraftVersions.last()))
        inputs.property("forge_range", loaderVersionRanges[versionKey]?.first ?: "[1,)")
        inputs.property("neoforge_range", loaderVersionRanges[versionKey]?.second ?: "[1,)")
        inputs.property("pack_min_format", packFormats[versionKey]?.first ?: "8")
        inputs.property("pack_max_format", packFormats[versionKey]?.second ?: "8")

        filesMatching(listOf("pack.mcmeta", "mcmod.info", "fabric.mod.json", "quilt.mod.json", "META-INF/mods.toml", "META-INF/neoforge.mods.toml", "${modId}.mixins.json")) {
            expand(inputs.properties)
        }
    }

    when (loader) {
        "common" -> configureCommonVersionModule(versionKey, config)
        "fabric" -> configureFabricModule(versionKey, config)
        "forge" -> configureForgeModule(versionKey, config)
        "neoforge" -> configureNeoForgeModule(versionKey, config)
        "quilt" -> configureQuiltModule(versionKey, config)
        "ornithe" -> configureOrnitheModule(versionKey, config)
    }
    if (loader != "common") {
        val production = if (config.minecraftVersion.startsWith("26.")) {
            tasks.named<ShadowJar>("shadowJar").flatMap { it.archiveFile }
        } else {
            tasks.named<RemapJarTask>("remapJar").flatMap { it.asJar.archiveFile }
        }
        collectMods.configure { from(production) }
    }
}

// Gradle can cache the POM-less MCP archive as .jar even for an explicit @zip
// dependency. Unimined's mcp() filters by extension, so supply the resolved file.
fun Project.stableMappings(version: String): File {
    val dependency = dependencies.create("de.oceanlabs.mcp:mcp_stable:$version@zip")
    return configurations.detachedConfiguration(dependency).singleFile
}

fun Project.configureCommonVersionModule(versionKey: String, config: VersionConfig) {
    apply(plugin = "xyz.wagyourtail.unimined")
    apply(plugin = "java-library")

    val shadowBundle: Configuration by configurations.creating
    val namedElements: Configuration by configurations.creating {
        isCanBeConsumed = true
        isCanBeResolved = false
    }

    unimined.minecraft {
        version(config.minecraftVersion)
        if (config.modern) side("client")

        mappings {
            when (config.mappings.provider) {
                "mcp" -> {
                    searge()
                    mapping(stableMappings(config.mappings.version!!), "mcp") {
                        subEntry { _, _ ->
                            requires("searge")
                            provides("mcp" to true)
                        }
                    }
                }
                "mojmap" -> {
                    mojmap()
                }
                else -> throw GradleException("Unknown mappings: ${config.mappings}")
            }
        }

        defaultRemapJar = false
    }

    dependencies {
        "api"(project(":common"))
        shadowBundle(project(":common"))

        compileOnly(if (config.mappings.provider == "mcp") "org.spongepowered:mixin:0.7.11-SNAPSHOT"
                    else "net.fabricmc:sponge-mixin:0.16.5+mixin.0.8.7")
        compileOnly("org.jetbrains:annotations:24.1.0")
    }

    tasks.named<ShadowJar>("shadowJar") {
        configurations = listOf(shadowBundle)
        archiveClassifier = "no-remap"
        duplicatesStrategy = DuplicatesStrategy.INCLUDE
    }

    sourceSets {
        main {
            if (config.modern) {
                java.srcDir("../modern/src/main/java")
                resources.srcDir("../modern/src/main/resources")
                if (versionKey != "v1_21_9") java.srcDir("../modern/permissions")
                if (versionKey in listOf("v1_21_11", "v26_1", "v26_2")) java.srcDir("../modern/util")
                if (versionKey in listOf("v1_21_9", "v1_21_11", "v26_1")) java.srcDir("../modern/share")
                if (versionKey == "v26_4") java.srcDir("../v26_3/src/main/java")
                tasks.processResources {
                    from("../v1_21_6/src/main/resources") { include("assets/lan_properties/icon.png") }
                }
            } else if (config.mappings.provider == "mojmap") {
                java.srcDir("../classic/src/main/java")
                if (versionKey != "v25w14craftmine") java.srcDir("../classic/players")
                if (versionKey !in listOf("v1_19_4", "v1_20")) java.srcDir("../classic/list")
                if (versionKey == "v1_19_4") {
                    val shared = file("../v1_20/src/main/java")
                    java.srcDir(shared)
                    java.exclude {
                        it.file.startsWith(shared) && it.name in setOf("PropertiesList.java", "PropertiesScreen.java", "IntegratedServerMixin.java")
                    }
                    resources.srcDir("../v1_20/src/main/resources")
                }
            }
        }
    }

    artifacts {
        add(namedElements.name, tasks.named<ShadowJar>("shadowJar"))
    }
}

fun Project.configureFabricModule(versionKey: String, config: VersionConfig) {
    apply(plugin = "xyz.wagyourtail.unimined")

    val shadowBundle: Configuration by configurations.creating
    val isLegacyFabric = isLegacyVersion(config.minecraftVersion)
    val remap = !config.minecraftVersion.startsWith("26.")
    if (config.modern || versionKey == "v1_19_4") {
        sourceSets.main {
            java.srcDir("../v1_21_6/src/main/java")
            resources.srcDir("../modern/src/main/resources")
        }
    }

    unimined.minecraft {
        version(config.minecraftVersion)
        if (config.modern) side("client")

        if (isLegacyFabric) {
            legacyFabric {
                loader(config.fabricLoaderVersion)
            }
        } else {
            fabric {
                loader(config.fabricLoaderVersion)
            }
        }

        mappings {
            when (config.mappings.provider) {
                "mcp" -> {
                    searge()
                    mcp("stable", config.mappings.version!!)
                }
                "mojmap" -> {
                    mojmap()
                }
                else -> throw GradleException("Unknown mappings: ${config.mappings}")
            }
        }

        defaultRemapJar = remap
    }

    repositories {
        unimined.fabricMaven()
    }

    dependencies {
        implementation(project(":fabric"))

        implementation(project(":common-$versionKey"))
        shadowBundle(project(":common-$versionKey"))
    }

    val output = if (remap) {
        tasks.named<RemapJarTask>("remapJar").flatMap { it.asJar.archiveFile }
    } else {
        tasks.named<ShadowJar>("shadowJar").flatMap { it.archiveFile }
    }
    publishMods.modrinth("modrinth-fabric-$versionKey") {
        version = "${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}"
        minecraftVersions.addAll(config.supportedMinecraftVersions)

        from(modrinthOptions)

        file.set(output)

        if (!isLegacyFabric) {
            displayName = "LAN Properties Fabric ${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}"

            modLoaders.add("fabric")

            requires("fabric-api")
        } else {
            displayName = "LAN Properties Legacy Fabric ${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}"

            modLoaders.add("legacy-fabric")

            requires("legacy-fabric-api")
        }
    }

    publishMods.curseforge("curseforge-fabric-$versionKey") {
        version = "${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}"
        minecraftVersions.addAll(config.supportedMinecraftVersions)

        from(curseforgeOptions)

        file.set(output)
        displayName = "LAN Properties Fabric ${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}"

        modLoaders.add("fabric")

        requires("fabric-api")
    }

    configureShadowJar(shadowBundle)
    if (!remap) {
        tasks.named<ShadowJar>("shadowJar") {
            archiveFileName.set("${base.archivesName.get()}.jar")
        }
        tasks.jar { archiveClassifier.set("dev") }
        tasks.build { dependsOn(tasks.named("shadowJar")) }
        return
    }
    tasks.named<RemapJarTask>("remapJar") {
        dependsOn(tasks.named<ShadowJar>("shadowJar"))
        asJar {
            inputFile.set(tasks.named<ShadowJar>("shadowJar").get().archiveFile)
            archiveFileName.set("${base.archivesName.get()}.jar")
        }
    }

    tasks.build {
        dependsOn(tasks.named<RemapJarTask>("remapJar"))
    }

}

fun Project.configureForgeModule(versionKey: String, config: VersionConfig) {
    apply(plugin = "xyz.wagyourtail.unimined")

    val shadowBundle: Configuration by configurations.creating
    val isLegacyVersion = config.minecraftVersion.startsWith("1.7.")
    val remap = !config.minecraftVersion.startsWith("26.")
    if (config.modern) {
        sourceSets.main {
            java.srcDir("../modern/src/main/java")
            resources.srcDir("../modern/src/main/resources")
        }
    }

    unimined.minecraft {
        version(config.minecraftVersion)

        minecraftForge {
            loader(config.forgeVersion!!)
            if (!isLegacyVersion) {
                mixinConfig("${rootProject.property("mod_id")}.mixins.json")
            }
        }

        mappings {
            when (config.mappings.provider) {
                "mcp" -> {
                    searge()
                    mapping(stableMappings(config.mappings.version!!), "mcp") {
                        subEntry { _, _ ->
                            requires("searge")
                            provides("mcp" to true)
                        }
                    }
                }
                "mojmap" -> {
                    mojmap()
                }
                else -> throw GradleException("Unknown mappings: ${config.mappings}")
            }
        }

        defaultRemapJar = remap
    }

    dependencies {
        implementation(project(":forge"))

        implementation(project(":common-$versionKey"))
        shadowBundle(project(":common-$versionKey"))

        if (versionKey == "v1_12") {
            // LaunchWrapper loads MixinTweaker from the mod jar before Forge initializes.
            shadowBundle("org.spongepowered:mixin:0.7.11-SNAPSHOT") { isTransitive = false }
        }

        if (isLegacyVersion) {
            implementation("com.github.LegacyModdingMC.UniMixins:unimixins-all-1.7.10:0.1.20") {
                isTransitive = false
            }
            annotationProcessor("com.github.LegacyModdingMC.UniMixins:unimixins-all-1.7.10:0.1.20") {
                isTransitive = false
            }
        }
    }

    val output = if (remap) {
        tasks.named<RemapJarTask>("remapJar").flatMap { it.asJar.archiveFile }
    } else {
        tasks.named<ShadowJar>("shadowJar").flatMap { it.archiveFile }
    }
    publishMods.modrinth("modrinth-forge-$versionKey") {
        version = "${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}"
        minecraftVersions.addAll(config.supportedMinecraftVersions)

        from(modrinthOptions)

        file.set(output)
        displayName = "LAN Properties Forge ${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}"

        modLoaders.add("forge")
    }

    publishMods.curseforge("curseforge-forge-$versionKey") {
        version = "${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}"
        minecraftVersions.addAll(config.supportedMinecraftVersions)

        from(curseforgeOptions)

        file.set(output)
        displayName = "LAN Properties Forge ${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}"

        modLoaders.add("forge")
    }

    tasks.withType(Jar::class) {
        manifest.attributes.run {
            this["FMLCorePluginContainsFMLMod"] = "true"
            this["ForceLoadAsMod"] = "true"
            this["TweakClass"] = "org.spongepowered.asm.launch.MixinTweaker"
            this["MixinConfigs"] = "${rootProject.property("mod_id")}.mixins.json"
        }
    }

    configureShadowJar(shadowBundle)
    if (!remap) {
        tasks.named<ShadowJar>("shadowJar") {
            archiveFileName.set("${base.archivesName.get()}.jar")
        }
        tasks.jar { archiveClassifier.set("dev") }
        tasks.build { dependsOn(tasks.named("shadowJar")) }
        return
    }
    tasks.named<RemapJarTask>("remapJar") {
        dependsOn(tasks.named<ShadowJar>("shadowJar"))
        asJar {
            inputFile.set(tasks.named<ShadowJar>("shadowJar").get().archiveFile)
            archiveFileName.set("${base.archivesName.get()}.jar")
        }
    }

    tasks.build {
        dependsOn(tasks.named<RemapJarTask>("remapJar"))
    }

}

fun Project.configureNeoForgeModule(versionKey: String, config: VersionConfig) {
    apply(plugin = "xyz.wagyourtail.unimined")

    val shadowBundle: Configuration by configurations.creating
    val remap = !config.minecraftVersion.startsWith("26.")
    if (config.modern) {
        sourceSets.main {
            java.srcDir("../modern/src/main/java")
            resources.srcDir("../modern/src/main/resources")
        }
    }

    unimined.minecraft {
        version(config.minecraftVersion)

        neoForge {
            loader(config.neoForgeVersion!!)
            mixinConfig("${rootProject.property("mod_id")}.mixins.json")
        }

        mappings {
            when (config.mappings.provider) {
                "mcp" -> {
                    searge()
                    mcp("stable", config.mappings.version!!)
                }
                "mojmap" -> {
                    mojmap()
                }
                else -> throw GradleException("Unknown mappings: ${config.mappings}")
            }
        }

        defaultRemapJar = remap
    }

    dependencies {
        implementation(project(":neoforge"))

        implementation(project(":common-$versionKey"))
        shadowBundle(project(":common-$versionKey"))
    }

    val output = if (remap) {
        tasks.named<RemapJarTask>("remapJar").flatMap { it.asJar.archiveFile }
    } else {
        tasks.named<ShadowJar>("shadowJar").flatMap { it.archiveFile }
    }
    publishMods.modrinth("modrinth-neoforge-$versionKey") {
        version = "${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}"
        minecraftVersions.addAll(config.supportedMinecraftVersions)

        from(modrinthOptions)

        file.set(output)
        displayName = "LAN Properties NeoForge ${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}"

        modLoaders.add("neoforge")
    }

    publishMods.curseforge("curseforge-neoforge-$versionKey") {
        version = "${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}"
        minecraftVersions.addAll(config.supportedMinecraftVersions)

        from(curseforgeOptions)

        file.set(output)
        displayName = "LAN Properties NeoForge ${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}"

        modLoaders.add("neoforge")
    }

    configureShadowJar(shadowBundle)
    if (!remap) {
        tasks.named<ShadowJar>("shadowJar") {
            archiveFileName.set("${base.archivesName.get()}.jar")
        }
        tasks.jar { archiveClassifier.set("dev") }
        tasks.build { dependsOn(tasks.named("shadowJar")) }
        return
    }
    tasks.named<RemapJarTask>("remapJar") {
        dependsOn(tasks.named<ShadowJar>("shadowJar"))
        asJar {
            inputFile.set(tasks.named<ShadowJar>("shadowJar").get().archiveFile)
            archiveFileName.set("${base.archivesName.get()}.jar")
        }
    }

    tasks.build {
        dependsOn(tasks.named<RemapJarTask>("remapJar"))
    }

}

fun Project.configureQuiltModule(versionKey: String, config: VersionConfig) {
    apply(plugin = "xyz.wagyourtail.unimined")

    val shadowBundle: Configuration by configurations.creating
    val remap = !config.minecraftVersion.startsWith("26.")
    if (config.modern) {
        sourceSets.main {
            java.srcDir("../modern/src/main/java")
            resources.srcDir("../modern/src/main/resources")
        }
    }

    unimined.minecraft {
        version(config.minecraftVersion)

        if (config.modern) side("client")

        quilt {
            loader(config.quiltVersion!!)
        }

        mappings {
            when (config.mappings.provider) {
                "mcp" -> {
                    searge()
                    mcp("stable", config.mappings.version!!)
                }
                "mojmap" -> {
                    mojmap()
                }
                else -> throw GradleException("Unknown mappings: ${config.mappings}")
            }
        }

        defaultRemapJar = remap
    }

    dependencies {
        implementation(project(":quilt"))

        implementation(project(":common-$versionKey"))
        shadowBundle(project(":common-$versionKey"))
    }

    val output = if (remap) {
        tasks.named<RemapJarTask>("remapJar").flatMap { it.asJar.archiveFile }
    } else {
        tasks.named<ShadowJar>("shadowJar").flatMap { it.archiveFile }
    }
    publishMods.modrinth("modrinth-quilt-$versionKey") {
        version = "${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}"
        minecraftVersions.addAll(config.supportedMinecraftVersions)

        from(modrinthOptions)

        file.set(output)
        displayName = "LAN Properties Quilt ${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}"

        modLoaders.add("quilt")

        if (!config.modern) requires("qsl")
    }

    publishMods.curseforge("curseforge-quilt-$versionKey") {
        version = "${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}"
        minecraftVersions.addAll(config.supportedMinecraftVersions)

        from(curseforgeOptions)

        file.set(output)
        displayName = "LAN Properties Quilt ${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}"

        modLoaders.add("quilt")

        if (!config.modern) requires("qsl")
    }

    configureShadowJar(shadowBundle)
    if (!remap) {
        tasks.named<ShadowJar>("shadowJar") {
            archiveFileName.set("${base.archivesName.get()}.jar")
        }
        tasks.jar { archiveClassifier.set("dev") }
        tasks.build { dependsOn(tasks.named("shadowJar")) }
        return
    }
    tasks.named<RemapJarTask>("remapJar") {
        dependsOn(tasks.named<ShadowJar>("shadowJar"))
        asJar {
            inputFile.set(tasks.named<ShadowJar>("shadowJar").get().archiveFile)
            archiveFileName.set("${base.archivesName.get()}.jar")
        }
    }

    tasks.build {
        dependsOn(tasks.named<RemapJarTask>("remapJar"))
    }

}

fun Project.configureOrnitheModule(versionKey: String, config: VersionConfig) {
    apply(plugin = "xyz.wagyourtail.unimined")

    val shadowBundle: Configuration by configurations.creating

    unimined.minecraft {
        version(config.minecraftVersion)

        ornitheFabric {
            loader(config.ornitheVersion!!)
        }

        mappings {
            when (config.mappings.provider) {
                "mcp" -> {
                    searge()
                    mcp("stable", config.mappings.version!!)
                }
                "mojmap" -> {
                    mojmap()
                }
                else -> throw GradleException("Unknown mappings: ${config.mappings}")
            }
        }

        defaultRemapJar = true
    }

    dependencies {
        implementation(project(":ornithe"))

        implementation(project(":common-$versionKey"))
        shadowBundle(project(":common-$versionKey"))
    }

    publishMods.modrinth("modrinth-ornithe-$versionKey") {
        version = "${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}"
        minecraftVersions.addAll(config.supportedMinecraftVersions)

        from(modrinthOptions)

        val remapJarProvider = provider {
            tasks.named<RemapJarTask>("remapJar")
                .flatMap { it.asJar.archiveFile }
        }.flatMap { it }

        file.set(remapJarProvider)
        displayName = "LAN Properties Ornithe ${modVersion}+${formatSupportedVersions(config.supportedMinecraftVersions)}"

        modLoaders.add("ornithe")

        requires("osl")
    }

    tasks.named<RemapJarTask>("remapJar") {
        dependsOn(tasks.named<ShadowJar>("shadowJar"))
        asJar {
            inputFile.set(tasks.named<ShadowJar>("shadowJar").get().archiveFile)
            archiveFileName.set("${base.archivesName.get()}.jar")
        }
    }

    tasks.build {
        dependsOn(tasks.named<RemapJarTask>("remapJar"))
    }

    configureShadowJar(shadowBundle)
}


fun isLegacyVersion(version: String): Boolean {
    val parts = version.split(".")
    if (parts.size < 2) return false

    val major = parts[0].toIntOrNull() ?: return false
    val minor = parts[1].toIntOrNull() ?: return false

    return major == 1 && minor <= 13
}

fun formatSupportedVersions(versions: List<String>): String {
    if (versions.isEmpty()) return "none"

    if (versions.size == 1) return versions.first()

    return "${versions.first()}-${versions.last()}"
}

fun Project.configureShadowJar(shadowBundle: Configuration) {
    tasks.named<ShadowJar>("shadowJar") {
        configurations = listOf(shadowBundle)
        archiveClassifier = "dev-shadow"

        from("${project.rootDir}/LICENSE") {
            into("")
        }

        relocate("org.tinylog", "dev.xhyrom.lanprops.shadow.tinylog")
        relocate("com.google.gson", "dev.xhyrom.lanprops.shadow.gson")
        relocate("com.google.errorprone", "dev.xhyrom.lanprops.shadow.errorprone")

        mergeServiceFiles()
    }
}

fun getLatestChangelog(): String {
    val lines = rootProject.rootDir.resolve("CHANGELOG.md").readLines()
    val changelogLines = mutableListOf<String>()
    var inSegment = false

    for (line in lines) {
        if (line.startsWith("## ")) {
            if (inSegment) break
            inSegment = true
        }
        if (inSegment) {
            changelogLines += line
        }
    }

    return changelogLines.joinToString("\n").trim()
}

tasks.register("viewLatestChangelog") {
    group = "documentation"
    description = "Print the topmost single version section from the full CHANGELOG.md file."

    doLast {
        println(getLatestChangelog())
    }
}
