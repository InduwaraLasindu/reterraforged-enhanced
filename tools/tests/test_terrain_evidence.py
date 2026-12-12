import subprocess
import sys
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

TOOLS = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(TOOLS))
from terrain_evidence import FINGERPRINT, HEIGHTS


def fixture(manifest, values, seed=20261013):
    return f"# seed {seed}\n" + "".join(
        f"{kind} {x} {z} {values[kind]}\n"
        for kind, points in manifest.items() if kind in values for x, z in sorted(points)
    )


class CompareTerrainTest(unittest.TestCase):
    heights = fixture(HEIGHTS, {"base": "64 minecraft:plains", "ground": "63"})
    fingerprint = fixture(FINGERPRINT, {"base": "64 minecraft:plains", "surface": "ab", "full": "cd",
                                       "fullblocks": "minecraft:stone@0=4096"})

    def run_comparator(self, kind, a, b, *args):
        with TemporaryDirectory() as directory:
            paths = [Path(directory) / name for name in ("a", "b")]
            for path, value in zip(paths, (a, b)):
                path.write_text(value, encoding="utf-8")
            return subprocess.run([sys.executable, TOOLS / f"compare{kind}.py", *paths, *args],
                                  text=True, capture_output=True, check=False)

    def test_fingerprint_equality_and_full_difference(self):
        self.assertEqual(0, self.run_comparator("fingerprint", self.fingerprint, self.fingerprint).returncode)
        changed = self.fingerprint.replace(" cd\n", " ef\n", 1)
        result = self.run_comparator("fingerprint", self.fingerprint, changed)
        self.assertEqual(1, result.returncode)
        self.assertIn("full 1 of 96", result.stdout)

    def test_partial_or_invalid_fingerprint_fails_even_when_identical(self):
        for artifact in ("", "# seed 0\n", "# seed 0\nbase 0 0 64 minecraft:plains\n",
                         self.fingerprint.rsplit("\n", 2)[0] + "\n",
                         self.fingerprint.replace(" ab\n", " zz\n", 1),
                         self.fingerprint.replace("@0=4096", "@0=-1", 1)):
            with self.subTest(size=len(artifact)):
                self.assertEqual(2, self.run_comparator("fingerprint", artifact, artifact).returncode)

    def test_coordinate_coverage_is_symmetric(self):
        for bad in (self.heights + "ground 1 1 63\n", self.heights + "base 00 -0 64 minecraft:ocean\n",
                    self.heights.rsplit("\n", 2)[0] + "\n", self.heights + "unknown 0 0 64\n"):
            for a, b in ((bad, self.heights), (self.heights, bad)):
                self.assertEqual(2, self.run_comparator("heights", a, b).returncode)

    def test_mode_specific_contracts_and_exit_codes(self):
        ground = fixture(HEIGHTS, {"ground": "63"})
        self.assertEqual(0, self.run_comparator("heights", ground, ground, "ground").returncode)
        self.assertEqual(2, self.run_comparator("heights", self.heights, self.heights, "bogus").returncode)
        one_block = self.heights.replace(" 64 minecraft:", " 65 minecraft:", 1)
        self.assertEqual(1, self.run_comparator("heights", self.heights, one_block, "all").returncode)
        self.assertEqual(0, self.run_comparator("heights", self.heights, one_block, "world").returncode)
        different_biome = one_block.replace("minecraft:plains", "minecraft:ocean", 1)
        self.assertEqual(1, self.run_comparator("heights", self.heights, different_biome, "world").returncode)
        different_seed = self.heights.replace("20261013", "20261014", 1)
        self.assertEqual(2, self.run_comparator("heights", self.heights, different_seed).returncode)
        self.assertIn("PASS 2502 checks identical",
                      self.run_comparator("heights", self.heights, self.heights).stdout)


if __name__ == "__main__":
    unittest.main()
