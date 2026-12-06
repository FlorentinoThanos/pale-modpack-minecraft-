package com.example.thepale.boons;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/** What a player has: perk levels, the offers still waiting for a choice, and when Second Wind is ready again. */
public final class BoonData {
    public static final Codec<BoonData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT).optionalFieldOf("levels", Map.of()).forGetter(data -> data.levels),
            ResourceLocation.CODEC.listOf().listOf().optionalFieldOf("offers", List.of()).forGetter(data -> data.offers),
            Codec.LONG.optionalFieldOf("second_wind_ready", 0L).forGetter(data -> data.secondWindReady),
            Codec.INT.optionalFieldOf("blood_moons", 0).forGetter(data -> data.bloodMoons),
            Codec.BOOL.optionalFieldOf("blood_mark", false).forGetter(data -> data.bloodMark)
    ).apply(instance, BoonData::new));

    private final Map<ResourceLocation, Integer> levels;
    /** Waiting offers, oldest first; each a list of (up to) three boon ids. */
    private final List<List<ResourceLocation>> offers;
    long secondWindReady;
    /** Blood moons survived for a reward so far, and whether the player is in the current one (and hasn't died). */
    int bloodMoons;
    boolean bloodMark;

    public BoonData() {
        this(Map.of(), List.of(), 0L, 0, false);
    }

    private BoonData(Map<ResourceLocation, Integer> levels, List<List<ResourceLocation>> offers, long secondWindReady,
            int bloodMoons, boolean bloodMark) {
        this.levels = new LinkedHashMap<>(levels);
        this.offers = new ArrayList<>();
        offers.forEach(offer -> this.offers.add(new ArrayList<>(offer)));
        this.secondWindReady = secondWindReady;
        this.bloodMoons = bloodMoons;
        this.bloodMark = bloodMark;
    }

    public BoonData copy() {
        return new BoonData(levels, offers, secondWindReady, bloodMoons, bloodMark);
    }

    public int level(ResourceLocation id) {
        return levels.getOrDefault(id, 0);
    }

    public void setLevel(ResourceLocation id, int level) {
        if (level <= 0) levels.remove(id);
        else levels.put(id, level);
    }

    public Map<ResourceLocation, Integer> levels() {
        return levels;
    }

    public List<List<ResourceLocation>> offers() {
        return offers;
    }

    public void clear() {
        levels.clear();
        offers.clear();
        secondWindReady = 0L;
        bloodMoons = 0;
        bloodMark = false;
    }
}
