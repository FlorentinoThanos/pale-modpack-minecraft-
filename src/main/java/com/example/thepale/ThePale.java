package com.example.thepale;

import com.example.thepale.boons.BoonCommands;
import com.example.thepale.boons.BoonEffects;
import com.example.thepale.boons.BoonPayloads;
import com.example.thepale.boons.BoonPool;
import com.example.thepale.boons.Boons;
import com.example.thepale.colossus.ColossusCommands;
import com.example.thepale.colossus.ColossusKeeper;
import com.example.thepale.colossus.ColossusRegistry;
import com.example.thepale.colossus.ColossusRiding;
import com.example.thepale.config.CommonConfig;
import com.example.thepale.survey.IslandSurvey;
import com.example.thepale.worldgen.SeedSearch;
import com.example.thepale.worldgen.ShapePayload;
import com.example.thepale.worldgen.PaleBiomes;
import com.example.thepale.worldgen.PaleWorldgen;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The Pale, common side: world shape, the Pale biome and the poison. Runs on both the dedicated server and the
 * client (whose integrated server generates the world). Visuals live in {@link ThePaleClient}.
 */
@Mod(ThePale.MOD_ID)
public final class ThePale {
    public static final String MOD_ID = "thepale";

    public ThePale(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, CommonConfig.SPEC);
        modBus.addListener(CommonConfig::onLoad);
        modBus.addListener(CommonConfig::onReload);
        PaleWorldgen.register(modBus);
        ColossusRegistry.register(modBus);
        Boons.register(modBus);
        com.example.thepale.beacon.Antigravity.register(modBus);
        NeoForge.EVENT_BUS.addListener(com.example.thepale.beacon.Antigravity::onPlayerTick);

        NeoForge.EVENT_BUS.addListener(PaleBiomes::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(PalePoison::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(IslandMobs::onPotentialSpawns);
        NeoForge.EVENT_BUS.addListener(IslandMobs::onFinalizeSpawn);
        NeoForge.EVENT_BUS.addListener(IslandMobs::onEntityJoinLevel);
        NeoForge.EVENT_BUS.addListener(IslandMobs::onServerStarted);
        NeoForge.EVENT_BUS.addListener(IslandMobs::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(IslandSurvey::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(ColossusCommands::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, ColossusRiding::onInteract);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, ColossusRiding::onInteractAt);
        NeoForge.EVENT_BUS.addListener(ColossusRiding::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(ColossusRiding::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, ColossusRiding::onDeath);
        NeoForge.EVENT_BUS.addListener(ColossusRiding::onLoggedOut);
        NeoForge.EVENT_BUS.addListener(ColossusKeeper::onJoin);
        NeoForge.EVENT_BUS.addListener(ColossusKeeper::onLeave);
        NeoForge.EVENT_BUS.addListener(ColossusKeeper::onLevelTick);
        NeoForge.EVENT_BUS.addListener(SeedSearch::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(ShapePayload::onPlayerLoggedIn);
        modBus.addListener(ShapePayload::onRegisterPayloads);
        modBus.addListener(EffectTweaks::onCommonSetup);
        NeoForge.EVENT_BUS.addListener(EffectTweaks::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, AnchorKeepsInventory::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(AnchorKeepsInventory::onClone);

        // Boons: a choice of three rewards after some quests.
        modBus.addListener(BoonPayloads::onRegisterPayloads);
        NeoForge.EVENT_BUS.addListener(BoonPool::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener(BoonCommands::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(Boons::onLoggedIn);
        NeoForge.EVENT_BUS.addListener(Boons::onRespawn);
        NeoForge.EVENT_BUS.addListener(Boons::onClone);
        NeoForge.EVENT_BUS.addListener(BoonEffects::onDamage);
        NeoForge.EVENT_BUS.addListener(BoonEffects::onUseFinish);
        modBus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) -> com.example.thepale.boons.BloodMoon.init());
        NeoForge.EVENT_BUS.addListener(com.example.thepale.boons.BloodMoon::onLoggedIn);
        NeoForge.EVENT_BUS.addListener(com.example.thepale.boons.BeaconPath::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(com.example.thepale.boons.TreasureSense::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(com.example.thepale.boons.BloodMoon::onServerTick);
        NeoForge.EVENT_BUS.addListener(com.example.thepale.boons.EarlyBoons::onServerTick);
        NeoForge.EVENT_BUS.addListener(com.example.thepale.boons.Pocket::onPickup);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, com.example.thepale.boons.Pocket::onDrops);
        NeoForge.EVENT_BUS.addListener(com.example.thepale.boons.Pocket::onClone);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGH, BoonEffects::onDeath);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
