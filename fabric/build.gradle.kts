plugins {
    id("dev.architectury.loom")
    id("architectury-plugin")
    id("com.gradleup.shadow")
    `maven-publish`
}

val mcVersion: String = stonecutter.current.version
val unobfuscated: Boolean = stonecutter.eval(mcVersion, ">=26.1")
val common: Project = requireNotNull(stonecutter.node.sibling("")?.project) { "No common project for $project" }

fun prop(key: String): String =
    requireNotNull(common.findProperty(key)?.toString()) { "Missing property '$key' for Minecraft $mcVersion" }

val javaVersion: Int = prop("mc.java").toInt()
val extraMods: List<String> = providers.gradleProperty("ipreforged.mods").orNull
    ?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
val prodRun: Boolean = providers.gradleProperty("ipreforged.prod").isPresent

group = "${prop("mod.group")}.fabric"
version = "${prop("mod.version")}+$mcVersion"
base { archivesName.set("${prop("mod.id")}-fabric") }

architectury {
    minecraft = mcVersion
    platformSetupLoomIde()
    fabric()
}

repositories {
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
val prodMods: Configuration = configurations.create("prodMods") {
    isCanBeConsumed = false
    isCanBeResolved = true
    isTransitive = false
}
configurations {
    compileClasspath.get().extendsFrom(commonBundle)
    runtimeClasspath.get().extendsFrom(commonBundle)
    named("developmentFabric").get().extendsFrom(commonBundle)
}

loom {
    silentMojangMappingsLicense()
    runConfigs.all {
        isIdeConfigGenerated = true
        runDir = "../../../run/fabric-$mcVersion"
        vmArg("-Dipreforged.devrun=true")
    }
    if (providers.gradleProperty("ipreforged.devtest").isPresent) {
        val scenario = providers.gradleProperty("ipreforged.devtest").get().ifBlank { "true" }
        runConfigs.named("client") { vmArg("-Dipreforged.devtest=$scenario") }
    }
    if (providers.gradleProperty("ipreforged.sodium").isPresent || extraMods.any { it.startsWith("sodium:") }) {
        runConfigs.named("client") { vmArg("-Dsodium.checks.issue2561=false") }
    }
}

dependencies {
    "minecraft"("com.mojang:minecraft:$mcVersion")
    if (!unobfuscated) {
        "mappings"(loom.layered {
            officialMojangMappings()
            parchment("org.parchmentmc.data:parchment-$mcVersion:${prop("deps.parchment")}@zip")
        })
        "modImplementation"("net.fabricmc:fabric-loader:${prop("deps.fabric_loader")}")
        "modImplementation"("net.fabricmc.fabric-api:fabric-api:${prop("deps.fabric_api")}")
        commonBundle(project(common.path, "namedElements")) { isTransitive = false }
    } else {
        "implementation"("net.fabricmc:fabric-loader:${prop("deps.fabric_loader")}")
        "implementation"("net.fabricmc.fabric-api:fabric-api:${prop("deps.fabric_api")}")
        commonBundle(project(common.path)) { isTransitive = false }
    }
    shadowBundle(project(common.path, "transformProductionFabric")) { isTransitive = false }
    val nightlib = "net.night:NightLib-fabric-$mcVersion:${prop("deps.nightlib")}"
    if (!unobfuscated) "modImplementation"(nightlib) else "implementation"(nightlib)
    if (providers.gradleProperty("ipreforged.sodium").isPresent) {
        val sodium = "maven.modrinth:sodium:${prop("deps.sodium_fabric")}"
        if (!unobfuscated) "modLocalRuntime"(sodium) else "localRuntime"(sodium)
    }
    for (mod in extraMods) {
        when {
            prodRun -> prodMods("maven.modrinth:$mod")
            !unobfuscated -> "modLocalRuntime"("maven.modrinth:$mod")
            else -> "localRuntime"("maven.modrinth:$mod")
        }
    }
    prodMods(nightlib)
    prodMods("net.fabricmc.fabric-api:fabric-api:${prop("deps.fabric_api")}")
}

if (!unobfuscated) {
    tasks.register<net.fabricmc.loom.task.prod.ClientProductionRunTask>("prodClient") {
        doNotTrackState("runs the game")
        mods.from(tasks.named("remapJar"))
        mods.from(prodMods)
        runDir.set(rootProject.layout.projectDirectory.dir("run/prod-fabric-$mcVersion"))
        jvmArgs.add("-Dipreforged.devrun=true")
        jvmArgs.add("-Dsodium.checks.issue2561=false")
        providers.gradleProperty("ipreforged.devtest").orNull?.let { jvmArgs.add("-Dipreforged.devtest=${it.ifBlank { "true" }}") }
    }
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
        "id" to prop("mod.id"),
        "name" to prop("mod.name"),
        "version" to project.version.toString(),
        "description" to prop("mod.description"),
        "license" to prop("mod.license"),
        "authors" to prop("mod.authors"),
        "nightlib" to prop("deps.nightlib"),
        "minecraft" to prop("mod.mc_dep_fabric"),
        "java" to javaVersion.toString(),
    )
    inputs.properties(expansions)
    filesMatching("fabric.mod.json") { expand(expansions) }
}

tasks.shadowJar {
    configurations = listOf(shadowBundle)
    exclude("architectury.common.json")
}

if (!unobfuscated) {
    tasks.jar { archiveClassifier.set("dev") }
    tasks.shadowJar { archiveClassifier.set("dev-shadow") }
    tasks.named<net.fabricmc.loom.task.RemapJarTask>("remapJar") {
        inputFile.set(tasks.shadowJar.flatMap { it.archiveFile })
        dependsOn(tasks.shadowJar)
        archiveClassifier.set(null as String?)
    }
} else {
    tasks.jar { archiveClassifier.set("raw") }
    tasks.shadowJar { archiveClassifier.set(null as String?) }
    tasks.assemble { dependsOn(tasks.shadowJar) }
}

publishing {
    publications {
        create<MavenPublication>("mod") {
            groupId = "net.night"
            artifactId = "${prop("mod.id")}-fabric-$mcVersion"
            version = prop("mod.version")
            artifact(if (unobfuscated) tasks.named("shadowJar") else tasks.named("remapJar"))
            artifact(tasks.named("sourcesJar")) { classifier = "sources" }
            pom.withXml {
                val nightlib = asNode().appendNode("dependencies").appendNode("dependency")
                nightlib.appendNode("groupId", "net.night")
                nightlib.appendNode("artifactId", "NightLib-fabric-$mcVersion")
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
