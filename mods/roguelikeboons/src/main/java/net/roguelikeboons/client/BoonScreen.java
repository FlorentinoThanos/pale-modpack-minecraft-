package net.roguelikeboons.client;

import net.roguelikeboons.Boon;
import net.roguelikeboons.BoonPayloads;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Three cards side by side; a click (or 1, 2, 3) takes one. Esc puts the choice off until the boon key. */
public final class BoonScreen extends Screen {
    private static final int CARD_WIDTH = 124;
    private static final int CARD_HEIGHT = 172;
    private static final int GAP = 14;

    private boolean chosen;

    public BoonScreen() {
        super(Component.translatable("screen.roguelikeboons.boons.title"));
    }

    void refresh() {
        chosen = false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private List<BoonPayloads.Card> cards() {
        return BoonClient.cards;
    }

    private int left(int index) {
        int count = cards().size();
        int total = count * CARD_WIDTH + (count - 1) * GAP;
        return (width - total) / 2 + index * (CARD_WIDTH + GAP);
    }

    private int top() {
        return (height - CARD_HEIGHT) / 2 + 8;
    }

    private int hovered(double mouseX, double mouseY) {
        for (int i = 0; i < cards().size(); i++) {
            int x = left(i);
            if (mouseX >= x && mouseX < x + CARD_WIDTH && mouseY >= top() && mouseY < top() + CARD_HEIGHT) return i;
        }
        return -1;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title.copy().withStyle(ChatFormatting.BOLD), width / 2, top() - 30, 0xFFFFE9A8);
        int hover = chosen ? -1 : hovered(mouseX, mouseY);
        for (int i = 0; i < cards().size(); i++) {
            drawCard(graphics, cards().get(i), i, left(i), top() - (i == hover ? 4 : 0), i == hover);
        }
        int y = top() + CARD_HEIGHT + 12;
        if (BoonClient.more > 0) {
            graphics.drawCenteredString(font, Component.translatable("screen.roguelikeboons.boons.more", BoonClient.more), width / 2, y, 0xFFFFE9A8);
            y += 12;
        }
        graphics.drawCenteredString(font, Component.translatable("screen.roguelikeboons.boons.later", BoonClient.KEY.getTranslatedKeyMessage()), width / 2, y, 0xFF909090);
    }

    private void drawCard(GuiGraphics graphics, BoonPayloads.Card card, int index, int x, int y, boolean hover) {
        Boon.Rarity rarity = Boon.Rarity.values()[Math.clamp(card.rarity(), 0, Boon.Rarity.values().length - 1)];
        int border = rarity.color;
        graphics.fill(x - 1, y - 1, x + CARD_WIDTH + 1, y + CARD_HEIGHT + 1, border);
        graphics.fill(x, y, x + CARD_WIDTH, y + CARD_HEIGHT, hover ? 0xF0262636 : 0xF0141420);
        graphics.fillGradient(x, y, x + CARD_WIDTH, y + 40, (border & 0x00FFFFFF) | 0x50000000, 0x00000000);

        graphics.drawString(font, "" + (index + 1), x + 5, y + 4, 0xFF707070, false);
        graphics.pose().pushPose();
        graphics.pose().translate(x + CARD_WIDTH / 2f - 16, y + 12, 0);
        graphics.pose().scale(2f, 2f, 1f);
        graphics.renderItem(card.icon(), 0, 0);
        graphics.pose().popPose();
        if (card.icon().getCount() > 1) {
            graphics.drawString(font, "×" + card.icon().getCount(), x + CARD_WIDTH / 2 + 14, y + 36, 0xFFFFFFFF, true);
        }

        String key = key(card.id());
        int textY = y + 52;
        for (FormattedCharSequence line : font.split(Component.translatable(key).withStyle(ChatFormatting.BOLD), CARD_WIDTH - 12)) {
            graphics.drawCenteredString(font, line, x + CARD_WIDTH / 2, textY, border);
            textY += 10;
        }
        graphics.drawCenteredString(font, Component.translatable("screen.roguelikeboons.boons.rarity." + rarity.name().toLowerCase(java.util.Locale.ROOT)),
                x + CARD_WIDTH / 2, textY + 1, 0xFF8A8A8A);
        textY += 16;
        for (FormattedCharSequence line : font.split(Component.translatable(key + ".desc"), CARD_WIDTH - 14)) {
            graphics.drawString(font, line, x + 7, textY, 0xFFDADADA, false);
            textY += 10;
        }
        Component footer = card.maxLevel() <= 0 ? Component.translatable("screen.roguelikeboons.boons.gift")
                : card.level() == 0 ? Component.translatable("screen.roguelikeboons.boons.new", card.maxLevel())
                : Component.translatable("screen.roguelikeboons.boons.level", card.level(), card.level() + 1, card.maxLevel());
        graphics.drawCenteredString(font, footer, x + CARD_WIDTH / 2, y + CARD_HEIGHT - 14, 0xFFFFE9A8);
    }

    private static String key(String id) {
        ResourceLocation location = ResourceLocation.tryParse(id);
        return location == null ? id : "boon." + location.getNamespace() + "." + location.getPath().replace('/', '.');
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int index = hovered(mouseX, mouseY);
        if (button == 0 && index >= 0) {
            pick(index);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode >= GLFW.GLFW_KEY_1 && keyCode < GLFW.GLFW_KEY_1 + cards().size()) {
            pick(keyCode - GLFW.GLFW_KEY_1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void pick(int index) {
        if (chosen || index >= cards().size()) return;
        chosen = true;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        PacketDistributor.sendToServer(new BoonPayloads.Choose(cards().get(index).id()));
    }
}
