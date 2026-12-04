# PolySkript JS

PolySkript JS is a server-side Fabric fork of Skript, adapted to run JavaScript through GraalJS. Server owners can use scripts to customize their server and create player-facing menus with click and close callbacks.

## Compatibility

- Minecraft: 26.3
- Java: 25
- Fabric Loader: 0.20.1
- Fabric API: 0.169.0+26.3
- GraalJS: 25.2.4
- Build tool: Apache Maven 3.9 or newer

Install PolySkript JS and Fabric API in the server’s `mods` folder.

## Project structure

Keep the files in these locations in the repository. **Do not move all the Java files or resources into the repository root.** Maven expects this folder structure:

```text
PolySkript-JS/
├── config/
│   └── polyskript.example.json
├── scripts/
│   └── javascript/
│       └── welcome.js
├── src/
│   └── main/
│       ├── java/
│       │   └── dev/
│       │       └── polyskript/
│       │           ├── PolySkript.java
│       │           ├── config/
│       │           │   └── PolySkriptConfig.java
│       │           ├── engine/
│       │           │   └── ScriptManager.java
│       │           └── gui/
│       │               ├── ScriptGui.java
│       │               ├── ScriptGuiApi.java
│       │               └── ScriptGuiMenu.java
│       └── resources/
│           └── fabric.mod.json
├── .gitignore
├── build.bat
├── LICENSE
├── pom.xml
├── prepare-minecraft.ps1
└── README.md
```

The Java files belong under `src/main/java/dev/polyskript/`, and `fabric.mod.json` belongs under `src/main/resources/`. If GitHub’s upload page puts files in the repository root, use GitHub Desktop or another Git client to preserve the folders.

Do not commit generated build output such as `target/` or downloaded Minecraft files in `.maven-cache/`. The built JAR can be distributed separately from the source repository.

## Building from source

Building the mod requires a full JDK 25 and Apache Maven 3.9 or newer. Make sure `java` and `mvn` are on your `PATH`. From the project folder, run:

```powershell
.\build.bat
```

The build script prepares the official Minecraft 26.3 server classes and runs Maven packaging. The first build needs an internet connection to download Minecraft files and dependencies. The finished mod JAR is created at:

```text
target/polyskript-js-0.1.0.jar
```

To install the mod, place that JAR and the matching Fabric API JAR in a Fabric 26.3 server’s `mods` folder.

This project uses Maven directly; it does not use Gradle or Fabric Loom. The build uses Minecraft’s official 26.3 server classes as its compile dependency. If Minecraft changes its server JAR layout or mappings in a later release, `prepare-minecraft.ps1` and the build should be checked again.

## Scripts

Place JavaScript files in `scripts/javascript/`. PolySkript JS loads them alphabetically when the server finishes starting. The first launch creates the scripts directory.

```js
console.log("PolySkript JS is ready.");
```

## Player-facing menus

Scripts can register menus with `gui.register`. When commands are enabled, players can open a registered menu with `/psgui <id>`.

A menu can have 1 to 6 rows. Item slots start at 0, must be unique, and must fit inside the menu. Item IDs use the `namespace:path` format; item counts must be from 1 to 64. Titles and item labels are plain text and can be up to 64 characters.

The click callback receives `(playerName, slot, button, action)`. The optional close callback receives `(playerName)`. Menu items are display-only: clicking them does not take or move them. Callbacks run on the server thread.

GUI registration requires `allowMinecraftApi`. The `/psgui` command requires `allowCommands`. Registration returns `false` for invalid definitions or duplicate IDs. IDs can contain letters, numbers, underscores, and hyphens, and can be up to 32 characters long.

## Configuration

On first launch, PolySkript JS creates `config/polyskript.json`. An example configuration is included at `config/polyskript.example.json`.

- `allowMinecraftApi` controls whether scripts receive the `gui` API.
- `allowCommands` controls whether `/psgui` is registered.

Some legacy configuration options remain for compatibility. Scheduling, custom commands, script reloads, and enforced execution-time limits are not implemented.

## Security notes

Scripts do not receive Java class lookup, file access, native access, or thread creation through the scripting interface. The GUI API accepts validated values and does not expose Minecraft objects to scripts.

Scripts still run on the server and do not have an enforced execution timeout. An infinite loop can stall the server, so only install scripts you trust.

## License

GPL-3.0-only. See [`LICENSE`](LICENSE).
