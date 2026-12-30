package com.odder.littletreat.mixin.farmersdelight;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.odder.littletreat.processing.PlacedFoods;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import vectorwing.farmersdelight.common.block.FeastBlock;

@Mixin(FeastBlock.class)
public abstract class FeastBlockMixin {
    @ModifyExpressionValue(method = "takeServing", at = @At(value = "INVOKE", target = "Lvectorwing/farmersdelight/common/block/FeastBlock;getServingItem(Lnet/minecraft/world/level/block/state/BlockState;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack littletreat$takeServing(ItemStack serving, LevelAccessor level, BlockPos pos, BlockState state, Player player, InteractionHand hand) {
        return PlacedFoods.withStats(level, pos, serving);
    }
}
