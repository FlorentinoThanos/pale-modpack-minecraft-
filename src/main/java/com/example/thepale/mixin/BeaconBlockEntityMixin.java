package com.example.thepale.mixin;

import com.example.thepale.beacon.Antigravity;
import com.example.thepale.beacon.BeaconFuel;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The beacon's prometheum: a fuel slot, burning one ingot per day at level 4, and the anti-gravity field. */
@Mixin(BeaconBlockEntity.class)
public abstract class BeaconBlockEntityMixin implements BeaconFuel.Holder {
    @Shadow int levels;
    @Shadow List<BeaconBlockEntity.BeaconBeamSection> beamSections;

    @Unique private final BeaconFuel.FuelContainer thepale$fuel = new BeaconFuel.FuelContainer() {
        @Override
        public void setChanged() {
            ((BeaconBlockEntity) (Object) BeaconBlockEntityMixin.this).setChanged();
        }
    };
    @Unique private int thepale$burn;

    @Override
    public Container thepale$fuel() {
        return thepale$fuel;
    }

    @Override
    public int thepale$hoursLeft() {
        long ticks = thepale$burn + (long) thepale$fuel.getItem(0).getCount() * Antigravity.TICKS_PER_INGOT;
        return (int) Math.min(Short.MAX_VALUE, (ticks + 999) / 1000);
    }

    @Override
    public boolean thepale$lit() {
        return levels > 0 && !beamSections.isEmpty();
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private static void thepale$tickFuel(Level level, BlockPos pos, BlockState state, BeaconBlockEntity beacon, CallbackInfo ci) {
        if (!level.isClientSide()) ((BeaconBlockEntityMixin) (Object) beacon).thepale$serverTick(level, pos);
    }

    @Unique
    private void thepale$serverTick(Level level, BlockPos pos) {
        if (levels < 4 || beamSections.isEmpty()) return;
        if (thepale$burn <= 0) {
            ItemStack fuel = thepale$fuel.getItem(0);
            if (fuel.isEmpty()) return;
            fuel.shrink(1);
            thepale$burn = Antigravity.TICKS_PER_INGOT;
            thepale$fuel.setChanged();
        }
        thepale$burn--;
        if (level.getGameTime() % 10L == 0L) {
            double range = levels * 10 + 10;
            AABB box = new AABB(pos).inflate(range).expandTowards(0.0, level.getHeight(), 0.0);
            for (Player player : level.getEntitiesOfClass(Player.class, box)) {
                Antigravity.apply(player);
            }
        }
        if (level.getGameTime() % 200L == 0L) ((BeaconBlockEntity) (Object) this).setChanged();
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void thepale$save(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        ItemStack fuel = thepale$fuel.getItem(0);
        if (!fuel.isEmpty()) tag.put("thepale_fuel", fuel.save(registries));
        if (thepale$burn > 0) tag.putInt("thepale_burn", thepale$burn);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void thepale$load(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        thepale$fuel.setItem(0, tag.contains("thepale_fuel", Tag.TAG_COMPOUND)
                ? ItemStack.parseOptional(registries, tag.getCompound("thepale_fuel")) : ItemStack.EMPTY);
        thepale$burn = tag.getInt("thepale_burn");
    }

    @Inject(method = "createMenu", at = @At("RETURN"))
    private void thepale$bindMenu(int id, Inventory inventory, Player player, CallbackInfoReturnable<AbstractContainerMenu> cir) {
        if (cir.getReturnValue() instanceof BeaconFuel.Menu menu) menu.thepale$bind(thepale$fuel, this);
        if (cir.getReturnValue() != null) com.example.thepale.boons.BeaconPath.remember(player, (BeaconBlockEntity) (Object) this);
    }
}
