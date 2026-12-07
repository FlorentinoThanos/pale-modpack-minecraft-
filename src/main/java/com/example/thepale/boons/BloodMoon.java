package com.example.thepale.boons;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.HolderLookup;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

/**
 * Blood moons (Enhanced Celestials 2) and boons.
 * <ul>
 * <li>Blood moons on the nights of days 1, 3 and 7 (counted from 0, the day the world starts), then one a week (days
 * 14, 21, ...); each is booked the day before.
 * The mod's own random blood moons are switched off by our data (lunar/event_probability/blood_moon.json); the rare
 * super blood moon still comes by chance.</li>
 * <li>A player who is in the world when a blood moon (or super blood moon) starts, or joins during it, and doesn't die
 * before it ends gets a choice of three boons; only for their first {@link #REWARDED} blood moons.</li>
 * </ul>
 * Without Enhanced Celestials 2 nothing of this runs. Its API is reached by reflection, so it isn't needed to build.
 */
public final class BloodMoon {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final int REWARDED = 10;
    public static final int EVERY_DAYS = 7;
    /** The first blood moons come sooner, so the first boons don't take a week (day 7 is also the weekly one). */
    private static final long[] EARLY_DAYS = {1, 3};
    private static final String EC2 = "enhancedcelestials2core";
    private static final String BLOOD_MOON = "enhancedcelestials2defaultlunarevents:blood_moon";

    /** Whether a blood moon is on in the Overworld now (since the last change we heard of). */
    private static volatile boolean active;

    private BloodMoon() {}

    public static void init() {
        if (!ModList.get().isLoaded(EC2)) return;
        try {
            Class<?> events = Class.forName("dev.corgitaco.enhancedcelestials2core.api.EnhancedCelestialsEvents");
            Class<?> listener = Class.forName("dev.corgitaco.enhancedcelestials2core.api.lunarevent.LunarEventChangeListener");
            Object proxy = Proxy.newProxyInstance(BloodMoon.class.getClassLoader(), new Class<?>[] {listener}, (self, method, args) -> {
                if (method.getName().equals("onLunarEventChanged") && args != null && args.length == 3) {
                    onChanged((ServerLevel) args[0], (Holder<?>) args[1], (Holder<?>) args[2]);
                    return null;
                }
                return switch (method.getName()) {
                    case "hashCode" -> System.identityHashCode(self);
                    case "equals" -> self == args[0];
                    case "toString" -> "thepale blood moon listener";
                    default -> null;
                };
            });
            Method register = events.getMethod("registerLunarEventChanged", listener);
            register.invoke(null, proxy);
            LOGGER.info("[thepale] Listening for blood moons (Enhanced Celestials 2)");
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.warn("[thepale] Couldn't hook into Enhanced Celestials 2, no boons for blood moons: {}", e.toString());
        }
    }

    private static boolean isBlood(Holder<?> event) {
        return event != null && event.unwrapKey().map(key -> key.location().getPath().endsWith("blood_moon")).orElse(false);
    }

    private static void onChanged(ServerLevel level, Holder<?> from, Holder<?> to) {
        if (level.dimension() != Level.OVERWORLD) return;
        boolean was = isBlood(from);
        boolean now = isBlood(to);
        if (now && !was) {
            active = true;
            level.getServer().getPlayerList().getPlayers().forEach(BloodMoon::mark);
        } else if (was && !now) {
            active = false;
            for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
                reward(player);
            }
        }
    }

    private static void mark(ServerPlayer player) {
        BoonData data = Boons.data(player);
        if (data.bloodMoons < REWARDED) data.bloodMark = true;
    }

    private static void reward(ServerPlayer player) {
        BoonData data = Boons.data(player);
        if (!data.bloodMark) return;
        data.bloodMark = false;
        if (data.bloodMoons >= REWARDED) return;
        data.bloodMoons++;
        player.sendSystemMessage(Component.translatable("message.thepale.boon.blood_moon", data.bloodMoons, REWARDED)
                .withStyle(ChatFormatting.DARK_RED));
        Boons.offer(player);
    }

    /** Joining during a blood moon counts; a mark left from a night the player wasn't there for at its end doesn't. */
    public static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (active) mark(player);
        else Boons.data(player).bloodMark = false;
    }

    /** Books next week's blood moon once a day, on the day before it. */
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 100 != 0 || !ModList.get().isLoaded(EC2)) return;
        ServerLevel overworld = server.overworld();
        long day = overworld.getDayTime() / 24000L;
        Schedule schedule = overworld.getDataStorage().computeIfAbsent(Schedule.FACTORY, "thepale_blood_moon");
        if (schedule.lastDay == day) return;
        schedule.lastDay = day;
        schedule.setDirty();
        if (!isBloodMoonDay(day + 1)) return;
        String command = EC2 + " scheduleLunarEvent insert " + BLOOD_MOON + " 1";
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput().withPermission(4), command);
        LOGGER.info("[thepale] Booked a blood moon for day {}", day + 1);
    }

    static boolean isBloodMoonDay(long day) {
        for (long early : EARLY_DAYS) {
            if (day == early) return true;
        }
        return day > 0 && day % EVERY_DAYS == 0;
    }

    /** The last day the schedule was looked at. */
    static final class Schedule extends SavedData {
        static final SavedData.Factory<Schedule> FACTORY = new SavedData.Factory<>(Schedule::new, Schedule::load, null);
        long lastDay = -1;

        static Schedule load(CompoundTag tag, HolderLookup.Provider registries) {
            Schedule schedule = new Schedule();
            schedule.lastDay = tag.getLong("last_day");
            return schedule;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putLong("last_day", lastDay);
            return tag;
        }
    }
}
