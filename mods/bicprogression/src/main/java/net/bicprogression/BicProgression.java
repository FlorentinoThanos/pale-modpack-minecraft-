package net.bicprogression;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(BicProgression.MOD_ID)
public class BicProgression {
    public static final String MOD_ID = "bicprogression";
    public static final String BIC = "born_in_chaos_v1";

    public BicProgression(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, ProgressionConfig.SPEC);
        modBus.addListener(ModConfigEvent.Loading.class, e -> Tiers.reload());
        modBus.addListener(ModConfigEvent.Reloading.class, e -> Tiers.reload());
        NeoForge.EVENT_BUS.register(SpawnGate.class);
        NeoForge.EVENT_BUS.register(Scaling.class);
        NeoForge.EVENT_BUS.register(BlockBreaker.class);
        NeoForge.EVENT_BUS.addListener(ProgressionCommand::register);
    }
}
