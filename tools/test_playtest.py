"""Offline regression checks for GitHub's Minecraft playtest jobs."""

import base64
import json
from pathlib import Path
import runpy
import sqlite3
import tempfile
import unittest
from types import SimpleNamespace
from unittest.mock import patch

from playtest_profiles import DH_PROFILE, VOXY_PROFILE, plan, release_ids


REPORT = runpy.run_path(str(Path(__file__).with_name("playtest-report.py")))
INSTALLER = runpy.run_path(str(Path(__file__).with_name("playtest-lod.py")))
GPU = runpy.run_path(str(Path(__file__).with_name("playtest-gpu.py")))
DH_OUTPUT = "Seed Renderer drew 17 sections of minecraft:overworld from the seed"
VOXY_OUTPUT = "Voxy SeedGen filled 24 tiles in 480 ms [L0:23@<=60ch nothing-built:1]"
DH_STATS = "(SeedRenderer) [dhstats] 250 sections, 10 us/col"
DH_PROBE = "[RTF SeedGen probe] completed sections=13\n"
OVERWORLD = "Set world gen queue for level [minecraft:overworld].\n"
DONE = "[RTF clienttest] done, 14 screenshots\n"


def jobs(**overrides):
    return plan(dict({
        "EVENT": "workflow_dispatch", "TARGET": "current", "LOADER": "both", "SUITE": "full",
        "PROFILE": "standard", "REQUESTED_REF": "", "SOURCE_SHA": "abc", "BASE_REF": "",
        "GITHUB_REF_NAME": "mc/1.21.11",
    }, **overrides))


class SelectionTests(unittest.TestCase):
    def test_version_push(self):
        runs = jobs(EVENT="push")
        self.assertEqual(len(runs), 5)
        self.assertEqual({j["ref"] for j in runs}, {"abc"})
        self.assertEqual({(j["profile"], j["loader"], j["suite"]) for j in runs}, {
            ("standard", "fabric", "full"), ("standard", "neoforge", "full"),
            (DH_PROFILE, "fabric", "world"), (DH_PROFILE, "neoforge", "world"),
            (VOXY_PROFILE, "fabric", "world"),
        })

    def test_all_only_supported(self):
        runs = jobs(TARGET="all", PROFILE="seedgen")
        self.assertEqual(len(runs), 11)
        for job in runs:
            self.assertTrue(release_ids(job["profile"], job["name"], job["loader"]))
        self.assertEqual(len(jobs(TARGET="all")), 12)

    def test_unsupported(self):
        with self.assertRaisesRegex(ValueError, "No pinned"):
            jobs(PROFILE=VOXY_PROFILE, LOADER="neoforge")
        with self.assertRaisesRegex(ValueError, "No pinned"):
            jobs(PROFILE="seedgen", TARGET="26.4")
        self.assertEqual(len(jobs(EVENT="push", GITHUB_REF_NAME="port/26.4")), 2)

    def test_pull_requests(self):
        self.assertEqual(len(jobs(EVENT="pull_request", BASE_REF="main")), 4)
        self.assertEqual(len(jobs(EVENT="pull_request", BASE_REF="port/26.4")), 2)

    def test_hardware_run_requires_four_passes(self):
        with tempfile.TemporaryDirectory() as folder:
            home = Path(folder)
            (home / "bin").mkdir()
            (home / "bin/javac").touch()
            calls = []

            def run(command, **kwargs):
                if command[0] == "python3":
                    env = kwargs["env"]
                    self.assertEqual(env["LIBGL_ALWAYS_SOFTWARE"], "0")
                    self.assertEqual(env["PLAYTEST_DISPLAY"], "existing")
                    calls.append((env["PLAYTEST_LOADER"], env["PLAYTEST_PROFILE"]))
                    evidence = command[-1]
                    evidence.mkdir()
                    status = "limited" if len(calls) == 1 else "pass"
                    (evidence / "report.json").write_text(json.dumps({"result": status}))
                return SimpleNamespace(returncode=0)

            with patch.dict("os.environ", DISPLAY=":1", JAVA21_HOME=folder, JAVA25_HOME=folder), \
                    patch("sys.argv", ["gpu", str(home / "results")]), patch("subprocess.run", run), \
                    patch("builtins.print"):
                self.assertEqual(GPU["main"](), 1)
            self.assertEqual(calls, [(j["loader"], j["profile"]) for j in jobs(EVENT="pull_request", BASE_REF="main")])

    def test_custom_ref(self):
        self.assertEqual([j["ref"] for j in jobs(REQUESTED_REF="tag", PROFILE=VOXY_PROFILE)], ["tag"])
        with self.assertRaises(ValueError):
            jobs(TARGET="all", REQUESTED_REF="tag")

    def test_reject_mixed_client_before_download(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            (root / "voxy.jar").touch()
            with self.assertRaisesRegex(ValueError, "must be empty"):
                INSTALLER["install"](DH_PROFILE, "1.21.11", "fabric", root, root / "mods.json")


class ReportTests(unittest.TestCase):
    def test_storage_counts_do_not_establish_generation(self):
        with tempfile.TemporaryDirectory() as folder:
            world = Path(folder)
            self.assertEqual(INSTALLER["dh_storage"](world)["status"], "no Overworld database")
            (world / "data").mkdir()
            path = world / "data/DistantHorizons.sqlite"
            db = sqlite3.connect(path)
            db.execute("CREATE TABLE FullData (DetailLevel INTEGER, Data BLOB)")
            db.executemany("INSERT INTO FullData VALUES (?, ?)", [(0, b"data"), (1, b""), (2, None)])
            db.commit()
            db.close()
            before = path.read_bytes()
            summary = INSTALLER["dh_storage"](world)
            self.assertEqual(summary["rows_by_detail"], {0: 1})
            self.assertEqual(before, path.read_bytes())
            self.assertEqual(REPORT["seedgen_result"](DH_PROFILE, str(summary), []), "unconfirmed")

    def test_dimension_storage_ignores_other_worlds_and_legacy_rows(self):
        with tempfile.TemporaryDirectory() as folder:
            world = Path(folder)
            overworld = world / "dimensions/minecraft/overworld"
            overworld.mkdir(parents=True)
            for base, detail in [(world, 2), (world / "dimensions/minecraft/the_end", 3), (overworld, 1)]:
                (base / "data").mkdir(parents=True)
                with sqlite3.connect(base / "data/DistantHorizons.sqlite") as db:
                    db.execute("CREATE TABLE FullData (DetailLevel INTEGER, Data BLOB)")
                    db.execute("INSERT INTO FullData VALUES (?, ?)", (detail, b"data"))
                db.close()
                if base != overworld:
                    self.assertEqual(INSTALLER["dh_storage"](world)["status"], "no Overworld database")
            self.assertEqual(INSTALLER["dh_storage"](world)["rows_by_detail"], {1: 1})

    def test_section_count_is_scoped_to_one_dimension(self):
        count = REPORT["observed_sections"]
        self.assertIsNone(count(DH_PROBE))
        self.assertIsNone(count(DH_PROBE + OVERWORLD + DH_PROBE))
        self.assertEqual(count(OVERWORLD + DH_PROBE + DH_PROBE.replace("13", "22")), 22)
        self.assertEqual(count(OVERWORLD + DH_PROBE.replace("13", "0")), 0)
        self.assertIsNone(count(OVERWORLD + DH_PROBE + OVERWORLD.replace("overworld", "the_nether")))

    def test_voxy_batches_exclude_empty_and_replayed_attempts(self):
        batch = "Voxy SeedGen filled 9 tiles in 50 ms, 9 so far [L0:2@<=50ch L1:5@<=60ch nothing-built:2]\n"
        empty = "Voxy SeedGen filled 3 tiles in 50 ms, 12 so far [nothing-built:3]\n"
        self.assertEqual(REPORT["voxy_tiles"](batch + empty + batch), {"attempts": 12, "populated_in_log": 7})

    def test_generation_requires_real_output(self):
        for profile, log, expected in (
            (DH_PROFILE, DH_OUTPUT, "generated"),
            (DH_PROFILE, DH_OUTPUT.replace("overworld", "the_end"), "unconfirmed"),
            (DH_PROFILE, DH_STATS, "unconfirmed"),
            (DH_PROFILE, DH_STATS + "\n" + OVERWORLD, "unconfirmed"),
            (DH_PROFILE, DH_PROBE + OVERWORLD, "unconfirmed"),
            (DH_PROFILE, OVERWORLD + DH_STATS, "generated"),
            (DH_PROFILE, OVERWORLD + DH_PROBE, "generated"),
            (DH_PROFILE, OVERWORLD + DH_PROBE.replace("13", "0"), "unconfirmed"),
            (DH_PROFILE, OVERWORLD + DH_PROBE + OVERWORLD.replace("overworld", "the_end"), "unconfirmed"),
            (DH_PROFILE, OVERWORLD + DH_PROBE + "Seed Renderer could not answer a section request", "fallback"),
            (VOXY_PROFILE, OVERWORLD + DH_PROBE, "unconfirmed"),
            (DH_PROFILE, OVERWORLD + OVERWORLD.replace("overworld", "the_end") + DH_STATS, "unconfirmed"),
            (DH_PROFILE, "64 of 64 columns agree with the chunks", "unconfirmed"),
            (DH_PROFILE, DH_OUTPUT + "\nInvalidAccessorException: missing worldGeneratorByLevelWrapper", "blocked"),
            (DH_PROFILE, DH_OUTPUT + "\nSeed Renderer could not become Distant Horizons' generator", "fallback"),
            (VOXY_PROFILE, VOXY_OUTPUT, "generated"),
            (VOXY_PROFILE, VOXY_OUTPUT.replace("24", "0"), "unconfirmed"),
            (VOXY_PROFILE, "Voxy SeedGen filled 24 tiles [nothing-built:24]", "unconfirmed"),
            (VOXY_PROFILE, "GLSL 4.60 is not supported", "blocked"),
            (DH_PROFILE, "IllegalStateException: Recursive update\nMaterialSystem.getOrCreateStrata", "blocked"),
            (VOXY_PROFILE, "ClassCastException: cannot cast to AnnotationNode\nFactoryRedirectWrapperMixinTransformer", "blocked"),
            (VOXY_PROFILE, DH_OUTPUT, "unconfirmed"),
            (VOXY_PROFILE, VOXY_OUTPUT + "\nVoxy SeedGen is falling back to vanilla's worldgen definitions", "fallback"),
        ):
            with self.subTest(profile=profile, log=log):
                problems = []
                self.assertEqual(REPORT["seedgen_result"](profile, log, problems), expected)
                self.assertEqual(bool(problems), expected != "generated")

    def test_exit_order(self):
        check = REPORT["client_exit"]
        self.assertEqual(check("BUILD SUCCESSFUL"), "incomplete")
        self.assertEqual(check(DONE + "BUILD SUCCESSFUL"), "clean")
        self.assertEqual(check(DONE + "Client shutdown from post-main\nnon-zero exit value 248"),
                         "shutdown watchdog (exit 248)")
        self.assertIn("launch task failed", check(DONE + "non-zero exit value 255"))

    @patch.dict("os.environ", PLAYTEST_PROFILE=VOXY_PROFILE, PLAYTEST_LOADER="fabric", PLAYTEST_SUITE="world")
    def test_full_report(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            logs = root / "logs"
            shots = root / "screenshots/world"
            logs.mkdir()
            shots.mkdir(parents=True)
            (root / "terrain").mkdir()
            (root / "gradle.properties").write_text(
                "minecraft_version=1.21.11\nfabric_loader_version=0.17.3\nfabric_loader_test_version=0.19.5\n")
            (root / "stages.tsv").write_text("stage\tstatus\tseconds\n" + "".join(
                f"{name}\t0\t1\n" for name in ("lod-setup", "build", "server", "world")))
            (root / "terrain/heights-fabric.txt").write_text("base 1664 1920 58 minecraft:river\n")
            (logs / "server-console.log").write_text("with Fabric Loader 0.19.5\n[RTF selftest] PASS all 50\n")
            (logs / "server-mods.txt").write_text("hash  mods/reterraforged.jar\n")
            mods = [{"id": i, "file": i + ".jar"} for i in release_ids(VOXY_PROFILE, "1.21.11", "fabric")]
            (logs / "lod-mods.json").write_text(json.dumps(mods))
            (logs / "world-client-mods.txt").write_text("".join(f"hash  mods/{m['file']}\n" for m in mods))
            log = "with Fabric Loader 0.19.5\n[RTF clienttest] preset save PASS\n" + VOXY_OUTPUT + "\n" + DONE
            log += "OpenGL Renderer: NVIDIA GeForce RTX 3070\n"
            (logs / "world-client.log").write_text(log + "BUILD SUCCESSFUL")
            png = base64.b64decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/w8AAgMBAp/B5CcAAAAASUVORK5CYII=")
            for name in (*REPORT["WORLD_SHOTS"][:-2], *REPORT["LOD_SHOTS"]):
                (shots / f"rtf-{name}.png").write_bytes(png)
            report = REPORT["make_report"](root, root)
            self.assertEqual(report["result"], "pass", report["problems"])
            self.assertEqual(report["server_loader_version"], "0.19.5")
            self.assertEqual(report["loader_version"], "0.19.5")
            self.assertEqual(report["seedgen"]["devices"], ["NVIDIA GeForce RTX 3070"])
            (logs / "world-client.log").write_text(log.replace("OpenGL Renderer:", "Unknown:") + "BUILD SUCCESSFUL")
            self.assertEqual(REPORT["make_report"](root, root)["result"], "limited")
            (logs / "world-client.log").write_text("Using graphics device: llvmpipe\n" + log + "BUILD SUCCESSFUL")
            self.assertEqual(REPORT["make_report"](root, root)["result"], "limited")
            (logs / "voxy-renderer.txt").write_text("GALLIUM_DRIVER=zink\n")
            self.assertEqual(REPORT["make_report"](root, root)["result"], "limited")
            (logs / "world-client.log").write_text(log + "Client shutdown from post-main\nnon-zero exit value 248")
            self.assertEqual(len(REPORT["make_report"](root, root)["warnings"]), 2)
            (shots / "rtf-spot_1664_1920.png").write_bytes(png[:-5])
            (logs / "server-mods.txt").write_text("hash  mods/DistantHorizons.jar\n")
            report = REPORT["make_report"](root, root)
            self.assertEqual(report["result"], "fail")
            self.assertTrue(any("missing: spot_1664_1920" in item for item in report["problems"]))
            self.assertTrue(any("control server" in item for item in report["problems"]))

            # Switch the fixture to DH on the same game version. A real counter
            # must never override a fallback, missing captures or damaged biome data.
            with patch.dict("os.environ", PLAYTEST_PROFILE=DH_PROFILE):
                (logs / "voxy-renderer.txt").unlink()
                (logs / "server-mods.txt").write_text("hash  mods/reterraforged.jar\n")
                mods = [{"id": i, "file": i + ".jar"} for i in release_ids(DH_PROFILE, "1.21.11", "fabric")]
                (logs / "lod-mods.json").write_text(json.dumps(mods))
                (logs / "world-client-mods.txt").write_text("".join(f"hash  mods/{m['file']}\n" for m in mods))
                dh = log.replace(VOXY_OUTPUT, OVERWORLD + "[STDOUT]: " + DH_PROBE)
                (logs / "world-client.log").write_text(dh + "BUILD SUCCESSFUL")
                self.assertEqual(REPORT["make_report"](root, root)["result"], "fail")
                (shots / "rtf-spot_1664_1920.png").write_bytes(png)
                report = REPORT["make_report"](root, root)
                self.assertEqual(report["result"], "pass", report["problems"])
                self.assertEqual(report["seedgen"]["observed_sections"], 13)
                for diagnostic, expected in (("Null biome string deserialized.", "limited"),
                                             ("Seed Renderer could not paint minecraft:disk_sand", "limited"),
                                             ("Seed Renderer could not answer a section request", "fail")):
                    (logs / "world-client.log").write_text(dh + diagnostic + "\nBUILD SUCCESSFUL")
                    self.assertEqual(REPORT["make_report"](root, root)["result"], expected)


if __name__ == "__main__":
    unittest.main()
