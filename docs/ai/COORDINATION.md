# Dual-AI development coordination

Preparation snapshot: 15 December 2026. The existing AGENTS.md, roadmap, credits, compatibility and playtest documents remain authoritative. This is a proposed workflow, not evidence of implemented mod changes or live AI integration.

## Responsibilities
Claude Code implements scoped tasks using a temporary, third-party API package. Codex independently reviews actual diffs and evidence, with normal ChatGPT and human review as manual backups. The project owner approves publication and visual quality. GitHub Actions and actual Minecraft test artifacts provide evidence. No automatic merging or publishing.

## Current source branches
- Custom trees: enhanced/tree-gallery-26.4 (draft PR #30, based on #28); enhanced/custom-trees-1.21.11 (#27), enhanced/custom-trees-26.3 (#29), enhanced/custom-trees-1.21.1 (#26).
- Compatibility: enhanced/compatibility-batch-02-26.4 (#24), enhanced/compatibility-batch-02-1.21.11 (#25), enhanced/seedgen-26.3 (#23).
- Terrain and stability: fix/audit-selector-fast-path-26.4 (#18), other draft fixes #11–17; inspect branch ancestry and do not combine independent branches blindly.
- Playtest: enhanced/lod-seedgen-playtests; existing build and playtest workflows. Main snapshot f724ac574c2d192dbb3cfb601f20b083ba9f0f91.

## Initial budget (estimated raw tokens, seller accounting unverified)
Audit 1M; trees 2M; terrain 1.5M; compatibility 1.5M; performance 1M; test infrastructure 1.5M; handover 0.5M; fallback review reserve 1M. Total 10M. Budget boundaries are soft estimates, not provider-enforced limits. Confirm actual seller balance and expiry; stop on missing usage or uncertainty.

## Review protocol
1. Create isolated task branch from the correct current source branch and record its exact base SHA.
2. Implement one bounded change. Record actual changed files, risk, and test plan. Preserve original tree-library shapes; adjust placement/density without redesign. Require human visual review and 20 real 4K captures for major tree changes.
3. Independent code review: APPROVE (code level only), REVISE, or ESCALATE. Maximum three implementation iterations by default.
4. Review gates: compile and test affected loaders; compare same seeds (reference 20261013), fixed cameras and actual logs. Distant Horizons and Voxy separately, each with its own SeedGen. Record missing compatible dependencies as untested. Maintain save/preset compatibility, with 26.3-to-26.4 migration explicitly unverified.
5. Never interpret successful build or AI approval as a release pass. Owner approves publication, merges and visual results.

## Codex limit fallback
On rate limit, defer high-risk tasks unless the owner explicitly approves isolated draft work. Continue low-risk tasks with a separate Claude review session, using only the fallback reserve. Export actual diff/base SHA/task/logs to normal ChatGPT for manual review. Import specific feedback, re-review on reset, and preserve all unresolved items in the handover. Do not automate consumer ChatGPT, bypass quotas, or incur separate API charges by default.

## Security
Unverified seller: verify HTTPS endpoint, model and authorization format before use. Never store keys in this repository. Use a dedicated isolated environment, limited file tools, separate Codex authentication, no GitHub tokens exposed to Claude. Review code before executing builds or publishing. Keep existing attribution and license texts and accurately disclose any actual Claude contributions.

The Windows coordinator is supplied separately as a downloadable preparation package. This branch contains coordination documentation only. No Claude activation or token use occurred during preparation.
