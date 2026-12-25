package de.cech12.colorblindness.gametest.tests;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.cech12.colorblindness.gametest.ColorBlindnessGameTests;
import de.cech12.colorblindness.gametest.ExpectedEffect;
import de.cech12.colorblindness.platform.Services;
import net.minecraft.gametest.framework.GameTestHelper;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystemAlreadyExistsException;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Client resources (translations, icons, post effects). A dedicated server does not load them, so the tests read them
 * directly from the mod resources. That the client really uses them is checked by the client game tests.
 */
public final class ResourceTests {

    private static final String LANG_DIR = "assets/colorblindness/lang/";
    /** Languages that must always be found, so that a broken directory listing does not check nothing. */
    private static final List<String> REQUIRED_LANGUAGES = List.of("en_us");
    private static final List<String> MATRIX_ROWS = List.of("RedMatrix", "GreenMatrix", "BlueMatrix");

    private ResourceTests() {}

    public static void register(ColorBlindnessGameTests.TestCollector tests) {
        tests.add("resources/effect_names_are_translated", ResourceTests::effectNamesAreTranslated);
        tests.add("resources/effect_icons_exist", ResourceTests::effectIconsExist);
        tests.add("resources/post_effects_have_expected_matrix", ResourceTests::postEffectsHaveExpectedMatrix);
    }

    private static InputStream open(String path) {
        return Services.class.getClassLoader().getResourceAsStream(path);
    }

    private static JsonObject readJson(GameTestHelper helper, String path) {
        try (InputStream stream = open(path)) {
            helper.assertTrue(stream != null, "resource " + path + " is missing");
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            helper.fail("resource " + path + " cannot be read: " + e.getMessage());
            return null;
        }
    }

    /** All shipped languages: the json files next to en_us.json (in a directory or a jar). */
    private static List<String> shippedLanguages(GameTestHelper helper) {
        URL english = Services.class.getClassLoader().getResource(LANG_DIR + "en_us.json");
        helper.assertTrue(english != null, "resource " + LANG_DIR + "en_us.json is missing");
        try {
            URI uri = english.toURI();
            try {
                return listLanguages(Path.of(uri).getParent());
            } catch (FileSystemNotFoundException e) {
                // resources in a jar that is not opened as file system yet
                FileSystem jar;
                try {
                    jar = FileSystems.newFileSystem(uri, Map.of());
                } catch (FileSystemAlreadyExistsException opened) {
                    // opened by someone else in the meantime: use it, but do not close it
                    return listLanguages(FileSystems.getFileSystem(uri).provider().getPath(uri).getParent());
                }
                try (jar) {
                    return listLanguages(jar.provider().getPath(uri).getParent());
                }
            }
        } catch (URISyntaxException | IOException | RuntimeException e) {
            helper.fail("cannot list the language files in " + english + ": " + e);
            return List.of();
        }
    }

    private static List<String> listLanguages(Path dir) throws IOException {
        try (Stream<Path> files = Files.list(dir)) {
            return files.map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(".json"))
                    .map(name -> name.substring(0, name.length() - ".json".length()))
                    .sorted().toList();
        }
    }

    /** Every shipped language translates all effect names, the English names are the documented ones. */
    public static void effectNamesAreTranslated(GameTestHelper helper) {
        List<String> languages = shippedLanguages(helper);
        helper.assertTrue(languages.containsAll(REQUIRED_LANGUAGES), "language files " + REQUIRED_LANGUAGES + " not found, found only " + languages);
        for (String language : languages) {
            JsonObject lang = readJson(helper, LANG_DIR + language + ".json");
            for (ExpectedEffect effect : ExpectedEffect.values()) {
                String key = effect.translationKey();
                helper.assertValueEqual(effect.holder().value().getDescriptionId(), key, "translation key of " + effect.id());
                helper.assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(), language + " does not translate " + key);
                if (language.equals("en_us")) {
                    helper.assertValueEqual(lang.get(key).getAsString(), effect.englishName, "English name of " + effect.id());
                }
            }
        }
        helper.succeed();
    }

    /** Every effect has a visible icon with the size of the vanilla effect icons. */
    public static void effectIconsExist(GameTestHelper helper) {
        for (ExpectedEffect effect : ExpectedEffect.values()) {
            String path = "assets/colorblindness/textures/mob_effect/" + effect.path() + ".png";
            try (InputStream stream = open(path)) {
                helper.assertTrue(stream != null, "icon " + path + " is missing");
                BufferedImage image = ImageIO.read(stream);
                helper.assertValueEqual(image.getWidth() + "x" + image.getHeight(), "18x18", "size of " + path);
                boolean visible = false;
                for (int argb : image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth())) {
                    visible |= argb >>> 24 != 0;
                }
                helper.assertTrue(visible, "icon " + path + " is completely transparent");
            } catch (IOException e) {
                helper.fail("icon " + path + " cannot be read: " + e.getMessage());
            }
        }
        helper.succeed();
    }

    /**
     * Every effect has a post effect with its documented color matrix and an existing shader. The rows add up to 1, so
     * the brightness of white and gray does not change.
     */
    public static void postEffectsHaveExpectedMatrix(GameTestHelper helper) {
        for (ExpectedEffect effect : ExpectedEffect.values()) {
            JsonObject pass = readJson(helper, "assets/colorblindness/post_effect/" + effect.path() + ".json")
                    .getAsJsonArray("passes").get(0).getAsJsonObject();
            helper.assertValueEqual(pass.get("fragment_shader").getAsString(), "colorblindness:core/colorblindness_color_shift", "shader of " + effect.id());
            JsonArray uniforms = pass.getAsJsonObject("uniforms").getAsJsonArray("ColorblindnessColorShiftConfig");
            helper.assertValueEqual(uniforms.size(), MATRIX_ROWS.size(), "number of matrix rows of " + effect.id());
            for (int row = 0; row < uniforms.size(); row++) {
                JsonObject uniform = uniforms.get(row).getAsJsonObject();
                // the shader reads the values by position, so the order is important
                helper.assertValueEqual(uniform.get("name").getAsString(), MATRIX_ROWS.get(row), "matrix row " + row + " of " + effect.id());
                List<Double> values = uniform.getAsJsonArray("value").asList().stream().map(JsonElement::getAsDouble).toList();
                helper.assertValueEqual(values, List.of(effect.matrix(row, 0), effect.matrix(row, 1), effect.matrix(row, 2)), MATRIX_ROWS.get(row) + " of " + effect.id());
                double sum = values.stream().mapToDouble(Double::doubleValue).sum();
                helper.assertTrue(Math.abs(sum - 1) < 0.0015, MATRIX_ROWS.get(row) + " of " + effect.id() + " adds up to " + sum);
            }
        }
        try (InputStream stream = open("assets/colorblindness/shaders/core/colorblindness_color_shift.fsh")) {
            helper.assertTrue(stream != null && stream.read() != -1, "shader is missing or empty");
        } catch (IOException e) {
            helper.fail("shader cannot be read: " + e.getMessage());
        }
        helper.succeed();
    }

}
