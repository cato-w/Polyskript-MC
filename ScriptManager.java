package dev.polyskript.engine;

import dev.polyskript.PolySkript;
import dev.polyskript.config.PolySkriptConfig;
import dev.polyskript.gui.ScriptGui;
import dev.polyskript.gui.ScriptGuiApi;
import dev.polyskript.gui.ScriptGuiMenu;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Engine;
import org.graalvm.polyglot.HostAccess;
import org.graalvm.polyglot.Source;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ScriptManager implements AutoCloseable {
    private final Path directory;
    private final PolySkriptConfig config;
    private final Engine engine;
    private final List<Context> contexts = new ArrayList<>();
    private final Map<String, ScriptGui> guis = new ConcurrentHashMap<>();
    private MinecraftServer server;

    public ScriptManager(Path directory, PolySkriptConfig config) {
        this.directory = directory;
        this.config = config;
        this.engine = createEngine();
    }

    private static Engine createEngine() {
        // GraalJS finds its language through the context class loader, which is not the mod class loader under Fabric.
        Thread thread = Thread.currentThread();
        ClassLoader previous = thread.getContextClassLoader();
        thread.setContextClassLoader(ScriptManager.class.getClassLoader());
        try {
            return Engine.newBuilder("js")
                    .option("engine.WarnInterpreterOnly", "false")
                    .build();
        } finally {
            thread.setContextClassLoader(previous);
        }
    }

    public void loadAll(MinecraftServer server) {
        this.server = server;
        if (!config.enabled || !config.loadScriptsOnStartup) {
            return;
        }

        try {
            Files.createDirectories(directory);
            List<Path> scripts;
            try (var paths = Files.list(directory)) {
                scripts = paths.filter(path -> path.toString().endsWith(".js"))
                        .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                        .limit(config.maxScriptCount)
                        .toList();
            }

            for (Path script : scripts) {
                load(script, server);
            }
        } catch (IOException exception) {
            PolySkript.LOGGER.error("Could not read scripts directory: {}", directory, exception);
        }
    }

    private void load(Path script, MinecraftServer server) {
        HostAccess scriptHostAccess = HostAccess.newBuilder(HostAccess.NONE)
                .allowAccessAnnotatedBy(HostAccess.Export.class)
                .build();

        Context context = Context.newBuilder("js")
                .engine(engine)
                .allowHostAccess(scriptHostAccess)
                .allowHostClassLookup(className -> false)
                .allowIO(false)
                .allowNativeAccess(false)
                .allowCreateThread(false)
                .allowExperimentalOptions(false)
                .build();

        try {
            context.getBindings("js").putMember("console", new ScriptConsole(script.getFileName().toString()));
            if (config.allowMinecraftApi) {
                context.getBindings("js").putMember("gui", new ScriptGuiApi(this, context));
            }
            Source source = Source.newBuilder("js", script.toFile()).build();
            context.eval(source);
            contexts.add(context);

            if (config.logScriptLoads) {
                PolySkript.LOGGER.info("Loaded script: {}", script.getFileName());
            }
        } catch (Exception exception) {
            context.close();
            if (config.logScriptErrors) {
                PolySkript.LOGGER.error("Script failed: {}", script.getFileName(), exception);
            }
        }
    }

    public boolean registerGui(ScriptGui gui) {
        if (server == null || guis.containsKey(gui.id())) return false;
        guis.put(gui.id(), gui);
        PolySkript.LOGGER.info("Script registered GUI '{}'. Players can open it with /psgui {}.", gui.id(), gui.id());
        return true;
    }

    public boolean openGui(ServerPlayer player, String id) {
        ScriptGui gui = guis.get(id);
        if (gui == null) return false;
        server.execute(() -> {
            if (player.isRemoved()) return;
            ScriptGuiMenu.open(player, gui, this);
        });
        return true;
    }

    public void guiClicked(ScriptGui gui, ServerPlayer player, int slot, int button, String action) {
        if (server == null) return;
        server.execute(() -> invokeGui(gui, gui.onClick(), player, slot, button, action));
    }

    public void guiClosed(ScriptGui gui, ServerPlayer player) {
        if (server == null || gui.onClose() == null) return;
        server.execute(() -> invokeGui(gui, gui.onClose(), player, -1, 0, "CLOSE"));
    }

    private void invokeGui(ScriptGui gui, org.graalvm.polyglot.Value callback,
                           ServerPlayer player, int slot, int button, String action) {
        if (player.isRemoved() || callback == null) return;
        try {
            gui.context().enter();
            if (slot < 0) callback.execute(player.getName().getString());
            else callback.execute(player.getName().getString(), slot, button, action);
        } catch (Exception exception) {
            if (config.logScriptErrors) PolySkript.LOGGER.error("GUI callback failed for '{}'.", gui.id(), exception);
        } finally {
            try { gui.context().leave(); } catch (IllegalStateException ignored) { }
        }
    }

    @Override
    public void close() {
        for (Context context : contexts) {
            try {
                context.close();
            } catch (Exception exception) {
                PolySkript.LOGGER.warn("Could not close a script context cleanly.", exception);
            }
        }
        contexts.clear();
        guis.clear();
        server = null;
        engine.close();
    }

    public record ScriptConsole(String scriptName) {
        @HostAccess.Export
        public void log(Object message) {
            PolySkript.LOGGER.info("[{}] {}", scriptName, String.valueOf(message));
        }

        @HostAccess.Export
        public void warn(Object message) {
            PolySkript.LOGGER.warn("[{}] {}", scriptName, String.valueOf(message));
        }

        @HostAccess.Export
        public void error(Object message) {
            PolySkript.LOGGER.error("[{}] {}", scriptName, String.valueOf(message));
        }
    }
}
