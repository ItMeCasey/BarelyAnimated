package com.itmecasey.barelyanimated.neoforge;

import com.itmecasey.barelyanimated.Emote;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Registers {@code /emote <name>} and {@code /emote stop} with tab-completion. */
public final class EmoteCommand {
    private static final SuggestionProvider<CommandSourceStack> SUGGESTIONS = (ctx, builder) -> {
        builder.suggest("stop");
        for (Emote e : Emote.values()) {
            builder.suggest(e.id());
        }
        return builder.buildFuture();
    };

    private EmoteCommand() {
    }

    public static void register() {
        BarelyCoreEvents.commands((dispatcher, context) -> {
            LiteralArgumentBuilder<CommandSourceStack> cmd = Commands.literal("emote")
                    .then(Commands.literal("stop").executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        EmoteState.setServerEmote(player, null);
                        EmotePayloads.broadcast(player, "");
                        return 1;
                    }))
                    .then(Commands.argument("name", StringArgumentType.word())
                            .suggests(SUGGESTIONS)
                            .executes(ctx -> {
                                ServerPlayer player = ctx.getSource().getPlayerOrException();
                                String raw = StringArgumentType.getString(ctx, "name");
                                if ("stop".equalsIgnoreCase(raw)) {
                                    EmoteState.setServerEmote(player, null);
                                    EmotePayloads.broadcast(player, "");
                                    return 1;
                                }
                                Emote emote = Emote.byId(raw).orElse(null);
                                if (emote == null) {
                                    ctx.getSource().sendFailure(Component.literal("Unknown emote: " + raw));
                                    return 0;
                                }
                                EmoteState.setServerEmote(player, emote);
                                EmotePayloads.broadcast(player, emote.id());
                                return 1;
                            }));
            dispatcher.register(cmd);
        });
    }
}
