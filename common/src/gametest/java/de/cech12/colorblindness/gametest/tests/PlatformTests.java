package de.cech12.colorblindness.gametest.tests;

import de.cech12.colorblindness.Constants;
import de.cech12.colorblindness.gametest.ColorBlindnessGameTests;
import de.cech12.colorblindness.gametest.Platforms;
import de.cech12.colorblindness.platform.Services;
import de.cech12.colorblindness.platform.services.IPlatformHelper;
import net.minecraft.gametest.framework.GameTestHelper;

import java.util.List;
import java.util.Map;

/**
 * Tests of the platform services.
 */
public final class PlatformTests {

    /** Loader classes that identify the running loader, keyed by the expected platform name. */
    private static final Map<String, String> LOADER_CLASSES = Map.of(
            Platforms.FABRIC, "net.fabricmc.loader.api.FabricLoader",
            Platforms.FORGE, "net.minecraftforge.fml.loading.FMLLoader",
            Platforms.NEOFORGE, "net.neoforged.fml.loading.FMLLoader");

    private PlatformTests() {}

    public static void register(ColorBlindnessGameTests.TestCollector tests) {
        tests.add("platform/name_matches_the_loader", PlatformTests::nameMatchesTheLoader);
        tests.add("platform/detects_loaded_mods", PlatformTests::detectsLoadedMods);
        tests.add("platform/detects_development_environment", PlatformTests::detectsDevelopmentEnvironment);
        tests.add("platform/missing_service_is_reported", PlatformTests::missingServiceIsReported);
    }

    /** The platform name of the mod names the loader that actually runs. */
    public static void nameMatchesTheLoader(GameTestHelper helper) {
        List<String> running = LOADER_CLASSES.entrySet().stream()
                .filter(entry -> classExists(entry.getValue())).map(Map.Entry::getKey).toList();
        helper.assertValueEqual(running.size(), 1, "number of detected loaders " + running);
        helper.assertValueEqual(Platforms.current(), running.getFirst(), "platform name");
        helper.succeed();
    }

    /** Loaded mods are found, unknown ones are not. */
    public static void detectsLoadedMods(GameTestHelper helper) {
        helper.assertTrue(Services.PLATFORM.isModLoaded(Constants.MOD_ID), "the mod itself is not detected as loaded");
        helper.assertTrue(!Services.PLATFORM.isModLoaded("colorblindness_unknown_mod"), "an unknown mod is detected as loaded");
        helper.succeed();
    }

    /** The game tests run in a development environment. The production name is checked with a fake platform. */
    public static void detectsDevelopmentEnvironment(GameTestHelper helper) {
        helper.assertTrue(Services.PLATFORM.isDevelopmentEnvironment(), "the development environment is not detected");
        helper.assertValueEqual(Services.PLATFORM.getEnvironmentName(), "development", "environment name");
        helper.assertValueEqual(new ProductionPlatform().getEnvironmentName(), "production", "environment name in production");
        helper.succeed();
    }

    /** A service without implementation fails with a message that names the service. */
    public static void missingServiceIsReported(GameTestHelper helper) {
        String message = null;
        try {
            Services.load(PlatformTests.class);
        } catch (NullPointerException e) {
            message = e.getMessage();
        }
        helper.assertTrue(message != null, "loading a service without implementation does not fail");
        helper.assertTrue(message.contains(PlatformTests.class.getName()), "message \"" + message + "\" does not name the service");
        helper.succeed();
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name, false, PlatformTests.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /** Platform of a released game. */
    private static final class ProductionPlatform implements IPlatformHelper {
        @Override
        public String getPlatformName() {
            return "Production";
        }

        @Override
        public boolean isModLoaded(String modId) {
            return false;
        }

        @Override
        public boolean isDevelopmentEnvironment() {
            return false;
        }
    }

}
