package net.roguelikeboons;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The legendary boon Undying Soul: nothing is lost on death. The inventory and experience are moved into the player's
 * persistent data before anything drops (so a grave mod such as Corpse gets an empty body) and put back on the
 * respawned player; perk levels aren't lost either ({@link Boons#onClone}). Kept in persistent data rather than memory,
 * so a server restart while the player is dead loses nothing. Curios slots are not part of the inventory and drop as usual.
 */
public final class UndyingSoul {
    public static final String KEY = "roguelikeboons_soul_kept";
    public static final ResourceLocation BOON = RoguelikeBoons.id("undying_soul");

    private UndyingSoul() {}

    public static boolean has(ServerPlayer player) {
        return Boons.data(player).level(BOON) > 0;
    }

    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.isCanceled() || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY) || !has(player)) return;

        CompoundTag kept = new CompoundTag();
        kept.put("inventory", player.getInventory().save(new ListTag()));
        kept.putInt("level", player.experienceLevel);
        kept.putInt("total", player.totalExperience);
        kept.putFloat("progress", player.experienceProgress);
        player.getPersistentData().put(KEY, kept);

        player.getInventory().clearContent();
        player.experienceLevel = 0;
        player.totalExperience = 0;
        player.experienceProgress = 0.0F;
    }

    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        CompoundTag data = event.getOriginal().getPersistentData();
        if (!data.contains(KEY, Tag.TAG_COMPOUND)) return;
        CompoundTag kept = data.getCompound(KEY);
        data.remove(KEY);

        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.getInventory().load(kept.getList("inventory", Tag.TAG_COMPOUND));
        player.experienceLevel = kept.getInt("level");
        player.totalExperience = kept.getInt("total");
        player.experienceProgress = kept.getFloat("progress");
        player.displayClientMessage(Component.translatable("message.roguelikeboons.soul_kept").withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }
}
