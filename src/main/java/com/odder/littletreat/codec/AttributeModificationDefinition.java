package com.odder.littletreat.codec;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.odder.littletreat.LittleTreat;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public record AttributeModificationDefinition(
        Holder<Attribute> attribute,
        double amount,
        AttributeModifier.Operation op,
        Optional<Integer> duration
) {
    private static final DecimalFormat FORMAT = Util.make(
            new DecimalFormat("#.##"),
            f -> f.setDecimalSeparatorAlwaysShown(false));

    private static final double AMOUNT_PRECISION = 1_000_000.0;

    private static final Comparator<AttributeModificationDefinition> CANONICAL_ORDER = Comparator
            .comparing((AttributeModificationDefinition def) -> def.attribute().getRegisteredName())
            .thenComparing(def -> def.op().ordinal());

    public static final Codec<AttributeModificationDefinition> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            BuiltInRegistries.ATTRIBUTE.holderByNameCodec().fieldOf("attribute").forGetter(AttributeModificationDefinition::attribute),
            Codec.DOUBLE.fieldOf("amount").forGetter(AttributeModificationDefinition::amount),
            AttributeModifier.Operation.CODEC.fieldOf("op").forGetter(AttributeModificationDefinition::op),
            Codec.INT.optionalFieldOf("duration").forGetter(AttributeModificationDefinition::duration)
    ).apply(inst, AttributeModificationDefinition::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, AttributeModificationDefinition> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.holderRegistry(Registries.ATTRIBUTE), AttributeModificationDefinition::attribute,
                    ByteBufCodecs.DOUBLE, AttributeModificationDefinition::amount,
                    AttributeModifier.Operation.STREAM_CODEC, AttributeModificationDefinition::op,
                    ByteBufCodecs.optional(ByteBufCodecs.VAR_INT), AttributeModificationDefinition::duration,
                    AttributeModificationDefinition::new);

    public static ResourceLocation createIdFor(Holder<Item> src, AttributeModificationDefinition def) {
        var path = String.format(
                "treat/%s/%s/%s",
                def.attribute().getRegisteredName().replace(":", "_"),
                def.op().getSerializedName(),
                src.getRegisteredName().replace(":", "_")
        );

        return ResourceLocation.fromNamespaceAndPath(LittleTreat.MODID, path);
    }

    public Component format() {
        double display;
        boolean percent;

        switch (op) {
            case ADD_MULTIPLIED_BASE, ADD_MULTIPLIED_TOTAL -> {
                display = amount * 100.0;
                percent = true;
            }
            default -> { display = amount; percent = false; }
        }

        boolean positive = display >= 0;
        String number = FORMAT.format(display);
        String text = (positive ? "+" : "") + number + (percent ? "%" : "");

        return Component.literal(text)
                .withStyle(positive ? ChatFormatting.BLUE : ChatFormatting.RED);
    }

    /**
     * Rounds an amount to a fixed precision so the same modifiers always add up to the same value,
     * whatever order they were summed in.
     */
    public static double roundAmount(double amount) {
        return Math.round(amount * AMOUNT_PRECISION) / AMOUNT_PRECISION;
    }

    /**
     * Returns the list in canonical form: rounded amounts, sorted by attribute then operation.
     * Items only stack when their component lists are equal, so every list we store goes through this.
     */
    public static List<AttributeModificationDefinition> canonicalize(List<AttributeModificationDefinition> defs) {
        return defs.stream()
                .map(def -> new AttributeModificationDefinition(def.attribute(), roundAmount(def.amount()), def.op(), def.duration()))
                .sorted(CANONICAL_ORDER)
                .toList();
    }

    /**
     * Only one modifier applies per attribute and operation, later entries replace earlier ones
     */
    public static List<AttributeModificationDefinition> keepEffective(Collection<AttributeModificationDefinition> defs) {
        Map<List<Object>, AttributeModificationDefinition> effective = new LinkedHashMap<>();
        defs.forEach(def -> effective.put(List.of(def.attribute(), def.op()), def));

        return new ArrayList<>(effective.values());
    }

    /**
     * Like {@link #keepEffective}, but the largest amount wins instead of the last
     */
    public static List<AttributeModificationDefinition> keepStrongest(Collection<AttributeModificationDefinition> defs) {
        Map<List<Object>, AttributeModificationDefinition> strongest = new LinkedHashMap<>();
        defs.forEach(def -> strongest.merge(List.of(def.attribute(), def.op()), def,
                (a, b) -> Math.abs(b.amount()) > Math.abs(a.amount()) ? b.withLongestDuration(a) : a.withLongestDuration(b)));

        return canonicalize(new ArrayList<>(strongest.values()));
    }

    public static int getMaxDuration(Collection<AttributeModificationDefinition> defs) {
        return defs.stream().map(def -> def.duration().orElse(0)).max(Integer::compareTo).orElse(0);
    }

    /**
     * @return The longest duration set by either, empty if neither sets one
     */
    public static Optional<Integer> longestDuration(AttributeModificationDefinition a, AttributeModificationDefinition b) {
        if (a.duration().isEmpty()) return b.duration();
        if (b.duration().isEmpty()) return a.duration();

        return Optional.of(Math.max(a.duration().get(), b.duration().get()));
    }

    public AttributeModificationDefinition withLongestDuration(AttributeModificationDefinition other) {
        return new AttributeModificationDefinition(attribute, amount, op, longestDuration(this, other));
    }

    public AttributeModificationDefinition withDefaultDuration(int defaultDuration) {
        return duration.isPresent() ? this : new AttributeModificationDefinition(attribute, amount, op, Optional.of(defaultDuration));
    }

    public AttributeModifier toModifier(Holder<Item> srcItem) {
        return new AttributeModifier(createIdFor(srcItem, this), amount, op);
    }
}
