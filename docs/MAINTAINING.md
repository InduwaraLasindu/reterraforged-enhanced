# Maintaining the fork

## Minecraft branches

Prioritize the current 26.x release and 1.21.11. Maintain the established 26.x branches where the required loaders and
dependencies are available. A 1.21.1 backport is best effort. Keep other 1.21.x branches as historical references.

A feature can be part of the same Enhanced release across multiple Minecraft versions. Build a separate Fabric or
NeoForge JAR for each supported Minecraft and loader combination. Share algorithms and tests where practical. Adapt
registries, rendering, mixins and the Minecraft-facing integration in the target branch. Publish compatibility
results per version, even when the feature has the same name and settings throughout the release.

## When From the Ashes updates

A GitHub fork has its own branches. Upstream pushes do not update Enhanced automatically. The `origin` remote is
Enhanced, and `upstream` is From the Ashes. A new clone usually starts with only `origin`. Run
`git remote add upstream https://github.com/Vladeezyy/reterraforged.git` if `git remote -v` does not list it.
Fetch both remotes so you can see their latest commits.

```bash
git fetch origin
git fetch upstream --tags
git log --left-right --cherry-mark --oneline origin/mc/1.21.11...upstream/mc/1.21.11
git diff --stat origin/mc/1.21.11...upstream/mc/1.21.11
git switch -c enhanced/upstream-fix origin/mc/1.21.11
git cherry-pick -x <upstream-fix-sha>
```

Use the matching upstream branch for each Minecraft target. From the Ashes uses `main` for 1.21.1. The example uses
1.21.11. For a new game line without a matching upstream branch, inspect the nearest inherited port and the official
Minecraft and loader migration notes.

| What changed upstream | What to do in Enhanced |
| --- | --- |
| A small bug fix or optimization | Bring over the specific commit with `cherry-pick -x`. Review the surrounding code and verify the fix on the affected target. |
| A feature Enhanced already implements differently | Compare the two approaches, reproduce their behavior and choose the one with the best measurable result. Record and credit the upstream approach if implemented or adapted. |
| A set of related changes whose history is useful | Merge the matching upstream branch into a temporary integration branch. Review the full diff for dependencies, generated resources and world compatibility before merging into Enhanced. |
| A change to terrain, biomes or placements | Test it against the same seed and preset. If existing worlds would gain seams, retain the previous behavior for saved presets and add the new behavior through an opt-in or generation version. |
| A conflict during an update | Read the base, the Enhanced change and the upstream change. Resolve the behavior on the temporary branch, then run regression checks. Use `git cherry-pick --abort` if the integration needs redesign. |

Use a PR with the upstream source SHA and the reason for taking or adapting the change. Leave the base and published
history available. Avoid rewriting shared branches, mixing game branches directly, or using a conflict resolution
that discards one side without checking its behavior.

## Before calling a feature ready

1. Read the original implementation and open the relevant roadmap card. Identify the smallest change that preserves
   existing presets or gates a visible change behind an explicit option.
2. Check the impacted Minecraft and loader variants. Verify generated world output, both loaders where available,
   and the relevant third-party combinations in the [compatibility checklist](COMPATIBILITY.md).
3. Compare server generation time and peak memory when code touches a hot path. Capture a fixed-seed example for
   visual changes and explain the difference in plain language.
4. Record the old and new methods, the benefit, disclosures, client and server tests, and known gaps in the
   [version change records](changes/README.md). List each release artifact against the tested game and loader.
