package cn.fancraft.fantpa.command;

import cn.fancraft.fantpa.Fantpa;
import cn.fancraft.fantpa.teleport.TeleportHandler;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;

import java.util.Locale;

final class CommandArguments {
    private CommandArguments() {}

    static final ArgumentType<String> WORD = Fantpa.MODERN_COMMANDS
            ? Modern.word() : StringArgumentType.word();
    static final ArgumentType<Integer> POSITIVE_INT = Fantpa.MODERN_COMMANDS
            ? Modern.positiveInt() : IntegerArgumentType.integer(1);

    @FunctionalInterface
    interface Suggestions {
        void add(MinecraftServer server, Entity sender, SuggestionsBuilder builder);
    }

    static SuggestionProvider<CommandSourceStack> suggest(Suggestions suggestions) {
        if (Fantpa.MODERN_COMMANDS) return Modern.suggest(suggestions);
        return (ctx, builder) -> {
            var source = ctx.getSource();
            suggestions.add(source.getServer(), source.getEntity(), builder);
            return builder.buildFuture();
        };
    }

    static final SuggestionProvider<CommandSourceStack> ONLINE = suggest((server, sender, builder) -> {
        for (var player : server.getPlayerList().getPlayers()) {
            suggestName(builder, player.getGameProfile().name());
        }
    });

    static final SuggestionProvider<CommandSourceStack> PENDING = suggest((server, sender, builder) -> {
        if (sender == null) return;
        for (var request : TeleportHandler.getInstance().pendingRequests().values()) {
            if (request.getTarget().getUUID().equals(sender.getUUID())) {
                suggestName(builder, request.getSender().getGameProfile().name());
            }
        }
    });

    private static void suggestName(SuggestionsBuilder builder, String name) {
        if (name.toLowerCase(Locale.ROOT).startsWith(builder.getRemainingLowerCase())) builder.suggest(name);
    }

    // 26.4 requires serializable arguments and server-side suggestion wrappers.
    // Keep these types out of the classes loaded by earlier versions.
    private static final class Modern {
        static ArgumentType<String> word() { return StringArgument.word(); }
        static ArgumentType<Integer> positiveInt() { return IntegerArgument.integer(1); }

        static SuggestionProvider<CommandSourceStack> suggest(Suggestions suggestions) {
            return SuggestionProviders.serverOnly((server, ctx, builder) -> {
                suggestions.add(server, ctx.getSource().entity(), builder);
                return builder.buildFuture();
            });
        }
    }
}
