package com.example.thepale.beacon;

import com.example.thepale.ThePale;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The anti-gravity field of a full (level 4) beacon fuelled with Oritech's prometheum: players in its range get the
 * Anti-gravity effect, which lets them fly as in creative mode. When it ends they fall slowly for ten seconds.
 * One ingot burns for one Minecraft day (24000 ticks, 20 minutes); the fuel slot holds a stack.
 */
public final class Antigravity {
    public static final int TICKS_PER_INGOT = 24000;
    public static final TagKey<Item> FUEL = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/prometheum"));
    /** Set on a player while the effect gave them flight, so only the flight this gave is taken away. */
    private static final String GRANTED = "thepale_antigravity";

    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ThePale.MOD_ID);
    public static final DeferredHolder<MobEffect, MobEffect> EFFECT = EFFECTS.register("antigravity",
            () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0x7A3CC8) {});

    private Antigravity() {}

    public static void register(IEventBus modBus) {
        EFFECTS.register(modBus);
    }

    public static boolean isFuel(ItemStack stack) {
        return stack.is(FUEL);
    }

    /** Called by the beacon every few ticks for each player in range. */
    public static void apply(net.minecraft.world.entity.player.Player player) {
        player.addEffect(new MobEffectInstance(EFFECT, 60, 0, true, true, true));
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        CompoundTag data = player.getPersistentData();
        boolean granted = data.getBoolean(GRANTED);
        if (player.isCreative() || player.isSpectator()) {
            if (granted) data.remove(GRANTED);
            return;
        }
        boolean field = player.hasEffect((Holder<MobEffect>) EFFECT);
        if (field) {
            if (!player.getAbilities().mayfly) {
                player.getAbilities().mayfly = true;
                player.onUpdateAbilities();
                data.putBoolean(GRANTED, true);
            }
        } else if (granted) {
            data.remove(GRANTED);
            boolean wasFlying = player.getAbilities().flying;
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            if (wasFlying || !player.onGround()) {
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, false, true, true));
            }
        }
    }
}
