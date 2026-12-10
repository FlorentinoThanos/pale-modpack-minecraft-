package net.roguelikeboons.mixin;

import net.roguelikeboons.Pocket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The Deep Pockets rows: 27 slots added after the vanilla ones (which keep their numbers, 0 to 45), under the
 * inventory. Shift-click in a pocket slot moves the stack into the inventory.
 */
@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin extends AbstractContainerMenu {
    private static final int FIRST_POCKET_SLOT = 46;

    protected InventoryMenuMixin(@Nullable MenuType<?> type, int id) {
        super(type, id);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void roguelikeboons$addPocket(Inventory inventory, boolean active, Player player, CallbackInfo ci) {
        Pocket.View items = new Pocket.View(player);
        for (int i = 0; i < Pocket.SIZE; i++) {
            this.addSlot(new Pocket.PocketSlot(player, items, i, 8 + (i % 9) * 18, 174 + (i / 9) * 18));
        }
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void roguelikeboons$quickMovePocket(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        if (index < FIRST_POCKET_SLOT || index >= FIRST_POCKET_SLOT + Pocket.SIZE) return;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (!this.moveItemStackTo(stack, 9, 45, false)) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        cir.setReturnValue(copy);
    }
}
