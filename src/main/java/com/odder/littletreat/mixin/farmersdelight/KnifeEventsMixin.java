package com.odder.littletreat.mixin.farmersdelight;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.odder.littletreat.processing.PlacedFoods;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import vectorwing.farmersdelight.common.item.KnifeItem;

/**
 * Cutting slices from vanilla cake
 */
@Mixin(KnifeItem.KnifeEvents.class)
public abstract class KnifeEventsMixin {
    @WrapOperation(method = "onCakeInteraction", at = @At(value = "INVOKE", target = "Lvectorwing/farmersdelight/common/utility/ItemUtils;spawnItemEntity(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;DDDDDD)V"))
    private static void littletreat$cutSlice(Level level, ItemStack slice, double x, double y, double z, double xMotion, double yMotion, double zMotion, Operation<Void> original,
                                             PlayerInteractEvent.RightClickBlock event) {
        original.call(level, PlacedFoods.withStats(level, event.getPos(), slice), x, y, z, xMotion, yMotion, zMotion);
    }
}
