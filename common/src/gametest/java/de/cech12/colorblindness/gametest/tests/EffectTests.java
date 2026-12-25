package de.cech12.colorblindness.gametest.tests;

import de.cech12.colorblindness.ColorEffect;
import de.cech12.colorblindness.Constants;
import de.cech12.colorblindness.gametest.ColorBlindnessGameTests;
import de.cech12.colorblindness.gametest.ExpectedEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Tests of the registered effects and their behavior on the server.
 */
public final class EffectTests {

    private static final BlockPos CENTER = new BlockPos(2, 1, 2);

    private EffectTests() {}

    public static void register(ColorBlindnessGameTests.TestCollector tests) {
        tests.add("effect/all_effects_are_registered", EffectTests::allEffectsAreRegistered);
        tests.add("effect/has_expected_color_and_category", EffectTests::hasExpectedColorAndCategory);
        tests.add("effect/color_values_are_limited", EffectTests::colorValuesAreLimited);
        tests.add("effect/has_no_influence_on_the_entity", EffectTests::hasNoInfluenceOnTheEntity);
        tests.add("effect/can_be_given_and_cleared_by_command", EffectTests::canBeGivenAndClearedByCommand);
        tests.add("effect/expires", EffectTests::expires);
    }

    /** Exactly the documented effects are registered and the constants for other mods supply them. */
    public static void allEffectsAreRegistered(GameTestHelper helper) {
        Set<Identifier> registered = BuiltInRegistries.MOB_EFFECT.keySet().stream()
                .filter(id -> id.getNamespace().equals(Constants.MOD_ID)).collect(Collectors.toSet());
        Set<Identifier> expected = Arrays.stream(ExpectedEffect.values()).map(ExpectedEffect::id).collect(Collectors.toSet());
        helper.assertValueEqual(registered, expected, "registered effects");
        for (ExpectedEffect effect : ExpectedEffect.values()) {
            helper.assertTrue(effect.fromConstant() == effect.holder().value(), "the constant of " + effect.id() + " supplies another effect");
        }
        helper.succeed();
    }

    /** The effects are neutral and have their documented particle color. */
    public static void hasExpectedColorAndCategory(GameTestHelper helper) {
        for (ExpectedEffect effect : ExpectedEffect.values()) {
            MobEffect mobEffect = effect.holder().value();
            helper.assertValueEqual(mobEffect.getColor(), effect.color, "color of " + effect.id());
            helper.assertValueEqual(mobEffect.getCategory(), MobEffectCategory.NEUTRAL, "category of " + effect.id());
        }
        helper.succeed();
    }

    /** Color values outside 0 - 255 are limited and do not change the other color channels. */
    public static void colorValuesAreLimited(GameTestHelper helper) {
        helper.assertValueEqual(new TestColorEffect(256, -1, 128).getColor(), 0xFF0080, "color of (256, -1, 128)");
        helper.assertValueEqual(new TestColorEffect(-1, 128, 256).getColor(), 0x0080FF, "color of (-1, 128, 256)");
        helper.assertValueEqual(new TestColorEffect(128, 256, -1).getColor(), 0x80FF00, "color of (128, 256, -1)");
        helper.succeed();
    }

    /** The effects are purely visual: no attribute modifiers, no periodic effect tick, no damage or healing. */
    public static void hasNoInfluenceOnTheEntity(GameTestHelper helper) {
        LivingEntity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, CENTER);
        cow.setHealth(5);
        for (ExpectedEffect effect : ExpectedEffect.values()) {
            MobEffect mobEffect = effect.holder().value();
            mobEffect.createModifiers(0, (attribute, modifier) -> helper.fail(effect.id() + " modifies " + attribute));
            for (int tick = 0; tick < 100; tick++) {
                helper.assertTrue(!mobEffect.shouldApplyEffectTickThisTick(tick, 0), effect.id() + " does something in tick " + tick);
            }
            helper.assertTrue(cow.addEffect(new MobEffectInstance(effect.holder(), 200)), effect.id() + " cannot be applied");
        }
        helper.runAfterDelay(40, () -> {
            helper.assertValueEqual(cow.getActiveEffects().size(), ExpectedEffect.values().length, "number of active effects");
            helper.assertValueEqual(cow.getHealth(), 5F, "health");
            helper.succeed();
        });
    }

    /** The command of the README gives the effect for the given seconds, and it can be cleared again. */
    public static void canBeGivenAndClearedByCommand(GameTestHelper helper) {
        LivingEntity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, CENTER);
        var server = helper.getLevel().getServer();
        for (ExpectedEffect effect : ExpectedEffect.values()) {
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "effect give " + cow.getStringUUID() + " " + effect.id() + " 10");
            MobEffectInstance instance = cow.getEffect(effect.holder());
            helper.assertTrue(instance != null, effect.id() + " was not given");
            helper.assertValueEqual(instance.getDuration(), 200, "duration of " + effect.id());
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "effect clear " + cow.getStringUUID() + " " + effect.id());
            helper.assertTrue(!cow.hasEffect(effect.holder()), effect.id() + " was not cleared");
        }
        helper.succeed();
    }

    /** The effects end after their duration. */
    public static void expires(GameTestHelper helper) {
        LivingEntity cow = helper.spawnWithNoFreeWill(EntityTypes.COW, CENTER);
        for (ExpectedEffect effect : ExpectedEffect.values()) {
            cow.addEffect(new MobEffectInstance(effect.holder(), 20));
        }
        helper.runAfterDelay(10, () -> helper.assertValueEqual(cow.getActiveEffects().size(), ExpectedEffect.values().length, "number of active effects before the end"));
        helper.runAfterDelay(30, () -> {
            helper.assertValueEqual(cow.getActiveEffects().size(), 0, "number of active effects after the end");
            helper.succeed();
        });
    }

    /** Gives access to the protected constructor. */
    private static final class TestColorEffect extends ColorEffect {
        private TestColorEffect(int red, int green, int blue) {
            super(red, green, blue);
        }
    }

}
