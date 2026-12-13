import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from run import GAME, HEIGHTS, FABRIC_API, plan, resolve, verify


class DependencyResolutionTest(unittest.TestCase):
    def test_exact_transitive_library_pin_takes_precedence(self):
        for roots in (["loose", "bridge"], ["bridge", "loose"]):
            with self.subTest(roots=roots):
                items = {
                    "loose": self.version("loose", "a", [self.dep("lib")]),
                    "bridge": self.version("bridge", "b", [self.dep("interop", "interop-v1")]),
                    "interop-v1": self.version("interop-v1", "interop", [self.dep("lib", "older")]),
                    "older": self.version("older", "lib"),
                }
                with patch("run.fetch", side_effect=lambda path: items[path.removeprefix("version/")]):
                    self.assertEqual({"loose", "bridge", "interop-v1", "older"},
                                     {mod["id"] for mod in resolve(roots, "fabric")})

    def test_version_only_conflict_is_rejected(self):
        items = {
            "one": self.version("one", "a", [self.dep(None, "two", "incompatible")]),
            "two": self.version("two", "b"),
        }
        with patch("run.fetch", side_effect=lambda path: items[path.removeprefix("version/")]):
            with self.assertRaisesRegex(ValueError, "one declares a conflict with two"):
                resolve(items, "fabric")

    def test_exact_fabric_api_must_match_the_server_fixture(self):
        items = {
            "mod": self.version("mod", "a", [self.dep(FABRIC_API, "api")]),
            "api": self.version("api", FABRIC_API) | {"version_number": "0.100.0"},
        }
        with patch("run.fetch", side_effect=lambda path: items[path.removeprefix("version/")]):
            with patch.dict("os.environ", {"FABRIC_API": "0.99.0"}):
                with self.assertRaisesRegex(ValueError, r"pins Fabric API 0\.100\.0"):
                    resolve(["mod"], "fabric")
            with patch.dict("os.environ", {"FABRIC_API": "0.100.0"}):
                self.assertEqual(["mod"], [mod["id"] for mod in resolve(["mod"], "fabric")])

    @staticmethod
    def version(version_id, project, dependencies=()):
        return {"id": version_id, "project_id": project, "dependencies": dependencies,
                "game_versions": [GAME], "loaders": ["fabric"]}

    @staticmethod
    def dep(project, version=None, kind="required"):
        return {"project_id": project, "version_id": version, "dependency_type": kind}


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

    def test_locate_alone_does_not_prove_structure_generation(self):
        structure = "test:fixture"
        self.case["generated_structures"] = [structure]
        console = self.run / "server-neoforge" / "console.log"
        console.write_text("The nearest test:fixture is at [0, ~, 0]\n")
        with self.assertRaisesRegex(ValueError, "No generated structure pieces for test:fixture"):
            verify(self.case, self.run)
        console.write_text("[RTF structure probe] PASS test:fixture at 0, 64, 0 with 3 pieces\n")
        verify(self.case, self.run)

    def test_provider_fixture_requires_both_biome_replacements(self):
        self.case["biome_fixture"] = "provider-rules"
        samples = self.samples.replace("minecraft:plains", "minecraft:warped_forest", 1)
        self.initial.write_text(samples)
        self.reopened.write_text(samples)
        with self.assertRaisesRegex(ValueError, "provider fixture biome minecraft:crimson_forest"):
            verify(self.case, self.run)
        samples = samples.replace("minecraft:plains", "minecraft:crimson_forest", 1)
        self.initial.write_text(samples)
        self.reopened.write_text(samples)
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
