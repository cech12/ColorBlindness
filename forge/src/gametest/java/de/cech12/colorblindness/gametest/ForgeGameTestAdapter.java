package de.cech12.colorblindness.gametest;

import net.minecraft.core.registries.Registries;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegisterEvent;

/**
 * Thin Forge adapter for the common game tests. Only part of the gametest source set, which is loaded as separate
 * test mod (ForgeGradle does not merge it into the main mod).
 */
@Mod(ForgeGameTestAdapter.MOD_ID)
public final class ForgeGameTestAdapter {

    /** mod id of the test mod */
    public static final String MOD_ID = "colorblindness_gametest";

    /**
     * Constructor of the test mod.
     * @param context mod loading context
     */
    public ForgeGameTestAdapter(FMLJavaModLoadingContext context) {
        RegisterEvent.getBus(context.getModBusGroup()).addListener(ForgeGameTestAdapter::register);
        if (FMLEnvironment.dist.isClient()) {
            ForgeClientGameTestAdapter.start();
        }
    }

    private static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, helper -> ColorBlindnessGameTests.registerTestFunctions(helper::register));
    }

}
