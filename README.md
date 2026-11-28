# Echo Blind

A Fabric client-side Minecraft mod for an equippable blindfold and experimental sound-based echolocation.

## Supported environment

- Minecraft Java 1.21.11
- Fabric Loader 0.20.1+
- Fabric API 0.141.6+ for Minecraft 1.21.11
- Java 21
- Mod Menu 17.x (optional)

## Features

- Equippable, non-degrading blindfold in the helmet slot.
- Configurable black-screen overlay.
- Experimental sonar-style sound indicators based on client-side sound events.
- Radar-style view with nearby entity markers and sampled obstacle hints.
- Russian-language Mod Menu configuration with sound, visual and test-mode settings.
- JSON configuration stored at `config/echo-blind.json`.

## Build from source

On Windows, run:

```powershell
.\gradlew.bat clean build
```

The mod JAR is generated at:

```
build/libs/echo-blind-1.0.0.jar
```

Requires JDK 21.

## Install

Copy the generated JAR into the Minecraft instance's `mods` directory. Install Fabric API and (optionally) Mod Menu for the same Minecraft version.

## Give yourself the blindfold

```
/give @s echo_blind:blindfold
```

## Development status and limitations

Echo Blind is an experimental prototype. Its current sonar/radar visualization is a 2D HUD representation, not a physically accurate 3D acoustic simulation. Obstacle detection samples nearby block positions and does not yet model sound reflection, diffraction, material absorption, or full occlusion. Sound capture is client-side and can only process sounds delivered to the client.

Bug reports and test feedback are welcome.
