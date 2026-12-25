# AGENTS.md

Instructions for AI coding agents working on this repository.

## About the mod

Color Blindness adds one potion effect for each color blindness variant (8 effects). A player with such an effect sees
the whole game (world and GUI) with changed colors. The effects have no other influence on the game, and the mod adds
no items or potions; other mods use the effects.
The complete feature catalog and the matching tests are in [TESTING.md](TESTING.md).

## Project structure

- `common/` - effects, rendering (`client/EffectRendererHelper`), resources (post effects, shader, icons, lang).
  `common/src/gametest/` contains all game tests (vanilla API only).
- `fabric/`, `forge/`, `neoforge/` - loader specific code only: registration, render hook, reload listener.
  `<loader>/src/gametest/` is a thin adapter that registers the common tests. Never put test logic there.
- `buildSrc/` - shared Gradle logic (`multiloader-common.gradle`, `multiloader-loader.gradle`, incl. the gametest
  source set wiring).
- `scripts/` - harmless log lines of the server start test (`server-starttest.allowlist`). The script is shared and
  lives in cech12/MinecraftModActions.

## Build and test

```bash
./gradlew build                              # all loaders, release jars in <loader>/build/libs
./gradlew runGameTestServer                  # server game tests of all loaders
./gradlew runClientGameTest                  # client game tests of all loaders (opens game windows)
./gradlew :fabric:runClientGameTest          # one loader (also :forge:, :neoforge:)
```

The tasks fail if a test fails. CI (`.github/workflows/cicd-workflow.yml`) runs all of them and the server start test
for every loader on every pull request.

## Conventions

- All versions live in `gradle.properties`. Every new field must also be added to the `expandProps` map in
  `buildSrc/src/main/groovy/multiloader-common.gradle`.
- One branch per Minecraft version, the newest is `26.x`.
- `CHANGELOG.md` follows Keep a Changelog, version scheme `<MC version>-<mod version>` (e.g. `1.21.11-4.5.0.3`).
- Every new feature or bugfix gets a game test (bugfixes as regression test that names the issue), and the feature
  table in `TESTING.md` is updated. Check that the new test fails when the feature is broken.
- Each server test needs a test instance json in `common/src/gametest/resources/data/colorblindness/test_instance/`.

## Do not

- Push directly to version branches (`26.x`, `1.21.1`, ...). Use a feature branch and a pull request.
- Create tags or releases, touch the publish jobs of the CI or any secrets.
- Change mod behavior in a test-only PR. If a test reveals a bug, disable the test with a reason
  (see "Disabled tests" in TESTING.md) and open an issue.
