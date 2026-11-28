# Nuclear TNT

Client-side Fabric mod for **Minecraft Java 26.3**. When a TNT block explodes it plays a huge 3D
mushroom-cloud nuke built entirely out of particles. Nothing is needed on the server, so it works
on any server (vanilla, Realms, Paper, ...).

## Settings (Mod Menu -> Nuclear TNT -> config button)

* **General** - on/off, model, scale, duration, particle density, render distance, nuke limits, preview distance
* **Shape** - cap width/thickness, stem length/width, lumpiness, underside flatness, height offset, condensation ring, ground fire, shockwave ring, smoke
* **Textures** - particle sprite for each layer (cap, stem, ground fire, shockwave, ring, smoke, flash), particle size, extra flames, flash sparks
* **Colors** - palettes, RGB for fire and smoke, fire-to-ash cooling
* **Animation** - spin, rotation, random rotation, tilt + direction, rise speed, cap roll, stem twist, shockwave speed
* **Preview Nuke** button spawns a nuke in front of you so you can tune things without blowing up TNT.

Models: Classic Mushroom, Ringed Mushroom, Airburst Fireball, Surface Dome, Tall Pillar.

Config file: `config/nuclear_tnt.json`.

## How it works

Primed TNT counts its fuse down on the client too. When a TNT entity disappears with its fuse
at 0-1, the mod starts a local effect that spawns vanilla particles every tick. The vanilla
explosion sound and small vanilla blast particles still play, and the mod does not change blocks,
damage, or anything the server does.

"Textures" are the vanilla particle sprites (flame, smoke, cloud, lava, end rod, ...) or
"Colored Dust", which uses the fire/smoke colors from the Colors tab. A resource pack that
retextures those particles will also retexture the nuke.

## Building

GitHub: push this repo, the workflow in `.github/workflows/main.yml` builds it, and the jar is in
the run's **Artifacts** (`nuclear-tnt-jar`). Use the jar that does not end in `-sources`.

Locally: Java 25 and Gradle 9.6 (`gradle build`). Jar ends up in `build/libs/`.

Versions are in `gradle.properties` (Minecraft 26.3, Fabric Loader 0.19.5, Fabric API 0.161.0+26.3,
Mod Menu 21.0.0-beta.1). If a dependency fails to resolve, check the current version at
fabricmc.net/develop and maven.terraformersmc.com and edit that file.

## Install

Put the jar in `.minecraft/mods` together with Fabric API. Mod Menu is optional but needed to open the settings screen.
