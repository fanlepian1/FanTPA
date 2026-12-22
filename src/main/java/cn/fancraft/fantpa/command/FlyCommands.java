package cn.fancraft.fantpa.command;

import cn.fancraft.fantpa.config.ConfigManager;
import cn.fancraft.fantpa.fly.FlyManager;
import cn.fancraft.fantpa.message.MessageManager;
import cn.fancraft.fantpa.utils.PermissionManager;
import cn.fancraft.fantpa.utils.PlayerManager;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

public class FlyCommands {

    private FlyCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        if (!ConfigManager.getInstance().getConfig().flyEnabled) return;

        // /fly - toggle own flight
        dispatcher.register(Commands.literal("fly")
                .requires(PermissionManager.require("fantpa.command.fly", 2))
                // /fly <player> - toggle another player's flight
                .then(Commands.argument("player", CommandArguments.WORD)
                        .requires(PermissionManager.require("fantpa.command.fly.other", 2))
                        .suggests(CommandArguments.ONLINE)
                        .executes(FlyCommands::executeFlyOther))
                .executes(FlyCommands::executeFlySelf));
    }

    private static int executeFlySelf(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        FlyManager.getInstance().toggle(player, player);
        return Command.SINGLE_SUCCESS;
    }

    private static int executeFlyOther(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer source = ctx.getSource().getPlayerOrException();
        String targetName = StringArgumentType.getString(ctx, "player");
        ServerPlayer target = PlayerManager.getPlayer(targetName);
        if (target == null) {
            MessageManager.sendError(source, "tpa.player_offline");
            return 0;
        }
        FlyManager.getInstance().toggle(source, target);
        return Command.SINGLE_SUCCESS;
    }
}
