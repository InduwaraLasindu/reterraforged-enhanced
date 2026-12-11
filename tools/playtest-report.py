#!/usr/bin/env python3
"""Write the CI summary, machine-readable review data and a gallery of Minecraft captures."""

import csv
import hashlib
import html
import json
import os
from pathlib import Path
import re
import struct
import subprocess
import sys


WORLD_SHOTS = (
    "preset-screen", "mountains", "desert", "river", "overview", "village",
    "spot_0_0", "spot_1024_0",
)
CLIENT_FAILURE = re.compile(r"\[RTF clienttest\] (?:FAIL\b|failed\b|preset save FAIL|could not open world)")
SEEDGEN_OUTPUT = {
    "distant-horizons-seedgen": re.compile(r"Seed Renderer drew [1-9][0-9]* sections of minecraft:overworld from the seed"),
    "voxy-seedgen": re.compile(r"Voxy SeedGen filled [1-9][0-9]* tiles"),
}
SEEDGEN_FALLBACK = re.compile(
    r"test columns match what SeedGen reads|falling back to vanilla.s worldgen definitions|"
    r"the world.s ground is not where its coordinates say|SeedGen is drawing terrain that does not match|"
    r"leaving this world.s Overworld to Distant Horizons|could not become Distant Horizons. generator|"
    r"Seed Renderer could not answer a section request|SeedGen is off for this server|"
    r"Voxy will generate the terrain as you travel instead", re.IGNORECASE
)
BLOCKERS = (
    (r"InvalidAccessorException: .*worldGeneratorByLevelWrapper", "SeedGen could not access the Distant Horizons generator registry."),
    (r"GLSL 4\.60 is not supported", "The graphics driver rejected Voxy's GLSL 4.60 shader."),
    (r"Mixin apply for mod (?:voxyseedgen|seedrenderer) failed", "The SeedGen mixin failed to load."),
    (r"Incompatible mods found", "Fabric rejected the installed mods."),
)
SIGNALS = re.compile(
    r"\[RTF (?:selftest|heights|weather|clienttest)\].*(?:PASS|FAIL|height samples|chunks fully generated"
    r"|highest point|\bat -?\d|screenshots|no .+ found)|"
    r"Mixin apply.*failed|Failed to create backend|No Vulkan capable devices|GLSL 4.60 is not supported|"
    r"Client shutdown from post-main|non-zero exit value|columns agree with the chunks|"
    r"Received status code (?:429|502|503)|Caused by:|Error: Could not find|^HUNG:|^FAILURE:|^\* What went wrong:"
)


def read(path):
    return path.read_text(encoding="utf-8", errors="replace") if path.is_file() else ""


def sha256(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def inspect_png(path, root):
    with path.open("rb") as stream:
        header = stream.read(24)
        if len(header) != 24 or header[:16] != b"\x89PNG\r\n\x1a\n\x00\x00\x00\rIHDR":
            return None
        # A screenshot captured while the renderer is shutting down may stop mid-write.
        stream.seek(-12, os.SEEK_END)
        if stream.read() != b"\x00\x00\x00\x00IEND\xaeB\x60\x82":
            return None
    width, height = struct.unpack(">II", header[16:])
    if width == 0 or height == 0:
        return None
    return {
        "path": path.relative_to(root).as_posix(),
        "width": width,
        "height": height,
        "sha256": sha256(path),
    }


def seedgen_result(profile, log, problems):
    output = SEEDGEN_OUTPUT[profile]
    for pattern, description in BLOCKERS:
        if re.search(pattern, log):
            problems.append(description)
            return "blocked"
    if SEEDGEN_FALLBACK.search(log):
        problems.append("SeedGen reported a terrain mismatch or a fallback. Review the distant and near captures separately.")
        return "fallback"
    if output.search(log):
        return "generated"
    problems.append("The client log did not confirm generated SeedGen tiles or Overworld sections.")
    return "unconfirmed"


def client_exit(log):
    done = "[RTF clienttest] done"
    if done not in log:
        return "incomplete"
    tail = log.split(done, 1)[1]
    code = re.search(r"non-zero exit value (\d+)", tail)
    if "Client shutdown from post-main" in tail or "Client shutdown watchdog" in tail:
        reason = "shutdown watchdog"
    elif "client did not exit after the test, stopped" in tail:
        reason = "client stopped by test harness"
    elif code or "BUILD FAILED" in tail:
        reason = "launch task failed after captures"
    else:
        return "clean" if "BUILD SUCCESSFUL" in tail else "unknown"
    return f"{reason} (exit {code[1]})" if code else reason


def make_report(source, root):
    values = dict(line.split("=", 1) for line in read(source / "gradle.properties").splitlines()
                  if "=" in line and not line.lstrip().startswith("#"))
    revision = subprocess.run(
        ["git", "-C", str(source), "rev-parse", "HEAD"], capture_output=True, text=True, check=False
    ).stdout.strip()
    suite = os.environ.get("PLAYTEST_SUITE", "full")
    loader = os.environ.get("PLAYTEST_LOADER", "fabric")
    profile = os.environ.get("PLAYTEST_PROFILE", "standard")
    seedgen = None
    stages = {
        row["stage"]: {"exit_code": int(row["status"]), "seconds": int(row["seconds"])}
        for row in csv.DictReader(read(root / "stages.tsv").splitlines(), delimiter="\t")
    }

    problems = []
    warnings = []
    exits = {}
    renderer_env = read(root / "logs/voxy-renderer.txt").splitlines()
    if any("GLSL_VERSION_OVERRIDE" in item for item in renderer_env):
        warnings.append("Experimental software test with a Mesa version override. Native GLSL 4.60 support is unverified.")
    required_stages = ["build", "server", "world"]
    if profile in SEEDGEN_OUTPUT:
        required_stages.append("lod-setup")
    if suite == "full":
        required_stages.append("gui")
    for name in required_stages:
        if name not in stages:
            problems.append(f"{name} did not reach completion. See the workflow steps.")
        elif stages[name]["exit_code"] != 0:
            problems.append(f"{name} exited with code {stages[name]['exit_code']}.")

    if stages.get("build", {}).get("exit_code") and "status code 429" in read(root / "logs/build.log"):
        problems.append("Dependency downloads were rate-limited. Minecraft could not start.")
    server = read(root / "logs/server-console.log")
    counts = re.findall(r"\[RTF selftest\] PASS all (\d+)", server)
    terrain = root / "terrain" / f"heights-{loader}.txt"
    terrain_lines = read(terrain).splitlines()
    terrain_samples = sum(line.startswith(("base ", "ground ")) for line in terrain_lines)
    if "server" in stages and stages["server"]["exit_code"] == 0:
        if not counts:
            problems.append("The dedicated-server self-check did not report a pass.")
        if not terrain_samples:
            problems.append("The dedicated server did not save any terrain samples.")

    captures = []
    for path in sorted((root / "screenshots").glob("*/*.png")):
        capture = inspect_png(path, root)
        if capture:
            captures.append(capture)
        else:
            problems.append(f"Incomplete PNG capture: {path.relative_to(root)}.")

    for mode in ("world", "gui"):
        if mode not in required_stages or mode not in stages:
            continue
        log = read(root / f"logs/{mode}-client.log")
        exits[mode] = client_exit(log)
        if exits[mode] not in ("clean", "incomplete"):
            warnings.append(f"{mode} client after captures: {exits[mode]}.")
        if not log:
            problems.append(f"Missing Minecraft {mode} client log.")
            continue
        for line in dict.fromkeys(line for line in log.splitlines() if CLIENT_FAILURE.search(line)):
            problems.append(f"{mode}: {line.split('[RTF clienttest]', 1)[-1].strip()}")
        if "[RTF clienttest] done" not in log:
            problems.append(f"The Minecraft {mode} test did not finish.")
        seen = {Path(shot["path"]).stem.removeprefix("rtf-")
                for shot in captures if Path(shot["path"]).parent.name == mode}
        if mode == "world":
            expected = WORLD_SHOTS
            if profile in SEEDGEN_OUTPUT:
                expected = (*WORLD_SHOTS[:-2], "spot_1664_1920", "spot_1664_1921")
            missing = sorted(set(expected) - seen)
            if missing:
                problems.append(f"Required terrain screenshots missing: {', '.join(missing)}.")
            if "[RTF clienttest] preset save PASS" not in log:
                problems.append("The world client did not verify preset save and reload.")
        else:
            if not re.search(r"\[RTF clienttest\] \d+ screenshots, all checks passed", log):
                problems.append("The preset editor did not report all checks passed.")
            if not seen:
                problems.append("No preset editor screenshots were captured.")

    if profile in SEEDGEN_OUTPUT:
        log = read(root / "logs/world-client.log")
        messages = list(dict.fromkeys(line.strip() for line in log.splitlines()
                                      if SEEDGEN_OUTPUT[profile].search(line) or SEEDGEN_FALLBACK.search(line)))
        state = seedgen_result(profile, log, problems) if log else "not started"
        installed = read(root / "logs/lod-mods.json")
        seedgen = {"state": state, "mods": json.loads(installed) if installed else [], "messages": messages[:12]}

    highlights = {}
    for log in sorted((root / "logs").glob("*.log")):
        lines = list(dict.fromkeys(line.strip() for line in read(log).splitlines() if SIGNALS.search(line)))
        if lines:
            highlights[log.name] = lines[:30]

    return {
        "schema": 2,
        "result": "fail" if problems else "limited" if warnings else "pass",
        "warnings": warnings,
        "client_exit": exits,
        "renderer_env": renderer_env,
        "minecraft": values.get("minecraft_version", "").strip() or "unknown",
        "loader": loader,
        "loader_version": values.get("neoforge_version" if loader == "neoforge" else "fabric_loader_version"),
        "fabric_api": values.get("fabric_api_version") if loader == "fabric" else None,
        "seed": os.environ.get("PLAYTEST_SEED", "20261013"),
        "preset": "Default",
        "suite": suite,
        "profile": profile,
        "seedgen": seedgen,
        "source_commit": revision,
        "run": os.environ.get("GITHUB_RUN_ID"),
        "attempt": os.environ.get("GITHUB_RUN_ATTEMPT"),
        "stages": stages,
        "server_self_checks": int(counts[-1]) if counts else None,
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
    if report["seedgen"] is not None:
        lines += ["", f"SeedGen output: **{report['seedgen']['state']}**"]
        for mod in report["seedgen"]["mods"]:
            lines.append(f"- {html.escape(mod['file'])} ([Modrinth release](https://modrinth.com/version/{mod['id']}))")
    if report["warnings"]:
        lines += ["", "### Test limits", ""]
        lines += [f"- {html.escape(item)}" for item in report["warnings"]]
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
    for warning in result["warnings"]:
        print(f"::warning::{warning}")
    sys.exit(result["result"] == "fail")
