package net.bicprogression;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** Born in Chaos mobs that appear in a later tier are stronger. The bonus is saved with the mob. */
public final class Scaling {
    static final ResourceLocation HEALTH = ResourceLocation.fromNamespaceAndPath(BicProgression.MOD_ID, "tier_health");
    static final ResourceLocation DAMAGE = ResourceLocation.fromNamespaceAndPath(BicProgression.MOD_ID, "tier_damage");
    static final ResourceLocation ARMOR = ResourceLocation.fromNamespaceAndPath(BicProgression.MOD_ID, "tier_armor");
    static final ResourceLocation KNOCKBACK = ResourceLocation.fromNamespaceAndPath(BicProgression.MOD_ID, "tier_knockback");
    static final String TAG = BicProgression.MOD_ID + ":scaled";

    private Scaling() {}

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level)) return;
        if (!ProgressionConfig.SCALE_ENABLED.get()) return;
        if (!(event.getEntity() instanceof Mob mob) || !Tiers.isBic(mob)) return;
        if (mob.getPersistentData().getBoolean(TAG)) return;
        mob.getPersistentData().putBoolean(TAG, true);
        apply(mob, Tiers.worldTier(level.getServer()));
    }

    /** Gives the mob the bonus of a world tier (1 adds nothing) and heals it to the new max health. */
    public static void apply(Mob mob, int tier) {
        int steps = Math.max(0, tier - 1);
        if (steps == 0) return;
        set(mob, Attributes.MAX_HEALTH, HEALTH, steps * ProgressionConfig.HEALTH_PER_TIER.get(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        set(mob, Attributes.ATTACK_DAMAGE, DAMAGE, steps * ProgressionConfig.DAMAGE_PER_TIER.get(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        set(mob, Attributes.ARMOR, ARMOR, steps * ProgressionConfig.ARMOR_PER_TIER.get(), AttributeModifier.Operation.ADD_VALUE);
        set(mob, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK, steps * ProgressionConfig.KNOCKBACK_RES_PER_TIER.get(), AttributeModifier.Operation.ADD_VALUE);
        mob.setHealth(mob.getMaxHealth());
    }

    private static void set(Mob mob, Holder<Attribute> attribute, ResourceLocation id, double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = mob.getAttribute(attribute);
        if (inst == null || amount <= 0) return;
        inst.addOrReplacePermanentModifier(new AttributeModifier(id, amount, op));
    }
}
