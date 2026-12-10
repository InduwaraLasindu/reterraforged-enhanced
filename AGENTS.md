# ReTerraForged Enhanced development

- Prioritize the latest Minecraft 26.x release and Minecraft 1.21.11. Maintain the supported 26.x targets and consider
  1.21.1 a best-effort backport when time and dependencies permit. Pause routine work on the other 1.21.x lines.
- Give performance, mod compatibility, visual quality and customization equal attention when deciding whether a change
  is ready. Use the [roadmap](docs/roadmap/README.md) to implement improvements one at a time or in related batches.
- Read the relevant original source and version history before replacing inherited behavior. Keep code attribution,
  license texts and the public README's ChatGPT 6.2 Sol disclosure. Credit any additional borrowed work and document its
  source and permissions. Follow community rules for all project interactions.
- Keep features portable through shared behavior and per-version loader adapters. Test terrain continuity and both
  loaders on each affected target. Run the [compatibility checklist](docs/COMPATIBILITY.md) for every release candidate.
  Track tested combinations, limitations and mods waiting for a matching release.
- Run [automated playtests](docs/PLAYTEST.md) for major terrain, biome, structure and preset changes. Record the
  run link and keep fixed-seed reference screenshots for visual changes.
- Add a [change record](docs/changes/README.md) for each release or meaningful batch with the old behavior or method,
  new behavior or method, benefit, impact on saves, version scope and verification.
- Fetch From the Ashes from the `upstream` remote. Review new commits and choose compatible fixes deliberately. See
  [the upstream workflow](docs/MAINTAINING.md) for merging, cherry-picking and maintaining branch history.
