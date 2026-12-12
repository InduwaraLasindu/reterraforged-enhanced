import importlib.util
from pathlib import Path
import struct
import subprocess
import tempfile
import unittest
from unittest.mock import patch
from zipfile import ZipFile

from PIL import Image

import test_terrain_evidence as terrain_fixture

TOOLS = terrain_fixture.TOOLS

spec = importlib.util.spec_from_file_location("playtest_report", TOOLS / "playtest-report.py")
report = importlib.util.module_from_spec(spec)
spec.loader.exec_module(report)


class PlaytestReportTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)
        for directory in ("logs", "terrain", "screenshots/world", "screenshots/gui"):
            (self.root / directory).mkdir(parents=True)
        env = patch.dict("os.environ", PLAYTEST_SUITE="full", PLAYTEST_PROFILE="standard",
                         PLAYTEST_LOADER="fabric", PLAYTEST_SEED="20261013", PLAYTEST_SCOPE="smoke")
        env.start()
        self.addCleanup(env.stop)
        sha = subprocess.check_output(["git", "-C", TOOLS, "rev-parse", "HEAD"], text=True).strip()
        self.write("provenance.tsv", f"1\t{sha}\t{sha}\tfabric\tfull\tstandard\t20261013\tsmoke\n")
        self.write("stages.tsv", "stage\tstatus\tseconds\n" +
                   "".join(f"{name}\t0\t1\n" for name in ("build", "server", "world", "gui")))
        self.write("logs/server-console.log", "[RTF selftest] ok   overworld uses the ReTerraForged generator\n"
                   "[RTF selftest] ok   the end island is there\n[RTF selftest] PASS all 2\n[RTF selftest] PASS all 2\n")
        self.write("terrain/heights-fabric.txt", terrain_fixture.CompareTerrainTest.heights)
        with ZipFile(self.root / "terrain/reterraforged-preset.zip", "w") as pack:
            pack.writestr("pack.mcmeta", '{"pack": {}}')
            pack.writestr("data/reterraforged/worldgen/example.json", "{}")
        self.write("logs/server-fabric-versions.txt", "0.19.5 0.116.17+1.21.1\n")
        self.write("logs/world-client.log", "[RTF clienttest] preset save PASS (100 bytes)\n"
                   "[RTF clienttest] preset save PASS (100 bytes)\n"
                   "[RTF clienttest] minecraft:desert at -640 63 0\n"
                   "[RTF clienttest] minecraft:river at 32 64 -160\n"
                   "[RTF clienttest] village at 128 64 128\n"
                   "[RTF clienttest] done, 8 screenshots\n[RTF clienttest] done, 8 screenshots\n")
        self.write("logs/gui-client.log", f"[RTF clienttest] {len(report.GUI_SHOTS)} screenshots, all checks passed\n"
                   "[RTF clienttest] done\n")
        for offset, (mode, shots) in enumerate((("world", report.WORLD_SHOTS), ("gui", sorted(report.GUI_SHOTS)))):
            for index, name in enumerate(shots, 1):
                image = Image.new("RGB", report.CAPTURE_SIZE, (index, offset, 0))
                image.save(self.root / "screenshots" / mode / f"rtf-{name}.png")

    def write(self, path, value):
        (self.root / path).write_text(value, encoding="utf-8")

    def result(self):
        return report.make_report(TOOLS.parent, self.root)

    def test_complete_fixture_passes(self):
        result = self.result()
        self.assertEqual([], result["problems"])
        self.assertEqual("pass", result["result"])
        self.assertEqual(1413, result["terrain_samples"])
        self.assertEqual("0.19.5", result["loader_version"])

    def test_incomplete_evidence_is_a_failure(self):
        self.write("terrain/heights-fabric.txt", "base malformed\n")
        with (self.root / "logs/server-console.log").open("a") as file:
            file.write("[RTF selftest] FAIL subsequent check\n")
        with (self.root / "stages.tsv").open("a") as file:
            file.write("build\t0\t1\n")
        self.write("logs/gui-client.log", "[RTF clienttest] 999 screenshots, all checks passed\n[RTF clienttest] done\n")
        self.write("provenance.tsv", "invalid")
        result = self.result()
        self.assertEqual("fail", result["result"])
        for reason in ("provenance", "duplicate stage", "contradictory", "terrain data", "completion record"):
            self.assertTrue(any(reason in problem for problem in result["problems"]), result["problems"])

    def test_truncated_png_and_bad_idat_crc_are_rejected(self):
        shot = self.root / "screenshots/world/rtf-mountains.png"
        Image.new("RGB", report.CAPTURE_SIZE).save(shot)
        self.assertTrue(any("blank screenshot" in problem for problem in self.result()["problems"]))
        Image.new("RGB", report.CAPTURE_SIZE, (1, 4, 2)).save(shot)
        data = bytearray(shot.read_bytes())
        idat = data.index(b"IDAT")
        size = int.from_bytes(data[idat - 4:idat], "big")
        data[idat + 4 + size] ^= 1
        shot.write_bytes(data)
        self.assertEqual("fail", self.result()["result"])
        shot.write_bytes(b"\x89PNG\r\n\x1a\n\x00\x00\x00\rIHDR" + struct.pack(">II", 1600, 900)
                         + b"\x00\x00\x00\x00IEND\xaeB\x60\x82")
        result = self.result()
        self.assertEqual("fail", result["result"])
        self.assertTrue(any("Invalid PNG" in problem for problem in result["problems"]))


if __name__ == "__main__":
    unittest.main()
