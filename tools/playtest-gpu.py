#!/usr/bin/env python3
"""Run the four SeedGen checks on an accelerated Linux desktop using disposable checkouts."""

import argparse
import json
import os
from pathlib import Path
import subprocess
import tempfile

from playtest_profiles import plan


TOOLS = Path(__file__).resolve().parent


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path, help="new evidence directory")
    args = parser.parse_args()
    jobs = plan(dict(EVENT="pull_request", BASE_REF="main", TARGET="current", LOADER="both", REQUESTED_REF=""))
    if not os.environ.get("DISPLAY"):
        parser.error("Run inside a desktop session with DISPLAY set.")
    for name in ("JAVA21_HOME", "JAVA25_HOME"):
        if not (Path(os.environ.get(name, "")) / "bin/javac").is_file():
            parser.error(f"Set {name} to its JDK directory.")
    output = args.output.resolve()
    output.mkdir(parents=True)
    result = 0
    for job in jobs:
        game, loader, profile = job["name"], job["loader"], job["profile"]
        evidence = output / f"{game}-{loader}-{profile}"
        home = os.environ["JAVA25_HOME" if game.startswith("26.") else "JAVA21_HOME"]
        env = dict(os.environ, PLAYTEST_DISPLAY="existing", LIBGL_ALWAYS_SOFTWARE="0",
                   PLAYTEST_LOADER=loader, PLAYTEST_PROFILE=profile, PLAYTEST_SUITE=job["suite"],
                   PLAYTEST_SEED="20261013", JAVA_HOME=home, JAVA=f"{home}/bin/java",
                   PATH=f"{home}/bin:" + os.environ["PATH"])
        branch = job["ref"].removeprefix("refs/heads/")
        with tempfile.TemporaryDirectory(prefix="rtf-gpu-") as tmp:
            source = Path(tmp) / "game"
            git = ["git", "-C", str(TOOLS.parent)]
            subprocess.run([*git, "worktree", "add", "--detach", source, "origin/" + branch], check=True)
            try:
                run = subprocess.run(["bash", TOOLS / "playtest.sh", source, evidence], env=env)
                review = subprocess.run(["python3", "-B", TOOLS / "playtest-report.py", source, evidence], env=env)
            finally:
                subprocess.run([*git, "worktree", "remove", "--force", source], check=True)
        report = evidence / "report.json"
        status = json.loads(report.read_text())["result"] if report.exists() else "fail"
        print(f"{game} {loader} {profile} — {status} ({report})", flush=True)
        if run.returncode or review.returncode or status != "pass":
            result = 1
    return result


if __name__ == "__main__":
    raise SystemExit(main())
