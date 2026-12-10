package net.roguelikeboons;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Legendary boon Vein Miner: breaking an ore while sneaking also breaks the whole vein, every touching block (diagonals
 * too) of the same ore, up to {@link #MAX} blocks. Each block is broken as if by the player (drops, experience, tool
 * wear, hunger, and other mods' break events). Stops before the tool would break.
 */
public final class VeinMiner {
    public static final ResourceLocation BOON = RoguelikeBoons.id("vein_miner");
    static final int MAX = 64;
    /** Set while we break the rest of a vein, so those breaks don't start veins of their own. */
    private static boolean breaking;

    private VeinMiner() {}

    public static void onBreak(BlockEvent.BreakEvent event) {
        if (breaking || event.isCanceled() || !(event.getPlayer() instanceof ServerPlayer player)) return;
        if (!player.isShiftKeyDown() || player.isCreative() || player.isSpectator()) return;
        if (Boons.data(player).level(BOON) <= 0) return;
        BlockState state = event.getState();
        if (!state.is(Tags.Blocks.ORES) || !player.hasCorrectToolForDrops(state)) return;

        Level level = player.level();
        List<BlockPos> vein = find(level, event.getPos(), state.getBlock());
        ItemStack tool = player.getMainHandItem();
        breaking = true;
        try {
            for (BlockPos pos : vein) {
                if (player.getMainHandItem() != tool) break;
                if (tool.isDamageableItem() && tool.getMaxDamage() - tool.getDamageValue() <= 1) break;
                player.gameMode.destroyBlock(pos);
            }
        } finally {
            breaking = false;
        }
    }

    /** The other blocks of the vein, nearest first (the broken block itself not included). */
    static List<BlockPos> find(Level level, BlockPos start, Block block) {
        List<BlockPos> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        seen.add(start);
        queue.add(start);
        while (!queue.isEmpty() && found.size() < MAX) {
            BlockPos pos = queue.poll();
            for (BlockPos next : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                if (seen.size() > MAX * 27 || found.size() >= MAX) break;
                BlockPos at = next.immutable();
                if (!seen.add(at) || !level.isLoaded(at) || !level.getBlockState(at).is(block)) continue;
                found.add(at);
                queue.add(at);
            }
        }
        return found;
    }
}
