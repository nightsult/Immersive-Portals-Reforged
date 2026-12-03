plugins {
    id("dev.architectury.loom")
    id("architectury-plugin")
    id("com.gradleup.shadow")
    `maven-publish`
}

val mcVersion: String = stonecutter.current.version
val common: Project = requireNotNull(stonecutter.node.sibling("")?.project) { "No common project for $project" }

fun prop(key: String): String =
    requireNotNull(common.findProperty(key)?.toString()) { "Missing property '$key' for Minecraft $mcVersion" }

val javaVersion: Int = prop("mc.java").toInt()
val modId = prop("mod.id")
val extraMods: List<String> = providers.gradleProperty("ipreforged.mods").orNull
    ?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
val extraModFiles: List<String> = providers.gradleProperty("ipreforged.modfiles").orNull
    ?.split(';')?.filter { it.isNotBlank() }.orEmpty()
val extraLibFiles: List<String> = providers.gradleProperty("ipreforged.libfiles").orNull
    ?.split(';')?.filter { it.isNotBlank() }.orEmpty()

group = "${prop("mod.group")}.forge"
version = "${prop("mod.version")}+$mcVersion"
base { archivesName.set("$modId-forge") }

architectury {
    minecraft = mcVersion
    platformSetupLoomIde()
    forge()
}

repositories {
    maven("https://maven.minecraftforge.net/") { name = "MinecraftForge" }
    maven("https://maven.parchmentmc.org") { name = "ParchmentMC" }
    maven("https://nightsult.github.io/NightLib/maven") { name = "NightLib" }
    maven("https://maven.architectury.dev") { name = "Architectury" }
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") { name = "Modrinth" } }
        filter { includeGroup("maven.modrinth") }
    }
}

val commonBundle: Configuration = configurations.create("commonBundle") {
    isCanBeConsumed = false
    isCanBeResolved = true
}
val shadowBundle: Configuration = configurations.create("shadowBundle") {
    isCanBeConsumed = false
    isCanBeResolved = true
}
configurations {
    compileClasspath.get().extendsFrom(commonBundle)
    runtimeClasspath.get().extendsFrom(commonBundle)
    named("developmentForge").get().extendsFrom(commonBundle)
}

loom {
    silentMojangMappingsLicense()
    forge {
        mixinConfig("$modId.mixins.json")
    }
    runConfigs.all {
        isIdeConfigGenerated = true
        runDir = "../../../run/forge-$mcVersion"
        vmArg("-Dipreforged.devrun=true")
    }
    if (providers.gradleProperty("ipreforged.devtest").isPresent) {
        val scenario = providers.gradleProperty("ipreforged.devtest").get().ifBlank { "true" }
        runConfigs.named("client") { vmArg("-Dipreforged.devtest=$scenario") }
    }
}

dependencies {
    "minecraft"("com.mojang:minecraft:$mcVersion")
    "mappings"(loom.layered {
        officialMojangMappings()
        parchment("org.parchmentmc.data:parchment-$mcVersion:${prop("deps.parchment")}@zip")
    })
    "forge"("net.minecraftforge:forge:$mcVersion-${prop("deps.forge")}")
    "io.github.llamalad7:mixinextras-forge:${prop("deps.mixinextras")}".let {
        "implementation"(it)
        "include"(it)
    }
    commonBundle(project(common.path, "namedElements")) { isTransitive = false }
    shadowBundle(project(common.path, "transformProductionForge")) { isTransitive = false }
    "modImplementation"("net.night:NightLib-forge-$mcVersion:${prop("deps.nightlib")}")
    for (mod in extraMods) "modLocalRuntime"("maven.modrinth:$mod")
    for (file in extraModFiles) "modLocalRuntime"(files(file))
    for (file in extraLibFiles) "forgeRuntimeLibrary"(files(file))
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(javaVersion))
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(javaVersion)
    options.encoding = "UTF-8"
}

tasks.processResources {
    val expansions = mapOf(
        "id" to modId,
        "name" to prop("mod.name"),
        "version" to project.version.toString(),
        "description" to prop("mod.description"),
        "license" to prop("mod.license"),
        "authors" to prop("mod.authors"),
        "nightlib" to prop("deps.nightlib"),
        "minecraft" to prop("mod.mc_dep_forgelike"),
    )
    inputs.properties(expansions)
    filesMatching(listOf("META-INF/mods.toml", "pack.mcmeta")) { expand(expansions) }
}

tasks.jar { archiveClassifier.set("dev") }
tasks.shadowJar {
    configurations = listOf(shadowBundle)
    archiveClassifier.set("dev-shadow")
    exclude("fabric.mod.json", "architectury.common.json")
}
tasks.named<net.fabricmc.loom.task.RemapJarTask>("remapJar") {
    inputFile.set(tasks.shadowJar.flatMap { it.archiveFile })
    dependsOn(tasks.shadowJar)
    archiveClassifier.set(null as String?)
}

publishing {
    publications {
        create<MavenPublication>("mod") {
            groupId = "net.night"
            artifactId = "${prop("mod.id")}-forge-$mcVersion"
            version = prop("mod.version")
            artifact(tasks.named("remapJar"))
            artifact(tasks.named("sourcesJar")) { classifier = "sources" }
            pom.withXml {
                val nightlib = asNode().appendNode("dependencies").appendNode("dependency")
                nightlib.appendNode("groupId", "net.night")
                nightlib.appendNode("artifactId", "NightLib-forge-$mcVersion")
                nightlib.appendNode("version", prop("deps.nightlib"))
                nightlib.appendNode("scope", "runtime")
            }
        }
    }
    repositories {
        maven {
            name = "pages"
            url = uri(rootProject.file("../Immersive-Portals-Reforged-pages/maven"))
        }
    }
}
