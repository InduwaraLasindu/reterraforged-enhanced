#!/usr/bin/env bash
# A disposable source checkout is required. The existing test scripts recreate their fixture worlds.
set -euo pipefail

automation_dir=$(realpath "$(dirname "$0")")
source_dir=$(realpath "$1")
evidence=$(realpath -m "$2")
loader=${PLAYTEST_LOADER:-fabric}
suite=${PLAYTEST_SUITE:-full}
profile=${PLAYTEST_PROFILE:-standard}
export SEED=${PLAYTEST_SEED:-20261013}
export JAVA=${JAVA:-"${JAVA_HOME:+$JAVA_HOME/bin/}java"}
export XDG_RUNTIME_DIR=${XDG_RUNTIME_DIR:-$(mktemp -d)}
export LC_ALL=C.UTF-8
export LIBGL_ALWAYS_SOFTWARE=${LIBGL_ALWAYS_SOFTWARE:-1}
export MODS=
case "$loader" in fabric|neoforge) ;; *) exit 2 ;; esac
case "$suite" in full|world) ;; *) exit 2 ;; esac
case "$profile" in
    standard) ;;
    distant-horizons) export MODS=distanthorizons ;;
    distant-horizons-seedgen|voxy-seedgen) ;;
    *) exit 2 ;;
esac
[[ "$SEED" =~ ^-?[0-9]+$ ]] || exit 2

cd "$source_dir"
mkdir -p "$evidence"/{logs,terrain,screenshots}
stages="$evidence/stages.tsv"
printf 'stage\tstatus\tseconds\n' > "$stages"
mc=$(sed -n 's/^minecraft_version=//p' gradle.properties | tr -d '[:space:]')

stage() {
    local name=$1 limit=$2 started=$SECONDS result=0
    shift 2
    printf '\n--- %s ---\n' "$name"
    timeout --kill-after=30s "$limit" "$@" 2>&1 | tee "$evidence/logs/$name.log" || result=$?
    printf '%s\t%s\t%s\n' "$name" "$result" "$((SECONDS - started))" >> "$stages"
    return "$result"
}

collect_server() {
    local server="run/server-$loader" file
    for file in console.log export.log installer.log fabric-versions.txt; do
        [ ! -f "$server/$file" ] || cp "$server/$file" "$evidence/logs/server-$file"
    done
    for file in "heights-$loader.txt" "weather-$loader.txt"; do
        [ ! -f "run/$file" ] || cp "run/$file" "$evidence/terrain/"
    done
    [ ! -f "$server/reterraforged-preset.zip" ] || cp "$server/reterraforged-preset.zip" "$evidence/terrain/"
    if [ -d "$server/mods" ]; then
        find "$server/mods" -maxdepth 1 -type f -name '*.jar' -exec sha256sum {} + > "$evidence/logs/server-mods.txt"
    fi
    if [ -d "$server/crash-reports" ]; then
        cp -r "$server/crash-reports" "$evidence/logs/server-crashes"
    fi
}

collect_client() {
    local mode=$1 output="run/clienttest-$loader" file
    [ "$mode" != gui ] || output="run/guitest-$loader"
    mkdir -p "$evidence/screenshots/$mode"
    for file in "$output"/*.png "$loader/run"/screenshots/rtf-*.png; do
        [ ! -f "$file" ] || cp "$file" "$evidence/screenshots/$mode/"
    done
    [ ! -f "$output/client.log" ] || cp "$output/client.log" "$evidence/logs/$mode-client.log"
    [ ! -f "$loader/run/logs/latest.log" ] || cp "$loader/run/logs/latest.log" "$evidence/logs/$mode-latest.log"
    if [ -d "$loader/run/mods" ]; then
        find "$loader/run/mods" -maxdepth 1 -type f -name '*.jar' -exec sha256sum {} + > "$evidence/logs/$mode-client-mods.txt"
    fi
    if [ -d "$loader/run/crash-reports" ]; then
        mkdir -p "$evidence/logs/$mode-crashes"
        cp "$loader/run"/crash-reports/*.txt "$evidence/logs/$mode-crashes/" 2>/dev/null || true
    fi
}

{
    uname -a
    "$JAVA" -version
    printf 'Minecraft %s\nSeed %s\nSuite %s\nProfile %s\n' "$mc" "$SEED" "$suite" "$profile"
    grep -E '^(neoforge_version|fabric_loader_version|fabric_api_version)=' gradle.properties
} > "$evidence/logs/environment.txt" 2>&1

# Prefer Lavapipe for Vulkan software rendering. OpenGL versions use Mesa through GLX.
if [ "$LIBGL_ALWAYS_SOFTWARE" = 1 ] && [ -z "${VK_DRIVER_FILES:-}" ] && [ -d /usr/share/vulkan/icd.d ]; then
    driver=$(find /usr/share/vulkan/icd.d -name 'lvp_icd*.json' -print -quit)
    if [ -n "$driver" ]; then
        export VK_DRIVER_FILES="$driver"
        # Minecraft 26.4 filters out CPU devices unless its Vulkan backend opts in.
        export JDK_JAVA_OPTIONS="${JDK_JAVA_OPTIONS:+$JDK_JAVA_OPTIONS }-Drenderpearl.vulkan.allowcpudevice=true"
    fi
fi
xvfb=(xvfb-run -a -s '-screen 0 1920x1080x24 +extension GLX')
if [ "${PLAYTEST_DISPLAY:-}" = existing ]; then
    : "${DISPLAY:?Set DISPLAY to the X session on the test machine.}"
    xvfb=()
fi
"${xvfb[@]}" glxinfo -B > "$evidence/logs/opengl.log" 2>&1 || true
"${xvfb[@]}" vulkaninfo --summary > "$evidence/logs/vulkan.log" 2>&1 || true

client_mods="$loader/run/mods"
lod_manifest="$client_mods/.playtest-lod-mods"
if [ -f "$lod_manifest" ]; then
    while IFS= read -r jar; do
        case "$jar" in */*|.*|*\\*) continue ;; *.jar) rm -f -- "$client_mods/$jar" ;; esac
    done < "$lod_manifest"
    rm -f -- "$lod_manifest"
fi
case "$profile" in
    distant-horizons-seedgen|voxy-seedgen)
        # The dedicated-server fixture is a control without either client renderer.
        bash tools/extramods.sh "$loader" "$client_mods"
        stage lod-setup 6m python3 "$automation_dir/playtest-lod.py" "$profile" "$mc" "$loader" "$client_mods" "$evidence/logs/lod-mods.json"
        ;;
esac

chmod +x gradlew
build_ok=0
for delay in 0 25 55; do
    if [ "$delay" -ne 0 ]; then
        echo "Retrying a transient dependency download error after ${delay}s."
        cp "$evidence/logs/build.log" "$evidence/logs/build-before-retry-${delay}.log"
        sleep "$delay"
    fi
    if stage build 40m ./gradlew ":${loader}:assemble" --console=plain; then
        build_ok=1
        break
    fi
    if ! grep -Eiq 'status code (429|502|503)|connection reset|read timed out|remote host terminated' "$evidence/logs/build.log"; then
        break
    fi
    if [ "${GITHUB_ACTIONS:-}" = true ] && [ -n "${GRADLE_USER_HOME:-}" ] &&
            grep -Fq 'repo.maven.apache.org/maven2' "$evidence/logs/build.log" &&
            grep -Fq 'status code 429' "$evidence/logs/build.log"; then
        mkdir -p "$GRADLE_USER_HOME/init.d"
        central_init="$GRADLE_USER_HOME/init.d/rtf-playtest-central.init.gradle"
        cp "$automation_dir/playtest-central.init.gradle" "$central_init"
        trap 'rm -f "$central_init"' EXIT
        echo "Maven Central rate-limited the runner. The next attempt will use its other official address."
    fi
done
[ "$build_ok" = 1 ] || exit 1
# Keep the real dedicated-server self-checks and height sampling. The long structure scan has its own workflow.
export SKIP_STRUCTURES=1 WEATHER=1
server_status=0
stage server 18m bash tools/servertest.sh "$loader" || server_status=$?
collect_server
result=$server_status

if [ -s "run/server-$loader/world/level.dat" ]; then
    # The original client test also captures scene targets that it finds near spawn.
    # These extra locations stay fixed across Minecraft versions and Enhanced commits.
    export SPOTS='0,0,150,25;1024,0,150,25'
    case "$profile" in
        distant-horizons-seedgen|voxy-seedgen)
            # Same bend from outside the vanilla view (480 blocks), then from inside it (120 blocks).
            SPOTS='3472,896,480,12;3472,897,120,20'
            ;;
    esac
    if ! stage world 13m "${xvfb[@]}" bash tools/clienttest.sh "$loader" world; then
        result=1
    fi
    collect_client world
else
    printf 'world\t125\t0\n' >> "$stages"
    result=1
fi

if [ "$suite" = full ]; then
    if ! stage gui 12m "${xvfb[@]}" bash tools/clienttest.sh "$loader" gui; then
        result=1
    fi
    collect_client gui
fi

exit "$result"
