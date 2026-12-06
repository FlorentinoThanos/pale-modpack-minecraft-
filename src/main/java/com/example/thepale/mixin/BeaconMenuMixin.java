package com.example.thepale.mixin;

import com.example.thepale.beacon.Antigravity;
import com.example.thepale.beacon.BeaconFuel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BeaconMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The prometheum slot (number 37, after the vanilla ones) and the hours of fuel left, in the beacon's menu. */
@Mixin(BeaconMenu.class)
public abstract class BeaconMenuMixin extends AbstractContainerMenu implements BeaconFuel.Menu {
    @Unique private static final int FUEL_SLOT = 37;
    @Unique private final BeaconFuel.Delegate thepale$fuel = new BeaconFuel.Delegate();
    @Unique private final BeaconFuel.Hours thepale$hours = new BeaconFuel.Hours();

    protected BeaconMenuMixin(@Nullable MenuType<?> type, int id) {
        super(type, id);
    }

    @Inject(method = "<init>(ILnet/minecraft/world/Container;Lnet/minecraft/world/inventory/ContainerData;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("TAIL"))
    private void thepale$addFuelSlot(int id, Container inventory, ContainerData data, ContainerLevelAccess access, CallbackInfo ci) {
        this.addSlot(new Slot(thepale$fuel, 0, 237, 110) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return Antigravity.isFuel(stack);
            }
        });
        this.addDataSlot(thepale$hours);
    }

    @Override
    public void thepale$bind(Container fuel, BeaconFuel.Holder holder) {
        thepale$fuel.target = fuel;
        thepale$hours.source = holder;
    }

    @Override
    public int thepale$hoursLeft() {
        return thepale$hours.get();
    }

    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void thepale$quickMoveFuel(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        boolean moved;
        if (index == FUEL_SLOT) moved = this.moveItemStackTo(stack, 1, 37, true);
        else if (index >= 1 && index < 37 && Antigravity.isFuel(stack)) moved = this.moveItemStackTo(stack, FUEL_SLOT, FUEL_SLOT + 1, false);
        else return;
        if (!moved) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        cir.setReturnValue(copy);
    }
}
