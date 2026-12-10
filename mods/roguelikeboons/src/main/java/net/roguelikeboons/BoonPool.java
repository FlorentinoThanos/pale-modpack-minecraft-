package net.roguelikeboons;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import org.slf4j.Logger;

/**
 * Every boon there is, read from the data packs ({@code data/<namespace>/roguelike_boons/*.json}), and the draw of three.
 *
 * <p>A file:
 * <pre>
 * { "rarity": "common", "max_level": 5, "icon": "minecraft:golden_apple",
 *   "attribute": "minecraft:generic.max_health", "amount": 2, "operation": "add_value" }
 * </pre>
 * Instead of {@code attribute}: {@code "attributes": [{...}, ...]} (several per level), {@code "item"} with {@code "count"}
 * (a gift; {@code max_level} 0), {@code "loot_table"} (a gift from a loot table) or {@code "special"} ({@code lifesteal},
 * {@code second_wind}, {@code long_potions}, {@code deep_pockets}, {@code beacon_path}, {@code undying_soul}, {@code treasure_sense}, {@code vein_miner}, {@code quick_digestion}, {@code endless_quiver}, {@code golden_durability}). {@code "weight"} (default 10) makes a boon more or less likely within its
 * rarity, {@code "enabled": false} takes it out, {@code "requires_mods": [...]} keeps it only with those mods. Names and descriptions come from the language files:
 * {@code boon.<namespace>.<name>} and {@code boon.<namespace>.<name>.desc}.
 */
public final class BoonPool extends SimpleJsonResourceReloadListener {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile Map<ResourceLocation, Boon> boons = Map.of();

    private BoonPool() {
        super(new Gson(), "roguelike_boons");
    }

    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new BoonPool());
    }

    public static Boon get(ResourceLocation id) {
        return boons.get(id);
    }

    public static Collection<Boon> all() {
        return boons.values();
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, Boon> read = new LinkedHashMap<>();
        files.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            try {
                JsonObject json = GsonHelper.convertToJsonObject(entry.getValue(), "boon");
                if (!GsonHelper.getAsBoolean(json, "enabled", true)) return;
                // "requires_mods": ["cold_sweat"]: left out quietly when one of them isn't installed.
                if (json.has("requires_mods")) {
                    for (JsonElement mod : GsonHelper.getAsJsonArray(json, "requires_mods")) {
                        if (!net.neoforged.fml.ModList.get().isLoaded(mod.getAsString())) return;
                    }
                }
                read.put(entry.getKey(), parse(entry.getKey(), json));
            } catch (RuntimeException e) {
                LOGGER.error("[roguelikeboons] Boon {} is broken and left out: {}", entry.getKey(), e.getMessage());
            }
        });
        boons = Map.copyOf(read);
        LOGGER.info("[roguelikeboons] {} boons in the pool", read.size());
    }

    private static Boon parse(ResourceLocation id, JsonObject json) {
        Boon.Rarity rarity = Boon.Rarity.valueOf(GsonHelper.getAsString(json, "rarity", "common").toUpperCase(Locale.ROOT));
        int maxLevel = GsonHelper.getAsInt(json, "max_level", 1);
        int weight = Math.max(1, GsonHelper.getAsInt(json, "weight", 10));
        List<Boon.AttributeBonus> attributes = new ArrayList<>();
        Item item = Items.AIR;
        int count = 1;
        ResourceLocation lootTable = null;
        String special = "";
        String kind;
        if (json.has("attribute")) {
            kind = "attribute";
            attributes.add(attribute(json));
        } else if (json.has("attributes")) {
            kind = "attribute";
            JsonArray array = GsonHelper.getAsJsonArray(json, "attributes");
            for (JsonElement element : array) {
                attributes.add(attribute(GsonHelper.convertToJsonObject(element, "attribute")));
            }
        } else if (json.has("item")) {
            kind = "item";
            item = item(GsonHelper.getAsString(json, "item"));
            count = GsonHelper.getAsInt(json, "count", 1);
            maxLevel = GsonHelper.getAsInt(json, "max_level", 0);
        } else if (json.has("loot_table")) {
            kind = "loot_table";
            lootTable = ResourceLocation.parse(GsonHelper.getAsString(json, "loot_table"));
            maxLevel = GsonHelper.getAsInt(json, "max_level", 0);
        } else if (json.has("special")) {
            kind = "special";
            special = GsonHelper.getAsString(json, "special");
            if (!Set.of(BoonEffects.LIFESTEAL, BoonEffects.SECOND_WIND, BoonEffects.LONG_POTIONS, "deep_pockets", "beacon_path", "undying_soul", "treasure_sense", "vein_miner", "quick_digestion", "endless_quiver", "golden_durability").contains(special)) {
                throw new IllegalArgumentException("unknown special \"" + special + "\"");
            }
        } else {
            throw new IllegalArgumentException("needs attribute, attributes, item, loot_table or special");
        }
        Item icon = json.has("icon") ? item(GsonHelper.getAsString(json, "icon")) : item != Items.AIR ? item : Items.NETHER_STAR;
        return new Boon(id, rarity, Math.max(0, maxLevel), icon, kind, List.copyOf(attributes), item, count, lootTable, special, weight);
    }

    private static Boon.AttributeBonus attribute(JsonObject json) {
        ResourceLocation name = ResourceLocation.parse(GsonHelper.getAsString(json, "attribute"));
        Holder<Attribute> attribute = BuiltInRegistries.ATTRIBUTE.getHolder(name)
                .orElseThrow(() -> new IllegalArgumentException("no attribute " + name));
        double amount = GsonHelper.getAsDouble(json, "amount");
        String operationName = GsonHelper.getAsString(json, "operation", "add_value");
        AttributeModifier.Operation operation = java.util.Arrays.stream(AttributeModifier.Operation.values())
                .filter(op -> op.getSerializedName().equals(operationName))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("unknown operation " + operationName));
        return new Boon.AttributeBonus(attribute, amount, operation);
    }

    private static Item item(String name) {
        ResourceLocation id = ResourceLocation.parse(name);
        if (!BuiltInRegistries.ITEM.containsKey(id)) throw new IllegalArgumentException("no item " + name);
        return BuiltInRegistries.ITEM.get(id);
    }

    /**
     * Draws up to three different boons the player can still take. Each card first rolls a rarity (75 / 19 / 5 / 1 by default),
     * then a boon of that rarity by weight; if none is left at that rarity, any rarity.
     */
    public static List<ResourceLocation> draw(BoonData data, RandomSource random, List<ResourceLocation> keep) {
        return draw(data, random, keep, Boon.Rarity.COMMON);
    }

    /** As {@link #draw(BoonData, RandomSource, List)}, with no cards below {@code lowest} (a lucky day: rare and up). */
    public static List<ResourceLocation> draw(BoonData data, RandomSource random, List<ResourceLocation> keep, Boon.Rarity lowest) {
        List<ResourceLocation> picked = new ArrayList<>(keep);
        while (picked.size() < 3) {
            List<Boon> open = all().stream()
                    .filter(boon -> !picked.contains(boon.id()) && available(boon, data) && boon.rarity().ordinal() >= lowest.ordinal())
                    .toList();
            if (open.isEmpty()) break;
            Boon.Rarity rarity = rollRarity(random, lowest);
            List<Boon> ofRarity = open.stream().filter(boon -> boon.rarity() == rarity).toList();
            picked.add(byWeight(ofRarity.isEmpty() ? open : ofRarity, random).id());
        }
        return picked;
    }

    public static boolean available(Boon boon, BoonData data) {
        return !boon.isPerk() || data.level(boon.id()) < boon.maxLevel();
    }

    /** Rolls a rarity by the configured chances, leaving out those below {@code lowest} (the rest keep their proportions). */
    private static Boon.Rarity rollRarity(RandomSource random, Boon.Rarity lowest) {
        double[] chances = BoonConfig.rarityChances();
        double total = 0;
        for (Boon.Rarity rarity : Boon.Rarity.values()) {
            if (rarity.ordinal() >= lowest.ordinal()) total += chances[rarity.ordinal()];
        }
        if (total <= 0) return lowest;
        double roll = random.nextDouble() * total;
        for (Boon.Rarity rarity : Boon.Rarity.values()) {
            if (rarity.ordinal() < lowest.ordinal()) continue;
            roll -= chances[rarity.ordinal()];
            if (roll < 0) return rarity;
        }
        return lowest;
    }

    private static Boon byWeight(List<Boon> from, RandomSource random) {
        int total = from.stream().mapToInt(Boon::weight).sum();
        int roll = random.nextInt(total);
        for (Boon boon : from) {
            roll -= boon.weight();
            if (roll < 0) return boon;
        }
        return from.getLast();
    }
}
