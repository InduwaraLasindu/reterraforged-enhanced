# Contributing to ReTerraForged Enhanced

Thanks for helping! Bug reports, translations and fixes are all welcome.

## Reporting bugs and ideas

Use the [Enhanced issue forms](https://github.com/InduwaraLasindu/reterraforged-enhanced/issues/new/choose) for bugs,
compatibility reports and feature requests. Include Minecraft, loader and mod versions, the preset and settings you
changed, and the relevant log or crash report. If you reproduced the same behavior on From the Ashes, include its
version in the report.

## How the repository is laid out

- Prioritize the latest Minecraft 26.x and 1.21.11. The [roadmap](../docs/roadmap/README.md) links the maintained
  branches and build checks. Backport to 1.21.1 when practical.
- Use the [compatibility checklist](../docs/COMPATIBILITY.md) and document meaningful changes in the
  [change records](../docs/changes/README.md). Include the source and credit for inherited changes.
- `common/` holds the code shared by both loaders; `neoforge/` and `fabric/` the loader-specific parts.
- Preserve terrain and biomes for saved presets. Gate intentional generation changes with a setting or the world's
  `generationVersion`. Handle serialized preset migrations through `settingsVersion` and `PresetMigration`.
- The [development guide](../docs/DEVELOPMENT.md) explains the baseline, world-generation flow and test tools.

## Building

Use JDK 21 on `main`. The inherited 26.x ports use JDK 25.

```
./gradlew build
```

The jars end up in `neoforge/build/libs` and `fabric/build/libs`.

## Testing

The tests run the built jars on real servers and dev clients (Git Bash on Windows works):

- `bash tools/servertest.sh neoforge fabric` runs the server self test, checks structures and compares the loaders.
  Use `LEGACY=0.0.37` for the initial From the Ashes compatibility check.
- `tools/clienttest.sh neoforge gui` — a new world made through the screens with mouse clicks.
- `tools/stresstest.sh neoforge effects` / `curves` — whether every setting of the preset screen changes the world.

## Translations

The mod has 11 languages (`common/src/main/resources/assets/reterraforged/lang`). A new text needs all of them,
with the terms of Minecraft's own translation for that language. Fixes to existing translations are very welcome.

## Pull requests

Keep a pull request to one change, describe what you checked (the template lists it), and write commit messages that
say what changed and why.

## License

ReTerraForged is LGPL-3.0-only. By contributing you agree that your contribution is released under the same license.
Code taken from the original projects keeps its license notice (`licenses/`).
