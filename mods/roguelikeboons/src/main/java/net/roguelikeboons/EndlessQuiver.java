package net.roguelikeboons;

import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * Epic boon Endless Quiver: a weapon that shoots plain arrows for free (Infinity) shoots any arrow for free: tipped
 * (potion) arrows, spectral arrows and modded arrows too. One poison arrow in the inventory is enough. Such a shot
 * can't be picked up, as with Infinity. See {@code ProjectileWeaponItemMixin}.
 */
public final class EndlessQuiver {
    public static final ResourceLocation BOON = RoguelikeBoons.id("endless_quiver");

    private EndlessQuiver() {}

    /** {@return the free projectile to shoot instead of using up {@code ammo}, or null to leave it to vanilla} */
    public static ItemStack freeShot(ItemStack weapon, ItemStack ammo, LivingEntity shooter, boolean intangible) {
        if (intangible || ammo.isEmpty() || ammo.is(Items.ARROW) || !(ammo.getItem() instanceof ArrowItem)) return null;
        if (!(shooter instanceof ServerPlayer player) || player.hasInfiniteMaterials()) return null;
        if (!(player.level() instanceof ServerLevel level) || Boons.data(player).level(BOON) <= 0) return null;
        // Infinity (or a modded enchantment like it): would a plain arrow be free from this weapon?
        if (EnchantmentHelper.processAmmoUse(level, weapon, new ItemStack(Items.ARROW), 1) != 0) return null;
        ItemStack shot = ammo.copyWithCount(1);
        shot.set(DataComponents.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
        return shot;
    }
}
