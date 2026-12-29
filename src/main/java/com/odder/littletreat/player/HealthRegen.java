package com.odder.littletreat.player;

import com.odder.littletreat.Config;
import com.odder.littletreat.LittleTreat;
import com.odder.littletreat.codec.ActiveModificationDefinition;
import com.odder.littletreat.init.Attachments;
import com.odder.littletreat.payload.SyncRegenTimerPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import vectorwing.farmersdelight.common.registry.ModEffects;

import java.util.Collection;
import java.util.HashMap;

public class HealthRegen {
    private final float naturalRegenAmount = 1.0f;
    private static final float MIN_REGEN_SPEED = 0.1f;

    private final HashMap<ServerPlayer, RegenState> regenStates = new HashMap<>();
    private final HashMap<ServerPlayer, SyncRegenTimerPayload> lastRegenTimers = new HashMap<>();

    private static class RegenState {
        int ticksSinceDamage = 0;
        // Set once the wait after damage is over, from then on heals land every healInterval ticks
        boolean healing = false;
        int healElapsed = 0;
        int healInterval = 0;

        /**
         * Changes the interval while keeping the same fraction of progress towards the next heal
         */
        void setHealInterval(int interval) {
            if (interval == healInterval) return;

            if (healInterval > 0) {
                healElapsed = (int) ((double) healElapsed / healInterval * interval);
            }
            healInterval = interval;
        }
    }

    /**
     * @return how fast the player heals, as the fraction of food slots filled (MIN_REGEN_SPEED - 1.0)
     */
    public float getRegenSpeed(ServerPlayer player) {
        int slots = Config.ALLOWED_EFFECT_COUNT.get();
        if (slots <= 0) return MIN_REGEN_SPEED;

        Collection<ActiveModificationDefinition> mods = player.getData(Attachments.ACTIVE_MODIFICATIONS);
        return Math.clamp((float) mods.size() / slots, MIN_REGEN_SPEED, 1.0f);
    }

    /**
     * @return ticks between heals at the given speed, ticksPerRegen being the time at full speed
     */
    public int getHealInterval(float regenSpeed) {
        return Math.max(1, Math.round(Config.TICKS_PER_REGEN.get() / regenSpeed));
    }

    /**
     * The wait after damage, which is not affected by regen speed. Lands on a multiple of ticksPerRegen,
     * strictly after the required wait has passed
     * @return the tick count since damage at which the first heal happens
     */
    private int getFirstRegenTick(ServerPlayer player, int ticksPerRegen) {
        int baseTicksRequiredToRegen = Config.TICKS_TO_REGEN.get();

        if (LittleTreat.FARMERS_DELIGHT_PRESENT) {
            if (player.getEffect(ModEffects.NOURISHMENT) != null) {
                baseTicksRequiredToRegen = Math.round(baseTicksRequiredToRegen*0.6f);
            }
        }

        int requiredTicksToStartRegen = (baseTicksRequiredToRegen + ticksPerRegen);

        return (requiredTicksToStartRegen / ticksPerRegen + 1) * ticksPerRegen;
    }

    private void syncRegenTimer(ServerPlayer player, SyncRegenTimerPayload timer, boolean forceResync) {
        SyncRegenTimerPayload previous = lastRegenTimers.put(player, timer);

        if (!timer.continues(previous) || (forceResync && timer.active())) {
            PacketDistributor.sendToPlayer(player, timer);
        }
    }

    private void forgetPlayer(Player player) {
        regenStates.remove(player);
        lastRegenTimers.remove(player);
    }

    @SubscribeEvent
    private void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        forgetPlayer(event.getEntity());
    }

    @SubscribeEvent
    private void onPlayerClone(PlayerEvent.Clone event) {
        forgetPlayer(event.getOriginal());
    }

    @SubscribeEvent
    private void onPlayerHurt(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            regenStates.put(serverPlayer, new RegenState());
            LittleTreat.LOGGER.debug("Reset player regen timer {}", serverPlayer.getUUID());
        }
    }

    @SubscribeEvent
    private void onServerTick(ServerTickEvent.Post event) {
        for(ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            RegenState state = regenStates.computeIfAbsent(player, p -> new RegenState());
            state.ticksSinceDamage++;

            boolean regenEnabled =
                    event.getServer().getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION)
                    && Config.DISABLE_VANILLA_HUNGER.get();

            float regenSpeed = getRegenSpeed(player);
            state.setHealInterval(getHealInterval(regenSpeed));

            int firstRegenTick = getFirstRegenTick(player, Config.TICKS_PER_REGEN.get());
            boolean shouldHeal = false;

            if (state.healing) {
                shouldHeal = ++state.healElapsed >= state.healInterval;
            } else if (state.ticksSinceDamage >= firstRegenTick) {
                state.healing = true;
                shouldHeal = true;
            }

            if (shouldHeal) {
                state.healElapsed = 0;

                if (regenEnabled && player.getHealth() < player.getMaxHealth()) {
                    player.heal(naturalRegenAmount);
                }
            }

            // The wait after damage is one long interval, after that each heal is its own interval
            syncRegenTimer(
                    player,
                    new SyncRegenTimerPayload(
                            regenEnabled && player.getHealth() < player.getMaxHealth(),
                            state.healing ? state.healElapsed : state.ticksSinceDamage,
                            state.healing ? state.healInterval : firstRegenTick,
                            regenEnabled ? regenSpeed : 0.0f
                    ),
                    event.getServer().getTickCount() % 20 == 0
            );
        }
    }
}
