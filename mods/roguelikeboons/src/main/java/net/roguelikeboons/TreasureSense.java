package net.roguelikeboons;

import net.roguelikeboons.RoguelikeBoons;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Legendary boon Treasure Sense: chests (and barrels and the like) that still hold their loot, unopened, show through
 * walls. Every two seconds the server looks through the loaded chunks around the player for containers that still have
 * a loot table and sends their positions; the client outlines them (see {@code TreasureSenseRenderer}).
 */
public final class TreasureSense {
    public static final ResourceLocation BOON = RoguelikeBoons.id("treasure_sense");
    /** How far to look, in chunks around the player's own (8 → a 17×17 chunk square, about 130 blocks each way). */
    static final int CHUNK_RADIUS = 8;
    static final int MAX = 256;

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 40 != 7) return;
        if (Boons.data(player).level(BOON) <= 0) return;
        PacketDistributor.sendToPlayer(player, new BoonPayloads.Chests(find(player)));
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

    private TreasureSense() {}
}
