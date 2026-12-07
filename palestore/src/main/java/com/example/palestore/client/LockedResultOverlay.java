package com.example.palestore.client;

import com.example.palestore.ShopOffers;
import com.example.palestore.mixin.ResultSlotAccessor;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * A locked recipe used to leave the result slot simply empty, which looks like a broken recipe. Now the result is
 * drawn faded in the slot, and hovering it says it is locked and what unlocks it. Once the recipe is unlocked the
 * real result shows instead (SlotMixin stops hiding it) and this draws nothing.
 */
public final class LockedResultOverlay {
    public static void onRender(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        for (Slot slot : screen.getMenu().slots) {
            if (!(slot instanceof ResultSlot) || !slot.getItem().isEmpty()) continue;
            CraftingContainer grid = ((ResultSlotAccessor) (Object) slot).palestore$getCraftSlots();
            if (grid == null || grid.isEmpty()) continue;
            ItemStack result = mc.level.getRecipeManager()
                    .getRecipeFor(RecipeType.CRAFTING, grid.asCraftInput(), mc.level)
                    .map(holder -> holder.value().assemble(grid.asCraftInput(), mc.level.registryAccess()))
                    .orElse(ItemStack.EMPTY);
            ShopOffers.Offer offer = ShopOffers.byResult(result).orElse(null);
            if (offer == null || ClientUnlocks.has(offer.id())) continue;
            draw(event.getGuiGraphics(), screen, slot, result, offer, event.getMouseX(), event.getMouseY());
        }
    }

    private static void draw(GuiGraphics graphics, AbstractContainerScreen<?> screen, Slot slot, ItemStack result,
            ShopOffers.Offer offer, int mouseX, int mouseY) {
        int x = screen.getGuiLeft() + slot.x;
        int y = screen.getGuiTop() + slot.y;
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 100);
        graphics.renderFakeItem(result, x, y);
        graphics.pose().translate(0, 0, 200);
        // Faded, the way a disabled slot looks, with a red corner mark.
        graphics.fill(x, y, x + 16, y + 16, 0xB08B8B8B);
        graphics.drawString(Minecraft.getInstance().font, "✖", x + 10, y + 9, 0xFFE04040, true);
        graphics.pose().popPose();
        if (mouseX >= x - 1 && mouseX < x + 17 && mouseY >= y - 1 && mouseY < y + 17) {
            graphics.renderComponentTooltip(Minecraft.getInstance().font, List.of(
                    result.getHoverName(),
                    Component.translatable("palestore.status.locked").withStyle(ChatFormatting.RED),
                    Component.translatable("palestore.requirement").withStyle(ChatFormatting.GRAY),
                    Component.translatable(offer.requirementKey()).withStyle(ChatFormatting.GOLD)), mouseX, mouseY);
        }
    }

    private LockedResultOverlay() {}
}
