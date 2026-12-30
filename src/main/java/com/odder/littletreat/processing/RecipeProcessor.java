package com.odder.littletreat.processing;

import com.odder.littletreat.LittleTreat;
import com.odder.littletreat.codec.AttributeModificationDefinition;
import com.odder.littletreat.event.RecipeAssembledEvent;
import com.odder.littletreat.init.DataComponents;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.util.thread.EffectiveSide;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class RecipeProcessor {

    /**
     * Merges modifiers sharing an attribute and operation. The result has to be identical for the same set of
     * inputs regardless of their order, since stacks only merge when their components are equal.
     */
    public List<AttributeModificationDefinition> getFlattenModifiers(Collection<AttributeModificationDefinition> mods) {
        Map<Holder<Attribute>, Map<AttributeModifier.Operation, List<AttributeModificationDefinition>>> grouped = new LinkedHashMap<>();

        for (AttributeModificationDefinition mod : mods) {
            grouped.computeIfAbsent(mod.attribute(), attr -> new EnumMap<>(AttributeModifier.Operation.class))
                    .computeIfAbsent(mod.op(), op -> new ArrayList<>())
                    .add(mod);
        }

        List<AttributeModificationDefinition> flattened = new ArrayList<>();

        grouped.forEach((attr, byOp) -> byOp.forEach((op, group) -> {
            // Summed in a fixed order, floating point addition depends on it
            double amount = group.stream()
                    .mapToDouble(AttributeModificationDefinition::amount)
                    .sorted()
                    .sum();

            Optional<Integer> duration = group.stream()
                    .reduce(AttributeModificationDefinition::withLongestDuration)
                    .flatMap(AttributeModificationDefinition::duration);

            flattened.add(new AttributeModificationDefinition(attr, amount, op, duration));
        }));

        // Single canonical form (rounding + order) shared with the persistent codec, so loaded and fresh stacks match
        return AttributeModificationDefinition.canonicalize(flattened);
    }

    /**
     * Some machines (cooking pots) fire this every tick while cooking, so it should stay cheap
     */
    @SubscribeEvent
    private void onRecipeAssembledEvent(RecipeAssembledEvent event) {
        if (!FoodDispatcher.isFood(event.getOutput())) return;
        process(event.getInputs(), event.getOutput(), event.getRecipeType().toString());
    }

    /**
     * Gives a portion the stats of the food it's taken from, the same as cutting it up on a cutting board would
     */
    public void inherit(ItemStack whole, ItemStack portion) {
        process(List.of(whole), portion, "placed food");
    }

    private void process(Collection<ItemStack> inputs, ItemStack output, String source) {
        if (EffectiveSide.get().isClient()) return;

        var modifiers = inputs
                .stream()
                .map(this::getModificationsFor)
                .flatMap(Collection::stream)
                .toList();

        modifiers = FoodPortions.isReassembly(inputs, output.getItem())
                ? AttributeModificationDefinition.keepStrongest(modifiers)
                : getFlattenModifiers(modifiers);

        // An empty list isn't equal to no component, and would stop this stacking with uncrafted copies
        if (modifiers.isEmpty()) {
            output.remove(DataComponents.INHERITED_MODIFICATIONS);
            output.remove(DataComponents.INHERITED_NUTRITION);
            return;
        }

        output.set(DataComponents.INHERITED_MODIFICATIONS, modifiers);
        output.set(DataComponents.INHERITED_NUTRITION, inputs.stream().mapToInt(FoodDispatcher::getIngredientNutrition).sum());

        if (LittleTreat.LOGGER.isDebugEnabled()) {
            LittleTreat.LOGGER.debug(
                    "Created item {} from {} with modifications: {}",
                    output.getDisplayName().getString(),
                    source,
                    modifiers.stream().map(mod -> mod.attribute().getKey().location().toString()).collect(Collectors.joining(", "))
            );
        }
    }

    /**
     * What an ingredient contributes, including anything it inherited from its own recipe
     */
    private List<AttributeModificationDefinition> getModificationsFor(ItemStack stack) {
        List<AttributeModificationDefinition> modifications = new ArrayList<>(FoodDispatcher.getGroupModifications(stack.getItem()));
        modifications.addAll(stack.getOrDefault(DataComponents.INHERITED_MODIFICATIONS, List.of()));

        return AttributeModificationDefinition.keepEffective(modifications);
    }
}
