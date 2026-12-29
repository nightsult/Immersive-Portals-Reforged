plugins {
    id("dev.architectury.loom")
    id("architectury-plugin")
    `maven-publish`
}

val mcVersion: String = stonecutter.current.version
val unobfuscated: Boolean = stonecutter.eval(mcVersion, ">=26.1")
val javaVersion: Int = prop("mc.java").toInt()

fun prop(key: String): String =
    requireNotNull(findProperty(key)?.toString()) { "Missing property '$key' for Minecraft $mcVersion" }

group = "${prop("mod.group")}.common"
version = "${prop("mod.version")}+$mcVersion"
base { archivesName.set("${prop("mod.id")}-common") }

architectury {
    minecraft = mcVersion
    common(prop("mod.platforms").split(',').map { it.trim() })
}

repositories {
    maven("https://maven.parchmentmc.org") { name = "ParchmentMC" }
    maven("https://nightsult.github.io/NightLib/maven") { name = "NightLib" }
}

loom {
    silentMojangMappingsLicense()
}

dependencies {
    "minecraft"("com.mojang:minecraft:$mcVersion")
    if (!unobfuscated) {
        "mappings"(loom.layered {
            officialMojangMappings()
            parchment("org.parchmentmc.data:parchment-$mcVersion:${prop("deps.parchment")}@zip")
        })
        "modCompileOnly"("net.fabricmc:fabric-loader:${prop("deps.fabric_loader")}")
    } else {
        "compileOnly"("net.fabricmc:fabric-loader:${prop("deps.fabric_loader")}")
    }
    "compileOnly"("io.github.llamalad7:mixinextras-common:${prop("deps.mixinextras")}")
    "annotationProcessor"("io.github.llamalad7:mixinextras-common:${prop("deps.mixinextras")}")
    val nightlib = "net.night:NightLib-common-$mcVersion:${prop("deps.nightlib")}"
    if (!unobfuscated) "modCompileOnly"(nightlib) { isTransitive = false } else "compileOnly"(nightlib) { isTransitive = false }
}

// The API reports the version of the mod: ReforgedApi.VERSION comes from mod.version.
val generateVersion = tasks.register("generateVersion") {
    val modVersion = prop("mod.version")
    val output = layout.buildDirectory.dir("generated/version")
    inputs.property("version", modVersion)
    outputs.dir(output)
    doLast {
        val file = output.get().file("net/night/ipreforged/impl/BuildVersion.java").asFile
        file.parentFile.mkdirs()
        file.writeText("""
            package net.night.ipreforged.impl;

            /** Written by the build from mod.version. */
            public final class BuildVersion {

                public static final String VERSION = "$modVersion";

                private BuildVersion() {
                }
            }
        """.trimIndent() + "\n")
    }
}

sourceSets.main {
    java.srcDir(rootProject.file("core/src/main/java"))
    java.srcDir(generateVersion)
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(javaVersion))
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(javaVersion)
    options.encoding = "UTF-8"
    // Classes that copy ReforgedApi.VERSION are missed by incremental compilation when the version changes.
    options.isIncremental = false
}

tasks.processResources {
    val expansions = mapOf(
        "id" to prop("mod.id"),
        "java" to "JAVA_$javaVersion",
    )
    inputs.properties(expansions)
    filesMatching("*.mixins.json") { expand(expansions) }
    // Since 1.21.2 a recipe names an ingredient by its id alone.
    val plainIngredients = stonecutter.eval(mcVersion, ">=1.21.2")
    val ingredients = listOf("obsidian", "ender_pearl").associateWith {
        if (plainIngredients) "\"minecraft:$it\"" else "{\"item\": \"minecraft:$it\"}"
    }
    inputs.properties(ingredients)
    filesMatching("data/ipreforged/recipe/*.json") { expand(ingredients) }
}

publishing {
    publications {
        create<MavenPublication>("mod") {
            groupId = "net.night"
            artifactId = "${prop("mod.id")}-common-$mcVersion"
            version = prop("mod.version")
            from(components["java"])
        }
    }
    repositories {
        maven {
            name = "pages"
            url = uri(rootProject.file("../Immersive-Portals-Reforged-pages/maven"))
        }
    }
}
