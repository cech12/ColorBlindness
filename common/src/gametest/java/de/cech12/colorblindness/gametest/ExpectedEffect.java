package de.cech12.colorblindness.gametest;

import de.cech12.colorblindness.Constants;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;

import java.util.function.Supplier;

/**
 * The documented effects of the mod with their expected values, independent of the mod code. The color matrix maps the
 * red, green and blue value of a pixel (columns) to its new red, green and blue value (rows).
 */
public enum ExpectedEffect {

    ACHROMATOMALY("Achromatomaly", 0x646464, () -> Constants.ACHROMATOMALY,
            0.618, 0.320, 0.062,
            0.163, 0.775, 0.062,
            0.163, 0.320, 0.516),
    ACHROMATOPSIA("Achromatopsia", 0x383838, () -> Constants.ACHROMATOPSIA,
            0.299, 0.587, 0.114,
            0.299, 0.587, 0.114,
            0.299, 0.587, 0.114),
    DEUTERANOMALY("Deuteranomaly", 0x009F00, () -> Constants.DEUTERANOMALY,
            0.80000, 0.20000, 0.00000,
            0.25833, 0.74167, 0.00000,
            0.00000, 0.14167, 0.85833),
    DEUTERANOPIA("Deuteranopia", 0x00D800, () -> Constants.DEUTERANOPIA,
            0.625, 0.375, 0.000,
            0.700, 0.300, 0.000,
            0.000, 0.300, 0.700),
    PROTANOMALY("Protanomaly", 0x9F0000, () -> Constants.PROTANOMALY,
            0.81667, 0.18333, 0.00000,
            0.33333, 0.66667, 0.00000,
            0.00000, 0.12500, 0.87500),
    PROTANOPIA("Protanopia", 0xD80000, () -> Constants.PROTANOPIA,
            0.56667, 0.43333, 0.00000,
            0.55833, 0.44167, 0.00000,
            0.00000, 0.24167, 0.75833),
    TRITANOMALY("Tritanomaly", 0x00009F, () -> Constants.TRITANOMALY,
            0.96667, 0.03333, 0.00000,
            0.00000, 0.73333, 0.26667,
            0.00000, 0.18333, 0.81667),
    TRITANOPIA("Tritanopia", 0x0000D8, () -> Constants.TRITANOPIA,
            0.95000, 0.05000, 0.00000,
            0.00000, 0.43333, 0.56667,
            0.00000, 0.47500, 0.52500);

    /** English display name */
    public final String englishName;
    /** effect color (particles) */
    public final int color;
    private final Supplier<Supplier<MobEffect>> constant;
    private final double[] matrix;

    ExpectedEffect(String englishName, int color, Supplier<Supplier<MobEffect>> constant, double... matrix) {
        this.englishName = englishName;
        this.color = color;
        this.constant = constant;
        this.matrix = matrix;
    }

    /** @return registry path of the effect, also used by its resources */
    public String path() {
        return this.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** @return registry id of the effect */
    public Identifier id() {
        return Constants.id(this.path());
    }

    /** @return translation key of the effect */
    public String translationKey() {
        return "effect.colorblindness." + this.path();
    }

    /** @return registered effect */
    public Holder<MobEffect> holder() {
        return BuiltInRegistries.MOB_EFFECT.getOrThrow(ResourceKey.create(Registries.MOB_EFFECT, this.id()));
    }

    /** @return effect supplied by the constant of the mod, that other mods use */
    public MobEffect fromConstant() {
        return this.constant.get().get();
    }

    /** @return matrix value of the given row (output color) and column (input color) */
    public double matrix(int row, int column) {
        return this.matrix[row * 3 + column];
    }

    /**
     * @param rgb color of a pixel
     * @return color of the pixel with this effect
     */
    public int apply(int rgb) {
        int[] in = {rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF};
        int result = 0;
        for (int row = 0; row < 3; row++) {
            double value = 0;
            for (int column = 0; column < 3; column++) {
                value += this.matrix(row, column) * in[column];
            }
            result = result << 8 | (int) Math.clamp(Math.round(value), 0, 255);
        }
        return result;
    }

}
