package net.roguelikeboons;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/** config/roguelikeboons-common.toml */
public final class BoonConfig {
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.IntValue LEVELS_LOST_ON_DEATH;
    private static final ModConfigSpec.ConfigValue<List<? extends Double>> RARITY_CHANCES;
    private static final ModConfigSpec.ConfigValue<List<? extends Integer>> SCHEDULE_DAYS;
    private static final ModConfigSpec.IntValue SCHEDULE_THEN_EVERY;
    private static final ModConfigSpec.ConfigValue<List<? extends Integer>> LUCKY_DAYS;
    private static final ModConfigSpec.IntValue LUCKY_EVERY;
    private static final ModConfigSpec.BooleanValue BLOOD_MOON_SCHEDULE;
    private static final ModConfigSpec.IntValue BLOOD_MOON_EVERY_DAYS;
    private static final ModConfigSpec.IntValue BLOOD_MOON_REWARDS;
    private static final ModConfigSpec.IntValue TREASURE_SENSE_SECONDS;
    private static final ModConfigSpec.IntValue TREASURE_SENSE_COOLDOWN;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("boons");
        LEVELS_LOST_ON_DEATH = builder
                .comment(
                        "Perks are kept by level; on each death this many random perk levels are lost (0 = never; none either with",
                        "the keepInventory game rule or the Undying Soul boon). The pool itself is in the mod's data:",
                        "data/<namespace>/roguelike_boons/*.json (a data pack can add, change or switch off boons).")
                .defineInRange("levelsLostOnDeath", 1, 0, 100);
        RARITY_CHANCES = builder
                .comment(
                        "The chance of each card being common, rare, epic and legendary, in that order (weights: they need not",
                        "add up to 100). Within a rarity each boon's \"weight\" in its file decides.")
                .defineList("rarityChances", List.of(75.0, 19.0, 5.0, 1.0), () -> 1.0, value -> value instanceof Number n && n.doubleValue() >= 0);
        builder.pop();

        builder.push("schedule");
        SCHEDULE_DAYS = builder
                .comment(
                        "Days of the world (counted from 0, the day it starts, as /time query day shows) on which every player gets",
                        "a choice of boons. A player who joins later gets the ones already past, one every 5 seconds.")
                .defineListAllowEmpty("days", List.of(0, 2, 4, 6, 8, 10, 12, 14, 16, 18, 20), () -> 0, value -> value instanceof Integer i && i >= 0);
        SCHEDULE_THEN_EVERY = builder
                .comment("After the last of those days, a choice every this many days (5: days 25, 30, 35, ...). 0: no more.")
                .defineInRange("thenEvery", 5, 0, 1000);
        LUCKY_DAYS = builder
                .comment("Lucky days: that day's choice has no common cards (rare, epic and legendary only).")
                .defineListAllowEmpty("luckyDays", List.of(20), () -> 20, value -> value instanceof Integer i && i >= 0);
        LUCKY_EVERY = builder
                .comment("Every this many days is lucky too (50: days 50, 100, 150, ...), when a choice falls on it. 0: none.")
                .defineInRange("luckyEvery", 50, 0, 100000);
        builder.pop();

        builder.push("bloodMoon");
        BLOOD_MOON_SCHEDULE = builder
                .comment(
                        "With Enhanced Celestials 2: book a blood moon on a fixed schedule (the mod's own random blood moons are",
                        "switched off by this mod's data). Off: blood moons come as Enhanced Celestials decides (then also remove",
                        "or override data/enhancedcelestials2defaultlunarevents/.../blood_moon.json with a data pack).")
                .define("schedule", true);
        BLOOD_MOON_EVERY_DAYS = builder
                .comment("A blood moon on the night of every Nth day (7: days 7, 14, 21, ...).")
                .defineInRange("everyDays", 7, 1, 1000);
        BLOOD_MOON_REWARDS = builder
                .comment("A player who survives a blood moon (is there when it starts or joins during it, and doesn't die before it",
                        "ends) gets a choice; only for this many blood moons. 0: no rewards.")
                .defineInRange("rewards", 0, 0, 10000);
        builder.pop();

        builder.push("treasureSense");
        TREASURE_SENSE_SECONDS = builder
                .comment("Treasure Sense: how many seconds a scan (the scan key, L by default) shows loot chests through walls.")
                .defineInRange("seconds", 30, 1, 3600);
        TREASURE_SENSE_COOLDOWN = builder
                .comment("Treasure Sense: seconds from one scan until the next can start (counted from the key press).")
                .defineInRange("cooldown", 300, 0, 86400);
        builder.pop();
        SPEC = builder.build();
    }

    private BoonConfig() {}

    private static <T> T get(ModConfigSpec.ConfigValue<T> value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static int levelsLostOnDeath() {
        return get(LEVELS_LOST_ON_DEATH);
    }

    /** {@return the chance weights of common, rare, epic and legendary cards} */
    public static double[] rarityChances() {
        List<?> list = get(RARITY_CHANCES);
        double[] chances = new double[Boon.Rarity.values().length];
        for (int i = 0; i < chances.length; i++) {
            chances[i] = i < list.size() && list.get(i) instanceof Number n ? Math.max(0, n.doubleValue()) : Boon.Rarity.values()[i].weight;
        }
        return chances;
    }

    /** {@return the listed boon days, in ascending order, without repeats} */
    public static long[] scheduleDays() {
        return get(SCHEDULE_DAYS).stream().mapToLong(Integer::longValue).sorted().distinct().toArray();
    }

    public static int scheduleThenEvery() {
        return get(SCHEDULE_THEN_EVERY);
    }

    public static long[] luckyDays() {
        return get(LUCKY_DAYS).stream().mapToLong(Integer::longValue).toArray();
    }

    public static int luckyEvery() {
        return get(LUCKY_EVERY);
    }

    public static boolean bloodMoonSchedule() {
        return get(BLOOD_MOON_SCHEDULE);
    }

    public static int bloodMoonEveryDays() {
        return get(BLOOD_MOON_EVERY_DAYS);
    }

    public static int bloodMoonRewards() {
        return get(BLOOD_MOON_REWARDS);
    }

    public static int treasureSenseSeconds() {
        return get(TREASURE_SENSE_SECONDS);
    }

    public static int treasureSenseCooldown() {
        return get(TREASURE_SENSE_COOLDOWN);
    }
}
