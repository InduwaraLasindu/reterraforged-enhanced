# 26.4 audit stability changes

- **Terrain evidence.** Comparisons now validate the entire sample grid and report failure through the process exit code. The CI report decodes its PNGs and checks recorded job stages, runtime versions and checkout provenance.
- **Region selector.** The old table allocated a slot for each quantized weight. The compact table keeps one node per input position and retains the old rounding and selection order. In the isolated probe, the billion-slot case went from an out-of-memory failure to two stored entries.
- **Preset and world metadata.** New preset archives are staged before publish. The previous create-world pack stays in place until the replacement reload succeeds. Invalid or unwritable tile size metadata stops startup so an existing world cannot silently resume with a different tile size.
- **Concurrency and editor.** Background export failures settle the active request. Periodic cache expiry retries after recoverable errors. Copying or exporting a preset no longer marks the source preset as edited.
- **Evidence.** Both loaders produced the same sampled heights and biomes before and after. Runtime build and smoke results are recorded in the [audit checkpoint](../../audit/STATUS.md).
