# 26.4 audit repair checkpoint

The first batch addresses the false-pass evidence checks, weighted selector allocation, export settlement and publication, expiry failures, persisted tile-size validation, and several GUI and test-producer defects.

The candidate at `1b45338e7a73dd63892a065b662c8b611d78da4f` passed the Java test task, both loader builds, the three dedicated-server configurations, cross-loader preset export, parity checks, and both client playtests. The client playtests used the shared automation that existed before the evidence-validator repairs.

Downloaded height files for Fabric and NeoForge match the exact `dbf1233520ba8b52cffdfd1308ae066b8b586157` baseline byte for byte. The strict comparator reported 2,502 matching checks per loader at seed 20261013. The isolated selector probe matched 1,001,000 legacy selections and completed the tiny-weight case under 24 MiB.

A historical client playtest captured its last tooltip and last page from the same frame. The follow-up changes the capture sequence and pins the updated shared validator to an immutable revision. Its own runtime evidence belongs to the follow-up run.

[26.4 candidate build](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48945485110) · [26.4 candidate client playtests](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48945485029) · [Exact baseline build](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48710454158)

Open release checks include pending-tile deduplication and the JVM-wide generation budget, river lifecycle stress, fault-injected preset rollback, legacy save migration, optional mods, and full performance and visual evidence. The fixed-seed height evidence covers sampled terrain from fresh worlds.
