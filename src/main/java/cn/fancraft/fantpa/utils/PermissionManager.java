package cn.fancraft.fantpa.utils;

import cn.fancraft.fantpa.Fantpa;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.permission.v1.PermissionContext;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;

/**
 * Central permission manager with LuckPerms soft-dependency support.
 * When LuckPerms is installed, permission nodes take priority over vanilla OP levels.
 * When LuckPerms is absent, falls back to vanilla OP level checks.
 */
public class PermissionManager {

    private static boolean luckPermsPresent = false;
    private static LuckPermsBridge lpBridge;

    private PermissionManager() {}

    /**
     * Initialize the permission system. Must be called before any permission checks.
     */
    public static void init() {
        if (FabricLoader.getInstance().isModLoaded("luckperms")) {
            try {
                lpBridge = new LuckPermsBridge();
                if (lpBridge.isReady()) {
                    luckPermsPresent = true;
                    LoggerUtil.info("LuckPerms integration enabled — permission nodes active");
                } else {
                    LoggerUtil.warn("LuckPerms detected but API unavailable, using vanilla OP levels");
                }
            } catch (Exception e) {
                LoggerUtil.warn("LuckPerms detected but failed to initialize: " + e.getMessage());
            }
        } else {
            LoggerUtil.info("LuckPerms not found, using vanilla OP levels for permissions");
        }
    }

    // CommandBox (26.4+) only accepts vanilla or Fabric permission predicates.
    public static Predicate<CommandSourceStack> require(String node, int defaultOpLevel) {
        var level = PermissionLevel.byId(defaultOpLevel);
        var permission = new Permission.HasCommandLevel(level);
        Predicate<CommandSourceStack> check = source -> {
            ServerPlayer player = source.getPlayer();
            if (player != null && luckPermsPresent) {
                Boolean result = lpBridge.checkPermission(player, node);
                if (result != null) return result;
            }
            return defaultOpLevel == 0 || source.permissions().hasPermission(permission);
        };
        return Fantpa.MODERN_COMMANDS ? ModernPermissions.wrap(check, level) : check;
    }

    // Keep references to the newer Fabric API out of classes loaded on 26.1.
    private static final class ModernPermissions {
        @SuppressWarnings("unchecked")
        static Predicate<CommandSourceStack> wrap(Predicate<CommandSourceStack> check, PermissionLevel level) {
            // Fabric adds PermissionContextOwner to CommandSourceStack at runtime.
            Predicate<?> predicate = PermissionPredicates.custom(context -> {
                CommandSourceStack source = context.get(PermissionContext.COMMAND_SOURCE_STACK);
                return source != null ? check.test(source) : context.permissionLevel().isEqualOrHigherThan(level);
            }, level == PermissionLevel.ALL);
            return (Predicate<CommandSourceStack>) predicate;
        }
    }

    // ==================== LuckPerms Bridge ====================

    /**
     * Isolated bridge to LuckPerms API. This class is only loaded when LuckPerms
     * is detected, preventing NoClassDefFoundError when LP is not installed.
     */
    private static class LuckPermsBridge {

        private boolean ready;

        LuckPermsBridge() {
            try {
                // Verify the API can be accessed
                net.luckperms.api.LuckPermsProvider.get();
                ready = true;
            } catch (Exception e) {
                ready = false;
            }
        }

        boolean isReady() {
            return ready;
        }

        /**
         * Check a permission node via LuckPerms.
         *
         * @return Boolean.TRUE if explicitly allowed, Boolean.FALSE if explicitly denied,
         *         null if the node is undefined (falls back to OP level)
         */
        Boolean checkPermission(ServerPlayer player, String node) {
            if (!ready) return null;
            try {
                net.luckperms.api.LuckPerms api = net.luckperms.api.LuckPermsProvider.get();
                net.luckperms.api.model.user.User user = api.getUserManager().getUser(player.getUUID());
                if (user == null) return null;

                net.luckperms.api.util.Tristate result = user.getCachedData()
                        .getPermissionData()
                        .checkPermission(node);

                return switch (result) {
                    case TRUE -> true;
                    case FALSE -> false;
                    case UNDEFINED -> null;
                };
            } catch (Exception e) {
                LoggerUtil.error("LuckPerms permission check failed for node: " + node, e);
                return null;
            }
        }
    }
}
