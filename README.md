# In-Game Browser

A client-only browser overlay for Minecraft. Press a key while you are playing and a Chromium window opens over the world. Type an address or a search, watch a page, then move and resize the window. The layout is saved with the instance.

The same overlay is built for Fabric and NeoForge on **26.3**, and for both Fabric and NeoForge on **1.20.1**. The 1.20.1 projects are `fabric-1.20.1` and `neoforge-1.20.1`. They do not replace the 26.3 `fabric` and `neoforge` projects.

Mod id: `ingame-browser`

## Requirements

### Minecraft 26.3

- Minecraft Java Edition **26.3**
- Java **25**

Fabric:

- Fabric Loader **0.20.1**
- Fabric API **0.166.2+26.3**
- [MCEF Modern](https://modrinth.com/mod/mcef-modern) **0.3.3+mc26.3.jcef146.0.10**

NeoForge:

- NeoForge **26.3.0.115** (the 26.3 MDK version)
- [Rinku](https://modrinth.com/mod/rinku) **3.0.5** for NeoForge 26.3 (`rinku_neoforge_3.0.5_MC_26.3.jar`)

MCEF Modern is Fabric-only. Rinku 3.0.5 is the NeoForge 26.3 Chromium library. Install the one that matches the loader. Neither browser library is inside this mod, and Chromium is not in this repository.

Do not install Rinku and MCEF Modern in the same instance. They both embed Chromium and conflict.

### Minecraft 1.20.1

- Minecraft Java Edition **1.20.1**
- Java **17**

Fabric:

- Fabric Loader **0.19.3** or newer. The jar declares `>=0.19.3`. The build still compiles against 0.20.1, which was the latest stable loader when this target was added. The mod only calls `FabricLoader.getConfigDir()`, which 0.19.3 already provides.
- Fabric API **0.92.12+1.20.1** (Modrinth version id `rvI2dfzR`, file `fabric-api-0.92.12+1.20.1.jar`)
- [MCEF](https://modrinth.com/mod/mcef) **2.1.6-1.20.1** Fabric, file `mcef-fabric-2.1.6-1.20.1.jar` (Modrinth version id `klnKzTHB`, published 2024-10-20). This is a different file from the Forge jar.

NeoForge:

- NeoForge **1.20.1-47.1.106** (`net.neoforged:forge:1.20.1-47.1.106`, the last 1.20.1 build on maven.neoforged.net; userdev and installer both returned HTTP 200, maven lastUpdated 2024-05-28). NeoForge's own docs recommend Forge for 1.20.1 because this line is frozen. This port is NeoForge anyway.
- [MCEF](https://modrinth.com/mod/mcef) **2.1.6-1.20.1**, file `mcef-forge-2.1.6-1.20.1.jar` (Modrinth version id `x91l6OKB`). CinemaMod tags that file as Forge. It was built from MCEF's 1.20.1 `neoforge` project against `net.neoforged:forge`, and NeoForge 1.20.1 still registers itself as mod id `forge`, which is the dependency that jar declares (`[47.0.1,)`).

MCEF Modern has no 1.20.1 build. Rinku **3.0.4** has 1.20.1 Forge and Fabric files and no NeoForge 1.20.1 file, and it is not a dependency of either 1.20.1 jar. Do not install Rinku and MCEF in the same instance.

## Install

### 26.3 Fabric

1. Install Fabric Loader 0.20.1 on a Minecraft 26.3 instance.
2. Put Fabric API `0.166.2+26.3`, MCEF Modern `0.3.3+mc26.3.jcef146.0.10`, and `ingame-browser-fabric-1.0.0.jar` in `mods`.
3. Launch once with a network connection. MCEF downloads Chromium into `config/mcef-modern/`.

### 26.3 NeoForge

1. Install NeoForge 26.3.0.115 on a Minecraft 26.3 instance.
2. Put Rinku `3.0.5` for NeoForge 26.3 and `ingame-browser-neoforge-1.0.0.jar` in `mods`.
3. Launch once with a network connection. Rinku downloads its JCEF runtime into `rinku-libraries/`.

### 1.20.1 Fabric

1. Install Fabric Loader 0.19.3 or newer on a Minecraft 1.20.1 instance. Run it with Java 17.
2. Put Fabric API `0.92.12+1.20.1`, `mcef-fabric-2.1.6-1.20.1.jar`, and `ingame-browser-fabric-1.20.1-1.1.0.jar` in the instance `mods` folder.
3. Launch once with a network connection. MCEF downloads Chromium into `mods/mcef-libraries/`. This mod's layout file is `config/ingame-browser.json`.

Version 1.1.0 of this Fabric jar follows the keys assigned in Controls for open, close, the game/page switch, and layout, including after those keys are rebound. The window chrome has a tab bar (hidden with Bare, restored with F7). New, close, and click-to-switch keep at least one tab and stop at 8. The open URLs and the active tab are stored in `config/ingame-browser.json` as `tabs` and `activeTab`.

### 1.20.1 NeoForge

1. Install NeoForge 1.20.1-47.1.106 on a Minecraft 1.20.1 instance. The installer is `forge-1.20.1-47.1.106-installer.jar` from maven.neoforged.net. Run the instance with Java 17.
2. Put `mcef-forge-2.1.6-1.20.1.jar` and `ingame-browser-neoforge-1.20.1-1.0.0.jar` in the instance `mods` folder.
3. Launch once with a network connection. MCEF downloads Chromium into `mods/mcef-libraries/`. Its settings file is `config/mcef/mcef.properties`. This mod's layout file is `config/ingame-browser.json`.

## Default keys

Change them in **Options → Controls → Key Binds → In-Game Browser**.

| Key | Action |
| --- | --- |
| F8 | Show or hide the browser. Opens in game control. |
| F6 | Switch between page control and game control. |
| F7 | Layout mode. Also brings a hidden frame back. |

F8 opens the window in **game control**: the page stays on screen and you keep looking, moving, and using items. F6 (or **Game** on the chrome) gives the mouse and keyboard to the page. F6 again gives them back to the game without hiding the window. F8 still closes it from either mode.

These keys still work while the frame is hidden.

## Using the window

The bar across the top is the browser chrome:

- **Address field.** A full URL (`https://…` or `http://…`), a host (`youtube.com/feed`, `localhost:8080`), or words (`elytra guide`). Enter loads it. Words, and anything that is not an http(s) address, become a Google search. `javascript:` and `file:` are not loaded.
- **Back**, **Fwd**, **Reload**.
- **Layout** / **Done**. Layout mode is for moving the window, not for clicking the page.
- **Page** / **Game**. **Page** is the watch-only label. **Game**, shown while you are controlling the page, returns you to play without closing the window. F6 does the same thing.
- **Bare** hides the frame so only the page remains. F7 shows the frame again and enters layout mode. The hidden state is saved as `chromeHidden`.
- The bar under the buttons is opacity, saved as `opacity`. The left end is fully transparent and the right end is fully opaque. It fades the page and the frame, not the game. The bar itself stays visible enough to drag back.
- **Close**. Same result as F8.

In page control, click the address field and type. Enter loads it. Click the page to type there. Escape leaves the address field. In layout mode, Escape leaves layout mode. While the page is focused, Escape is delivered to the page.

Game control does not open a menu. The world is not paused in either mode.

## Layout

Press F7 or **Layout**. Drag anywhere on the window that is not a button to move it. Drag the copper square in the bottom-right corner to resize it. **Done**, F7, or Escape leaves layout mode.

The rectangle is stored as fractions of the GUI screen in `config/ingame-browser.json`, along with `opacity` and `chromeHidden`. With the frame hidden, the smallest window is 160×96 GUI pixels. With the frame visible it stays at least 320×148 so the buttons and address field still fit.

The page is drawn at the framebuffer size of that rectangle, so a compact window stays a compact page. Programmatic URL updates put the cursor back at the start of the address field, so `https://` is not scrolled out of view.

## Build

Java 25 is required for the 26.3 projects. From the repository root:

```bash
./gradlew test build
```

That runs the shared unit tests and builds both 26.3 jars:

- `fabric/build/libs/ingame-browser-fabric-1.0.0.jar`
- `neoforge/build/libs/ingame-browser-neoforge-1.0.0.jar`

`./gradlew runClient` is not a root task. Use `:fabric:runClient` or `:neoforge:runClient` on a machine that can open a game window.

The 1.20.1 port is a separate Gradle build so it can stay on Java 17 and NeoGradle 7.0.163. The root build pins NeoGradle userdev 7.1.39, and one build cannot apply two versions of that plugin. From `neoforge-1.20.1`, with `JAVA_HOME` pointing at a Java 17 JDK:

```bash
./gradlew test build
```

The NeoForge installable jar is `neoforge-1.20.1/build/libs/ingame-browser-neoforge-1.20.1-1.0.0.jar`. Put that file in `mods`. NeoForge 1.20.1 runs SRG member names, so `build` remaps the compiled jar onto those names. `ingame-browser-neoforge-1.20.1-1.0.0-dev.jar` is the Mojmap compile output and is not installed. Compilation uses the Mojmap artifact `com.cinemamod:mcef-neoforge:2.1.6-1.20.1`. The running game needs the reobfuscated Modrinth file `mcef-forge-2.1.6-1.20.1.jar` next to this mod. MCEF is not packed inside the mod jar.

The Fabric 1.20.1 port is also its own Gradle build. Loom 1.19.4 is Java 25 bytecode, so this target uses Loom 1.10.5, the newest release whose plugin classes are Java 17. From `fabric-1.20.1`, with `JAVA_HOME` pointing at a Java 17 JDK:

```bash
./gradlew test build
```

The installable jar is `fabric-1.20.1/build/libs/ingame-browser-fabric-1.20.1-1.1.0.jar` (Loom's remapped intermediary jar). Do not install a `-dev` or `-sources` jar. Compilation uses official Mojmap and `modCompileOnly` of `com.cinemamod:mcef-fabric:2.1.6-1.20.1`, which Loom remaps from intermediary for the compiler. The running game needs `mcef-fabric-2.1.6-1.20.1.jar`, not the Forge file and not Rinku. MCEF is not packed inside the mod jar.

The shared tests do not launch Minecraft. They check config load/save (including opacity 0 and a hidden frame), layout clamping, the two minimum sizes, framebuffer scale, which mode receives typing, the Windows set-1 scan codes used for non-character keys, and that both language files carry the same keys the key binds register.

## Toolchain

Official Mojang names. Yarn is not used. Minecraft 26.1 and newer ships unobfuscated.

| Piece | Version |
| --- | --- |
| Minecraft | 26.3 |
| Java | 25 |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.166.2+26.3 |
| Loom | 1.19.4 |
| NeoForge | 26.3.0.115 |
| NeoGradle | 7.1.39 |
| Gradle | 9.8.2 |
| MCEF Modern (Fabric) | 0.3.3+mc26.3.jcef146.0.10 |
| Rinku (NeoForge) | 3.0.5 for Minecraft 26.3 |

The 1.20.1 NeoForge target, verified 2026-11-26:

| Piece | Version |
| --- | --- |
| Minecraft | 1.20.1 |
| Java | 17 |
| NeoForge | 1.20.1-47.1.106 (`net.neoforged:forge`, runtime mod id `forge`, version `47.1.106`) |
| NeoGradle userdev | 7.0.163 |
| Gradle | 8.8 (its own wrapper under `neoforge-1.20.1`) |
| MCEF | 2.1.6-1.20.1, player file `mcef-forge-2.1.6-1.20.1.jar` |

The 1.20.1 Fabric target is version 1.1.0. The published loader floor is 0.19.3 so an existing 0.19.3 pack can load the jar.

| Piece | Version |
| --- | --- |
| Minecraft | 1.20.1 |
| Java | 17 |
| Fabric Loader | 0.19.3 or newer at runtime (`fabric.mod.json`); the Gradle compile classpath is still 0.20.1 |
| Fabric API | 0.92.12+1.20.1 |
| Loom | 1.10.5 (Java 17; Loom 1.19.4 is Java 25) |
| Gradle | 8.12.1 (its own wrapper under `fabric-1.20.1`; Loom 1.10.5 requires 8.12+) |
| MCEF | 2.1.6-1.20.1, player file `mcef-fabric-2.1.6-1.20.1.jar` |

Fabric's 26.3 example pins Loom `1.19-SNAPSHOT`. `1.19.4` is the published stable release used for 26.3. NeoForge and NeoGradle versions for 26.3 are the ones in `NeoForgeMDKs/MDK-26.3-NeoGradle`. Rinku `3.0.5-26.3-neoforge` is the published Modrinth release for Minecraft 26.3; MCEF Modern has no NeoForge build for 26.3 and no 1.20.1 build. The 1.20.1 ports use CinemaMod MCEF 2.1.6. Rinku 3.0.4 publishes Forge and Fabric files for 1.20.1 and no NeoForge file, and neither 1.20.1 jar depends on it.

Shared code (layout, config, opacity, keys, addresses) lives in `common`. `fabric` and `neoforge` are the 26.3 loader projects. `fabric-1.20.1` and `neoforge-1.20.1` each compile that same common source with Java 17. The shared classes are packed into each mod jar. The browser libraries are not.

## Keyboard

Minecraft 26.3 reads the keyboard through SDL3.

On Fabric, letters arrive as SDL text. MCEF's key-down event leaves Java's `KeyEvent.scancode` at 0, and JCEF on Windows turns that into a zero virtual key, so Backspace, Enter, Delete, and the arrows never land. This mod fills the Windows set-1 scan code JCEF passes to `MapVirtualKey` for those keys, plus Tab, Home, End, Page Up, Page Down, Insert, and the Ctrl+A/C/V/X keys.

On NeoForge, Rinku translates the SDL key to the GLFW-style code its JCEF build expects and leaves the scan code at 0 so that runtime can derive the platform key. The overlay forwards `sendKeyPress`, `sendKeyRelease`, and `sendKeyTyped` the way Rinku's own screen does. Browser-control shortcuts inside Rinku (Ctrl+R, zoom, Alt+arrows) are turned off so those keys reach the page.

Minecraft 1.20.1 reads the keyboard through GLFW, so the 26.3 Windows AWT scan-code fill is not used. MCEF 2.1.6 (java-cef commit `a78e832`) passes the GLFW key as both `keyCode` and `keyChar`, plus the GLFW scan code, into native `N_SendKeyEvent`. On Windows that native code remaps the GLFW key to a set-1 scan code (`glfwGetKeyScancode` for Backspace) and calls `MapVirtualKey`. On Linux and macOS it special-cases Backspace, Delete, Enter, Escape, Tab, and the arrows. Both 1.20.1 ports forward `keyPressed`, `keyReleased`, and `charTyped` the way MCEF's example screen does. Numpad Enter is sent as Enter, because Linux and macOS do not special-case the numpad key. On Linux, Home, End, Page Up, Page Down, and Insert are sent as X11 keysyms, because those keys miss the special-case list and the fallback treats the key character as a keysym. macOS keeps the GLFW codes for those five keys: MCEF's macOS fallback only maps printable characters, which is the same limit as MCEF's own example. `useBrowserControls(false)` leaves Ctrl+R, zoom, and Alt+arrows to the page.

## What a launch here showed

`./gradlew runClient` on this machine cannot open a Minecraft window (no GLX visual, and Vulkan has no `VK_KHR_surface`). There is no visual proof of any loader, including the 1.20.1 port. The jars are the ones produced by `test` and `build`.
