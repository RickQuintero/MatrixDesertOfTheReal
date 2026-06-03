package com.desertofthereal;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Locks the Matrix dimension to permanent thunder weather.
 * Every 80 ticks (4 s) we reset the weather timer before it can expire or cycle.
 * The dimension will never see rain-only or clear-sky weather.
 */
@EventBusSubscriber(modid = DesertOfTheReal.MODID)
public class MatrixWeatherHandler {

    private static final ResourceLocation MATRIX_DIM =
            ResourceLocation.fromNamespaceAndPath(DesertOfTheReal.MODID, "the_real");

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) return;
        if (!serverLevel.dimension().location().equals(MATRIX_DIM)) return;

        // Refresh every 80 ticks so the timer never naturally expires (avoids weather cycle)
        if (serverLevel.getGameTime() % 80 != 0) return;

        // setWeatherParameters(clearTime, weatherTime, isRaining, isThundering)
        // clearTime=0 means no clear-weather period is scheduled
        // weatherTime=6000 (5 min) gets reset every 4 s — it never reaches zero
        serverLevel.setWeatherParameters(0, 6000, true, true);
    }
}
