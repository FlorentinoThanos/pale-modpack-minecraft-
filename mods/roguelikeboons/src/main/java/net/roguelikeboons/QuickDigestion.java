package net.roguelikeboons;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Epic boon Quick Digestion: saturation turns into health five times as fast as vanilla's saturation regeneration, and
 * at any hunger level (vanilla only does it on a full bar). Every 2 ticks (vanilla: every 10) up to 6 saturation points'
 * worth heals: {@code min(saturation, 6) / 6} health for that much exhaustion, the same exchange as vanilla. So any
 * food with saturation is a quick heal. Off with the naturalRegeneration game rule off.
 */
public final class QuickDigestion {
    public static final ResourceLocation BOON = RoguelikeBoons.id("quick_digestion");
    static final int INTERVAL = 2;

    private QuickDigestion() {}

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % INTERVAL != 0) return;
        if (player.isDeadOrDying() || player.getHealth() >= player.getMaxHealth() || player.getAbilities().invulnerable) return;
        FoodData food = player.getFoodData();
        float saturation = food.getSaturationLevel();
        if (saturation <= 0) return;
        if (!player.serverLevel().getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION)) return;
        if (Boons.data(player).level(BOON) <= 0) return;
        float amount = Math.min(saturation, 6.0F);
        player.heal(amount / 6.0F);
        food.addExhaustion(amount);
    }
}
