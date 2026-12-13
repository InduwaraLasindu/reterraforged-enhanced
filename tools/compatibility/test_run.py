import tempfile
import unittest
from pathlib import Path

from run import HEIGHTS, plan, verify


class CompatibilityEvidenceTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.run = Path(self.temp.name)
        server = self.run / "server-neoforge"
        server.mkdir()
        (server / "console.log").touch()
        self.restart = server / "compatibility-restart.log"
        self.restart.write_text("Done (1s)\nSaving worlds\n")
        self.exit_code = server / "compatibility-restart.log.exit"
        self.exit_code.write_text("0\n")
        self.initial = self.run / "heights-neoforge.txt"
        self.reopened = server / "rtf-heights-reopened.txt"
        self.samples = "# seed 123\n" + "".join(
            f"{kind} {x} {z} {sample}\n"
            for kind, sample in (("base", "64 minecraft:plains"), ("ground", "63"))
            for x, z in sorted(HEIGHTS[kind])
        )
        self.initial.write_text(self.samples)
        self.reopened.write_text(self.samples)
        self.case = {"loader": "neoforge", "name": "fixture", "biomes": [], "structures": []}

    def test_complete_matching_samples_pass(self):
        verify(self.case, self.run)

    def test_reopen_requires_clean_save(self):
        self.restart.write_text("Done (1s)\n")
        with self.assertRaisesRegex(ValueError, "reopen and save cleanly"):
            verify(self.case, self.run)

    def test_server_process_must_exit_successfully(self):
        for status in (None, "137\n"):
            with self.subTest(status=status):
                if status is None:
                    self.exit_code.unlink()
                else:
                    self.exit_code.write_text(status)
                with self.assertRaisesRegex(ValueError, "reopen and save cleanly"):
                    verify(self.case, self.run)

    def test_truncated_terrain_fails_even_when_both_files_match(self):
        truncated = self.samples.rsplit("\n", 2)[0] + "\n"
        self.initial.write_text(truncated)
        self.reopened.write_text(truncated)
        with self.assertRaisesRegex(ValueError, "missing 1 ground"):
            verify(self.case, self.run)

    def test_changed_terrain_or_seed_fails(self):
        for old, new, message in (
            (" 64 minecraft:plains", " 64 minecraft:forest", "base at .* changed"),
            (" 63\n", " 62\n", "ground at .* changed"),
            ("# seed 123", "# seed 456", "seed mismatch"),
        ):
            with self.subTest(message=message):
                self.reopened.write_text(self.samples.replace(old, new, 1))
                with self.assertRaisesRegex(ValueError, message):
                    verify(self.case, self.run)

    def test_ecologics_neo_requires_health_evidence_for_each_entity(self):
        self.case["versions"] = {"ecologics": "PT62PeL1"}
        console = self.run / "server-neoforge" / "console.log"
        markers = [f"[RTF entity] ecologics:{name} ready" for name in ("coconut_crab", "penguin", "squirrel")]
        console.write_text("\n".join(markers[:-1]))
        with self.assertRaisesRegex(ValueError, "ecologics:squirrel"):
            verify(self.case, self.run)
        console.write_text("\n".join(markers))
        verify(self.case, self.run)

    def test_provider_stack_keeps_its_biome_check(self):
        profiles = plan("batch-01")["include"]
        case = next(item for item in profiles if item["loader"] == "fabric" and item["name"] == "biome-provider-stack")
        self.assertEqual({"biolith", "biomes-o-plenty", "lithostitched"}, set(case["versions"]))
        self.assertEqual(["biomesoplenty"], case["biomes"])


if __name__ == "__main__":
    unittest.main()
