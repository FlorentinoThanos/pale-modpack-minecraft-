package net.roguelikeboons;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;

/**
 * Rare boon Gold as Diamond: the player's golden tools, weapons and armor wear out as slowly as diamond ones. Each time
 * such an item would lose durability, it does so only with the chance golden durability / diamond durability (tools
 * 32 / 1561, armor 7 / 33), so on average it lasts as long as diamond (Unbreaking still counts on top). See
 * {@code ItemStackMixin}.
 */
public final class GoldenDurability {
    public static final ResourceLocation BOON = RoguelikeBoons.id("golden_durability");

    private GoldenDurability() {}

    /** How deep we are in durability calls that already rolled (one overload can call the other). Server thread only. */
    private static int depth;

    /**
     * At the start of a durability call: {@return whether to skip it} If not skipped, {@link #exit()} must follow at
     * its end. Only the outermost call rolls.
     */
    public static boolean enter(ItemStack stack, int amount, Object holder) {
        if (depth == 0 && amount > 0 && spare(stack, holder)) return true;
        depth++;
        return false;
    }

    public static void exit() {
        if (depth > 0) depth--;
    }

    /** A call another mod cut short (no exit) mustn't leave the count stuck: calls never span ticks. */
    public static void onServerTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Pre event) {
        depth = 0;
    }

    /** {@return whether this durability loss is skipped} */
    static boolean spare(ItemStack stack, Object holder) {
        if (!(holder instanceof ServerPlayer player) || Boons.data(player).level(BOON) <= 0) return false;
        double chance = chance(stack);
        return chance < 1.0 && player.getRandom().nextDouble() >= chance;
    }

    /** {@return the chance a golden item loses durability at all (1 for anything else)} */
    static double chance(ItemStack stack) {
        if (stack.getItem() instanceof TieredItem tiered && tiered.getTier() == Tiers.GOLD) {
            return (double) Tiers.GOLD.getUses() / Tiers.DIAMOND.getUses();
        }
        if (stack.getItem() instanceof ArmorItem armor && armor.getMaterial().value() == ArmorMaterials.GOLD.value()) {
            return Math.min(1.0, (double) stack.getMaxDamage() / armor.getType().getDurability(33));
        }
        return 1.0;
    }
}
