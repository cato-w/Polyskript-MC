package dev.polyskript;

import dev.polyskript.config.PolySkriptConfig;
import dev.polyskript.engine.ScriptManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.network.chat.Component;
import com.mojang.brigadier.arguments.StringArgumentType;
import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

public final class PolySkript implements ModInitializer {
    public static final String MOD_ID = "polyskript";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static PolySkript instance;
    private PolySkriptConfig config;
    private ScriptManager scripts;

    @Override
    public void onInitialize() {
        instance = this;
        Path configPath = FabricLoader.getInstance().getConfigDir().resolve("polyskript.json");
        config = PolySkriptConfig.load(configPath);

        Path scriptDirectory = FabricLoader.getInstance().getGameDir()
                .resolve("scripts")
                .resolve("javascript");

        scripts = new ScriptManager(scriptDirectory, config);

        if (config.allowCommands) {
            CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                    dispatcher.register(literal("psgui")
                            .then(argument("id", StringArgumentType.word())
                                    .executes(context -> {
                                        var player = context.getSource().getPlayerOrException();
                                        String id = StringArgumentType.getString(context, "id");
                                        if (!scripts.openGui(player, id)) {
                                            context.getSource().sendFailure(Component.literal("Unknown PolySkript GUI: " + id));
                                            return 0;
                                        }
                                        return 1;
                                    }))));
        }

        ServerLifecycleEvents.SERVER_STARTED.register(this::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> scripts.close());

        String version = FabricLoader.getInstance().getModContainer(MOD_ID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");

        LOGGER.info("PolySkript JS {} initialized. Scripts folder: {}",
                version, scriptDirectory.toAbsolutePath());
    }

    private void onServerStarted(MinecraftServer server) {
        scripts.loadAll(server);
    }

    public static PolySkript getInstance() {
        return instance;
    }

    public PolySkriptConfig getConfig() {
        return config;
    }

    public ScriptManager getScripts() {
        return scripts;
    }
}
