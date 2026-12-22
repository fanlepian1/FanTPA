package cn.fancraft.fantpa.fly;

import cn.fancraft.fantpa.message.MessageManager;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages the /fly toggle state for players.
 * Flight state survives gamemode changes, respawns, and dimension changes.
 */
public class FlyManager {

    private static final FlyManager INSTANCE = new FlyManager();

    private final Set<UUID> flyPlayers = ConcurrentHashMap.newKeySet();

    private FlyManager() {}

    public static FlyManager getInstance() { return INSTANCE; }

    /**
     * Toggle flight for a target player.
     *
     * @param source the player executing the command
     * @param target the player whose flight is being toggled
     */
    public void toggle(ServerPlayer source, ServerPlayer target) {
        if (flyPlayers.contains(target.getUUID())) {
            disable(target);
            if (source == target) {
                MessageManager.send(target, "fly.header");
                MessageManager.sendSuccess(target, "fly.disabled");
                MessageManager.send(target, "fly.footer");
            } else {
                MessageManager.send(target, "fly.header");
                MessageManager.send(target, "fly.notify_disabled", Map.of("player", source.getDisplayName().getString()));
                MessageManager.send(target, "fly.footer");
                MessageManager.send(source, "fly.header");
                MessageManager.sendSuccess(source, "fly.disabled_other", Map.of("player", target.getDisplayName().getString()));
                MessageManager.send(source, "fly.footer");
            }
        } else {
            enable(target);
            if (source == target) {
                MessageManager.send(target, "fly.header");
                MessageManager.sendSuccess(target, "fly.enabled");
                MessageManager.send(target, "fly.footer");
            } else {
                MessageManager.send(target, "fly.header");
                MessageManager.send(target, "fly.notify_enabled", Map.of("player", source.getDisplayName().getString()));
                MessageManager.send(target, "fly.footer");
                MessageManager.send(source, "fly.header");
                MessageManager.sendSuccess(source, "fly.enabled_other", Map.of("player", target.getDisplayName().getString()));
                MessageManager.send(source, "fly.footer");
            }
        }
    }

    /**
     * Enable flight for a player.
     */
    public void enable(ServerPlayer player) {
        flyPlayers.add(player.getUUID());
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = false; // player needs to double-tap SPACE
        player.onUpdateAbilities();
    }

    /**
     * Disable flight for a player.
     */
    public void disable(ServerPlayer player) {
        flyPlayers.remove(player.getUUID());
        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
    }

    /**
     * Check if a player has flight toggled on.
     */
    public boolean isFlying(UUID uuid) {
        return flyPlayers.contains(uuid);
    }

    /**
     * Re-apply flight abilities after a gamemode change, teleport, or respawn.
     * Called from mixin hooks and events.
     */
    public void onPlayerStateChange(ServerPlayer player) {
        if (flyPlayers.contains(player.getUUID())) {
            player.getAbilities().mayfly = true;
            // Preserve current flying state, don't force it off
            player.onUpdateAbilities();
        }
    }

    /**
     * Remove player from tracking when they disconnect (cleanup).
     */
    public void onPlayerDisconnect(ServerPlayer player) {
        flyPlayers.remove(player.getUUID());
    }
}
