package com.example.thepale.boons;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;

/**
 * One boon of the pool: a card the player may be offered. Read from {@code data/<namespace>/thepale_boons/<name>.json}
 * (see {@link BoonPool}).
 *
 * @param maxLevel how many times it can be taken; 0 for a one-off gift (items), which can come again and again
 * @param kind     what it does: {@code attribute}, {@code item}, {@code loot_table} or {@code special}
 * @param special  for {@code special}: {@code lifesteal}, {@code second_wind} or {@code long_potions}
 */
public record Boon(
        ResourceLocation id,
        Rarity rarity,
        int maxLevel,
        Item icon,
        String kind,
        List<AttributeBonus> attributes,
        Item item,
        int count,
        ResourceLocation lootTable,
        String special,
        int weight) {

    /** {@return whether it is a perk (kept by level) rather than a one-off gift} */
    public boolean isPerk() {
        return maxLevel > 0;
    }

    public String translationKey() {
        return "boon." + id.getNamespace() + "." + id.getPath().replace('/', '.');
    }

    /** A modifier added per level. */
    public record AttributeBonus(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation) {}

    public enum Rarity {
        COMMON(75, 0xFFB0B0B0),
        RARE(19, 0xFF4FA3FF),
        EPIC(5, 0xFFC566FF),
        LEGENDARY(1, 0xFFFFB020);

        /** The default chance in percent; the config ({@code [boons] rarityChances}) can change it. */
        public final double weight;
        public final int color;

        Rarity(double weight, int color) {
            this.weight = weight;
            this.color = color;
        }
    }
}
