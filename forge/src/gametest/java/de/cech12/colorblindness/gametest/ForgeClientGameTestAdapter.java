package de.cech12.colorblindness.gametest;

import de.cech12.colorblindness.client.renderer.ForgeEffectRenderer;
import de.cech12.colorblindness.gametest.client.ClientGameTestRunner;

import java.util.Map;

/**
 * Thin Forge adapter for the common client game tests. Only loaded on the client.
 */
final class ForgeClientGameTestAdapter {

    private ForgeClientGameTestAdapter() {}

    static void start() {
        ClientGameTestRunner.start(Map.of("loader/missing_events_are_ignored", context -> context.run(() -> {
            ForgeEffectRenderer.onRender(null);
            ForgeEffectRenderer.addReloadListener(null);
        })));
    }

}
