package de.cech12.colorblindness.gametest;

import de.cech12.colorblindness.Constants;
import de.cech12.colorblindness.client.renderer.NeoForgeEffectRenderer;
import de.cech12.colorblindness.gametest.client.ClientGameTestRunner;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.Map;

/**
 * Thin NeoForge adapter for the common client game tests. Only loaded on the client.
 */
@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class NeoForgeClientGameTestAdapter {

    private NeoForgeClientGameTestAdapter() {}

    @SubscribeEvent
    public static void start(FMLClientSetupEvent event) {
        ClientGameTestRunner.start(Map.of("loader/missing_events_are_ignored", context -> context.run(() -> {
            NeoForgeEffectRenderer.onRender(null);
            NeoForgeEffectRenderer.addReloadListener(null);
        })));
    }

}
