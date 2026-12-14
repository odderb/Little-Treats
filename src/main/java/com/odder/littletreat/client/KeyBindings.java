package com.odder.littletreat.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class KeyBindings {
    public static final String CATEGORY = "key.categories.littletreat";

    public static final KeyMapping SHOW_ATTRIBUTES = new KeyMapping(
            "key.littletreat.show_attributes",
            KeyConflictContext.GUI,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_LEFT_SHIFT,
            CATEGORY);

    private KeyBindings() {}

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(SHOW_ATTRIBUTES);
    }

    /**
     * Whether the key bound to {@code mapping} is physically held right now.
     * {@link KeyMapping#isDown()} isn't updated while a screen is open, so tooltips
     * (which only render inside screens) must poll GLFW directly.
     */
    public static boolean isHeld(KeyMapping mapping) {
        InputConstants.Key key = mapping.getKey();
        if (key.equals(InputConstants.UNKNOWN)) return false;

        long window = Minecraft.getInstance().getWindow().getWindow();
        return switch (key.getType()) {
            case KEYSYM -> InputConstants.isKeyDown(window, key.getValue());
            case MOUSE -> GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
            case SCANCODE -> false;
        };
    }
}
