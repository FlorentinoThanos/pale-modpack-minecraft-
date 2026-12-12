package net.bicprogression;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** The world day, the world tier, and each mob's tier. */
public final class Tiers {
    private static Map<ResourceLocation, Integer> mobTier = new HashMap<>();
    private static Set<ResourceLocation> breakers = new HashSet<>();
    private static int[] tierDays = {1, 6, 12, 20, 30};

    private Tiers() {}

    static void reload() {
        Map<ResourceLocation, Integer> m = new HashMap<>();
        for (int t = 0; t < 5; t++) {
            for (String s : ProgressionConfig.TIER_MOBS[t].get()) {
                ResourceLocation id = ResourceLocation.tryParse(s.trim());
                if (id != null) m.putIfAbsent(id, t + 1);
            }
        }
        mobTier = m;
        Set<ResourceLocation> b = new HashSet<>();
        for (String s : ProgressionConfig.BREAKERS.get()) {
            ResourceLocation id = ResourceLocation.tryParse(s.trim());
            if (id != null) b.add(id);
        }
        breakers = b;
        List<? extends Integer> d = ProgressionConfig.TIER_DAYS.get();
        int[] days = new int[5];
        for (int i = 0; i < 5; i++) days[i] = i < d.size() ? d.get(i) : (i == 0 ? 1 : days[i - 1]);
        tierDays = days;
    }

    /** Day 1 is the first day of the world. Uses the overworld clock, as Roguelike Boons does. */
    public static long day(MinecraftServer server) {
        Level overworld = server.overworld();
        return overworld.getDayTime() / 24000L + 1L;
    }

    /** The world tier, 1 to 5: the highest tier whose day has come. */
    public static int worldTier(long day) {
        int tier = 1;
        for (int i = 0; i < 5; i++) if (day >= tierDays[i]) tier = i + 1;
        return tier;
    }

    public static int worldTier(MinecraftServer server) {
        return worldTier(day(server));
    }

    public static int dayOfTier(int tier) {
        return tierDays[Math.max(1, Math.min(5, tier)) - 1];
    }

    /** The tier a mob belongs to, or 0 if it is not listed. */
    public static int mobTier(EntityType<?> type) {
        return mobTier.getOrDefault(EntityType.getKey(type), 0);
    }

    public static boolean isBic(Entity e) {
        return BicProgression.BIC.equals(EntityType.getKey(e.getType()).getNamespace());
    }

    public static boolean isBreaker(EntityType<?> type) {
        return breakers.contains(EntityType.getKey(type));
    }
}
