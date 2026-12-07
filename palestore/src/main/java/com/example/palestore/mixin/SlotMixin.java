package com.example.palestore.mixin;

import com.example.palestore.ShopOffers;
import com.example.palestore.Unlocks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Suppresses locked crafting results at the slot read, before rendering or click handling. */
@Mixin(value = Slot.class, remap = false)
public abstract class SlotMixin {
    @Shadow @Final public Container container;
    @Shadow public int index;

    @Inject(method = "getItem", at = @At("HEAD"), cancellable = true, remap = false)
    private void palestore$hideLockedCraftResult(CallbackInfoReturnable<ItemStack> cir) {
        if (!((Object) this instanceof ResultSlot resultSlot)) return;

        // Only the server decides. It already sends the client an empty result while the recipe is locked, so the
        // client hiding it too only went wrong: with a stale unlock list the result was there to take but not drawn.
        Player owner = ((ResultSlotAccessor) (Object) resultSlot).palestore$getPlayer();
        if (!(owner instanceof ServerPlayer serverPlayer)) return;

        ItemStack actual = this.container.getItem(this.index);
        ShopOffers.Offer offer = ShopOffers.byResult(actual).orElse(null);
        if (offer == null) return;
        if (!Unlocks.has(serverPlayer, offer.id())) cir.setReturnValue(ItemStack.EMPTY);
    }
}
