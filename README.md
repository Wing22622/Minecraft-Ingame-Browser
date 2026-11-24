# In-Game Browser

A client-only browser overlay for Minecraft 26.3. The same mod is built for Fabric and for NeoForge. Press a key while you are playing and a Chromium window opens over the world. Type an address or a search, watch a page, then move and resize the window. The layout is saved with the instance.

Mod id: `ingame-browser`

## Requirements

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

## Install

Fabric:

1. Install Fabric Loader 0.20.1 on a Minecraft 26.3 instance.
2. Put Fabric API `0.166.2+26.3`, MCEF Modern `0.3.3+mc26.3.jcef146.0.10`, and `ingame-browser-fabric-1.0.0.jar` in `mods`.
3. Launch once with a network connection. MCEF downloads Chromium into `config/mcef-modern/`.

NeoForge:

1. Install NeoForge 26.3.0.115 on a Minecraft 26.3 instance.
2. Put Rinku `3.0.5` for NeoForge 26.3 and `ingame-browser-neoforge-1.0.0.jar` in `mods`.
3. Launch once with a network connection. Rinku downloads its JCEF runtime into `rinku-libraries/`.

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

Java 25 is required. From the repository root:

```bash
./gradlew test build
```

That runs the shared unit tests and builds both jars:

- `fabric/build/libs/ingame-browser-fabric-1.0.0.jar`
- `neoforge/build/libs/ingame-browser-neoforge-1.0.0.jar`

`./gradlew runClient` is not a root task. Use `:fabric:runClient` or `:neoforge:runClient` on a machine that can open a game window.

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

Fabric's 26.3 example pins Loom `1.19-SNAPSHOT`. `1.19.4` is the published stable release used here. NeoForge and NeoGradle versions are the ones in `NeoForgeMDKs/MDK-26.3-NeoGradle`. Rinku `3.0.5-26.3-neoforge` is the published Modrinth release for Minecraft 26.3; MCEF Modern has no NeoForge build for 26.3.

Shared code (layout, config, opacity, keys, addresses) lives in `common`. `fabric` and `neoforge` are the loader projects. The shared classes are packed into each mod jar. The browser libraries are not.

## Keyboard

Minecraft 26.3 reads the keyboard through SDL3.

On Fabric, letters arrive as SDL text. MCEF's key-down event leaves Java's `KeyEvent.scancode` at 0, and JCEF on Windows turns that into a zero virtual key, so Backspace, Enter, Delete, and the arrows never land. This mod fills the Windows set-1 scan code JCEF passes to `MapVirtualKey` for those keys, plus Tab, Home, End, Page Up, Page Down, Insert, and the Ctrl+A/C/V/X keys.

On NeoForge, Rinku translates the SDL key to the GLFW-style code its JCEF build expects and leaves the scan code at 0 so that runtime can derive the platform key. The overlay forwards `sendKeyPress`, `sendKeyRelease`, and `sendKeyTyped` the way Rinku's own screen does. Browser-control shortcuts inside Rinku (Ctrl+R, zoom, Alt+arrows) are turned off so those keys reach the page.

## What a launch here showed

`./gradlew runClient` on this machine cannot open a Minecraft window (no GLX visual, and Vulkan has no `VK_KHR_surface`). There is no visual proof of either loader. The Fabric and NeoForge jars are still the remapped mod jars from `test` and `build`.
