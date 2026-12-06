package com.example.thepale.boons.client;

import com.example.thepale.boons.BoonPayloads;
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
    public static final KeyMapping KEY = new KeyMapping("key.thepale.boons", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.thepale");

    static List<BoonPayloads.Card> cards = List.of();
    static int more;
    /** A new offer came: show it as soon as no other screen is open. */
    private static boolean openWhenFree;

    private BoonClient() {}

    public static void init() {
        BoonPayloads.clientHandler = BoonClient::onOffer;
    }

    public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
        event.register(KEY);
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
                minecraft.player.displayClientMessage(Component.translatable("message.thepale.boon.nothing"), true);
            } else {
                openWhenFree = true;
            }
        }
        if (openWhenFree && minecraft.screen == null && minecraft.getOverlay() == null) {
            openWhenFree = false;
            if (!cards.isEmpty()) minecraft.setScreen(new BoonScreen());
        }
    }

    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        cards = List.of();
        more = 0;
        openWhenFree = false;
    }
}
