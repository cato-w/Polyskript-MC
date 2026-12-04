# PolySkript JS

A server-side JavaScript scripting mod for Fabric dedicated servers.

- Minecraft: 26.3
- Java: 25
- Fabric Loader: 0.20.1
- Fabric API: 0.168.0+26.3
- GraalJS: 25.2.4
- Build: Apache Maven

## Build

Install a full JDK 25 and Apache Maven 3.9+ and make sure `java` and `mvn` are on `PATH`. From this folder run:

```bat
build.bat
```

The script gets the official Minecraft 26.3 server jar from Mojang's version manifest, extracts its bundled server classes, then runs `mvn package`. The Fabric API, Loader, and GraalJS dependencies are resolved from their Maven repositories. The first build needs internet access. The output is `target/polyskript-js-0.1.0.jar`; put that jar and Fabric API in a Fabric 26.3 server's `mods` folder.

This project uses Maven directly and does not require Gradle or Fabric Loom. [Fabric Loom](https://wiki.fabricmc.net/documentation:fabric_loom) is a Gradle plugin, so this Maven build uses the official 26.3 server classes as the Minecraft compile dependency and packages the mod without Loom remapping. This relies on 26.3's official unobfuscated server classes and matching Fabric artifacts. If the Minecraft release changes its server jar layout or mappings, update `prepare-minecraft.ps1` and re-check the build.

## Scripts

Scripts go in `scripts/javascript/` and are loaded alphabetically when the server finishes starting. The first launch creates the directory.

```js
console.log("PolySkript JS is ready.");
```

### Player-facing GUI

Register a menu from a script, then players can open it with `/psgui welcome`:

```js
const registered = gui.register(
  "welcome",
  "Welcome menu",
  3,
  [
    { slot: 11, item: "minecraft:emerald", count: 1, name: "A shiny hello" },
    { slot: 15, item: "minecraft:book", count: 1, name: "About this server" }
  ],
  (playerName, slot, button, action) => {
    console.log(`${playerName} clicked menu slot ${slot} (${action}, button ${button})`);
  },
  (playerName) => console.log(`${playerName} closed the menu`)
);

if (!registered) console.warn("The GUI definition was invalid or its id was already used.");
```

Rows must be 1 to 6. Slot indices start at 0 and must be unique and within the menu. Item ids use `namespace:path`; counts are 1 to 64. Titles and item labels are plain text, up to 64 characters. `onClick` receives `(playerName, slot, button, action)`; `onClose` receives `(playerName)`. Clicked menu items stay in the menu. `/psgui` requires `allowCommands`; GUI registration requires `allowMinecraftApi`.

GUI registration returns `false` for malformed definitions or duplicate ids. Ids use letters, digits, `_`, and `-` and are at most 32 characters. The command opens a GUI registered by any loaded script.

## Configuration

On first launch, PolySkript creates `config/polyskript.json`. An example is in `config/polyskript.example.json`.

`allowMinecraftApi` controls whether scripts receive the `gui` bridge. `allowCommands` controls registration of `/psgui`. Other legacy options remain for compatibility; scheduling, custom commands, reloads, and execution-time limits are not implemented. In particular, `maxScriptExecutionMillis` is not an enforced timeout. A script with an infinite loop can still stall the server.

## Security notes

Scripts get no Java class lookup, file access, native access, or thread creation. The GUI bridge exposes only validated plain values and callbacks; it does not give scripts Minecraft objects or unrestricted Java access. Menu item slots are display-only, and callbacks run on the server thread.

The sandbox does not make untrusted scripts safe: scripts run with server-side CPU access and have no enforced execution timeout. Only install scripts you trust.

## License

GPL-3.0-only. See `LICENSE`.
