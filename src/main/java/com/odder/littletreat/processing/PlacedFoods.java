package com.odder.littletreat.processing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.odder.littletreat.LittleTreat;
import com.odder.littletreat.init.Attachments;
import com.odder.littletreat.init.DataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Remembers what placed food like cake was made from. Most of these blocks have no block entity to hold it, so the
 * item that was placed is kept on the chunk instead.
 */
public class PlacedFoods {
    /**
     * Blocks that keep their ingredients while placed. Changing between two of these, like adding a candle to a cake,
     * keeps them too
     */
    public static final TagKey<Block> PLACEABLE_FOOD_BLOCKS = TagKey.create(
            Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(LittleTreat.MODID, "placeable_foods"));

    private record Entry(BlockPos pos, ItemStack food) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(Entry::pos),
                ItemStack.SINGLE_ITEM_CODEC.fieldOf("food").forGetter(Entry::food)
        ).apply(inst, Entry::new));
    }

    public static final Codec<Map<BlockPos, ItemStack>> CODEC = Entry.CODEC.listOf().xmap(
            entries -> {
                Map<BlockPos, ItemStack> foods = new HashMap<>();
                entries.forEach(entry -> foods.put(entry.pos(), entry.food()));
                return foods;
            },
            foods -> foods.entrySet().stream().map(entry -> new Entry(entry.getKey(), entry.getValue())).toList());

    /** Blocks are often gone before their slices or drops are made, so these are kept until the end of the tick */
    private static final Map<GlobalPos, ItemStack> recentlyRemoved = new HashMap<>();

    private PlacedFoods() {}

    @SubscribeEvent
    private static void onServerTick(ServerTickEvent.Post event) {
        recentlyRemoved.clear();
    }

    /**
     * For feasts that drop when untouched, and slices dropped by breaking food with a knife. Explosions don't fire this,
     * {@link ComposedFoodLootModifier} covers those
     */
    @SubscribeEvent
    private static void onBlockDrops(BlockDropsEvent event) {
        for (ItemEntity drop : event.getDrops()) {
            drop.setItem(restoreDrop(event.getLevel(), event.getPos(), drop.getItem()));
        }
    }

    /**
     * @return the drop with the stats of the placed food it came from, or as it was if it isn't part of one
     */
    public static ItemStack restoreDrop(ServerLevel level, BlockPos pos, ItemStack drop) {
        ItemStack food = findRemembered(level, pos);
        if (food == null) return drop;

        if (drop.is(food.getItem())) return food.copyWithCount(drop.getCount());

        if (FoodPortions.of(food.getItem()).contains(drop.getItem())) {
            LittleTreat.recipeProcessor.inherit(food, drop);
        }

        return drop;
    }

    public static void onPlaced(Level level, BlockPos pos, BlockState state, ItemStack stack) {
        if (level.isClientSide() || !state.is(PLACEABLE_FOOD_BLOCKS)) return;

        LevelChunk chunk = level.getChunkAt(pos);
        recentlyRemoved.remove(GlobalPos.of(level.dimension(), pos));

        // Without any, eating it falls back to what its recipe would give
        if (!stack.has(DataComponents.INHERITED_MODIFICATIONS)) {
            remove(chunk, pos);
            return;
        }

        chunk.getData(Attachments.PLACED_FOODS).put(pos.immutable(), stack.copyWithCount(1));
        chunk.setUnsaved(true);
    }

    public static void onRemoved(LevelChunk chunk, BlockPos pos) {
        ItemStack food = remove(chunk, pos);
        if (food != null) recentlyRemoved.put(GlobalPos.of(chunk.getLevel().dimension(), pos.immutable()), food);
    }

    @Nullable
    private static ItemStack remove(LevelChunk chunk, BlockPos pos) {
        if (!chunk.hasData(Attachments.PLACED_FOODS)) return null;

        Map<BlockPos, ItemStack> foods = chunk.getData(Attachments.PLACED_FOODS);
        ItemStack food = foods.remove(pos);
        if (food == null) return null;

        if (foods.isEmpty()) chunk.removeData(Attachments.PLACED_FOODS);
        chunk.setUnsaved(true);

        return food;
    }

    /**
     * @return null if nothing was remembered, or on clients, which aren't sent the ingredients
     */
    @Nullable
    private static ItemStack findRemembered(LevelAccessor level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel)) return null;

        LevelChunk chunk = serverLevel.getChunkAt(pos);

        if (chunk.hasData(Attachments.PLACED_FOODS)) {
            ItemStack food = chunk.getData(Attachments.PLACED_FOODS).get(pos);
            if (food != null) return food;
        }

        // Whatever is there now has nothing to do with what was removed
        if (chunk.getBlockState(pos).is(PLACEABLE_FOOD_BLOCKS)) return null;

        return recentlyRemoved.get(GlobalPos.of(serverLevel.dimension(), pos));
    }

    /**
     * @return the food as an item. Clients aren't sent the ingredients, so there it's only good for telling which food it is
     */
    public static ItemStack get(LevelAccessor level, BlockPos pos, BlockState state) {
        ItemStack food = findRemembered(level, pos);
        return food != null ? food.copy() : new ItemStack(state.getBlock());
    }

    /**
     * Gives a slice or serving the stats of the placed food it's from. Without any remembered it's left as is, and falls
     * back to what its recipe would give
     */
    public static ItemStack withStats(LevelAccessor level, BlockPos pos, ItemStack portion) {
        ItemStack food = findRemembered(level, pos);
        if (food != null) LittleTreat.recipeProcessor.inherit(food, portion);

        return portion;
    }

    /**
     * Wraps a block's own code for taking a bite, so it's only eaten when there's room and gives its stats once it is
     * @param food what a bite counts as eating
     */
    public static InteractionResult eat(ItemStack food, Player player, Supplier<InteractionResult> bite) {
        if (!FoodDispatcher.hasRoomFor(food, player)) return InteractionResult.PASS;

        InteractionResult result = bite.get();

        if (result.consumesAction() && player instanceof ServerPlayer serverPlayer) {
            FoodDispatcher.INSTANCE.applyFood(food, serverPlayer);
        }

        return result;
    }
}
