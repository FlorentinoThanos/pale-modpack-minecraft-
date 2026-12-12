package net.bicprogression;

import java.util.EnumSet;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/** Blocks natural spawns of a Born in Chaos mob before its tier's day. */
public final class SpawnGate {
    /** Spawns that come from the world itself. Spawners, eggs, commands, structures and summons are left alone. */
    static final Set<MobSpawnType> GATED = EnumSet.of(
        MobSpawnType.NATURAL, MobSpawnType.CHUNK_GENERATION, MobSpawnType.PATROL,
        MobSpawnType.EVENT, MobSpawnType.REINFORCEMENT);

    private SpawnGate() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (!ProgressionConfig.GATE_ENABLED.get() || !GATED.contains(event.getSpawnType())) return;
        int tier = Tiers.mobTier(event.getEntity().getType());
        if (tier <= 1) return;
        ServerLevel level = event.getLevel().getLevel();
        if (Tiers.day(level.getServer()) < Tiers.dayOfTier(tier)) {
            event.setSpawnCancelled(true);
        }
    }
}
