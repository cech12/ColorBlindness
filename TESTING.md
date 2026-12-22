# Testing

Color Blindness has three automated test levels. All run in CI for every loader (Fabric, Forge, NeoForge) on every pull
request and before publishing a release.

| Level | What it checks | Where it runs |
|---|---|---|
| **Server game tests** | Effects, platform code and resource files | Gradle (`runGameTestServer`), vanilla game test server |
| **Client game tests** | The colors that are really rendered, resource reload, translations and icons | Gradle (`runClientGameTest`), real game client |
| **Server start test** | The built release jar starts cleanly on a real dedicated server (regression [#6](https://github.com/cech12/ColorBlindness/issues/6)) | Docker, shared workflow of [cech12/MinecraftModActions](https://github.com/cech12/MinecraftModActions) |

## Running the tests locally

```bash
./gradlew runGameTestServer              # server game tests, all loaders
./gradlew runClientGameTest              # client game tests, all loaders
./gradlew :fabric:runClientGameTest      # one loader
./gradlew :fabric:runClientGameTest -PrunDisabledTests   # also the disabled client tests
```

The client game tests open a game window for each loader, which closes itself afterward. Do not click or type in it.
On a machine without display use a virtual one (`xvfb-run`, see the CI workflow).

JUnit reports are written to `<loader>/build/gametest-report.xml` and `<loader>/build/clientgametest-report.xml`, logs
to `<loader>/runs/gametest/logs/` and `<loader>/runs/clientgametest/logs/`.

## How the tests are organized

```
common/src/gametest/java/.../gametest/        test logic, only vanilla API (shared by all loaders)
  ColorBlindnessGameTests                     central list of all server test classes
  ExpectedEffect                              the documented effects with color and color matrix
  tests/*Tests                                the server tests, grouped by feature
  client/ColorBlindnessClientTests            the client tests
  client/ClientGameTestRunner                 runs the client tests, writes the report and closes the game
  client/ClientTestContext                    creates the test world, sets effects, reads rendered colors
common/src/gametest/resources/data/colorblindness/
  test_instance/**.json                       one json per server test
  structure/platform.nbt                      5x4x5 test area with a stone floor
<loader>/src/gametest/                        thin adapter: registers the server tests and starts the client tests
```

Only Fabric offers an API for client game tests. The small runner is used instead, so that the same tests run on every
loader. The client tests show stripes of known colors, take a screenshot and compare the colors with the ones that are
calculated from the matrices of `ExpectedEffect`. If a matrix is changed intentionally, change it there, too.

The test classes are never part of the release jars.

### Writing a new test

- Server test: add a method to a class in `tests/`, register it in its `register` method and add the test instance json
  (copy an existing one). `meta/every_test_function_has_an_instance` fails if you forget it.
- Client test: add it to one of the lists in `ColorBlindnessClientTests`.

## Features and tests

### Server game tests

| Feature | Test |
|---|---|
| Exactly the 8 documented effects are registered, the `Constants` supply them for other mods | `effect/all_effects_are_registered` |
| Documented effect color, neutral category | `effect/has_expected_color_and_category` |
| Color values outside 0 - 255 are limited | `effect/color_values_are_limited` |
| The effects do not influence the entity (attributes, health, effect tick) | `effect/has_no_influence_on_the_entity` |
| Command of the README, clearing the effect | `effect/can_be_given_and_cleared_by_command` |
| The effects end after their duration | `effect/expires` |
| Names in all shipped languages | `resources/effect_names_are_translated` |
| Icons exist, have the vanilla size and are visible | `resources/effect_icons_exist` |
| Post effects have the expected matrix, the brightness of white and gray is kept | `resources/post_effects_have_expected_matrix` |
| Platform services | `platform/name_matches_the_loader`, `platform/detects_loaded_mods`, `platform/detects_development_environment`, `platform/missing_service_is_reported` |
| Test setup | `meta/every_test_function_has_an_instance` |

### Client game tests

| Feature | Test |
|---|---|
| Every effect changes the colors as documented | `render/<effect>` (8 tests) |
| Colors are unchanged without effect, after removing it, in the title screen and after leaving the world | `render/unchanged_without_effect`, `render/unchanged_after_effect_is_removed`, `render/title_screen_is_unchanged`, `render/unchanged_after_leaving_the_world` |
| Achromatopsia replaces all other effects | `render/achromatopsia_replaces_all_other_effects` |
| Blindness replaces the weakness of the same color ([#31](https://github.com/cech12/ColorBlindness/issues/31)) | `render/blindness_replaces_weakness_of_the_same_color` |
| Effects of different colors are combined ([#31](https://github.com/cech12/ColorBlindness/issues/31)) | `render/different_colors_are_combined` |
| The world is changed, not only the GUI | `render/changes_the_world` |
| Reloading resources (F3+T) with active effects ([#34](https://github.com/cech12/ColorBlindness/issues/34)) | `reload/effects_still_work` |
| Rendering while the shaders are not loaded or loaded twice | `reload/unloaded_shaders_are_skipped`, `reload/repeated_reset_keeps_the_shaders` |
| Unloading the shaders while a frame is rendered | `reload/unloading_while_rendering_does_not_crash`, `reload/unloading_at_any_time_does_not_crash` (disabled) |
| Names and icons are loaded by the client | `resources/effect_names_are_shown_translated`, `resources/effect_icons_are_loaded` |
| Missing events are ignored (Forge, NeoForge) | `loader/missing_events_are_ignored` |

### Disabled tests

Tests that fail because of a known bug are listed with a reason in `ColorBlindnessClientTests.disabledTests()`. They are
reported as skipped. Remove the entry together with the bugfix.

| Test | Bug |
|---|---|
| `reload/unloading_at_any_time_does_not_crash` | A resource reload clears the list of active shaders in a background thread. If this happens at an unlucky moment while the list is iterated, a `NoSuchElementException` is thrown, but `EffectRendererHelper.renderColorBlindnessEffect` only catches the `ConcurrentModificationException`. The game crashes ("Render Frame"). Affects all loaders, rare in practice. |

## Not covered

Measured with JaCoCo (server and client game tests together), only this code is never executed:

- `EffectRendererHelper.createShaderGroup`: the `catch (JsonSyntaxException)`. Minecraft handles broken post effect files
  itself since they are loaded by the `ShaderManager`, so the exception cannot occur here anymore.
- `EffectRendererHelper.hasEffect`: `effectHolder == null`. The holders are set before a world can be joined.
- `ForgePlatformHelper` / `NeoForgePlatformHelper`: `isDevelopmentEnvironment()` in production, the tests always run in
  the development environment.

`MixinGameRenderer` (Fabric) is reported as not covered, because Mixin copies its code into `GameRenderer`. Every
test of a rendered effect fails on Fabric without it.
