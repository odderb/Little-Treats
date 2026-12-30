package com.odder.littletreat.compat.farmersdelight;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import vectorwing.farmersdelight.common.block.FeastBlock;
import vectorwing.farmersdelight.common.block.PieBlock;
import vectorwing.farmersdelight.common.registry.ModItems;

import java.util.List;
import java.util.stream.IntStream;

/**
 * Only called once Farmer's Delight is known to be loaded
 */
public final class FarmersDelightPortions {
    private FarmersDelightPortions() {}

    public static List<Item> of(Item whole) {
        if (whole == Items.CAKE) return List.of(ModItems.CAKE_SLICE.get());

        // The vanilla item, which places Farmer's Delight's block
        if (whole == Items.PUMPKIN_PIE) return List.of(ModItems.PUMPKIN_PIE_SLICE.get());

        Block block = Block.byItem(whole);

        if (block instanceof PieBlock pie) return List.of(pie.getPieSliceItem().getItem());

        if (block instanceof FeastBlock feast) {
            // Some serve something different each time, like the rice roll medley
            return IntStream.rangeClosed(1, feast.getMaxServings())
                    .mapToObj(servings -> feast.getServingItem(feast.defaultBlockState().setValue(feast.getServingsProperty(), servings)))
                    .map(ItemStack::getItem)
                    .distinct()
                    .toList();
        }

        return List.of();
    }
}
