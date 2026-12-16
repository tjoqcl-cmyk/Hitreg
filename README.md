# HitReg Priority — Minecraft 1.8.9 Forge mod

Client-side Forge mod that gives outbound **attack** packets (`C02PacketUseEntity` with `Action.ATTACK`) an immediate `flush()` on the game's Netty channel and ensures `TCP_NODELAY` is enabled.

## What it does

- Forces `TCP_NODELAY` on the server connection (Nagle's algorithm off).
- Adds a Netty outbound handler that flushes ATTACK packets immediately.
- Optional attack logging for diagnostics.

## What it does **not** do

- It does **not** increase reach.
- It does **not** enlarge hitboxes.
- It does **not** bypass line-of-sight or cooldown checks.
- It does **not** make a multiplayer server accept hits it would otherwise reject.

Minecraft multiplayer hit registration is server-authoritative. On a clean 1.8.9 client, vanilla already calls `writeAndFlush()` for every packet, so this mod is normally a **no-op**. It can only help if another mod buffers outbound packets. It cannot fix high ping, packet loss, or server-side latency.

Use only on servers that allow client mods. Some servers scan for or block network-modifying mods.

## Requirements

- **Java Development Kit 8** (JDK 8). ForgeGradle 2.1 and Gradle 2.14 do not work reliably on newer JDKs.
- Gradle 2.14 wrapper files (`gradlew`, `gradlew.bat`, and `gradle/wrapper/gradle-wrapper.jar`).
  - This source tree includes `gradle/wrapper/gradle-wrapper.properties` only.
  - Copy the wrapper files from the official Forge 1.8.9 MDK, or download `gradle-wrapper.jar` for Gradle 2.14.

This project was not compiled here because the build environment currently has no Java installed.

## Build

From the project folder:

```bat
gradlew setupDecompWorkspace
gradlew build
```

The built jar will be in:

```text
build\libs\hitregpriority-1.0.0.jar
```

Copy that jar into your Forge 1.8.9 client's `mods` folder.

## Config

After the first run, edit:

```text
config\hitregpriority.cfg
```

Options:

- `enabled` — master switch.
- `immediateFlush` — flush ATTACK packets immediately.
- `logAttacks` — log each ATTACK packet to `logs\latest.log`.
- `tcpNoDelay` — set `TCP_NODELAY` on the connection.

## Project layout

```text
build.gradle
gradle/wrapper/gradle-wrapper.properties
src/main/java/com/example/hitreg/HitRegPriorityMod.java
src/main/java/com/example/hitreg/NetworkUtils.java
src/main/java/com/example/hitreg/AttackPacketPrioritizer.java
src/main/resources/mcmod.info
```
