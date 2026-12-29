package com.itmecasey.barelyanimated.neoforge;

import com.itmecasey.barelyanimated.CustomEmoteRegistry;
import com.itmecasey.barelyanimated.Emote;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** Registers {@code /emote <name>}, {@code /emote stop}, and {@code /emote reload} with tab-completion. */
public final class EmoteCommand {
    private static final SuggestionProvider<CommandSourceStack> SUGGESTIONS = (ctx, builder) -> {
        builder.suggest("stop");
        for (Emote e : Emote.values()) {
            builder.suggest(e.id());
        }
        for (String id : CustomEmoteRegistry.ids()) {
            builder.suggest(id);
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
                        EmoteState.setServerEmoteById(player, null);
                        EmotePayloads.broadcast(player, "");
                        return 1;
                    }))
                    .then(Commands.literal("reload")
                            .requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
                            .executes(ctx -> {
                                int count = CustomEmoteLoader.reload();
                                EmotePayloads.syncClipsToAll(ctx.getSource().getServer());
                                ctx.getSource().sendSuccess(() -> Component.literal("Reloaded " + count + " custom emote(s)."), false);
                                return 1;
                            }))
                    .then(Commands.argument("name", StringArgumentType.word())
                            .suggests(SUGGESTIONS)
                            .executes(ctx -> {
                                ServerPlayer player = ctx.getSource().getPlayerOrException();
                                String raw = StringArgumentType.getString(ctx, "name");
                                if ("stop".equalsIgnoreCase(raw)) {
                                    EmoteState.setServerEmoteById(player, null);
                                    EmotePayloads.broadcast(player, "");
                                    return 1;
                                }
                                if (!EmoteState.setServerEmoteById(player, raw)) {
                                    ctx.getSource().sendFailure(Component.literal("Unknown emote: " + raw));
                                    return 0;
                                }
                                EmoteState.Active active = EmoteState.serverEmote(player.getUUID());
                                if (active != null) {
                                    EmotePayloads.broadcast(player, active.id());
                                }
                                return 1;
                            }));
            dispatcher.register(cmd);
        });
    }
}
