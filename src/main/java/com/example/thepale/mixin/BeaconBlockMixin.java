package com.example.thepale.mixin;

import com.example.thepale.beacon.BeaconFuel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.BeaconBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/** A broken beacon drops its prometheum. */
@Mixin(BeaconBlock.class)
public abstract class BeaconBlockMixin extends BaseEntityBlock {
    protected BeaconBlockMixin(Properties properties) {
        super(properties);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof BlockEntity entity && entity instanceof BeaconFuel.Holder holder) {
            Containers.dropContents(level, pos, holder.thepale$fuel());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
