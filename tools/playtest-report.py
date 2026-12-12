#!/usr/bin/env python3
"""Write the CI summary, machine-readable review data and a gallery of Minecraft captures."""

import csv
import hashlib
import html
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import warnings
from zipfile import BadZipFile, ZipFile

from PIL import Image

from terrain_evidence import HEIGHTS, read_samples


WORLD_SHOTS = (
    "preset-screen", "mountains", "desert", "river", "overview", "village",
    "spot_0_0", "spot_1024_0",
)
GUI_SHOTS = {"gui-game-tab", "gui-0-create-world", "gui-0-continent-scale", "gui-0-applied", "gui-world"}
CAPTURE_SIZE = (1600, 900)
SHA = re.compile(r"[0-9a-f]{40}")
CLIENT_FAILURE = re.compile(r"\[RTF clienttest\] (?:FAIL\b|failed\b|preset save FAIL|could not open world)")
SIGNALS = re.compile(
    r"\[RTF (?:selftest|heights|weather|clienttest)\].*(?:PASS|FAIL|height samples|chunks fully generated"
    r"|highest point|\bat -?\d|screenshots|no .+ found)|"
    r"Mixin apply.*failed|Failed to create backend|No Vulkan capable devices|"
    r"Received status code (?:429|502|503)|Caused by:|Error: Could not find|^HUNG:|^FAILURE:|^\* What went wrong:"
)


def read(path):
    return path.read_text(encoding="utf-8", errors="replace") if path.is_file() else ""


def sha256(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def inspect_png(path, root):
    if path.is_symlink():
        raise ValueError("symbolic link")
    if path.stat().st_size > 16 * 1024 * 1024:
        raise ValueError("file exceeds 16 MiB")
    with warnings.catch_warnings():
        warnings.simplefilter("error", Image.DecompressionBombWarning)
        # Pillow's verify checks the image chunks but stops before validating IEND's checksum.
        with path.open("rb") as stream:
            stream.seek(-12, os.SEEK_END)
            if stream.read() != b"\x00\x00\x00\x00IEND\xaeB\x60\x82":
                raise ValueError("missing PNG end marker")
        with Image.open(path, formats=["PNG"]) as image:
            if image.size != CAPTURE_SIZE:
                raise ValueError(f"expected {CAPTURE_SIZE}, got {image.size}")
            image.verify()
        with Image.open(path, formats=["PNG"]) as image:
            image.load()
            color = image.convert("RGBA").getextrema()
            if color[3] == (0, 0) or all(channel == (0, 0) for channel in color[:3]):
                raise ValueError("blank screenshot")
    return {
        "path": path.relative_to(root).as_posix(),
        "width": CAPTURE_SIZE[0],
        "height": CAPTURE_SIZE[1],
        "sha256": sha256(path),
    }


def check_fresh(path, run_start):
    if path.is_symlink() or run_start is None or path.stat().st_mtime < run_start:
        raise ValueError("the file predates the test run or is a symbolic link")


def revision_at(directory):
    result = subprocess.run(["git", "-C", str(directory), "rev-parse", "HEAD"],
                            capture_output=True, text=True, check=False)
    revision = result.stdout.strip()
    return revision if result.returncode == 0 and SHA.fullmatch(revision) else None


def read_stages(path, required, problems):
    stages = {}
    records = csv.reader(read(path).splitlines(), delimiter="\t")
    if next(records, None) != ["stage", "status", "seconds"]:
        problems.append("Missing or invalid stage results header.")
        return stages
    for row in records:
        try:
            name, status, seconds = row
            if name not in required or name in stages or not status.isdecimal() or not seconds.isdecimal():
                raise ValueError
            code = int(status)
            if code > 255:
                raise ValueError
            stages[name] = {"exit_code": code, "seconds": int(seconds)}
        except ValueError:
            problems.append(f"Invalid or duplicate stage record: {row!r}")
    if list(stages) != required:
        problems.append(f"Expected stages in order: {', '.join(required)}.")
    for name, result in stages.items():
        if result["exit_code"]:
            problems.append(f"{name} exited with code {result['exit_code']}.")
    return stages


def records(log, kind):
    marker = f"[RTF {kind}] "
    return [line.split(marker, 1)[1] for line in log.splitlines() if marker in line]


def make_report(source, root):
    values = dict(line.split("=", 1) for line in read(source / "gradle.properties").splitlines()
                  if "=" in line and not line.lstrip().startswith("#"))
    revision = revision_at(source)
    automation = revision_at(Path(__file__).resolve().parent)
    suite = os.environ.get("PLAYTEST_SUITE", "full")
    loader = os.environ.get("PLAYTEST_LOADER", "fabric")
    profile = os.environ.get("PLAYTEST_PROFILE", "standard")
    seed = os.environ.get("PLAYTEST_SEED", "20261013")
    scope = os.environ.get("PLAYTEST_SCOPE", "smoke")
    required_stages = ["build", "server", "world"] + (["gui"] if suite == "full" else [])
    problems = []
    if suite not in {"world", "full"} or loader not in {"fabric", "neoforge"} or profile not in {"standard", "distant-horizons"}:
        problems.append("Invalid playtest suite, loader or profile.")

    if scope not in {"smoke", "release"} or (scope == "release" and suite != "full"):
        problems.append("The release scope requires the full client and structure suite.")

    run_start = None
    try:
        started, source_sha, automation_sha, run_loader, run_suite, run_profile, run_seed, run_scope = read(root / "provenance.tsv").strip().split("\t")
        run_start = int(started)
        if run_start <= 0 or not revision or not automation or (source_sha, automation_sha) != (revision, automation):
            raise ValueError
        if (run_loader, run_suite, run_profile, run_seed, run_scope) != (loader, suite, profile, seed, scope):
            raise ValueError
    except ValueError:
        problems.append("Missing or inconsistent checkout, seed or profile provenance.")

    stages = read_stages(root / "stages.tsv", required_stages, problems)
    server_log = read(root / "logs/server-console.log")
    server = records(server_log, "selftest")
    passes = [int(match[1]) for line in server if (match := re.fullmatch(r"PASS all ([1-9][0-9]*)", line))]
    checks = [line.removeprefix("ok").strip() for line in server if re.match(r"ok\s+", line)]
    # The Java logger and dedicated-server command feedback can both print the terminal record.
    terminal = f"PASS all {len(checks)}"
    server_valid = (1 <= len(passes) <= 2 and passes == [len(checks)] * len(passes)
                    and server[-len(passes):] == [terminal] * len(passes)
                    and len(checks) == len(set(checks))
                    and any(line.startswith("overworld uses the ReTerraForged generator") for line in checks)
                    and any(line.startswith("the end island is there") for line in checks)
                    and not any(line.startswith(("FAIL", "exception")) for line in server))
    if not server_valid:
        problems.append("Dedicated-server checks are missing, incomplete or contradictory.")

    if scope == "release":
        structures = records(server_log, "structures")
        if not any(re.fullmatch(r"PASS: [1-9][0-9]* of [1-9][0-9]* structures found in [0-9]+ s", line)
                   for line in structures) or any(line.startswith("FAIL") for line in structures):
            problems.append("The release structure check did not pass.")

    terrain = root / "terrain" / f"heights-{loader}.txt"
    terrain_samples = 0
    try:
        check_fresh(terrain, run_start)
        observed_seed, rows = read_samples(terrain, HEIGHTS, {"base", "ground"})
        if observed_seed != int(seed):
            raise ValueError(f"expected seed {seed}, observed {observed_seed}")
        terrain_samples = sum(map(len, rows.values()))
    except (OSError, ValueError) as error:
        problems.append(f"Invalid dedicated-server terrain data: {error}")

    preset = root / "terrain" / "reterraforged-preset.zip"
    preset_hash = None
    try:
        check_fresh(preset, run_start)
        with ZipFile(preset) as archive:
            names = archive.namelist()
            if len(names) != len(set(names)) or not any(name.startswith("data/reterraforged/") for name in names):
                raise ValueError("missing ReTerraForged data or duplicate entries")
            if archive.getinfo("pack.mcmeta").file_size > 65_536:
                raise ValueError("pack.mcmeta exceeds 64 KiB")
            metadata = json.loads(archive.read("pack.mcmeta"))
            if not isinstance(metadata, dict) or not isinstance(metadata.get("pack"), dict):
                raise ValueError("invalid pack.mcmeta")
        preset_hash = sha256(preset)
    except (OSError, ValueError, KeyError, BadZipFile) as error:
        problems.append(f"Invalid exported Default preset: {error}")
    fabric_versions = read(root / "logs/server-fabric-versions.txt").split() if loader == "fabric" else []
    if loader == "fabric" and len(fabric_versions) != 2:
        problems.append("Missing installed Fabric Loader/API versions.")

    captures = []
    capture_hashes = set()
    for path in sorted((root / "screenshots").glob("*/*.png")):
        try:
            check_fresh(path, run_start)
            if path.parent.name not in required_stages[2:] or not path.name.startswith("rtf-"):
                raise ValueError("unexpected capture name or suite")
            capture = inspect_png(path, root)
            if capture["sha256"] in capture_hashes:
                raise ValueError("duplicate capture contents")
            capture_hashes.add(capture["sha256"])
            captures.append(capture)
        except (OSError, SyntaxError, ValueError, Image.DecompressionBombError, Image.DecompressionBombWarning) as error:
            problems.append(f"Invalid PNG {path.relative_to(root)}: {error}")

    for mode in required_stages[2:]:
        log = read(root / f"logs/{mode}-client.log")
        for line in dict.fromkeys(line for line in log.splitlines() if CLIENT_FAILURE.search(line)):
            problems.append(f"{mode}: {line.split('[RTF clienttest]', 1)[-1].strip()}")
        client = records(log, "clienttest")
        seen = {Path(shot["path"]).stem.removeprefix("rtf-")
                for shot in captures if Path(shot["path"]).parent.name == mode}
        required_shots = set(WORLD_SHOTS) if mode == "world" else GUI_SHOTS
        missing = sorted(required_shots - seen)
        if missing:
            problems.append(f"Required {mode} screenshots missing: {', '.join(missing)}.")
        if mode == "world":
            expected = f"done, {len(seen)} screenshots"
            completions = {line for line in client if line.startswith("done")}
            if completions != {expected} or client[-1] != expected:
                problems.append("The world client completion record does not match the captures.")
            if seen != required_shots:
                problems.append("The fixed world capture manifest does not match.")
            saves = {line for line in client if re.fullmatch(r"preset save PASS \([1-9][0-9]* bytes\)", line)}
            if len(saves) != 1:
                problems.append("The world client did not verify preset save and reload.")
            for target in ("desert", "river", "village"):
                pattern = rf"(?:minecraft:)?{target} at -?\d+ -?\d+ -?\d+"
                if not any(re.fullmatch(pattern, line) for line in client):
                    problems.append(f"Missing {target} scene coordinates. The client may have captured an overview instead.")
        else:
            # Some Gradle client launches repeat the same log messages. Accept repetitions of the
            # expected outcome only. Conflicting outcomes and trailing failure records still fail.
            expected = f"{len(seen)} screenshots, all checks passed"
            summaries = {line for line in client if re.match(r"\d+ screenshots,", line)}
            if summaries != {expected} or client[-2:] != [expected, "done"]:
                problems.append("The preset editor completion record does not match the captures.")

    highlights = {}
    for log in sorted((root / "logs").glob("*.log")):
        lines = list(dict.fromkeys(line.strip() for line in read(log).splitlines() if SIGNALS.search(line)))
        if lines:
            highlights[log.name] = lines[:30]

    return {
        "schema": 2,
        "result": "fail" if problems else "pass",
        "minecraft": values.get("minecraft_version", "").strip() or "unknown",
        "loader": loader,
        "loader_version": (fabric_versions or [None])[0] if loader == "fabric" else values.get("neoforge_version"),
        "fabric_api": fabric_versions[1] if len(fabric_versions) == 2 else None,
        "seed": seed,
        "preset": "Default",
        "suite": suite,
        "profile": profile,
        "source_commit": revision,
        "automation_commit": automation,
        "preset_sha256": preset_hash,
        "scope": scope,
        "run": os.environ.get("GITHUB_RUN_ID"),
        "attempt": os.environ.get("GITHUB_RUN_ATTEMPT"),
        "stages": stages,
        "server_self_checks": len(checks) if server_valid else None,
        "terrain_samples": terrain_samples,
        "terrain_sha256": sha256(terrain) if terrain_samples else None,
        "screenshots": captures,
        "problems": problems,
        "highlights": highlights,
    }


def write_report(root, report):
    status = report["result"].upper()
    heading = f"Minecraft {report['minecraft']} · {report['loader']} · {report['profile']} · {status}"
    lines = [
        f"## {heading}",
        "",
        f"Default world seed: `{report['seed']}`  ",
        f"Source commit: `{report['source_commit'] or 'unavailable'}`  ",
        f"Server checks passed: {report['server_self_checks'] or 0} · "
        f"Terrain samples: {report['terrain_samples']} · Screenshots: {len(report['screenshots'])}",
        "",
        "| Stage | Exit code | Duration |",
        "| --- | --- | --- |",
    ]
    for name, step in report["stages"].items():
        lines.append(f"| {name} | {step['exit_code']} | {step['seconds']} s |")
    if report["problems"]:
        lines += ["", "### Findings", ""]
        # Treat game output as text rather than allowing it to add Markdown or HTML to the summary.
        lines += [f"- {html.escape(item[:700]).replace(chr(96), '&#96;')}" for item in report["problems"]]
    lines += ["", "Open the job artifact for the original logs, PNGs, terrain samples and HTML gallery.", ""]
    markdown = "\n".join(lines)
    (root / "report.md").write_text(markdown, encoding="utf-8")
    (root / "report.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    if summary := os.environ.get("GITHUB_STEP_SUMMARY"):
        with Path(summary).open("a", encoding="utf-8") as stream:
            stream.write(markdown + "\n")

    gallery = [
        "<!doctype html><html lang='en'><meta charset='utf-8'>",
        f"<title>{html.escape(heading)}</title>",
        "<style>body{font:16px system-ui;margin:2rem;background:#181a1d;color:#eee}"
        "a{color:#a5ceff}section{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,370px),1fr));gap:1rem}"
        "figure{margin:0}img{width:100%;height:auto}figcaption{margin:0.4rem 0 1rem}</style>",
        f"<h1>{html.escape(heading)}</h1>",
        "<p><a href='report.md'>Summary</a> · <a href='report.json'>Run data</a></p><section>",
    ]
    for capture in report["screenshots"]:
        name = html.escape(capture["path"], quote=True)
        gallery.append(f"<figure><a href='{name}'><img loading='lazy' src='{name}' alt='{name}'></a>"
                       f"<figcaption>{name} · {capture['width']}×{capture['height']}</figcaption></figure>")
    gallery.append("</section></html>")
    (root / "index.html").write_text("\n".join(gallery) + "\n", encoding="utf-8")


if __name__ == "__main__":
    source_dir, evidence_dir = map(Path, sys.argv[1:])
    evidence_dir.mkdir(parents=True, exist_ok=True)
    result = make_report(source_dir, evidence_dir)
    write_report(evidence_dir, result)
    sys.exit(result["result"] != "pass")
