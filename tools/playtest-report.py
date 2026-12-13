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

from playtest_profiles import release_ids


WORLD_SHOTS = (
    "preset-screen", "mountains", "desert", "river", "overview", "village",
    "spot_0_0", "spot_1024_0",
)
CLIENT_FAILURE = re.compile(r"\[RTF clienttest\] (?:FAIL\b|failed\b|preset save FAIL|could not open world)")
SEEDGEN_OUTPUT = {
    "distant-horizons-seedgen": re.compile(r"Seed Renderer drew [1-9][0-9]* sections of minecraft:overworld from the seed"),
    # Voxy includes attempts marked "nothing-built" in the batch total. Require a populated detail level.
    "voxy-seedgen": re.compile(r"Voxy SeedGen filled [1-9][0-9]* tiles\b.*\bL\d+:[1-9][0-9]*@"),
}
DH_STATS = re.compile(r"SeedRenderer.*\[dhstats\] [1-9][0-9]* sections,")
DH_PROBE = re.compile(r"\[RTF SeedGen probe\] completed sections=(\d+)\s*$", re.MULTILINE)
DH_QUEUES = re.compile(r"Set world gen queue for level \[([^\]]+)\]")
VOXY_BATCH = re.compile(r"Voxy SeedGen filled \d+ tiles .*?(\d+) so far \[([^\]\n]+)\]")
CLIENT_DEVICE = re.compile(r"(?:OpenGL Renderer: |Using graphics device: |SeedGen GPU: tier=\w+ \| )([^|\n]+)", re.I)
SOFTWARE_DEVICE = re.compile(r"llvmpipe|lavapipe|softpipe|swiftshader|software rasterizer|swrast", re.I)
LOD_SHOTS = tuple(f"spot_1664_{z}" for z in range(1915, 1923))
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
    (r"Shader compilation failed of type", "The graphics driver failed to compile a shader."),
    (r"IllegalStateException: Recursive update[\s\S]{0,1200}getOrCreateStrata", "A nested rock-layer cache request crashed chunk generation."),
    (r"ClassCircularityError: [^\n]*MaterialRuleContext", "The client crashed while loading the material rule context during chunk generation."),
    (r"ClassCastException: [^\n]*AnnotationNode[\s\S]{0,700}FactoryRedirectWrapperMixinTransformer",
     "The client's MixinExtras could not read the SeedGen redirect targets. Check the Fabric Loader version."),
    (r"Mixin apply for mod (?:voxyseedgen|seedrenderer) failed", "The SeedGen mixin failed to load."),
    (r"Seed Renderer failed (?:generating LOD|to install its world generator)", "Distant Horizons SeedGen reported a generator error."),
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


def observed_sections(log):
    # Both the counter and the published statistics combine all dimensions.
    if set(DH_QUEUES.findall(log)) != {"minecraft:overworld"}:
        return None
    start = DH_QUEUES.search(log).end()
    if any(int(value) for value in DH_PROBE.findall(log, 0, start)):
        return None
    return max((int(value) for value in DH_PROBE.findall(log, start)), default=None)


def voxy_tiles(log):
    # The cumulative "so far" includes empty attempts. Count only populated
    # levels per batch and ignore repeated log lines for the same total.
    batches = {}
    for total, detail in VOXY_BATCH.findall(log):
        batches[int(total)] = sum(map(int, re.findall(r"\bL\d+:(\d+)@", detail)))
    return {"attempts": max(batches, default=None), "populated_in_log": sum(batches.values())}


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
    # Singleplayer uses the server queue. The add-on logs cumulative successful
    # section counts every 250 completions, without a dimension in that line.
    if (profile == "distant-horizons-seedgen" and set(DH_QUEUES.findall(log)) == {"minecraft:overworld"}
            and (DH_STATS.search(log, DH_QUEUES.search(log).end()) or observed_sections(log))):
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


def check_mods(root, profile, game, loader, mods, problems):
    """Verify the installed client stack and that the reference server stayed independent."""
    try:
        expected = release_ids(profile, game, loader)
    except ValueError as exc:
        problems.append(str(exc))
        return
    if tuple(mod["id"] for mod in mods) != expected:
        problems.append("The installed releases do not match the selected SeedGen profile.")
    actual = read(root / "logs/world-client-mods.txt").splitlines()
    if sorted(line.rsplit("/", 1)[-1] for line in actual) != sorted(mod["file"] for mod in mods):
        problems.append("The client mod folder differs from the isolated SeedGen manifest.")
    server = read(root / "logs/server-mods.txt")
    if not server or re.search(r"voxy|distant[ _-]?horizons|seedrenderer", server, re.IGNORECASE):
        problems.append("Cannot verify a control server without LOD mods.")


def highlights_for(path):
    # A repeated mixin error can leave hundreds of megabytes in a single log.
    lines = {}
    with path.open(encoding="utf-8", errors="replace") as stream:
        for line in stream:
            if SIGNALS.search(line):
                lines[line.strip()[:700]] = None
                if len(lines) == 30:
                    break
    return list(lines)


def make_report(source, root):
    values = dict(line.split("=", 1) for line in read(source / "gradle.properties").splitlines()
                  if "=" in line and not line.lstrip().startswith("#"))
    revision = subprocess.run(
        ["git", "-C", str(source), "rev-parse", "HEAD"], capture_output=True, text=True, check=False
    ).stdout.strip()
    suite = os.environ.get("PLAYTEST_SUITE", "full")
    loader = os.environ.get("PLAYTEST_LOADER", "fabric")
    profile = os.environ.get("PLAYTEST_PROFILE", "standard")
    game = values.get("minecraft_version", "").strip() or "unknown"
    seedgen = None
    stages = {
        row["stage"]: {"exit_code": int(row["status"]), "seconds": int(row["seconds"])}
        for row in csv.DictReader(read(root / "stages.tsv").splitlines(), delimiter="\t")
    }

    problems = []
    warnings = []
    exits = {}
    renderer_env = read(root / "logs/voxy-renderer.txt").splitlines()
    if "GALLIUM_DRIVER=zink" in renderer_env:
        warnings.append("Voxy used Zink with software Vulkan. GPU performance and driver compatibility remain unverified.")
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
    version = re.search(r"with Fabric Loader (\S+)|NeoForge mod loading, version ([^,]+)", server)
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

    world_log = ""
    for mode in ("world", "gui"):
        if mode not in required_stages or mode not in stages:
            continue
        log = read(root / f"logs/{mode}-client.log")
        if mode == "world":
            world_log = log
        exits[mode] = client_exit(log)
        if exits[mode].startswith("launch task failed"):
            problems.append(f"{mode} client: {exits[mode]}.")
        elif exits[mode] not in ("clean", "incomplete"):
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
                expected = (*WORLD_SHOTS[:-2], *LOD_SHOTS)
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
        state = seedgen_result(profile, world_log, problems) if world_log else "not started"
        devices = list(dict.fromkeys(value.strip() for value in CLIENT_DEVICE.findall(world_log) if value.strip()))
        if "GALLIUM_DRIVER=zink" not in renderer_env and any(map(SOFTWARE_DEVICE.search, devices)):
            warnings.append("The client used software rendering. GPU performance and driver compatibility remain unverified.")
        if not devices and world_log:
            warnings.append("The Minecraft client did not identify its rendering device.")
        if "Seed Renderer could not paint" in world_log:
            warnings.append("SeedGen omitted at least one surface feature. Check the ground and river banks.")
        if ("unable to serialize: net.minecraft.world.level.biome.Biome" in world_log
                or "Null biome string deserialized." in world_log):
            warnings.append("Distant Horizons reported a biome serialization problem. Check distant colors and biome boundaries.")
        messages = []
        if state not in ("blocked", "not started"):
            for line in world_log.splitlines():
                if (SEEDGEN_OUTPUT[profile].search(line) or DH_STATS.search(line)
                        or DH_PROBE.search(line) or SEEDGEN_FALLBACK.search(line)):
                    messages.append(line.strip()[:700])
                    if len(messages) > 12:
                        del messages[6]
        installed = read(root / "logs/lod-mods.json")
        mods = json.loads(installed) if installed else []
        if world_log:
            check_mods(root, profile, game, loader, mods, problems)
        seedgen = {"state": state, "mods": mods, "messages": messages, "devices": devices}
        if profile == "distant-horizons-seedgen":
            seedgen["observed_sections"] = observed_sections(world_log)
            storage = read(root / "logs/dh-storage.json")
            seedgen["storage"] = json.loads(storage) if storage else None
        elif profile == "voxy-seedgen":
            seedgen["tiles"] = voxy_tiles(world_log)

    client_version = re.search(r"with Fabric Loader (\S+)|NeoForge mod loading, version ([^,]+)", world_log)
    declared_version = values.get("neoforge_version" if loader == "neoforge" else "fabric_loader_version")
    actual_version = (client_version[1] or client_version[2]) if client_version else None
    if profile == "voxy-seedgen" and game == "1.21.11" and world_log:
        if not actual_version or actual_version != values.get("fabric_loader_test_version"):
            problems.append("The Voxy client did not start with the branch's Fabric test loader.")
    highlights = {}
    for log in sorted((root / "logs").glob("*.log")):
        lines = highlights_for(log)
        if lines:
            highlights[log.name] = lines

    return {
        "schema": 2,
        "result": "fail" if problems else "limited" if warnings else "pass",
        "warnings": warnings,
        "client_exit": exits,
        "renderer_env": renderer_env,
        "minecraft": game,
        "server_loader_version": (version[1] or version[2]) if version else None,
        "loader": loader,
        "loader_version": actual_version or declared_version,
        "declared_loader_version": declared_version,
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
        seen = report["seedgen"].get("observed_sections")
        if seen is not None:
            lines += ["", f"Completed Overworld sections observed by the test: **{seen}**.", ""]
        tiles = report["seedgen"].get("tiles")
        if tiles and tiles["attempts"] is not None:
            lines += ["", f"Voxy logged **{tiles['populated_in_log']}** populated tiles "
                      f"across **{tiles['attempts']}** attempts.", ""]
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
