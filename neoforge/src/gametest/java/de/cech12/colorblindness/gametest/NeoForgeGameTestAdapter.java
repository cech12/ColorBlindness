package de.cech12.colorblindness.gametest;

import de.cech12.colorblindness.Constants;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Thin NeoForge adapter for the common game tests. Only part of the gametest source set.
 */
@EventBusSubscriber(modid = Constants.MOD_ID)
public final class NeoForgeGameTestAdapter {

    private NeoForgeGameTestAdapter() {}

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, helper -> ColorBlindnessGameTests.registerTestFunctions(helper::register));
    }

}
