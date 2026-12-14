package com.odder.littletreat.player;

import com.odder.littletreat.Config;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

public class EatingTime {
    @SubscribeEvent
    public static void onUseItemStart(LivingEntityUseItemEvent.Start event) {
        double multiplier = Config.EATING_TIME_MULTIPLIER.get();
        if (multiplier == 1.0 || event.getDuration() <= 0) return;
        if (event.getItem().getFoodProperties(event.getEntity()) == null) return;

        event.setDuration(Math.max(1, (int) Math.round(event.getDuration() * multiplier)));
    }
}
