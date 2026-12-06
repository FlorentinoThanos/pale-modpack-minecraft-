package com.example.thepale.boons;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** The perks that are not plain attributes. */
public final class BoonEffects {
    public static final String LIFESTEAL = "lifesteal";
    public static final String SECOND_WIND = "second_wind";
    public static final String PALE_WARD = "pale_ward";
    public static final String LONG_POTIONS = "long_potions";

    /** Health back per level, as a part of the damage dealt. */
    private static final float LIFESTEAL_PER_LEVEL = 0.05F;
    /** Pale poison taken away per level. */
    private static final double PALE_WARD_PER_LEVEL = 0.25;
    private static final long SECOND_WIND_COOLDOWN = 20 * 60 * 10;

    private BoonEffects() {}

    /** {@return the level of the special perk the player has, the highest if several boons share it} */
    public static int level(Player player, String special) {
        BoonData data = Boons.data(player);
        int level = 0;
        for (Boon boon : BoonPool.all()) {
            if (special.equals(boon.special())) level = Math.max(level, data.level(boon.id()));
        }
        return level;
    }

    /** {@return how much of the Pale's poison reaches the player: 1 without Pale Ward} */
    public static double paleWardFactor(Player player) {
        return Math.max(0.0, 1.0 - PALE_WARD_PER_LEVEL * level(player, PALE_WARD));
    }

    public static void onDamage(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getEntity() != player) {
            int level = level(player, LIFESTEAL);
            if (level > 0 && event.getNewDamage() > 0) {
                player.heal(event.getNewDamage() * LIFESTEAL_PER_LEVEL * level);
            }
        }
    }

    /** Long Potions: a drunk potion's effects last twice as long (the extra time is added on top). */
    public static void onUseFinish(net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getItem().getItem() instanceof net.minecraft.world.item.PotionItem)) return;
        if (level(player, LONG_POTIONS) <= 0) return;
        net.minecraft.world.item.alchemy.PotionContents contents = event.getItem().get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
        if (contents == null) return;
        for (MobEffectInstance drunk : contents.getAllEffects()) {
            if (drunk.getEffect().value().isInstantenous()) continue;
            MobEffectInstance active = player.getEffect(drunk.getEffect());
            if (active == null || active.isInfiniteDuration() || active.getAmplifier() != drunk.getAmplifier()) continue;
            player.addEffect(new MobEffectInstance(drunk.getEffect(), active.getDuration() + drunk.getDuration(), active.getAmplifier(),
                    active.isAmbient(), active.isVisible(), active.showIcon()));
        }
    }

    /** Second Wind: like a totem of undying, once every ten minutes. */
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || level(player, SECOND_WIND) <= 0) return;
        BoonData data = Boons.data(player);
        long now = player.serverLevel().getGameTime();
        if (now < data.secondWindReady) return;
        if (event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        event.setCanceled(true);
        data.secondWindReady = now + SECOND_WIND_COOLDOWN;
        player.setHealth(1.0F);
        player.removeAllEffects();
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 900, 1));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0));
        player.level().broadcastEntityEvent(player, (byte) 35);
        player.displayClientMessage(Component.translatable("message.thepale.boon.second_wind").withStyle(ChatFormatting.GOLD), true);
    }
}
