# Immersive Portals Reforged

See-through portals with seamless travel between dimensions, for Fabric, NeoForge and Forge.

Inspired by [Immersive Portals](https://github.com/iPortalTeam/ImmersivePortalsMod) by qouteall, written from scratch.

## Features

- Portals you can see through: the other dimension is rendered inside the portal.
- Seamless travel: walk through a portal without a loading screen.
- Nether portals of any shape: a lit obsidian frame becomes an immersive portal.
- Portals of other mods: a Twilight Forest, Aether, Undergarden, Eternal Starlight or DivineRPG portal, among others, becomes
  see-through when it is lit.
- The Portal Helper block: a frame that opens a portal to any dimension, modded ones included.
- Facades from Cable Facades show through portals.
- `/ipr make` creates portals by command.
- `/ipr convert` makes a portal that already stands see-through; `/ipr portals add` teaches the mod the
  portals of another mod.
- An API for other mods: create portals, listen to teleports, call methods on the other side of the connection.

## Versions

| Minecraft | Loaders          |
|-----------|------------------|
| 1.20.1    | Fabric, Forge    |
| 1.21.1    | Fabric, NeoForge |
| 26.1.2    | Fabric, NeoForge |
| 26.3      | Fabric, NeoForge |

Requires [NightLib](https://github.com/nightsult/NightLib) 1.4.0 or newer. On Fabric, also [Fabric API](https://modrinth.com/mod/fabric-api).

## Using the API

```kotlin
repositories {
    maven("https://nightsult.github.io/Immersive-Portals-Reforged/maven")
    maven("https://nightsult.github.io/NightLib/maven")
}

dependencies {
    modImplementation("net.night:ipreforged-fabric-1.21.1:0.3.0-alpha.2")
}
```

The other artifacts follow the same pattern: `ipreforged-neoforge-<minecraft>`, `ipreforged-forge-1.20.1`, and
`ipreforged-common-<minecraft>` for the common module of an Architectury project. On 26.x use `implementation`
instead of `modImplementation`.

Documentation: https://nighttie.dev/ipr/

## Building

Gradle runs on JDK 25 (JDK 17 and 21 are downloaded for the older versions).

```sh
./gradlew build
```

The jars end up in `<loader>/versions/<minecraft>/build/libs/`.

## Support

Discord: https://discord.com/invite/Uwv9cvFArS

## License

Apache License 2.0, see [LICENSE](LICENSE) and [NOTICE](NOTICE).
