<h1 align="center">
  <img src="https://raw.githubusercontent.com/elistrrdev/Com/main/assets/logo.png" width="120" alt=""><br>
  Com-Optimizer
</h1>

<p align="center">
  More FPS, more video settings and more resource pack features for Minecraft 1.7.10 and 1.8.9.<br>
  Part of <a href="https://github.com/elistrrdev/Com">Com Client</a>.
</p>

<p align="center">
  <a href="https://github.com/elistrrdev/Com-Optimizer/releases/latest"><img src="https://img.shields.io/github/v/release/elistrrdev/Com-Optimizer?label=version&labelColor=1c1c1e&color=759ee5" alt="Latest version"></a>
  <img src="https://img.shields.io/badge/Minecraft-1.7.10%20%7C%201.8.9-759ee5?labelColor=1c1c1e" alt="Minecraft 1.7.10 and 1.8.9">
  <img src="https://img.shields.io/badge/made%20with-Java-759ee5?labelColor=1c1c1e" alt="Made with Java">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-free%20to%20use%2C%20unmodified-759ee5?labelColor=1c1c1e" alt="License: free to use, unmodified releases only"></a>
</p>

<p align="center">
  <a href="https://github.com/elistrrdev/Com-Optimizer/releases/latest"><b>Download</b></a> · <a href="https://github.com/elistrrdev/Com-Optimizer/releases">All versions</a> · <a href="https://discord.gg/8wnFXB8RpC">Discord</a>
</p>

<p align="center">
  <b>NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.</b>
</p>

## What's inside

- **Performance** - Entity Culling (nothing behind walls is drawn), faster text, chunks drawn in groups and loaded with more threads (`1.8.9`), Fast Render, HUD Caching, Lazy Chunk Loading, chunk updates and FPS limits for menus and unfocused windows.
- **Video settings** - fog, clouds, sky, trees, animations, particles, mipmaps, anisotropic filtering, Dynamic Lights and more.
- **Resource packs** - Connected Textures, Custom Sky, Custom Colors, Custom Items, Custom GUIs, Random Entities, Emissive Textures, Natural Textures, Better Grass and Better Snow.

Shaders and Custom Entity Models are not supported yet.

## How to use it

With [Com Client](https://github.com/elistrrdev/Com) there is nothing to do, it downloads and updates Com-Optimizer on its own. You find everything in the video settings of the game. HUD Caching, Lazy Chunk Loading and the FPS limits are in the settings of the mods menu.

## Use it in your own project

You can use Com-Optimizer for free in your own client, launcher, mod or modpack, if you:

- use a jar from the [releases](https://github.com/elistrrdev/Com-Optimizer/releases) and do not change it. The latest one is recommended. The source code and own builds are not allowed.
- credit Com-Optimizer with a link to this repo and keep all notices in the jar.
- do not charge money for it and do not say that you made it.

It needs LaunchWrapper. Forge and other mod loaders are not supported. Add the jar to the classpath and start the game with one of these:

| Minecraft | Launch argument |
|---|---|
| 1.8.9 | `--tweakClass dev.elistrr.optimizer.tweak.v1_8_9.OptimizerTweaker` |
| 1.7.10 | `--tweakClass dev.elistrr.optimizer.tweak.v1_7_10.OptimizerTweaker` |

This is only a summary, the [license](LICENSE) is what counts.

## License

The code is public so anyone can see how Com-Optimizer works, but it is not open source. All rights are reserved.

Com-Optimizer is not affiliated with, endorsed by or connected to Mojang Studios or Microsoft.

<sub>Copyright (c) 2026 elistrrdev. All rights reserved.</sub>