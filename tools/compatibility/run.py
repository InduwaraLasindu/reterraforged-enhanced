#!/usr/bin/env python3
"""Plan exact-version compatibility jobs, install their mod files and check world evidence."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
import urllib.parse
import urllib.request

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
sys.path.insert(0, str(ROOT / "tools"))
from terrain_evidence import HEIGHTS, read_pair

GAME = re.search(r"^minecraft_version=(\S+)", (ROOT / "gradle.properties").read_text(), re.M)[1]
LOADERS = ("fabric", "neoforge")
FABRIC_API = "P7dR8mSH"
PROVIDER_PROBE_BIOMES = ("minecraft:warped_forest", "minecraft:crimson_forest")
ECOLOGICS_ENTITIES = ("ecologics:coconut_crab", "ecologics:penguin", "ecologics:squirrel")
STRUCTURE_TARGETS = {
    "dungeons-and-taverns": "nova_structures:firewatch_tower_forest",
    "moogs-voyager-structures": "mvs:windmill",
    "structory": "structory:ruin_grassy",
    "towns-and-towers": "towns_and_towers:village_meadow",
    "trek": "trek:overworld/common/cooking_pork",
}


def json_file(path):
    return json.loads(path.read_text(encoding="utf-8"))


def plan(batch):
    data = json_file(HERE / f"{batch}.json")
    pins = json_file(HERE / f"{batch}-versions.json")[GAME]
    projects = {project["id"]: project for project in data["projects"]}
    cases = [
        {"id": slug, "projects": [slug]}
        for slug, project in projects.items() if project.get("standalone", True)
    ] + data["combinations"]
    matrix = []
    for case in cases:
        for loader in LOADERS:
            slugs = case["projects"]
            missing = [slug for slug in slugs if slug not in pins[loader]]
            if missing:
                print(f"{GAME} {loader} {case['id']}: no listed candidate for {', '.join(missing)}", file=sys.stderr)
                continue
            matrix.append({
                "name": case["id"], "loader": loader,
                "versions": {slug: pins[loader][slug] for slug in slugs},
                "biomes": [projects[slug]["namespace"] for slug in slugs if projects[slug]["check"] == "biomes"],
                "structures": [STRUCTURE_TARGETS[slug] for slug in slugs if projects[slug]["check"] == "structures"],
                "generated_structures": [
                    STRUCTURE_TARGETS[slug] for slug in slugs if projects[slug]["check"] == "built_structure"
                ],
                "biome_fixture": case.get("biome_fixture"),
            })
    return {"include": matrix}


def fetch(path):
    request = urllib.request.Request("https://api.modrinth.com/v2/" + path,
                                    headers={"User-Agent": "ReTerraForged-Enhanced/compatibility (GitHub CI)"})
    with urllib.request.urlopen(request, timeout=30) as response:
        return json.load(response)


def require_matching(version, loader):
    if GAME not in version["game_versions"] or loader not in version["loaders"]:
        raise ValueError(f"{version['id']} does not target Minecraft {GAME} {loader}")


def resolve(ids, loader):
    by_project = {}
    pending = []
    unpinned = set()
    versions = {}

    def exact(version_id):
        if version_id not in versions:
            versions[version_id] = fetch(f"version/{version_id}")
        return versions[version_id]

    def add(version):
        require_matching(version, loader)
        project = version["project_id"]
        if project in by_project:
            if by_project[project]["id"] != version["id"]:
                raise ValueError(f"Conflicting versions for project {project}")
            return
        by_project[project] = version
        pending.append(version)

    for version_id in ids:
        add(exact(version_id))
    filters = urllib.parse.urlencode({"game_versions": json.dumps([GAME]), "loaders": json.dumps([loader])})
    while pending or unpinned:
        # Resolve all explicit dependencies before guessing an unpinned version.
        # Multiple roots can require the same library through different paths.
        while pending:
            version = pending.pop()
            for dependency in version["dependencies"]:
                if dependency["dependency_type"] != "required":
                    continue
                project = dependency["project_id"]
                version_id = dependency["version_id"]
                if version_id:
                    required = exact(version_id)
                    if project and project != required["project_id"]:
                        raise ValueError(f"{version['id']} has inconsistent dependency metadata for {version_id}")
                    project = required["project_id"]
                    if project == FABRIC_API and loader == "fabric":
                        api = os.environ.get("FABRIC_API") or fabric_api_version()
                        if required["version_number"] != api:
                            raise ValueError(f"{version['id']} pins Fabric API {required['version_number']}; "
                                             f"the server fixture uses {api}")
                    else:
                        add(required)
                elif project == FABRIC_API and loader == "fabric":
                    continue  # The server launcher installs its configured Fabric API.
                elif project:
                    unpinned.add(project)
                else:
                    raise ValueError(f"Unresolved dependency in {version['id']}: {dependency}")
        unpinned.difference_update(by_project)
        if unpinned:
            project = min(unpinned)
            unpinned.remove(project)
            candidates = fetch(f"project/{project}/version?{filters}")
            if not candidates:
                raise ValueError(f"No required dependency for {project} on {GAME} {loader}")
            add(max(candidates, key=lambda v: (v["version_type"] == "release", v["date_published"], v["id"])))
    by_version = {version["id"]: version for version in by_project.values()}
    for version in by_project.values():
        for dependency in version["dependencies"]:
            if dependency["dependency_type"] != "incompatible":
                continue
            version_id = dependency["version_id"]
            conflict = by_version.get(version_id) if version_id else by_project.get(dependency["project_id"])
            if conflict:
                raise ValueError(f"{version['id']} declares a conflict with {conflict['id']}")
    return sorted(by_project.values(), key=lambda version: version["project_id"])


def fabric_api_version():
    properties = (ROOT / "gradle.properties").read_text(encoding="utf-8")
    for key in ("fabric_api_test_version", "fabric_api_version"):
        match = re.search(rf"^{key}=(\S+)", properties, re.M)
        if match:
            return match[1]
    raise ValueError("The compatibility fixture has no configured Fabric API")


def download(version, directory):
    files = version["files"]
    file = next((item for item in files if item["primary"]), files[0])
    name = file["filename"]
    url = urllib.parse.urlsplit(file["url"])
    if url.scheme != "https" or url.hostname != "cdn.modrinth.com":
        raise ValueError(f"Unexpected host for {version['id']}: {url.hostname}")
    if Path(name).name != name or "\\" in name or not name.endswith(".jar") or name.startswith("reterraforged-"):
        raise ValueError(f"Unexpected mod filename: {name}")
    digest = hashlib.sha512()
    target = directory / name
    if target.exists():
        raise ValueError(f"Duplicate mod filename: {name}")
    with urllib.request.urlopen(file["url"], timeout=90) as response, target.open("wb") as output:
        for chunk in iter(lambda: response.read(65536), b""):
            digest.update(chunk)
            output.write(chunk)
    if digest.hexdigest() != file["hashes"]["sha512"]:
        raise ValueError(f"Checksum mismatch for {name}")
    record = {key: version[key] for key in ("id", "project_id", "version_number")}
    return record | {"filename": name, "sha512": digest.hexdigest()}


def install(case, directory):
    directory.mkdir(parents=True, exist_ok=True)
    versions = resolve(case["versions"].values(), case["loader"])
    with tempfile.TemporaryDirectory(prefix="rtf-mods-") as scratch:
        staged = Path(scratch)
        records = [download(version, staged) for version in versions]
        names = [record["filename"] for record in records]
        installed = directory / ".extramods"
        if installed.exists():
            for name in installed.read_text().splitlines():
                if Path(name).name == name and name.endswith(".jar"):
                    (directory / name).unlink(missing_ok=True)
        for name in names:
            shutil.move(staged / name, directory / name)
        installed.write_text("".join(f"{name}\n" for name in names))
        (directory.parent / "compatibility-mods.json").write_text(json.dumps(records, indent=2) + "\n")


def verify(case, run):
    server = run / f"server-{case['loader']}"
    heights = run / f"heights-{case['loader']}.txt"
    restart = (server / "compatibility-restart.log").read_text(encoding="utf-8")
    exit_code = server / "compatibility-restart.log.exit"
    if ("Done (" not in restart or "Saving worlds" not in restart or
            not exit_code.is_file() or exit_code.read_text().strip() != "0"):
        raise ValueError("The generated world did not reopen and save cleanly")
    before, after = read_pair(heights, server / "rtf-heights-reopened.txt", HEIGHTS, set(HEIGHTS))
    for kind, expected in before.items():
        for point, value in expected.items():
            if value != after[kind][point]:
                raise ValueError(f"{kind} at {point} changed after reopening: {value} -> {after[kind][point]}")
    if case.get("biome_fixture") == "provider-rules":
        biome_ids = [biome for _, biome in before["base"].values()]
        for biome in PROVIDER_PROBE_BIOMES:
            count = biome_ids.count(biome)
            if not count:
                raise ValueError(f"No generated Overworld samples of provider fixture biome {biome}")
            print(f"{biome}: {count} Overworld samples")
    console = (server / "console.log").read_text()
    if case["biomes"]:
        sample = (server / "rtf-biomemods-rtf.txt").read_text()
        for namespace in case["biomes"]:
            if not re.search(rf"^{re.escape(namespace)}:\S+\s+[1-9]\d*\s", sample, re.M):
                raise ValueError(f"No sampled surface biome from {namespace}")
    for entity in entity_checks(case):
        if f"[RTF entity] {entity} ready" not in console:
            raise ValueError(f"Could not spawn {entity} with health attributes")
    for structure in case["structures"]:
        if not re.search(rf"The nearest {re.escape(structure)} is at \[", console):
            raise ValueError(f"No naturally located structure for {structure}")
    for structure in case.get("generated_structures", ()):
        if not re.search(rf"\[RTF structure probe\] PASS {re.escape(structure)} at .* with [1-9][0-9]* pieces", console):
            raise ValueError(f"No generated structure pieces for {structure}")
    print(f"{GAME} {case['loader']} {case['name']}: terrain and reopen checks passed")


def entity_checks(case):
    if GAME == "26.4" and case["loader"] == "neoforge" and "ecologics" in case.get("versions", {}):
        return ECOLOGICS_ENTITIES
    return ()


def run_case(case, jar):
    loader = case["loader"]
    run = ROOT / "run"
    casefile = (run / "compatibility-case.json").resolve()
    run.mkdir(exist_ok=True)
    casefile.write_text(json.dumps(case) + "\n")
    env = os.environ | {
        "MOD_JAR": str(Path(jar).resolve()) if jar else "",
        "COMPATIBILITY_CASE": str(casefile),
        "COMPATIBILITY_BIOMES": "1" if case["biomes"] else "",
        "COMPATIBILITY_BIOME_RULES": "1" if case.get("biome_fixture") == "provider-rules" else "",
        "COMPATIBILITY_ENTITIES": " ".join(entity_checks(case)),
        "LOCATE": " ".join(case["structures"]),
        "COMPATIBILITY_STRUCTURES": " ".join(case.get("generated_structures", ())),
        "SKIP_SELFTEST": "1",
        "SKIP_STRUCTURES": "1",
    }
    subprocess.run(["bash", "tools/servertest.sh", loader], cwd=ROOT, env=env, check=True)
    verify(case, run)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(dest="action", required=True)
    sub.add_parser("plan").add_argument("--batch", default="batch-01")
    run = sub.add_parser("run")
    run.add_argument("case", help="JSON object from the test matrix")
    run.add_argument("--jar", help="Use a supplied RTF test JAR instead of the built JAR")
    install_cmd = sub.add_parser("install")
    install_cmd.add_argument("case", type=Path)
    install_cmd.add_argument("directory", type=Path)
    args = parser.parse_args()
    if args.action == "plan":
        print(json.dumps(plan(args.batch), separators=(",", ":")))
    elif args.action == "run":
        run_case(json.loads(args.case), args.jar)
    else:
        install(json_file(args.case), args.directory)


if __name__ == "__main__":
    main()
