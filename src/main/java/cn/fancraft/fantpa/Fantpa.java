package cn.fancraft.fantpa;

import cn.fancraft.fantpa.config.ConfigManager;
import cn.fancraft.fantpa.lang.LangManager;
import cn.fancraft.fantpa.event.EventManager;
import cn.fancraft.fantpa.fly.FlyManager;
import cn.fancraft.fantpa.teleport.TeleportHandler;
import cn.fancraft.fantpa.command.ModCommands;
import cn.fancraft.fantpa.utils.LoggerUtil;
import cn.fancraft.fantpa.utils.PermissionManager;
import cn.fancraft.fantpa.utils.PlayerDataManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;

public class Fantpa implements ModInitializer {

    public static final String MOD_ID = "fantpa";
    public static final String MOD_NAME = "FanTPA";
    public static final String MOD_VERSION = FabricLoader.getInstance().getModContainer(MOD_ID)
            .orElseThrow().getMetadata().getVersion().getFriendlyString();

    public static final boolean MODERN_COMMANDS = FabricLoader.getInstance().getModContainer("minecraft")
            .orElseThrow().getMetadata().getVersion() instanceof net.fabricmc.loader.api.SemanticVersion version
            && version.getVersionComponent(1) >= 4;

    public static MinecraftServer serverInstance;

    @Override
    public void onInitialize() {
        ConfigManager.getInstance().loadConfig();
        LangManager.getInstance().loadLanguages();
        EventManager.getInstance();
        PermissionManager.init();
        ModCommands.register();

        // Fly persistence: re-apply flight after respawn / dimension change
        ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
            if (FlyManager.getInstance().isFlying(oldPlayer.getUUID())) {
                FlyManager.getInstance().onPlayerStateChange(newPlayer);
            }
        });

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            serverInstance = server;
            PlayerDataManager.getInstance().load();
            TeleportHandler.getInstance().init(server);
            LoggerUtil.info("FanTPA all modules initialized");
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            ConfigManager.getInstance().saveConfigAsync();
            PlayerDataManager.getInstance().save();
            TeleportHandler.getInstance().shutdown();
            serverInstance = null;
        });
    }

    public static MinecraftServer getServerInstance() {
        return serverInstance;
    }
}
