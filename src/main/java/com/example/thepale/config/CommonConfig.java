package com.example.thepale.config;

import java.util.List;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Common config (config/thepale-common.toml): the world itself, so the server's copy is the one that counts.
 * Every radius is measured from (0, 0) in a circle. Changing the world radii after chunks have generated leaves
 * seams between old and new terrain.
 */
public final class CommonConfig {
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.DoubleValue LAND_FALLOFF_START;
    private static final ModConfigSpec.DoubleValue LAND_END;
    private static final ModConfigSpec.DoubleValue OCEAN_CONTINENTALNESS;
    private static final ModConfigSpec.DoubleValue OCEAN_VARIABILITY;
    private static final ModConfigSpec.DoubleValue PALE_BIOME_RADIUS;
    private static final ModConfigSpec.DoubleValue COAST_ROUGHNESS;
    private static final ModConfigSpec.BooleanValue THREE_ISLANDS;
    private static final ModConfigSpec.DoubleValue TEMPERATURE_ZONES;
    private static final ModConfigSpec.DoubleValue HUMIDITY_ZONES;
    private static final ModConfigSpec.DoubleValue CLIMATE_RADIUS;
    private static final ModConfigSpec.DoubleValue COOL_NORTH_START;
    private static final ModConfigSpec.DoubleValue COOL_NORTH_CHILL;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> COOL_NORTH_EXCLUDED;
    private static final ModConfigSpec.IntValue MAX_STRUCTURE_SPACING;
    private static final ModConfigSpec.BooleanValue SEARCH_SEED;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> REQUIRED_STRUCTURES;
    private static final ModConfigSpec.IntValue MAX_SEARCH_SECONDS;
    private static final ModConfigSpec.BooleanValue PIN_MISSING_STRUCTURES;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> FROZEN_ISLAND_ONLY_STRUCTURES;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> KEEP_AWAY_FROM_VILLAGES;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> VILLAGE_STRUCTURE_SETS;
    private static final ModConfigSpec.IntValue VILLAGE_CLEARANCE;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> PINNED_BIOMES;
    private static final ModConfigSpec.IntValue PINNED_BIOME_RADIUS;
    private static final ModConfigSpec.IntValue PINNED_ON_MILD;
    private static final ModConfigSpec.IntValue PINNED_ON_HOT;
    private static final ModConfigSpec.IntValue PINNED_ON_COLD;
    private static final ModConfigSpec.DoubleValue POISON_START;
    private static final ModConfigSpec.DoubleValue POISON_FULL;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> FROZEN_ISLAND_ONLY_FEATURES;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> HOT_ISLAND_ONLY_FEATURES;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> NOT_ON_STARTER_ISLAND;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> FROZEN_ISLAND_ONLY_MOBS;
    private static final ModConfigSpec.ConfigValue<List<? extends Number>> RAMPAGE_SPEED_BONUS;
    private static final ModConfigSpec.IntValue DARK_METAL_SET_STRENGTH;
    private static final ModConfigSpec.BooleanValue ANCHOR_KEEPS_INVENTORY;
    private static final ModConfigSpec.IntValue BOON_LEVELS_LOST_ON_DEATH;
    private static final ModConfigSpec.ConfigValue<List<? extends Double>> BOON_RARITY_CHANCES;
    private static final ModConfigSpec.BooleanValue COLOSSUS_ENABLED;
    private static final ModConfigSpec.BooleanValue COLOSSUS_INVULNERABLE;
    private static final ModConfigSpec.DoubleValue COLOSSUS_WALK_SPEED;
    private static final ModConfigSpec.BooleanValue COLOSSUS_BREAK_SOFT_BLOCKS;
    private static final ModConfigSpec.BooleanValue COLOSSUS_SLEEP_AT_NIGHT;
    private static final ModConfigSpec.IntValue COLOSSUS_MAX_RIDERS;
    private static final ModConfigSpec.BooleanValue COLOSSUS_RIDER_STEERING;
    private static final ModConfigSpec.BooleanValue COLOSSUS_EVENTS;
    private static final ModConfigSpec.DoubleValue COLOSSUS_EVENT_MIN_MINUTES;
    private static final ModConfigSpec.DoubleValue COLOSSUS_EVENT_MAX_MINUTES;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("world");
        LAND_FALLOFF_START = builder
                .comment("Radius up to which terrain is untouched. From here land sinks into the ocean.")
                .defineInRange("landFalloffStartRadius", 1050.0, 0.0, 30_000_000.0);
        LAND_END = builder
                .comment("Radius where land ends. Past it there is only ocean. Treated as landFalloffStartRadius + 1 if lower.")
                .defineInRange("landEndRadius", 1250.0, 0.0, 30_000_000.0);
        OCEAN_CONTINENTALNESS = builder
                .comment(
                        "Continentalness the ocean past landEndRadius is pulled toward. -0.75 is deep ocean in vanilla and Terralith.",
                        "Do not go below -0.85: with Terralith, values under about -0.92 are its island zone and make land.")
                .defineInRange("oceanContinentalness", -0.75, -1.2, 1.0);
        OCEAN_VARIABILITY = builder
                .comment("How much of the normal continentalness still varies the ocean past landEndRadius (0 = flat target, 1 = no change).")
                .defineInRange("oceanVariability", 0.15, 0.0, 1.0);
        PALE_BIOME_RADIUS = builder
                .comment("Radius from which the Overworld is entirely the Pale biome.")
                .defineInRange("paleBiomeRadius", 1300.0, 0.0, 30_000_000.0);
        COAST_ROUGHNESS = builder
                .comment(
                        "How ragged the island's outline is: every radius here (and the fog wall's) is stretched or shrunk by up to",
                        "this share depending on the direction, in a pattern of lobes, bays and headlands that differs with the seed.",
                        "0 = a circle. Fixed for each world when it is created (saved in thepale-world.json); worlds from before",
                        "this setting stay round.")
                .defineInRange("coastRoughness", 0.25, 0.0, 0.6);
        THREE_ISLANDS = builder
                .comment(
                        "New worlds get three islands: a mild starter island at (0, 0), a hot one 3500 to 4500 blocks south and a",
                        "frozen one as far north, each 1000 to 1500 blocks in radius, with the Pale between them. false = one island.",
                        "With three islands the radii in this file are measured from each island's coast: landEndRadius is the",
                        "coast itself, paleBiomeRadius 50 past it, and so on. Fixed for each world when it is created.")
                .define("threeIslands", true);
        builder.pop();

        builder.push("climate");
        TEMPERATURE_ZONES = builder
                .comment(
                        "Cold north (-Z), hot south (+Z): how much the place on the island decides the temperature, from 0 (the seed",
                        "decides, as in vanilla) to 1 (only the place does). In between, the seed's noise still varies it locally.",
                        "The south-east ends up the hottest, so the wet south-west keeps its jungles. Negative swaps north and south.")
                .defineInRange("temperatureZones", 0.7, -1.0, 1.0);
        HUMIDITY_ZONES = builder
                .comment(
                        "Wet west (-X), dry east (+X): how much the place on the island decides the humidity, 0 to 1 as above.",
                        "Negative swaps west and east.")
                .defineInRange("humidityZones", 0.6, -1.0, 1.0);
        CLIMATE_RADIUS = builder
                .comment(
                        "Distance from (0, 0) at which the zones are at their extremes. Between there and the centre they change",
                        "evenly. Only affects newly generated chunks; already generated ones keep their biomes.")
                .defineInRange("climateRadius", 1000.0, 1.0, 30_000_000.0);
        COOL_NORTH_START = builder
                .comment(
                        "The starter island's cool north: from this far north of the centre (as a share of the way to the island's",
                        "climate edge, 0.8 of its radius) the climate gets cooler, and besides the temperate biomes the cool ones",
                        "that never snow may come up there too (Terralith's Yosemite, Yellowstone, caldera, lavender forest, shield,",
                        "moonlight grove, lush valley, birch taiga, windswept hills and the like). Snowy, icy and frozen biomes never",
                        "do. 1 turns the cool north off. Three-island worlds only; only affects newly generated chunks.")
                .defineInRange("coolNorthStart", 0.6, 0.0, 1.0);
        COOL_NORTH_CHILL = builder
                .comment(
                        "How much colder the cool north gets at its far end, in climate temperature units (vanilla's temperate band",
                        "is 0.35 wide). It grows evenly from 0 where the cool north starts.")
                .defineInRange("coolNorthChill", 0.25, 0.0, 1.0);
        COOL_NORTH_EXCLUDED = builder
                .comment(
                        "Cool biomes kept out of the cool north anyway: wintry-looking ones not tagged snowy, and bare rocky hills.",
                        "One biome id per line.")
                .defineListAllowEmpty("coolNorthExcluded", List.of("terralith:skylands_winter", "terralith:alpine_highlands", "terralith:forested_highlands", "minecraft:windswept_hills", "minecraft:windswept_gravelly_hills", "minecraft:windswept_forest", "terralith:windswept_spires", "terralith:white_cliffs"), () -> "", value -> value instanceof String);
        builder.pop();

        builder.push("structures");
        MAX_STRUCTURE_SPACING = builder
                .comment(
                        "Overworld structures normally spaced wider than this many chunks apart (woodland mansions: 80, Born in Chaos:",
                        "up to 200) are spaced this far apart instead, so they get a few tries on the island. Their biome rules stay.",
                        "0 leaves every structure as it is. Only affects newly generated chunks.")
                .defineInRange("maxStructureSpacing", 40, 0, 4096);
        SEARCH_SEED = builder
                .comment(
                        "When a new world is created with a random seed (the seed field left empty), try seeds until one puts every",
                        "structure in requiredStructures on the island, and use it. A seed you type in is kept; the mod only tells you",
                        "what's missing on it. Existing worlds are never touched.")
                .define("searchSeed", true);
        REQUIRED_STRUCTURES = builder
                .comment(
                        "Structures the seed search wants on the island. One line per requirement; a line is met by any of the",
                        "structures in it, separated by |, and a name ending in * means every structure whose name starts with it",
                        "(minecraft:village_* = any village). Lines naming only structures from mods that aren't installed are",
                        "skipped. /thepale survey lists the structures your game has.")
                .defineListAllowEmpty("requiredStructures", List.of(
                        "minecraft:village_*|terralith:fortified_*",
                        "minecraft:desert_pyramid",
                        "minecraft:jungle_pyramid",
                        "minecraft:swamp_hut|terralith:witch_hut",
                        "minecraft:igloo|terralith:igloo",
                        "minecraft:mansion",
                        "minecraft:monument",
                        "minecraft:ancient_city",
                        "minecraft:trial_chambers",
                        "minecraft:pillager_outpost",
                        "minecraft:trail_ruins",
                        "born_in_chaos_v1:dark_tower_*",
                        "born_in_chaos_v1:clown_caravan_*",
                        "born_in_chaos_v1:observation_tower_*",
                        "born_in_chaos_v1:farm",
                        "born_in_chaos_v1:firewell",
                        "born_in_chaos_v1:mound_of_hounds",
                        "born_in_chaos_v1:infernal_pumpkin",
                        "born_in_chaos_v1:grave*"), () -> "", value -> value instanceof String);
        MAX_SEARCH_SECONDS = builder
                .comment("How long the seed search may take before it settles for the seed that came closest.")
                .defineInRange("maxSearchSeconds", 60, 1, 3600);
        PIN_MISSING_STRUCTURES = builder
                .comment(
                        "For a new world, whatever in requiredStructures still isn't on the island (with any seed, your own too) gets",
                        "one try of its structure set moved to a spot on the island where it fits: the right biome and workable",
                        "ground. A structure whose biome isn't on the island at all can't be placed. Saved with the world",
                        "(thepale-structure-pins.json).")
                .define("pinMissingStructures", true);
        FROZEN_ISLAND_ONLY_STRUCTURES = builder
                .comment(
                        "Structures that generate only on the frozen northern island when the world has three islands; anywhere",
                        "else in the Overworld they don't start. Their own biome rules still apply on that island. The seed search",
                        "and the pins respect this. One structure id per line; * matches any run of characters",
                        "(born_in_chaos_v1:dark_tower_* = Born in Chaos's dark towers). Only affects newly generated chunks.")
                .defineListAllowEmpty("frozenIslandOnlyStructures", List.of("born_in_chaos_v1:dark_tower_*"), () -> "", value -> value instanceof String);
        KEEP_AWAY_FROM_VILLAGES = builder
                .comment(
                        "Structures that never start within villageClearance chunks of a village (of any set in villageStructureSets).",
                        "Vanilla keeps its pillager outposts away from its own villages only, so Terralith's fortified villages",
                        "got pillager towers in the middle. One structure id per line; * matches any run of characters.",
                        "Only affects newly generated chunks.")
                .defineListAllowEmpty("keepAwayFromVillages", List.of("minecraft:pillager_outpost", "terralith:desert_outpost"), () -> "", value -> value instanceof String);
        VILLAGE_STRUCTURE_SETS = builder
                .comment(
                        "Structure sets whose structures count as villages for keepAwayFromVillages (minecraft:villages = the",
                        "vanilla villages, terralith:rare_village = Terralith's fortified and fortified desert villages).")
                .defineListAllowEmpty("villageStructureSets", List.of("minecraft:villages", "terralith:rare_village"), () -> "", value -> value instanceof String);
        VILLAGE_CLEARANCE = builder
                .comment(
                        "How many chunks keepAwayFromVillages structures stay from the spot a village tries (in a square, as",
                        "vanilla's own 10 chunks between outposts and villages). 0 turns this off.")
                .defineInRange("villageClearance", 10, 0, 64);
        builder.pop();

        builder.push("biomes");
        PINNED_BIOMES = builder
                .comment(
                        "Rare biomes a new world may get as a patch on a given island. Each world draws a few of each island's lines",
                        "at random (pinnedOnMild, pinnedOnHot, pinnedOnCold), so every world has a different mix. For each one drawn",
                        "the mod looks over the island for the spot whose terrain suits the biome best (cliffs for cliff biomes, flat",
                        "inland ground for flat ones, peaks for peak biomes) and makes a patch of it there. Seas, rivers, beaches and",
                        "the caves under the patch keep their own biomes. Format: island:biome, island being mild (the starter",
                        "island), hot or cold. Saved with the world (thepale-biome-pins.json): existing worlds are never touched, and",
                        "deleting the file un-pins them for chunks generated from then on.")
                .defineListAllowEmpty("pinnedBiomes", List.of(
                        "mild:terralith:yosemite_cliffs",
                        "mild:terralith:yellowstone",
                        "mild:terralith:blooming_valley",
                        "mild:terralith:caldera",
                        "mild:terralith:valley_clearing",
                        "mild:terralith:lavender_forest",
                        "mild:terralith:moonlight_grove",
                        "cold:terralith:glacial_chasm",
                        "cold:terralith:emerald_peaks",
                        "cold:terralith:snowy_shield",
                        "cold:terralith:ice_marsh",
                        "cold:terralith:frozen_cliffs"), () -> "", value -> value instanceof String);
        PINNED_ON_MILD = builder
                .comment("How many of the mild lines of pinnedBiomes each new world draws (all of them if there are fewer).")
                .defineInRange("pinnedOnMild", 3, 0, 64);
        PINNED_ON_HOT = builder
                .comment("The same for the hot island.")
                .defineInRange("pinnedOnHot", 2, 0, 64);
        PINNED_ON_COLD = builder
                .comment("The same for the cold island.")
                .defineInRange("pinnedOnCold", 2, 0, 64);
        PINNED_BIOME_RADIUS = builder
                .comment("Rough radius in blocks of each pinned biome patch (its edge is wavy, from 75% to 125% of this).")
                .defineInRange("pinnedBiomeRadius", 96, 16, 512);
        builder.pop();

        builder.push("poison");
        POISON_START = builder
                .comment("Radius where the poison starts (Overworld, survival and adventure only).")
                .defineInRange("poisonStartRadius", 1500.0, 0.0, 30_000_000.0);
        POISON_FULL = builder
                .comment("Radius where the poison reaches full strength. Treated as poisonStartRadius + 1 if lower.")
                .defineInRange("poisonFullRadius", 2000.0, 0.0, 30_000_000.0);
        builder.pop();

        builder.push("ores");
        FROZEN_ISLAND_ONLY_FEATURES = builder
                .comment(
                        "Placed features (ores and the like) that generate only on the frozen northern island when the world has",
                        "three islands; on the starter and hot islands, and in the Pale nearest them, they are skipped. One feature",
                        "id per line; * matches any run of characters (oritech:ore_* = Oritech's nickel and platinum, oritech:uranium_*",
                        "= its uranium). The server log lists which features matched at start-up. Overworld only (the End keeps its",
                        "platinum). Only affects newly generated chunks; one-island worlds are untouched.")
                .defineListAllowEmpty("frozenIslandOnlyFeatures", List.of("oritech:ore_*", "oritech:uranium_*", "create_new_age:thorium_ore"), () -> "", value -> value instanceof String);
        HOT_ISLAND_ONLY_FEATURES = builder
                .comment(
                        "The same for the hot southern island: these placed features generate there and nowhere else in the",
                        "Overworld (oritech:oil_spring* = Oritech's oil springs). Same patterns as frozenIslandOnlyFeatures.",
                        "Create Diesel Generators' oil isn't a feature: The Pale limits it to desert, badlands and savanna biomes",
                        "through the createdieselgenerators:oil_biomes tag instead.")
                .defineListAllowEmpty("hotIslandOnlyFeatures", List.of("oritech:oil_spring*"), () -> "", value -> value instanceof String);
        builder.pop();

        builder.push("mobs");
        NOT_ON_STARTER_ISLAND = builder
                .comment(
                        "Hostile mobs that never appear on the starter island when the world has three islands: natural spawns,",
                        "spawners, mod events, all of them. Only hostile mobs (monster category) are stopped, and spawn eggs and",
                        "/summon still work. Mobs already in the world are left alone. One entity id per line; * matches any run",
                        "of characters (born_in_chaos_v1:* = every hostile mob from Born in Chaos); a line starting with ! is an exception",
                        "(the player's own summoned allies). The server log lists the matches.")
                .defineListAllowEmpty("notOnStarterIsland", List.of("born_in_chaos_v1:*", "!born_in_chaos_v1:controlled_*", "!born_in_chaos_v1:*_controlled"), () -> "", value -> value instanceof String);
        FROZEN_ISLAND_ONLY_MOBS = builder
                .comment(
                        "Mobs that appear only on the frozen northern island when the world has three islands: on the starter and",
                        "hot islands, in the Pale and in the other dimensions they don't spawn (natural spawns, spawners, mod events,",
                        "summons). Born in Chaos' Transmuting Elixir is refused on an Infernal Evil Pumpkin away from the north, so",
                        "the elixir and the pumpkin are kept. Spawn eggs and /summon still work, and mobs already in the world are",
                        "left alone. Same patterns as notOnStarterIsland (* and ! exceptions). The server log lists the matches.")
                .defineListAllowEmpty("frozenIslandOnlyMobs", List.of(
                        "born_in_chaos_v1:lord_pumpkinhead*",
                        "born_in_chaos_v1:krampus",
                        "born_in_chaos_v1:missioner",
                        "born_in_chaos_v1:nightmare_stalker",
                        "born_in_chaos_v1:dire_hound_leader",
                        "born_in_chaos_v1:lifestealer*",
                        "born_in_chaos_v1:mother_spider"), () -> "", value -> value instanceof String);
        builder.pop();

        builder.push("effects");
        RAMPAGE_SPEED_BONUS = builder
                .comment(
                        "Movement speed bonus of Born in Chaos' Rampage, in percent, for its five levels from Light to Rampant",
                        "(Born in Chaos itself gives 15, 30, 50, 75, 100). Applies to every source of Rampage: the Great Reaper Axe,",
                        "the full Dark Metal set at low health and the potion. Damage and attack speed stay as Born in Chaos has them.",
                        "An effect already running keeps its old bonus until it ends.")
                .defineList("rampageSpeedBonus", List.<Number>of(5.0, 10.0, 15.0, 20.0, 25.0), () -> 0.0,
                        value -> value instanceof Number n && n.doubleValue() >= 0.0 && n.doubleValue() <= 1000.0);
        DARK_METAL_SET_STRENGTH = builder
                .comment(
                        "Level of Strength a player gets while wearing all four pieces of Born in Chaos' Dark Metal armour",
                        "(1 = Strength I). 0 turns this off. Strength also keeps the Dark Warblade from making its wielder tired.")
                .defineInRange("darkMetalSetStrength", 1, 0, 5);
        builder.pop();

        builder.push("respawn");
        ANCHOR_KEEPS_INVENTORY = builder
                .comment(
                        "A player whose spawn point is a charged respawn anchor in the Nether keeps their inventory and",
                        "experience on death. Curios slots (Elytra Slot) drop as usual.")
                .define("anchorKeepsInventory", true);
        builder.pop();

        builder.push("boons");
        BOON_LEVELS_LOST_ON_DEATH = builder
                .comment(
                        "Boons: some quests give a choice of three random rewards (/thepale boon offer @p). Perks are kept by",
                        "level; on each death this many random perk levels are lost (0 = never; none either with the keepInventory",
                        "game rule). The pool itself is in the mod's data: data/thepale/thepale_boons/*.json (a data pack can change it).")
                .defineInRange("levelsLostOnDeath", 1, 0, 100);
        BOON_RARITY_CHANCES = builder
                .comment(
                        "The chance of each card being common, rare, epic and legendary, in that order (weights: they need not",
                        "add up to 100). Within a rarity each boon's \"weight\" in its file decides.")
                .defineList("rarityChances", List.of(75.0, 19.0, 5.0, 1.0), () -> 1.0, value -> value instanceof Number n && n.doubleValue() >= 0);
        builder.pop();

        builder.push("colossus");
        COLOSSUS_ENABLED = builder
                .comment(
                        "The Frost Colossus: a peaceful stone giant, about 30 blocks tall. Now and then it walks out of the Pale,",
                        "across the northern island and back into the Pale, with diamonds on its shoulders (see the event settings).",
                        "There is only ever one. false = it never appears, and one that is already in the world goes away.")
                .define("enabled", true);
        COLOSSUS_INVULNERABLE = builder
                .comment(
                        "Nothing hurts it: a hit only makes it turn its head and hum, and /kill does nothing to it. A creative",
                        "player who hits it while sneaking still removes it.",
                        "false = it has 400 health and can be killed like any mob; it drops nothing either way.")
                .define("invulnerable", true);
        COLOSSUS_WALK_SPEED = builder
                .comment("How fast it walks, in blocks per second. One of its steps is 5 blocks long.")
                .defineInRange("walkSpeed", 2.0, 0.2, 6.0);
        COLOSSUS_BREAK_SOFT_BLOCKS = builder
                .comment(
                        "false = it never changes a block. true = where a foot comes down it flattens snow layers, grass, flowers",
                        "and leaves (nothing else, and only if the mobGriefing game rule allows it).")
                .define("breakSoftBlocks", false);
        COLOSSUS_SLEEP_AT_NIGHT = builder
                .comment(
                        "At night and in a thunderstorm it sits down and sleeps until morning, unless somebody is riding it.",
                        "Right-clicking it wakes it up.")
                .define("sleepAtNight", true);
        COLOSSUS_MAX_RIDERS = builder
                .comment("How many players can ride on its shoulders at once (one on each). 0 = nobody can climb on.")
                .defineInRange("maxRiders", 2, 0, 2);
        COLOSSUS_RIDER_STEERING = builder
                .comment(
                        "A rider can point the way: look at a place on the island and press jump, and the colossus walks",
                        "there. false = it only ever wanders where it likes.")
                .define("riderSteering", true);
        COLOSSUS_EVENTS = builder
                .comment(
                        "The colossus's walk: every eventMinMinutes to eventMaxMinutes of play, if somebody is on the northern",
                        "(cold) island, it comes out of the Pale beyond the coast, wades through the sea, crosses the island in a",
                        "straight line past that player with diamond crystals on its shoulders and back (mined with an iron",
                        "pickaxe or better), and wades back into the Pale on the far side. It stops at the coast while anybody is",
                        "on it. Everyone is told in chat when it comes and when it goes. The world around it stays loaded while it",
                        "walks (a few chunks). false = it never comes by itself (/thepale colossus event still sends it).")
                .define("events", true);
        COLOSSUS_EVENT_MIN_MINUTES = builder
                .comment("The shortest time between two walks, in minutes of play (the server running).")
                .defineInRange("eventMinMinutes", 60.0, 1.0, 10_000.0);
        COLOSSUS_EVENT_MAX_MINUTES = builder
                .comment("The longest time between two walks, in minutes. Below eventMinMinutes, eventMinMinutes is used.")
                .defineInRange("eventMaxMinutes", 120.0, 1.0, 10_000.0);
        builder.pop();

        SPEC = builder.build();
    }

    public record Settings(
            double landFalloffStart,
            double landEnd,
            double oceanContinentalness,
            double oceanVariability,
            double paleBiomeRadius,
            double coastRoughness,
            boolean threeIslands,
            double temperatureZones,
            double humidityZones,
            double climateRadius,
            double coolNorthStart,
            double coolNorthChill,
            List<String> coolNorthExcluded,
            int maxStructureSpacing,
            boolean searchSeed,
            List<String> requiredStructures,
            int maxSearchSeconds,
            boolean pinMissingStructures,
            List<String> frozenIslandOnlyStructures,
            List<String> keepAwayFromVillages,
            List<String> villageStructureSets,
            int villageClearance,
            List<String> pinnedBiomes,
            int pinnedBiomeRadius,
            int pinnedOnMild,
            int pinnedOnHot,
            int pinnedOnCold,
            double poisonStart,
            double poisonFull,
            List<String> frozenIslandOnlyFeatures,
            List<String> hotIslandOnlyFeatures,
            List<String> notOnStarterIsland,
            List<String> frozenIslandOnlyMobs,
            List<Double> rampageSpeedBonus,
            int darkMetalSetStrength,
            boolean anchorKeepsInventory,
            Colossus colossus) {}

    /** The [colossus] section: the Frost Colossus. */
    public record Colossus(
            boolean enabled,
            boolean invulnerable,
            double walkSpeed,
            boolean breakSoftBlocks,
            boolean sleepAtNight,
            int maxRiders,
            boolean riderSteering,
            boolean events,
            double eventMinMinutes,
            double eventMaxMinutes) {}

    private static volatile Settings current = read(true);

    /** {@return how many random perk levels a death takes away} */
    public static int boonLevelsLostOnDeath() {
        return SPEC.isLoaded() ? BOON_LEVELS_LOST_ON_DEATH.get() : BOON_LEVELS_LOST_ON_DEATH.getDefault();
    }

    /** {@return the chance weights of common, rare, epic and legendary boon cards} */
    public static double[] boonRarityChances() {
        List<?> list = SPEC.isLoaded() ? BOON_RARITY_CHANCES.get() : List.of();
        double[] chances = new double[com.example.thepale.boons.Boon.Rarity.values().length];
        for (int i = 0; i < chances.length; i++) {
            chances[i] = i < list.size() && list.get(i) instanceof Number n ? Math.max(0, n.doubleValue())
                    : com.example.thepale.boons.Boon.Rarity.values()[i].weight;
        }
        return chances;
    }

    /** {@return the current settings; the defaults until the config file has been loaded} */
    public static Settings get() {
        return current;
    }

    public static void onLoad(ModConfigEvent.Loading event) {
        refresh(event.getConfig());
    }

    public static void onReload(ModConfigEvent.Reloading event) {
        refresh(event.getConfig());
    }

    private static void refresh(ModConfig config) {
        if (config.getSpec() == SPEC) {
            current = read(false);
            com.example.thepale.EffectTweaks.onConfigChanged();
        }
    }

    private static Settings read(boolean defaults) {
        double falloffStart = value(LAND_FALLOFF_START, defaults);
        double poisonStart = value(POISON_START, defaults);
        return new Settings(
                falloffStart,
                Math.max(value(LAND_END, defaults), falloffStart + 1.0),
                value(OCEAN_CONTINENTALNESS, defaults),
                value(OCEAN_VARIABILITY, defaults),
                value(PALE_BIOME_RADIUS, defaults),
                value(COAST_ROUGHNESS, defaults),
                defaults ? THREE_ISLANDS.getDefault() : THREE_ISLANDS.get(),
                value(TEMPERATURE_ZONES, defaults),
                value(HUMIDITY_ZONES, defaults),
                value(CLIMATE_RADIUS, defaults),
                value(COOL_NORTH_START, defaults),
                value(COOL_NORTH_CHILL, defaults),
                List.copyOf(defaults ? COOL_NORTH_EXCLUDED.getDefault() : COOL_NORTH_EXCLUDED.get()),
                defaults ? MAX_STRUCTURE_SPACING.getDefault() : MAX_STRUCTURE_SPACING.get(),
                defaults ? SEARCH_SEED.getDefault() : SEARCH_SEED.get(),
                List.copyOf(defaults ? REQUIRED_STRUCTURES.getDefault() : REQUIRED_STRUCTURES.get()),
                defaults ? MAX_SEARCH_SECONDS.getDefault() : MAX_SEARCH_SECONDS.get(),
                defaults ? PIN_MISSING_STRUCTURES.getDefault() : PIN_MISSING_STRUCTURES.get(),
                List.copyOf(defaults ? FROZEN_ISLAND_ONLY_STRUCTURES.getDefault() : FROZEN_ISLAND_ONLY_STRUCTURES.get()),
                List.copyOf(defaults ? KEEP_AWAY_FROM_VILLAGES.getDefault() : KEEP_AWAY_FROM_VILLAGES.get()),
                List.copyOf(defaults ? VILLAGE_STRUCTURE_SETS.getDefault() : VILLAGE_STRUCTURE_SETS.get()),
                defaults ? VILLAGE_CLEARANCE.getDefault() : VILLAGE_CLEARANCE.get(),
                List.copyOf(defaults ? PINNED_BIOMES.getDefault() : PINNED_BIOMES.get()),
                defaults ? PINNED_BIOME_RADIUS.getDefault() : PINNED_BIOME_RADIUS.get(),
                defaults ? PINNED_ON_MILD.getDefault() : PINNED_ON_MILD.get(),
                defaults ? PINNED_ON_HOT.getDefault() : PINNED_ON_HOT.get(),
                defaults ? PINNED_ON_COLD.getDefault() : PINNED_ON_COLD.get(),
                poisonStart,
                Math.max(value(POISON_FULL, defaults), poisonStart + 1.0),
                List.copyOf(defaults ? FROZEN_ISLAND_ONLY_FEATURES.getDefault() : FROZEN_ISLAND_ONLY_FEATURES.get()),
                List.copyOf(defaults ? HOT_ISLAND_ONLY_FEATURES.getDefault() : HOT_ISLAND_ONLY_FEATURES.get()),
                List.copyOf(defaults ? NOT_ON_STARTER_ISLAND.getDefault() : NOT_ON_STARTER_ISLAND.get()),
                List.copyOf(defaults ? FROZEN_ISLAND_ONLY_MOBS.getDefault() : FROZEN_ISLAND_ONLY_MOBS.get()),
                (defaults ? RAMPAGE_SPEED_BONUS.getDefault() : RAMPAGE_SPEED_BONUS.get()).stream()
                        .map(Number::doubleValue).toList(),
                defaults ? DARK_METAL_SET_STRENGTH.getDefault() : DARK_METAL_SET_STRENGTH.get(),
                defaults ? ANCHOR_KEEPS_INVENTORY.getDefault() : ANCHOR_KEEPS_INVENTORY.get(),
                new Colossus(
                        defaults ? COLOSSUS_ENABLED.getDefault() : COLOSSUS_ENABLED.get(),
                        defaults ? COLOSSUS_INVULNERABLE.getDefault() : COLOSSUS_INVULNERABLE.get(),
                        value(COLOSSUS_WALK_SPEED, defaults),
                        defaults ? COLOSSUS_BREAK_SOFT_BLOCKS.getDefault() : COLOSSUS_BREAK_SOFT_BLOCKS.get(),
                        defaults ? COLOSSUS_SLEEP_AT_NIGHT.getDefault() : COLOSSUS_SLEEP_AT_NIGHT.get(),
                        defaults ? COLOSSUS_MAX_RIDERS.getDefault() : COLOSSUS_MAX_RIDERS.get(),
                        defaults ? COLOSSUS_RIDER_STEERING.getDefault() : COLOSSUS_RIDER_STEERING.get(),
                        defaults ? COLOSSUS_EVENTS.getDefault() : COLOSSUS_EVENTS.get(),
                        value(COLOSSUS_EVENT_MIN_MINUTES, defaults),
                        value(COLOSSUS_EVENT_MAX_MINUTES, defaults)));
    }

    private static double value(ModConfigSpec.DoubleValue value, boolean useDefault) {
        return useDefault ? value.getDefault() : value.get();
    }
}
