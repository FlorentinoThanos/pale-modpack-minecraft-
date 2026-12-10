package net.roguelikeboons;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Boons by the day of the world (days counted from 0, the day it starts, as {@code /time query day} shows them):
 * the days listed in {@code [schedule] days} (by default 0, 2, 4 ... 20), then one every {@code [schedule] thenEvery}
 * days after the last of them (25, 30, 35 ...). Lucky days ({@code [schedule] luckyDays}, 20, and every
 * {@code luckyEvery}th day, 50, 100, 150 ...) offer no common cards. A player who joins later gets the ones the world is
 * already past, one each time this runs (every 5 seconds); each player keeps their own count.
 */
public final class EarlyBoons {
    private EarlyBoons() {}

    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 100 != 50) return;
        long day = server.overworld().getDayTime() / 24000L;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            BoonData data = Boons.data(player);
            long due = dayOf(data.earlyBoons);
            if (due < 0 || day < due) continue;
            data.earlyBoons++;
            boolean lucky = lucky(due);
            player.sendSystemMessage(Component.translatable(lucky ? "message.roguelikeboons.boon.lucky" : "message.roguelikeboons.boon.early", due)
                    .withStyle(lucky ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GOLD));
            Boons.offer(player, lucky ? Boon.Rarity.RARE : Boon.Rarity.COMMON);
        }
    }

    /** {@return the day of the player's {@code n}th scheduled boon (from 0), or -1 when there is none} */
    public static long dayOf(int n) {
        long[] days = BoonConfig.scheduleDays();
        if (n < days.length) return days[n];
        int every = BoonConfig.scheduleThenEvery();
        if (every <= 0) return -1;
        long last = days.length > 0 ? days[days.length - 1] : -every;
        return last + (long) (n - days.length + 1) * every;
    }

    /** {@return whether a boon due on this day is a lucky one (no common cards)} */
    public static boolean lucky(long day) {
        for (long lucky : BoonConfig.luckyDays()) {
            if (lucky == day) return true;
        }
        int every = BoonConfig.luckyEvery();
        return every > 0 && day > 0 && day % every == 0;
    }
}
