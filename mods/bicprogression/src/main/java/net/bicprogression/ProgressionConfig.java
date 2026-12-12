package net.bicprogression;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class ProgressionConfig {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue GATE_ENABLED;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> TIER_DAYS;
    @SuppressWarnings("unchecked")
    public static final ModConfigSpec.ConfigValue<List<? extends String>>[] TIER_MOBS = new ModConfigSpec.ConfigValue[5];

    public static final ModConfigSpec.BooleanValue SCALE_ENABLED;
    public static final ModConfigSpec.DoubleValue HEALTH_PER_TIER;
    public static final ModConfigSpec.DoubleValue DAMAGE_PER_TIER;
    public static final ModConfigSpec.DoubleValue ARMOR_PER_TIER;
    public static final ModConfigSpec.DoubleValue KNOCKBACK_RES_PER_TIER;

    public static final ModConfigSpec.BooleanValue BREAK_ENABLED;
    public static final ModConfigSpec.IntValue BREAK_FROM_TIER;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> BREAKERS;
    public static final ModConfigSpec.DoubleValue BREAK_MAX_HARDNESS;
    public static final ModConfigSpec.IntValue BREAK_INTERVAL;
    public static final ModConfigSpec.IntValue BREAK_STUCK_TICKS;
    public static final ModConfigSpec.BooleanValue BREAK_DROPS;
    public static final ModConfigSpec.BooleanValue BREAK_PROTECT_CONTAINERS;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> BREAK_BLACKLIST;

    private static final String[][] DEFAULT_MOBS = {
        {"decrepit_skeleton", "decaying_zombie", "baby_skeleton", "baby_spider", "corpse_fly", "corpse_fish",
         "restless_spirit", "spiritof_chaos", "firelight", "spirit_guide_assistant", "mr_pumpkin", "pumpkin_dunce",
         "diamond_termite"},
        {"bonescaller", "bone_imp", "bloody_gadfly", "phantom_creeper", "siamese_skeletons", "skeleton_demoman",
         "zombie_fisherman", "barrel_zombie", "dread_hound", "thornshell_crab", "mrs_pumpkin", "spirit_guide"},
        {"zombie_lumberjack", "zombie_clown", "door_knight", "scarlet_persecutor", "senor_pumpkin", "swarmer",
         "dark_vortex", "krampus_henchman"},
        {"zombie_bruiser", "skeleton_thrasher", "seared_spirit", "fallen_chaos_knight", "nightmare_stalker",
         "pumpkin_bruiser", "mother_spider", "glutton_fish"},
        {"supreme_bonescaller", "dire_hound_leader", "lifestealer", "missioner", "sir_pumpkinhead", "krampus",
         "lord_pumpkinhead"}
    };
    private static final String[] TIER_NAMES = {"tier1_weak", "tier2_common", "tier3_dangerous", "tier4_elite", "tier5_bosses"};

    static {
        B.comment("Born in Chaos mobs unlock in tiers by world day (day 1 = the first day of the world, counted from the overworld time).",
                  "Only natural spawns are gated: night spawns, chunk generation, patrols and events.",
                  "Spawners, spawn eggs, commands, structures and mobs that bosses summon are never blocked.")
            .push("tiers");
        GATE_ENABLED = B.comment("Block natural spawns of a mob until its tier's day.").define("enabled", true);
        TIER_DAYS = B.comment("The world day on which each tier opens, for tiers 1 to 5.")
            .defineList("tierDays", List.of(1, 6, 12, 20, 30), () -> 1, o -> o instanceof Integer i && i >= 1);
        for (int t = 0; t < 5; t++) {
            List<String> ids = java.util.Arrays.stream(DEFAULT_MOBS[t]).map(s -> BicProgression.BIC + ":" + s).toList();
            TIER_MOBS[t] = B.comment("Mobs of tier " + (t + 1) + ". A Born in Chaos mob not listed in any tier is never blocked.")
                .defineListAllowEmpty(TIER_NAMES[t], ids, () -> "", o -> o instanceof String);
        }
        B.pop();

        B.comment("Every Born in Chaos mob that appears gets stronger with the world's current tier.",
                  "Tier 1 adds nothing; each later tier adds the amounts below once more. A mob keeps the strength it spawned with.")
            .push("scaling");
        SCALE_ENABLED = B.define("enabled", true);
        HEALTH_PER_TIER = B.comment("Extra max health per tier, as a share of the base (0.15 = +15%).")
            .defineInRange("healthPerTier", 0.15, 0.0, 10.0);
        DAMAGE_PER_TIER = B.comment("Extra attack damage per tier, as a share of the base.")
            .defineInRange("damagePerTier", 0.10, 0.0, 10.0);
        ARMOR_PER_TIER = B.comment("Extra armor points per tier.").defineInRange("armorPerTier", 1.0, 0.0, 30.0);
        KNOCKBACK_RES_PER_TIER = B.comment("Extra knockback resistance per tier (1.0 = immune).")
            .defineInRange("knockbackResistancePerTier", 0.05, 0.0, 1.0);
        B.pop();

        B.comment("Bosses that cannot reach their target break the blocks in the way.",
                  "Respects the mobGriefing game rule.").push("blockBreaking");
        BREAK_ENABLED = B.define("enabled", true);
        BREAK_FROM_TIER = B.comment("The world tier from which bosses break blocks (1 to 5).")
            .defineInRange("fromTier", 4, 1, 5);
        BREAKERS = B.comment("Mobs that break blocks.")
            .defineListAllowEmpty("mobs", java.util.stream.Stream.of(
                    "lord_pumpkinhead", "lord_pumpkinhead_withouta_horse", "lord_the_headless", "lords_felsteed",
                    "supreme_bonescaller", "supreme_bonescaller_stage_2", "fallen_chaos_knight",
                    "lifestealer", "lifestealer_true_form", "missioner", "sir_pumpkinhead",
                    "sir_pumpkinhead_without_horse", "sir_the_headless", "krampus", "dire_hound_leader")
                .map(s -> BicProgression.BIC + ":" + s).toList(), () -> "", o -> o instanceof String);
        BREAK_MAX_HARDNESS = B.comment("The hardest block they can break. Stone 1.5, planks 2, iron block 5, obsidian 50.")
            .defineInRange("maxHardness", 5.0, 0.0, 100.0);
        BREAK_INTERVAL = B.comment("Ticks between two broken blocks (20 ticks = 1 second).")
            .defineInRange("intervalTicks", 20, 1, 1200);
        BREAK_STUCK_TICKS = B.comment("How long a boss must be stuck before it starts breaking, in ticks.")
            .defineInRange("stuckTicks", 40, 0, 1200);
        BREAK_DROPS = B.comment("Broken blocks drop as items.").define("dropBlocks", true);
        BREAK_PROTECT_CONTAINERS = B.comment("Never break blocks with a block entity (chests, furnaces, spawners...).")
            .define("protectBlockEntities", true);
        BREAK_BLACKLIST = B.comment("Blocks that are never broken. Entries starting with # are block tags.")
            .defineListAllowEmpty("blacklist", List.of("minecraft:bedrock", "minecraft:barrier", "minecraft:end_portal_frame",
                    "minecraft:reinforced_deepslate", "#minecraft:beds", "#minecraft:wither_immune"), () -> "", o -> o instanceof String);
        B.pop();
    }

    public static final ModConfigSpec SPEC = B.build();

    private ProgressionConfig() {}
}
