package com.odder.littletreat.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.odder.littletreat.processing.PlacedFoods;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Candle cakes are eaten through this too
 */
@Mixin(CakeBlock.class)
public abstract class CakeBlockMixin {
    @WrapMethod(method = "eat")
    private static InteractionResult littletreat$eat(LevelAccessor level, BlockPos pos, BlockState state, Player player, Operation<InteractionResult> original) {
        return PlacedFoods.eat(PlacedFoods.get(level, pos, state), player, () -> original.call(level, pos, state, player));
    }
}
