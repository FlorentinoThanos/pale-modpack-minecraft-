package net.roguelikeboons;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Legendary boon Treasure Sense: on the scan key (L by default) chests (and barrels and the like) that still hold their
 * loot, unopened, show through walls for {@code [treasureSense] seconds} (30); then the scan rests for
 * {@code [treasureSense] cooldown} seconds (300, counted from the press). While a scan is on, every two seconds the
 * server looks through the loaded chunks around the player for containers that still have a loot table and sends their
 * positions; the client outlines them (see {@code TreasureSenseRenderer}). An empty list ends the scan on the client.
 */
public final class TreasureSense {
    public static final ResourceLocation BOON = RoguelikeBoons.id("treasure_sense");
    /** How far to look, in chunks around the player's own (8 → a 17×17 chunk square, about 130 blocks each way). */
    static final int CHUNK_RADIUS = 8;
    static final int MAX = 256;

    /** Per player: the server tick the scan ends at, and the tick it can be used again. */
    private static final Map<UUID, long[]> TIMES = new HashMap<>();

    private TreasureSense() {}

    /** The client pressed the scan key. */
    public static void scan(ServerPlayer player) {
        if (Boons.data(player).level(BOON) <= 0) {
            player.displayClientMessage(Component.translatable("message.roguelikeboons.treasure_sense.none").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        long now = player.getServer().getTickCount();
        long[] times = TIMES.computeIfAbsent(player.getUUID(), id -> new long[] {0, 0});
        if (now < times[1]) {
            player.displayClientMessage(Component.translatable("message.roguelikeboons.treasure_sense.cooldown", (times[1] - now) / 20 + 1)
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        times[0] = now + BoonConfig.treasureSenseSeconds() * 20L;
        times[1] = now + BoonConfig.treasureSenseCooldown() * 20L;
        player.displayClientMessage(Component.translatable("message.roguelikeboons.treasure_sense.on", BoonConfig.treasureSenseSeconds())
                .withStyle(ChatFormatting.GOLD), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0F, 1.2F);
        PacketDistributor.sendToPlayer(player, new BoonPayloads.Chests(find(player)));
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 40 != 7) return;
        long[] times = TIMES.get(player.getUUID());
        if (times == null || times[0] == 0) return;
        if (player.getServer().getTickCount() >= times[0] || Boons.data(player).level(BOON) <= 0) {
            times[0] = 0;
            PacketDistributor.sendToPlayer(player, new BoonPayloads.Chests(List.of()));
            return;
        }
        PacketDistributor.sendToPlayer(player, new BoonPayloads.Chests(find(player)));
    }

    /** A scan doesn't outlive the session (the cooldown does, until the server stops). */
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        long[] times = TIMES.get(event.getEntity().getUUID());
        if (times != null) times[0] = 0;
    }

    static List<BlockPos> find(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        int cx = player.chunkPosition().x, cz = player.chunkPosition().z;
        List<BlockPos> found = new ArrayList<>();
        for (int x = cx - CHUNK_RADIUS; x <= cx + CHUNK_RADIUS; x++) {
            for (int z = cz - CHUNK_RADIUS; z <= cz + CHUNK_RADIUS; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof RandomizableContainerBlockEntity box && box.getLootTable() != null) {
                        found.add(be.getBlockPos().immutable());
                        if (found.size() >= MAX) return found;
                    }
                }
            }
        }
        return found;
    }
}
