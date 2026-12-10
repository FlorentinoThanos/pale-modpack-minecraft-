package net.roguelikeboons.client;

import net.roguelikeboons.BoonPayloads;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

/** Client side of the boons: keeps the waiting offer and opens {@link BoonScreen} when nothing else is on screen. */
public final class BoonClient {
    public static final KeyMapping KEY = new KeyMapping("key.roguelikeboons.boons", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.roguelikeboons");
    /** Treasure Sense scan; L by default (vanilla's Advancements key is L too: rebind one of them in Controls). */
    public static final KeyMapping SCAN_KEY = new KeyMapping("key.roguelikeboons.treasure_sense", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_L, "key.categories.roguelikeboons");

    static List<BoonPayloads.Card> cards = List.of();
    static int more;
    /** A new offer came: show it as soon as no other screen is open. */
    private static boolean openWhenFree;

    private BoonClient() {}

    public static void init() {
        BoonPayloads.clientHandler = BoonClient::onOffer;
        BoonPayloads.beaconListHandler = list -> Minecraft.getInstance().setScreen(new BeaconPathScreen(list));
    }

    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(KEY);
        event.register(SCAN_KEY);
    }

    private static void onOffer(BoonPayloads.Offer offer) {
        boolean fresh = !offer.cards().isEmpty() && !offer.cards().equals(cards);
        cards = offer.cards();
        more = offer.more();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof BoonScreen screen) {
            if (cards.isEmpty()) screen.onClose();
            else screen.refresh();
        } else if (fresh) {
            openWhenFree = true;
        }
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        while (KEY.consumeClick()) {
            if (cards.isEmpty()) {
                minecraft.player.displayClientMessage(Component.translatable("message.roguelikeboons.boon.nothing"), true);
            } else {
                openWhenFree = true;
            }
        }
        while (SCAN_KEY.consumeClick()) {
            if (minecraft.getConnection() != null && minecraft.getConnection().hasChannel(BoonPayloads.Scan.TYPE)) {
                net.neoforged.neoforge.network.PacketDistributor.sendToServer(new BoonPayloads.Scan());
            }
        }
        if (openWhenFree && minecraft.screen == null && minecraft.getOverlay() == null) {
            openWhenFree = false;
            if (!cards.isEmpty()) minecraft.setScreen(new BoonScreen());
        }
    }

    /** The pocket rows' background, under the inventory screen. */
    public static void onContainerBackground(net.neoforged.neoforge.client.event.ContainerScreenEvent.Render.Background event) {
        if (!(event.getContainerScreen() instanceof net.minecraft.client.gui.screens.inventory.InventoryScreen screen)) return;
        int rows = net.roguelikeboons.Pocket.clientRows;
        Minecraft minecraft = Minecraft.getInstance();
        if (rows <= 0 || minecraft.player == null || minecraft.player.getAbilities().instabuild) return;
        net.minecraft.client.gui.GuiGraphics graphics = event.getGuiGraphics();
        int x = screen.getGuiLeft();
        int y = screen.getGuiTop() + 166;
        int width = 176;
        int height = 12 + rows * 18;
        graphics.fill(x, y, x + width, y + height, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFFC6C6C6);
        graphics.fill(x + 1, y + 1, x + width - 2, y + 3, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + 3, y + height - 2, 0xFFFFFFFF);
        graphics.fill(x + 3, y + height - 3, x + width - 1, y + height - 1, 0xFF555555);
        graphics.fill(x + width - 3, y + 3, x + width - 1, y + height - 1, 0xFF555555);
        for (int i = 0; i < rows * 9; i++) {
            int sx = x + 7 + (i % 9) * 18;
            int sy = y + 7 + (i / 9) * 18;
            graphics.fill(sx, sy, sx + 18, sy + 18, 0xFF373737);
            graphics.fill(sx + 1, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
            graphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF8B8B8B);
        }
    }

    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        cards = List.of();
        more = 0;
        net.roguelikeboons.Pocket.clientRows = 0;
        openWhenFree = false;
    }
}
