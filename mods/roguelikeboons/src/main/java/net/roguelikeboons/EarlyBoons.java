package net.roguelikeboons;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The first boons come early, without a blood moon: by default a choice on day 1 and another on day 3 ({@code [boons] earlyDays}) (days counted from 0, the
 * day the world starts). From day 7 on they come from the weekly blood moons ({@link BloodMoon}) as before. A player
 * who joins later gets the ones the world is already past, one each time this runs.
 */
public final class EarlyBoons {
    private EarlyBoons() {}

    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 100 != 50) return;
        long day = server.overworld().getDayTime() / 24000L;
        long[] days = BoonConfig.earlyDays();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            BoonData data = Boons.data(player);
            if (data.earlyBoons >= days.length || day < days[data.earlyBoons]) continue;
            data.earlyBoons++;
            player.sendSystemMessage(Component.translatable("message.roguelikeboons.boon.early", days[data.earlyBoons - 1])
                    .withStyle(ChatFormatting.GOLD));
            Boons.offer(player);
        }
    }
}
