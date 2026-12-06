package com.example.thepale.boons;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Collection;
import java.util.Map;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /thepale boon ...}
 * <ul>
 * <li>{@code offer <players> [count]}: queues a choice of three (the quest reward); operators only.</li>
 * <li>{@code list [player]}: the perks a player has (anybody, for themselves).</li>
 * <li>{@code give <players> <boon>}, {@code reset <players>}: for testing; operators only.</li>
 * </ul>
 */
public final class BoonCommands {
    private BoonCommands() {}

    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("thepale").then(Commands.literal("boon")
                .then(Commands.literal("offer").requires(source -> source.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(context -> offer(context, 1))
                                .then(Commands.argument("count", IntegerArgumentType.integer(1, 10))
                                        .executes(context -> offer(context, IntegerArgumentType.getInteger(context, "count"))))))
                .then(Commands.literal("list")
                        .executes(context -> list(context.getSource(), context.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player()).requires(source -> source.hasPermission(2))
                                .executes(context -> list(context.getSource(), EntityArgument.getPlayer(context, "player")))))
                .then(Commands.literal("give").requires(source -> source.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(Commands.argument("boon", ResourceLocationArgument.id())
                                        .suggests((context, builder) -> {
                                            BoonPool.all().forEach(boon -> builder.suggest(boon.id().toString()));
                                            return builder.buildFuture();
                                        })
                                        .executes(BoonCommands::give))))
                .then(Commands.literal("reset").requires(source -> source.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players()).executes(BoonCommands::reset)))));
    }

    private static int offer(CommandContext<CommandSourceStack> context, int count) throws CommandSyntaxException {
        int done = 0;
        for (ServerPlayer player : EntityArgument.getPlayers(context, "players")) {
            for (int i = 0; i < count; i++) {
                if (Boons.offer(player)) done++;
            }
        }
        int offered = done;
        context.getSource().sendSuccess(() -> Component.translatable("commands.thepale.boon.offered", offered), false);
        return done;
    }

    private static int list(CommandSourceStack source, ServerPlayer player) {
        Map<ResourceLocation, Integer> levels = Boons.data(player).levels();
        if (levels.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("commands.thepale.boon.none", player.getDisplayName()), false);
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("commands.thepale.boon.list", player.getDisplayName()), false);
        levels.forEach((id, level) -> {
            Boon boon = BoonPool.get(id);
            Component name = boon != null ? Component.translatable(boon.translationKey()).withColor(boon.rarity().color) : Component.literal(id.toString());
            int max = boon != null ? boon.maxLevel() : level;
            source.sendSuccess(() -> Component.literal(" • ").append(name).append(" " + level + "/" + max), false);
        });
        return levels.size();
    }

    private static int give(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ResourceLocation id = ResourceLocationArgument.getId(context, "boon");
        Boon boon = BoonPool.get(id);
        if (boon == null) {
            context.getSource().sendFailure(Component.translatable("commands.thepale.boon.unknown", id.toString()));
            return 0;
        }
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        players.forEach(player -> {
            Boons.grant(player, boon);
            Boons.sync(player);
        });
        return players.size();
    }

    private static int reset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
        for (ServerPlayer player : players) {
            Boons.data(player).clear();
            Boons.applyAttributes(player);
            Boons.sync(player);
        }
        context.getSource().sendSuccess(() -> Component.translatable("commands.thepale.boon.reset", players.size()), true);
        return players.size();
    }
}
