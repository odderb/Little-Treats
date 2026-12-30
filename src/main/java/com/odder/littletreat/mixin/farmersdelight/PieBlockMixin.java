package com.odder.littletreat.mixin.farmersdelight;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.odder.littletreat.processing.PlacedFoods;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import vectorwing.farmersdelight.common.block.PieBlock;

@Mixin(PieBlock.class)
public abstract class PieBlockMixin {
    @Shadow public abstract ItemStack getPieSliceItem();

    /**
     * A bite is the same as eating a slice, so they share a slot
     */
    @WrapMethod(method = "consumeBite")
    private InteractionResult littletreat$eat(Level level, BlockPos pos, BlockState state, Player player, Operation<InteractionResult> original) {
        ItemStack slice = PlacedFoods.withStats(level, pos, getPieSliceItem());
        return PlacedFoods.eat(slice, player, () -> original.call(level, pos, state, player));
    }

    @WrapOperation(method = "cutSlice", at = @At(value = "INVOKE", target = "Lvectorwing/farmersdelight/common/utility/ItemUtils;spawnItemEntity(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;DDDDDD)V"))
    private void littletreat$cutSlice(Level level, ItemStack slice, double x, double y, double z, double xMotion, double yMotion, double zMotion, Operation<Void> original,
                                      Level methodLevel, BlockPos pos, BlockState state, Player player, Item knife) {
        original.call(level, PlacedFoods.withStats(level, pos, slice), x, y, z, xMotion, yMotion, zMotion);
    }
}
