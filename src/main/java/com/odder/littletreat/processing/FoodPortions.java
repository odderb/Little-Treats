package com.odder.littletreat.processing;

import com.odder.littletreat.LittleTreat;
import com.odder.littletreat.compat.farmersdelight.FarmersDelightPortions;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.List;

/**
 * The slices and servings that whole foods like pies and feasts are split into
 */
public final class FoodPortions {
    private FoodPortions() {}

    public static List<Item> of(Item whole) {
        return LittleTreat.FARMERS_DELIGHT_PRESENT ? FarmersDelightPortions.of(whole) : List.of();
    }

    /**
     * Whether this only puts a food's own portions back together, like a pie from its slices. Each portion already has
     * the stats of the whole, so adding them up would multiply the stats every time it's split and put back together
     */
    public static boolean isReassembly(Collection<ItemStack> inputs, Item whole) {
        List<Item> portions = of(whole);
        if (portions.isEmpty()) return false;

        // Ignores things like bowls
        List<ItemStack> foods = inputs.stream().filter(FoodDispatcher::isFood).toList();
        return !foods.isEmpty() && foods.stream().allMatch(food -> portions.contains(food.getItem()));
    }
}
