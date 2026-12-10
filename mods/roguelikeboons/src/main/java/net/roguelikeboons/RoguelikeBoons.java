package net.roguelikeboons;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Roguelike Boons: a choice of three random rewards (perks kept by level, or gifts), as in a roguelike.
 *
 * <p>Offers come from {@code /boons offer @p} (e.g. a quest's command reward), on the first days of the world
 * ({@link EarlyBoons}) and for surviving blood moons ({@link BloodMoon}, Enhanced Celestials 2, optional).
 */
@Mod(RoguelikeBoons.MOD_ID)
public final class RoguelikeBoons {
    public static final String MOD_ID = "roguelikeboons";

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public RoguelikeBoons(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, BoonConfig.SPEC);
        Boons.register(modBus);

        modBus.addListener(BoonPayloads::onRegisterPayloads);
        modBus.addListener((FMLCommonSetupEvent event) -> BloodMoon.init());
        NeoForge.EVENT_BUS.addListener(BoonPool::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener(BoonCommands::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(Boons::onLoggedIn);
        NeoForge.EVENT_BUS.addListener(Boons::onRespawn);
        NeoForge.EVENT_BUS.addListener(Boons::onClone);
        NeoForge.EVENT_BUS.addListener(BoonEffects::onDamage);
        NeoForge.EVENT_BUS.addListener(BoonEffects::onUseFinish);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, BoonEffects::onDeath);
        NeoForge.EVENT_BUS.addListener(BloodMoon::onLoggedIn);
        NeoForge.EVENT_BUS.addListener(BloodMoon::onServerTick);
        NeoForge.EVENT_BUS.addListener(EarlyBoons::onServerTick);
        NeoForge.EVENT_BUS.addListener(BeaconPath::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(BeaconPath::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(TreasureSense::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(TreasureSense::onLoggedOut);
        NeoForge.EVENT_BUS.addListener(QuickDigestion::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(BoonEffects::onLoggedOut);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, EternalBond::onDrops);
        NeoForge.EVENT_BUS.addListener(EternalBond::onClone);
        NeoForge.EVENT_BUS.addListener(GoldenDurability::onServerTick);
        NeoForge.EVENT_BUS.addListener(GoldenDurability::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(GoldenDurability::onLoggedOut);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, VeinMiner::onBreak);
        NeoForge.EVENT_BUS.addListener(Pocket::onPickup);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, Pocket::onDrops);
        NeoForge.EVENT_BUS.addListener(Pocket::onClone);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, UndyingSoul::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(UndyingSoul::onClone);
    }
}
