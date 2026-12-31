#!/usr/bin/env python3
"""Install one pinned LOD test stack from the publishers' Modrinth releases."""

import hashlib
import json
from pathlib import Path
import re
import sqlite3
import sys
from urllib.request import Request, urlopen

from playtest_profiles import release_ids


def fetch(url):
    return urlopen(Request(url, headers={"User-Agent": "ReTerraForged-Enhanced-CI/1.0"}), timeout=60)


def install(profile, game, loader, mods, evidence):
    selected = release_ids(profile, game, loader)
    mods.mkdir(parents=True, exist_ok=True)
    if any(mods.glob("*.jar")):
        raise ValueError("The client mods folder must be empty before an isolated SeedGen run.")
    config = mods.parent / "config"
    config.mkdir(exist_ok=True)
    settings = config / ("voxyseedgen.json" if profile == "voxy-seedgen" else "DistantHorizons.toml")
    if settings.exists():
        raise ValueError(f"Use a fresh checkout without an existing {settings.name}.")
    manifest = mods / ".playtest-lod-mods"
    records = []
    for version_id in selected:
        with fetch(f"https://api.modrinth.com/v2/version/{version_id}") as response:
            version = json.load(response)
        if game not in version["game_versions"] or loader not in version["loaders"]:
            raise ValueError(f"{version_id} has no matching {game} / {loader} release.")
        jar = next(file for file in version["files"] if file["primary"])
        filename = jar["filename"]
        if not re.fullmatch(r"[A-Za-z0-9_.+() -]+\.jar", filename) or not jar["url"].startswith("https://cdn.modrinth.com/"):
            raise ValueError(f"Unexpected install metadata for {version_id}.")
        with fetch(jar["url"]) as response:
            data = response.read()
        sha512 = hashlib.sha512(data).hexdigest()
        if sha512 != jar["hashes"]["sha512"]:
            raise ValueError(f"Download checksum mismatch for {filename}.")
        target = mods / filename
        if target.exists():
            raise ValueError(f"{filename} is already installed. Use a disposable checkout.")
        with manifest.open("a", encoding="utf-8") as stream:
            stream.write(filename + "\n")
        target.write_bytes(data)
        records.append({"file": filename, "version": version["version_number"], "id": version_id, "sha512": sha512})
        print(f"Installed {filename} ({version_id})", flush=True)
    evidence.write_text(json.dumps(records, indent=2) + "\n", encoding="utf-8")

    if profile == "voxy-seedgen":
        # Fill beyond the 16-chunk vanilla view without competing with the renderer for all CI cores.
        settings.write_text(
            json.dumps({"fillRadius": 64, "threads": 2, "extendedDistance": False, "realChunks": False,
                        "debug": True}) + "\n",
            encoding="utf-8",
        )
    else:
        # A fresh fixture only. Bound the LOD radius to the Voxy test radius.
        # Keep the normal server health limit, even on CPU-only runners.
        settings.write_text(
            "[client.advanced.graphics.quality]\nlodChunkRenderDistanceRadius = 64\n",
            encoding="utf-8",
        )


def dh_storage(world):
    # Count persisted Overworld data without publishing anyone's world database.
    # Normal chunk uploads can also populate this table. This is diagnostic only.
    # The 26.3 client puts the Overworld in its own dimension directory.
    dimension = world / "dimensions" / "minecraft" / "overworld"
    database = (dimension if dimension.is_dir() else world) / "data" / "DistantHorizons.sqlite"
    if not database.is_file():
        return {"status": "no Overworld database"}
    try:
        db = sqlite3.connect(database.resolve().as_uri() + "?mode=ro", uri=True, timeout=2)
        try:
            rows = db.execute("SELECT DetailLevel, COUNT(*) FROM FullData WHERE length(Data) > 0 "
                              "GROUP BY DetailLevel ORDER BY DetailLevel").fetchall()
            return {"status": "read", "rows_by_detail": dict(rows)}
        finally:
            db.close()
    except sqlite3.Error as exc:
        return {"status": "unavailable", "reason": str(exc)}


if __name__ == "__main__":
    if sys.argv[1] == "dh-storage":
        print(json.dumps(dh_storage(Path(sys.argv[2])), indent=2))
        sys.exit(0)
    profile, game, loader, target, report = sys.argv[1:]
    try:
        install(profile, game, loader, Path(target), Path(report))
    except (OSError, ValueError, KeyError, StopIteration) as exc:
        sys.exit(f"LOD setup failed: {exc}")
