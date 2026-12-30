package com.odder.littletreat.init;

import com.odder.littletreat.LittleTreat;
import com.odder.littletreat.codec.ActiveModificationDefinition;
import com.odder.littletreat.processing.PlacedFoods;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class Attachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, LittleTreat.MODID);

    public static final Supplier<AttachmentType<List<ActiveModificationDefinition>>> ACTIVE_MODIFICATIONS =
            ATTACHMENTS.register("active_modifications", () ->
                AttachmentType.<List<ActiveModificationDefinition>>builder(() -> new ArrayList<>())
                        .serialize(ActiveModificationDefinition.CODEC.listOf())
                        .build());

    /** On chunks, the items that placed food blocks came from */
    public static final Supplier<AttachmentType<Map<BlockPos, ItemStack>>> PLACED_FOODS =
            ATTACHMENTS.register("placed_foods", () ->
                AttachmentType.<Map<BlockPos, ItemStack>>builder(() -> new HashMap<>())
                        .serialize(PlacedFoods.CODEC)
                        .build());
}
