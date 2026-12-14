package com.odder.littletreat.client;

import com.odder.littletreat.ClientConfig;
import com.odder.littletreat.Config;
import com.odder.littletreat.codec.ActiveModificationDefinition;
import com.odder.littletreat.codec.AttributeModificationDefinition;
import com.odder.littletreat.processing.FoodDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class ClientState {
    public static final ClientState INSTANCE = new ClientState();

    private List<ActiveModificationDefinition> active = new ArrayList<>();

    public void setActive(List<ActiveModificationDefinition> active) {
        this.active = active;
    }

    public Collection<ActiveModificationDefinition> getActive() {
        return active;
    }

    @SubscribeEvent
    private void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        if (Config.DISABLE_VANILLA_HUNGER.get() && event.getName().equals(VanillaGuiLayers.FOOD_LEVEL)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    private void onInventoryRender(ScreenEvent.Render.Post event) {
        if (event.getScreen() instanceof EffectRenderingInventoryScreen<?> inventoryScreen) {
            GuiGraphics gfx = event.getGuiGraphics();
            GuiDraw.drawInventoryActiveModifications(inventoryScreen, getActive(), gfx, event.getMouseX(), event.getMouseY());
        }
    }

    @SubscribeEvent
    private void onClientTick(ClientTickEvent.Post event) {
        for(ActiveModificationDefinition activeModificationDefinition : active) {
            activeModificationDefinition.remainingTicks--;
        }
    }

    @SubscribeEvent
    private void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui) return;

        GuiGraphics gui = event.getGuiGraphics();

        int y = TreatUI.Anchors.hotbarTop() - 6;
        int x = TreatUI.Anchors.hotbarLeft() + TreatUI.Anchors.hotbarWidth() + 24;
        GuiDraw.drawActiveModifications(getActive(), gui, x, y, true);
    }

    @SubscribeEvent
    private void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        List<AttributeModificationDefinition> mods = FoodDispatcher.collectModifications(stack);

        if (mods.isEmpty()) return;

        // Holding the reveal key always shows everything; if the player unbinds it, nothing can stay hidden.
        boolean revealAll = KeyBindings.SHOW_ATTRIBUTES.isUnbound() || KeyBindings.isHeld(KeyBindings.SHOW_ATTRIBUTES);
        int visible = revealAll ? mods.size() : switch (ClientConfig.TOOLTIP_MODE.get()) {
            case ALWAYS_SHOW -> mods.size();
            case SHOW_PARTIAL -> Math.min(mods.size(), ClientConfig.PARTIAL_ATTRIBUTE_COUNT.get());
            case ALWAYS_HIDE -> 0;
        };

        for (AttributeModificationDefinition mod : mods.subList(0, visible)) {
            Component value = mod.format();

            event.getToolTip().add(
                    Component.translatable(mod.attribute().value().getDescriptionId()).append(": ").append(value));
        }

        int hidden = mods.size() - visible;
        if (hidden > 0) {
            Component key = KeyBindings.SHOW_ATTRIBUTES.getTranslatedKeyMessage();
            event.getToolTip().add((visible == 0
                    ? Component.translatable("tooltip.littletreat.hold_for_attributes", key)
                    : Component.translatable("tooltip.littletreat.hold_for_more_attributes", key, hidden))
                    .withStyle(ChatFormatting.GRAY));
        }

        if (visible == 0) return;

        int duration = ActiveModificationDefinition.calculateDuration(mods);
        String time = StringUtil.formatTickDuration(duration, Minecraft.getInstance().level.tickRateManager().tickrate());
        event.getToolTip().add(Component.literal(String.format("(%s)", time)).withStyle(ChatFormatting.GRAY));
    }
}
