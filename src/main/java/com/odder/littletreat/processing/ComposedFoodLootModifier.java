package com.odder.littletreat.processing;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Stamps loot food with what its recipe would give. Eating works without this, but the stamp is what
 * lets clients on a dedicated server show the stats in tooltips.
 */
public class ComposedFoodLootModifier extends LootModifier {
    public static final MapCodec<ComposedFoodLootModifier> CODEC = RecordCodecBuilder.mapCodec(inst ->
            LootModifier.codecStart(inst).apply(inst, ComposedFoodLootModifier::new));

    protected ComposedFoodLootModifier(LootItemCondition[] conditionsIn) {
        super(conditionsIn);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> items, LootContext lootContext) {
        // Set for drops from blocks, placed food knows what it was really made from
        BlockState block = lootContext.getParamOrNull(LootContextParams.BLOCK_STATE);
        Vec3 origin = lootContext.getParamOrNull(LootContextParams.ORIGIN);
        if (block != null && origin != null && block.is(PlacedFoods.PLACEABLE_FOOD_BLOCKS)) {
            items.replaceAll(item -> PlacedFoods.restoreDrop(lootContext.getLevel(), BlockPos.containing(origin), item));
        }

        for (ItemStack item : items) {
            if (FoodDispatcher.isFood(item)) {
                FoodDispatcher.applyRecipeComposition(item);
            }
        }

        return items;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
