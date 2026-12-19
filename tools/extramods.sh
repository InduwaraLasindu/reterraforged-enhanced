#!/bin/bash
# Other mods for the test runs: tools/extramods.sh <loader> <mods folder> <modrinth slug>...
# Downloads the newest version of each project for this Minecraft version and loader from Modrinth, with its required
# dependencies (Fabric API excepted: servertest.sh installs the pinned one), into the mods folder. Earlier extra mods
# (listed in <mods folder>/.extramods) are removed first, so no slugs = no extra mods. Jars are cached in run/modcache.
# Used by servertest.sh and clienttest.sh through MODS="biomes-o-plenty ...".
cd "$(dirname "$0")/.."
LOADER=$1; DIR=$2; shift 2
MC=$(grep "^minecraft_version=" gradle.properties | cut -d= -f2 | tr -d '\r')
PY=$(command -v python3 >/dev/null && python3 -c '' 2>/dev/null && echo python3 || echo python)
mkdir -p "$DIR" run/modcache
if [ -f "$DIR/.extramods" ]; then
    while read -r f; do rm -f "$DIR/$f"; done < "$DIR/.extramods"
    rm -f "$DIR/.extramods"
fi
[ $# = 0 ] && exit 0

# newest version of a project (slug or id) for this Minecraft version and loader -> "url filename dep_id dep_id ..."
resolve() {
    local query="https://api.modrinth.com/v2/project/${1%%@*}/version?game_versions=%5B%22$MC%22%5D&loaders=%5B%22$LOADER%22%5D"
    if [[ "$1" == *@* ]]; then query="https://api.modrinth.com/v2/version/${1#*@}"; fi
    curl -fsSL --retry 3 "$query" | $PY -c '
import json,re,sys
versions=json.load(sys.stdin)
if not versions: sys.exit(1)
v=versions[0] if isinstance(versions,list) else versions
if sys.argv[1] not in v["game_versions"] or sys.argv[2] not in v["loaders"]: sys.exit(1)
f=next((a for a in v["files"] if a["primary"]),v["files"][0])
# The shell fields are space-delimited. SeedGen distributes jars with spaces in their names.
name=re.sub(r"\s+", "_", f["filename"])
if not name.endswith(".jar") or "/" in name or name.startswith("."): sys.exit(1)
deps=[]
for dep in v["dependencies"]:
    if dep["dependency_type"]!="required" or not dep["project_id"]: continue
    ident=dep["project_id"]
    # Respect the exact release if one was specified (e.g. Voxy and Sodium).
    if dep.get("version_id"): ident+="@"+dep["version_id"]
    deps.append(ident)
print(f["url"],name,*deps)' "$MC" "$LOADER" | tr -d '\r'
}

# Required dependencies that the Modrinth versions do not declare: the 26.x versions of Biomes O' Plenty list only
# GlitchCore (or nothing) and omit TerraBlender, so the server does not start. Slug -> slugs, added to every version.
known_deps() {
    case "$1" in
        biomes-o-plenty) echo "terrablender glitchcore" ;;
    esac
}

todo=("$@"); seen=" P7dR8mSH fabric-api "  # Fabric API: the pinned version from servertest.sh
while [ ${#todo[@]} -gt 0 ]; do
    p=${todo[0]}; todo=("${todo[@]:1}")
    project=${p%%@*}
    [[ "$seen" == *" $project "* ]] && continue
    seen="$seen$project "
    read -r url file deps < <(resolve "$p") || { echo "extramods: no $p for $MC $LOADER"; exit 1; }
    [ -n "$url" ] || { echo "extramods: no $p for $MC $LOADER"; exit 1; }
    [ -f "run/modcache/$file" ] || curl -fsSL --retry 3 -o "run/modcache/$file" "$url" || exit 1
    cp "run/modcache/$file" "$DIR/"
    echo "$file" >> "$DIR/.extramods"
    echo "extra mod: $file"
    for d in $deps $(known_deps "$project"); do todo+=("$d"); done
done
exit 0
