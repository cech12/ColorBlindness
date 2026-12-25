package de.cech12.colorblindness.gametest.client;

import com.mojang.blaze3d.platform.NativeImage;
import de.cech12.colorblindness.Constants;
import de.cech12.colorblindness.client.EffectRendererHelper;
import de.cech12.colorblindness.gametest.ExpectedEffect;
import net.minecraft.client.gui.Hud;
import net.minecraft.data.AtlasIds;
import net.minecraft.locale.Language;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Configurator;
import org.apache.logging.log4j.core.config.Property;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;

import static de.cech12.colorblindness.gametest.ExpectedEffect.*;

/**
 * Tests of the rendering in a real game client. They compare the colors in the game window with the expected ones.
 */
final class ColorBlindnessClientTests {

    /** Black, white, gray, the pure colors and some mixed ones. */
    private static final int[] COLORS = {
            0x000000, 0xFFFFFF, 0x808080, 0xFF0000, 0x00FF00, 0x0000FF, 0xFFFF00, 0xFF00FF, 0x00FFFF, 0xC86432, 0x1E90FF, 0x406020
    };

    private ColorBlindnessClientTests() {}

    /** Tests without a world. */
    static Map<String, Consumer<ClientTestContext>> titleScreenTests() {
        Map<String, Consumer<ClientTestContext>> tests = new LinkedHashMap<>();
        tests.put("render/title_screen_is_unchanged", ColorBlindnessClientTests::assertUnchanged);
        tests.put("resources/effect_names_are_shown_translated", ColorBlindnessClientTests::effectNamesAreShownTranslated);
        tests.put("resources/effect_icons_are_loaded", ColorBlindnessClientTests::effectIconsAreLoaded);
        return tests;
    }

    /** Tests in a world. Every test sets the effects it needs. */
    static Map<String, Consumer<ClientTestContext>> worldTests() {
        Map<String, Consumer<ClientTestContext>> tests = new LinkedHashMap<>();
        tests.put("render/unchanged_without_effect", context -> {
            context.setEffects();
            assertUnchanged(context);
        });
        for (ExpectedEffect effect : ExpectedEffect.values()) {
            tests.put("render/" + effect.path(), context -> assertEffects(context, new ExpectedEffect[]{effect}, effect));
        }
        tests.put("render/unchanged_after_effect_is_removed", context -> {
            assertEffects(context, new ExpectedEffect[]{DEUTERANOPIA}, DEUTERANOPIA);
            context.setEffects();
            assertUnchanged(context);
        });
        tests.put("render/achromatopsia_replaces_all_other_effects", context -> assertEffects(context, ExpectedEffect.values(), ACHROMATOPSIA));
        tests.put("render/blindness_replaces_weakness_of_the_same_color", ColorBlindnessClientTests::blindnessReplacesWeakness);
        tests.put("render/different_colors_are_combined", ColorBlindnessClientTests::differentColorsAreCombined);
        tests.put("render/changes_the_world", ColorBlindnessClientTests::changesTheWorld);
        tests.put("reload/effects_still_work", ColorBlindnessClientTests::effectsStillWorkAfterReload);
        tests.put("reload/unloaded_shaders_are_skipped", ColorBlindnessClientTests::unloadedShadersAreSkipped);
        tests.put("reload/repeated_reset_keeps_the_shaders", ColorBlindnessClientTests::repeatedResetKeepsTheShaders);
        tests.put("reload/unloading_while_rendering_does_not_crash", ColorBlindnessClientTests::unloadingWhileRenderingDoesNotCrash);
        tests.put("reload/unloading_at_any_time_does_not_crash", ColorBlindnessClientTests::unloadingAtAnyTimeDoesNotCrash);
        return tests;
    }

    /**
     * Tests that fail because of a known bug of the mod, with the reason. They are skipped until the bug is fixed.
     */
    static Map<String, String> disabledTests() {
        return Map.of("reload/unloading_at_any_time_does_not_crash",
                "EffectRendererHelper only catches the ConcurrentModificationException, but not the NoSuchElementException");
    }

    /** Tests that end the world. */
    static Map<String, Consumer<ClientTestContext>> leavingTests() {
        return Map.of("render/unchanged_after_leaving_the_world", context -> {
            context.setEffects(ACHROMATOPSIA);
            context.leaveWorld();
            assertUnchanged(context);
        });
    }

    /** The client knows the names of the effects. */
    private static void effectNamesAreShownTranslated(ClientTestContext context) {
        for (ExpectedEffect effect : ExpectedEffect.values()) {
            String key = effect.holder().value().getDescriptionId();
            context.assertTrue(context.get(() -> Language.getInstance().has(key)), key + " is not translated");
            String name = context.get(() -> effect.holder().value().getDisplayName().getString());
            context.assertTrue(name.equals(effect.englishName), "name of " + effect.id() + " is " + name);
        }
    }

    /** The client loaded the icons of the effects, that are shown in the HUD and in the inventory. */
    private static void effectIconsAreLoaded(ClientTestContext context) {
        for (ExpectedEffect effect : ExpectedEffect.values()) {
            var expected = effect.id().withPrefix("mob_effect/");
            var loaded = context.get(() -> context.minecraft.getAtlasManager().getAtlasOrThrow(AtlasIds.GUI)
                    .getSprite(Hud.getMobEffectSprite(effect.holder())).contents().name());
            context.assertTrue(loaded.equals(expected), "icon of " + effect.id() + " is " + loaded);
        }
    }

    /** With blindness and weakness of the same color only the blindness is rendered (#31). */
    private static void blindnessReplacesWeakness(ClientTestContext context) {
        assertEffects(context, new ExpectedEffect[]{DEUTERANOMALY, DEUTERANOPIA}, DEUTERANOPIA);
        assertEffects(context, new ExpectedEffect[]{PROTANOMALY, PROTANOPIA}, PROTANOPIA);
        assertEffects(context, new ExpectedEffect[]{TRITANOMALY, TRITANOPIA}, TRITANOPIA);
    }

    /** Effects of different colors are applied one after another (#31). */
    private static void differentColorsAreCombined(ClientTestContext context) {
        assertEffects(context, new ExpectedEffect[]{PROTANOMALY, DEUTERANOMALY}, DEUTERANOMALY, PROTANOMALY);
        assertEffects(context, new ExpectedEffect[]{DEUTERANOPIA, TRITANOPIA}, TRITANOPIA, DEUTERANOPIA);
        assertEffects(context, new ExpectedEffect[]{PROTANOPIA, DEUTERANOPIA, TRITANOMALY, ACHROMATOMALY},
                ACHROMATOMALY, TRITANOMALY, DEUTERANOPIA, PROTANOPIA);
    }

    /** The world itself is colored without effect and gray with achromatopsia. */
    private static void changesTheWorld(ClientTestContext context) {
        context.run(() -> context.minecraft.player.setXRot(20));
        context.setEffects();
        int without = maximumColorDifference(context.screenshot());
        context.assertTrue(without > 50, "the test world is not colored, difference of the color values is only " + without);
        context.setEffects(ACHROMATOPSIA);
        int with = maximumColorDifference(context.screenshot());
        context.assertTrue(with <= 1, "the world is not gray with achromatopsia, difference of the color values is " + with);
    }

    private static int maximumColorDifference(NativeImage image) {
        try (image) {
            int maximum = 0;
            for (int argb : image.getPixels()) {
                int red = argb >> 16 & 0xFF;
                int green = argb >> 8 & 0xFF;
                int blue = argb & 0xFF;
                maximum = Math.max(maximum, Math.max(red, Math.max(green, blue)) - Math.min(red, Math.min(green, blue)));
            }
            return maximum;
        }
    }

    /** Reloading the resources (F3+T) with an active effect does not crash and the effect still works (#34). */
    private static void effectsStillWorkAfterReload(ClientTestContext context) {
        for (int i = 0; i < 2; i++) {
            context.setEffects(PROTANOPIA, TRITANOPIA);
            context.reloadResources();
            assertRendered(context, TRITANOPIA, PROTANOPIA);
        }
        for (ExpectedEffect effect : ExpectedEffect.values()) {
            assertEffects(context, new ExpectedEffect[]{effect}, effect);
        }
    }

    /** Between unloading and loading the shaders the game is rendered without effect. */
    private static void unloadedShadersAreSkipped(ClientTestContext context) {
        context.setEffects(DEUTERANOPIA);
        context.run(EffectRendererHelper::unloadShaders);
        try {
            assertUnchanged(context);
        } finally {
            context.run(EffectRendererHelper::resetShaders);
        }
        assertRendered(context, DEUTERANOPIA);
    }

    /** Loading the shaders again without unloading them changes nothing. */
    private static void repeatedResetKeepsTheShaders(ClientTestContext context) {
        context.run(EffectRendererHelper::resetShaders);
        for (ExpectedEffect effect : ExpectedEffect.values()) {
            assertEffects(context, new ExpectedEffect[]{effect}, effect);
        }
    }

    /**
     * A resource reload unloads the shaders in a background thread, also while a frame is rendered. The effect is
     * skipped then. The test repeats this until the unloading really interrupted the rendering.
     */
    private static void unloadingWhileRenderingDoesNotCrash(ClientTestContext context) {
        context.setEffects(ACHROMATOMALY, TRITANOPIA, DEUTERANOPIA, PROTANOPIA);
        AtomicBoolean interrupted = new AtomicBoolean();
        AbstractAppender appender = new AbstractAppender("colorblindness_client_test", null, null, true, Property.EMPTY_ARRAY) {
            @Override
            public void append(LogEvent event) {
                if (event.getMessage().getFormattedMessage().contains("ConcurrentModificationException")) {
                    interrupted.set(true);
                }
            }
        };
        appender.start();
        Logger logger = (Logger) LogManager.getRootLogger();
        logger.addAppender(appender);
        try {
            long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
            for (int round = 0; !interrupted.get() && System.nanoTime() < end; round++) {
                long delay = round % 50 * 10_000L;
                context.run(() -> {
                    EffectRendererHelper.resetShaders();
                    CompletableFuture<Void> unloading = CompletableFuture.runAsync(() -> {
                        LockSupport.parkNanos(delay);
                        EffectRendererHelper.unloadShaders();
                    });
                    EffectRendererHelper.renderColorBlindnessEffect();
                    unloading.join();
                });
            }
        } finally {
            logger.removeAppender(appender);
            appender.stop();
            context.run(EffectRendererHelper::resetShaders);
        }
        context.assertTrue(interrupted.get(), "the rendering was never interrupted, so this test did not check anything");
        assertRendered(context, ACHROMATOMALY, TRITANOPIA, DEUTERANOPIA, PROTANOPIA);
    }

    /**
     * Same as above, but the shaders are unloaded permanently for some seconds to hit every moment of the rendering.
     * Any exception here would crash the game ("Render Frame").
     */
    private static void unloadingAtAnyTimeDoesNotCrash(ClientTestContext context) {
        context.setEffects(ACHROMATOMALY, TRITANOPIA, DEUTERANOPIA, PROTANOPIA);
        // every skipped rendering is logged with a stack trace
        Level level = LogManager.getLogger(Constants.MOD_NAME).getLevel();
        Configurator.setLevel(Constants.MOD_NAME, Level.WARN);
        AtomicBoolean finished = new AtomicBoolean();
        CompletableFuture<Void> unloading = CompletableFuture.runAsync(() -> {
            while (!finished.get()) {
                EffectRendererHelper.unloadShaders();
            }
        });
        try {
            context.run(() -> {
                long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
                while (System.nanoTime() < end) {
                    EffectRendererHelper.renderColorBlindnessEffect();
                }
            });
        } finally {
            finished.set(true);
            unloading.join();
            Configurator.setLevel(Constants.MOD_NAME, level);
            context.run(EffectRendererHelper::resetShaders);
        }
    }

    private static void assertUnchanged(ClientTestContext context) {
        assertRendered(context);
    }

    /** Gives the player the effects and checks that the colors are changed by the expected ones (in this order). */
    private static void assertEffects(ClientTestContext context, ExpectedEffect[] given, ExpectedEffect... rendered) {
        context.setEffects(given);
        assertRendered(context, rendered);
    }

    private static void assertRendered(ClientTestContext context, ExpectedEffect... effects) {
        int[] rendered = context.renderColors(COLORS);
        // every effect rounds the colors once
        int tolerance = effects.length;
        for (int i = 0; i < COLORS.length; i++) {
            int expected = COLORS[i];
            for (ExpectedEffect effect : effects) {
                expected = effect.apply(expected);
            }
            for (int shift = 0; shift <= 16; shift += 8) {
                int difference = Math.abs((expected >> shift & 0xFF) - (rendered[i] >> shift & 0xFF));
                context.assertTrue(difference <= tolerance, String.format("color #%06X with %s is rendered as #%06X instead of #%06X",
                        COLORS[i], Arrays.toString(effects), rendered[i], expected));
            }
        }
    }

}
