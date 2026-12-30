package com.odder.littletreat.mixin;

import com.odder.littletreat.processing.PlacedFoods;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin {
    /**
     * Catches every way a block can go: eaten, broken, blown up, replaced by commands
     */
    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void littletreat$forgetFood(BlockPos pos, BlockState state, boolean isMoving, CallbackInfoReturnable<BlockState> ci) {
        BlockState previous = ci.getReturnValue();

        // null when nothing changed
        if (previous == null || !previous.is(PlacedFoods.PLACEABLE_FOOD_BLOCKS) || state.is(PlacedFoods.PLACEABLE_FOOD_BLOCKS)) return;

        PlacedFoods.onRemoved((LevelChunk) (Object) this, pos);
    }
}
