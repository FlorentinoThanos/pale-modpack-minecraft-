package net.roguelikeboons;

import java.util.Iterator;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The Eternal Bond enchantment (data/roguelikeboons/enchantment/eternal_bond.json; only from the epic boon's book, not
 * from enchanting tables, loot or trades): the item stays with its owner through every death and never weakens.
 * Taken out of the drops before grave mods see them, kept in the player's persistent data until the respawn (so a
 * server restart on the death screen loses nothing) and given back then.
 */
public final class EternalBond {
    public static final ResourceKey<Enchantment> ENCHANTMENT = ResourceKey.create(Registries.ENCHANTMENT, RoguelikeBoons.id("eternal_bond"));
    private static final String KEY = "roguelikeboons_eternal_bond";

    private EternalBond() {}

    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        RegistryAccess registries = player.level().registryAccess();
        Holder<Enchantment> bond = registries.registryOrThrow(Registries.ENCHANTMENT).getHolder(ENCHANTMENT).orElse(null);
        if (bond == null) return;
        ListTag kept = new ListTag();
        Iterator<ItemEntity> drops = event.getDrops().iterator();
        while (drops.hasNext()) {
            ItemStack stack = drops.next().getItem();
            if (stack.isEmpty() || EnchantmentHelper.getItemEnchantmentLevel(bond, stack) <= 0) continue;
            drops.remove();
            kept.add(stack.save(registries));
        }
        if (kept.isEmpty()) return;
        CompoundTag data = player.getPersistentData();
        ListTag earlier = data.getList(KEY, Tag.TAG_COMPOUND);
        earlier.addAll(kept);
        data.put(KEY, earlier);
    }

    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        CompoundTag data = event.getOriginal().getPersistentData();
        if (!data.contains(KEY, Tag.TAG_LIST)) return;
        ListTag kept = data.getList(KEY, Tag.TAG_COMPOUND);
        data.remove(KEY);
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.getPersistentData().remove(KEY);
        RegistryAccess registries = player.level().registryAccess();
        for (int i = 0; i < kept.size(); i++) {
            ItemStack stack = ItemStack.parseOptional(registries, kept.getCompound(i));
            if (!stack.isEmpty() && !player.getInventory().add(stack)) player.drop(stack, false);
        }
    }
}
