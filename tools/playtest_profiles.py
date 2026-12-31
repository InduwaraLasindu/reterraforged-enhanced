"""Select playtest clients for each Minecraft branch. Each job gets a clean checkout."""

import json
import os


BRANCHES = {
    "26.4": "port/26.4",
    "1.21.11": "mc/1.21.11",
    "26.3": "mc/26.3",
    "26.2": "mc/26.2",
    "26.1.2": "mc/26.1.2",
    "1.21.1": "main",
}
DH_PROFILE = "distant-horizons-seedgen"
VOXY_PROFILE = "voxy-seedgen"
SEEDGEN = (DH_PROFILE, VOXY_PROFILE)

# SeedGen 0.9.1 accesses a HashMap in WorldGeneratorInjector. DH 3.4.1 changed
# the field to ConcurrentHashMap, so the add-on cannot attach its generator.
# Pin only the SeedGen clients to DH 3.3.x. Standalone DH is independent.
DH = {
    "1.21.11": ("oNqCUHFk", "Fvs32diL", "5UKovuQE"),
    "26.1.2": ("QHxoccsN", "7wsfarMU", "IpQ6jrfG"),
    "26.2": ("aAow4a9f", "v75Xb7I2", "5yPiyAGA"),
    "26.3": ("TGgEbP9A", "7hGTqcL4", "Jt85EL7Y"),
}
# Voxy's Sodium pins are the required IDs in its release manifests.
VOXY = {
    "1.21.11": ("H3w2nVdU", "EMpmtpsM", "NFkjnzWE"),
    "26.1.2": ("Zt3LPI0b", "InhlRUuR", "vf7UgZpC"),
    "26.2": ("LzyXnE51", "uCViFMIi", "2Yom1N68"),
}


def release_ids(profile, game, loader):
    if profile == DH_PROFILE and game in DH and loader in ("fabric", "neoforge"):
        renderer, fabric, neoforge = DH[game]
        return renderer, fabric if loader == "fabric" else neoforge
    if profile == VOXY_PROFILE and game in VOXY and loader == "fabric":
        return VOXY[game]
    raise ValueError(f"No pinned {profile} stack for Minecraft {game} on {loader}.")


def supported(profile, game, loader):
    if profile not in SEEDGEN:
        return True
    if game is None:  # A custom ref is checked against its actual gradle.properties at install time.
        return profile == DH_PROFILE or loader == "fabric"
    try:
        release_ids(profile, game, loader)
        return True
    except ValueError:
        return False


def plan(env):
    target, requested = env["TARGET"], env["LOADER"]
    custom_ref = env["REQUESTED_REF"].strip()
    event, base = env["EVENT"], env["BASE_REF"]
    if event == "pull_request" and base == "main":
        return [
            {"name": game, "ref": "refs/heads/" + BRANCHES[game], "loader": loader, "profile": profile, "suite": "world"}
            for game, loader, profile in (
                ("1.21.11", "fabric", DH_PROFILE),
                ("1.21.11", "fabric", VOXY_PROFILE),
                ("26.2", "fabric", VOXY_PROFILE),
                ("26.3", "neoforge", DH_PROFILE),
            )
        ]

    if custom_ref and target == "all":
        raise ValueError("Select one target or current when supplying a source ref.")
    if custom_ref or target == "current":
        branch = base or env.get("GITHUB_REF_NAME")
        game = next((v for v, ref in BRANCHES.items() if ref == branch), None)
        if custom_ref:
            game = None if target == "current" else target
        sources = [(game, custom_ref or env["SOURCE_SHA"])]
    else:
        versions = BRANCHES if target == "all" else [target]
        sources = [(game, "refs/heads/" + BRANCHES[game]) for game in versions]

    loaders = ("fabric", "neoforge") if requested == "both" else (requested,)
    profiles = SEEDGEN if env["PROFILE"] == "seedgen" else (env["PROFILE"],)
    # The version workflows call this file on pushes. Use exactly the triggering
    # commit for the control and each compatible client. Keep manual runs selective.
    automatic = event == "push" and target == "current" and not custom_ref
    if automatic:
        profiles = ("standard", *SEEDGEN)
    jobs = []
    for game, ref in sources:
        for profile in profiles:
            if automatic and game is None and profile in SEEDGEN:
                continue
            for loader in loaders:
                if supported(profile, game, loader):
                    jobs.append({
                        "name": game or "selected source", "ref": ref, "loader": loader, "profile": profile,
                        "suite": "world" if automatic and profile in SEEDGEN else env["SUITE"],
                    })
    if not jobs:
        raise ValueError(f"No pinned {env['PROFILE']} client for {target} on {requested}. See docs/PLAYTEST.md.")
    return jobs


if __name__ == "__main__":
    try:
        matrix = {"include": plan(os.environ)}
    except ValueError as exc:
        raise SystemExit(str(exc))
    with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as output:
        output.write(f"matrix={json.dumps(matrix, separators=(',', ':'))}\n")
