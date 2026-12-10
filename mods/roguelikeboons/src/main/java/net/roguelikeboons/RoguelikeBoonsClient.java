package net.roguelikeboons;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.roguelikeboons.client.BoonClient;
import net.roguelikeboons.client.TreasureSenseRenderer;

/** Client side: the choice screen, the boon key (B), the pocket rows and the Treasure Sense outlines. */
@Mod(value = RoguelikeBoons.MOD_ID, dist = Dist.CLIENT)
public final class RoguelikeBoonsClient {
    public RoguelikeBoonsClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        BoonClient.init();
        modBus.addListener(BoonClient::onRegisterKeys);
        NeoForge.EVENT_BUS.addListener(BoonClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(BoonClient::onLoggingOut);
        NeoForge.EVENT_BUS.addListener(BoonClient::onContainerBackground);
        NeoForge.EVENT_BUS.addListener(TreasureSenseRenderer::onRenderLevelStage);
        NeoForge.EVENT_BUS.addListener(TreasureSenseRenderer::onLoggingOut);
        BoonPayloads.chestsHandler = TreasureSenseRenderer::accept;
    }
}
