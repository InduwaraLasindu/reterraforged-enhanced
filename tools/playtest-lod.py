#!/usr/bin/env python3
"""Install one pinned LOD test stack from the publishers' Modrinth releases."""

import hashlib
import json
from pathlib import Path
import re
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
        config = mods.parent / "config"
        config.mkdir(exist_ok=True)
        (config / "voxyseedgen.json").write_text(
            json.dumps({"fillRadius": 64, "threads": 2, "extendedDistance": False, "realChunks": False,
                        "debug": True}) + "\n",
            encoding="utf-8",
        )


if __name__ == "__main__":
    profile, game, loader, target, report = sys.argv[1:]
    try:
        install(profile, game, loader, Path(target), Path(report))
    except (OSError, ValueError, KeyError, StopIteration) as exc:
        sys.exit(f"LOD setup failed: {exc}")
