package com.odder.littletreat;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.TranslatableEnum;

public class ClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.EnumValue<TooltipMode> TOOLTIP_MODE = BUILDER
            .comment("How food attributes are shown in item tooltips.",
                    "ALWAYS_SHOW: every attribute is always listed.",
                    "SHOW_PARTIAL: the first few attributes are listed; hold the Show Ingredient Attributes key to see the rest.",
                    "ALWAYS_HIDE: attributes are hidden until the Show Ingredient Attributes key is held.")
            .defineEnum("tooltipMode", TooltipMode.SHOW_PARTIAL);
    public static final ModConfigSpec.IntValue PARTIAL_ATTRIBUTE_COUNT = BUILDER
            .comment("How many attributes SHOW_PARTIAL lists before hiding the rest.")
            .defineInRange("partialAttributeCount", 3, 1, Integer.MAX_VALUE);

    static final ModConfigSpec SPEC = BUILDER.build();

    public enum TooltipMode implements TranslatableEnum {
        ALWAYS_SHOW,
        SHOW_PARTIAL,
        ALWAYS_HIDE;

        @Override
        public Component getTranslatedName() {
            return Component.translatable("littletreat.configuration.tooltipMode." + name().toLowerCase());
        }
    }
}
