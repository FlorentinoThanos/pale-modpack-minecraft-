package net.roguelikeboons.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.roguelikeboons.EndlessQuiver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Endless Quiver: a free shot (as Infinity gives with plain arrows) for tipped, spectral and other arrows too. */
@Mixin(ProjectileWeaponItem.class)
public abstract class ProjectileWeaponItemMixin {
    @Inject(method = "useAmmo", at = @At("HEAD"), cancellable = true)
    private static void roguelikeboons$endlessQuiver(ItemStack weapon, ItemStack ammo, LivingEntity shooter, boolean intangible,
            CallbackInfoReturnable<ItemStack> cir) {
        ItemStack free = EndlessQuiver.freeShot(weapon, ammo, shooter, intangible);
        if (free != null) cir.setReturnValue(free);
    }
}
