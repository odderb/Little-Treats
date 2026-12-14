package com.odder.littletreat;

import com.odder.littletreat.client.ClientState;
import com.odder.littletreat.client.KeyBindings;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = LittleTreat.MODID, dist = Dist.CLIENT)
public class LittleTreatClient {
    public LittleTreatClient(IEventBus modEventBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);

        modEventBus.addListener(KeyBindings::register);
        NeoForge.EVENT_BUS.register(ClientState.INSTANCE);
    }
}
