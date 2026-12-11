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
    case "$profile" in
        distant-horizons-seedgen|voxy-seedgen)
            for file in DistantHorizons.toml seedgen.json voxyseedgen.json; do
                [ ! -f "$loader/run/config/$file" ] || cp "$loader/run/config/$file" "$evidence/logs/$mode-$file"
            done
            ;;
    esac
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

# Test the unmodified Voxy shaders. Use Zink only when its probe exposes GLSL 4.60.
voxy_env=()
if [ "$profile" = voxy-seedgen ] && [ "$LIBGL_ALWAYS_SOFTWARE" = 1 ] &&
        grep -q 'OpenGL core profile shading language version string: 4.50' "$evidence/logs/opengl.log" &&
        grep -q 'OpenGL renderer string: llvmpipe' "$evidence/logs/opengl.log"; then
    probe="$evidence/logs/opengl-zink.log"
    voxy_env=(MESA_LOADER_DRIVER_OVERRIDE=zink GALLIUM_DRIVER=zink)
    if ! "${xvfb[@]}" env "${voxy_env[@]}" glxinfo -B > "$probe" 2>&1 ||
            ! grep -q 'OpenGL core profile shading language version string: 4.60' "$probe"; then
        voxy_env=()
        echo "Zink did not expose GLSL 4.60. Retaining the default graphics driver."
    else
        printf '%s\n' "${voxy_env[@]}" > "$evidence/logs/voxy-renderer.txt"
    fi
fi
if [ "$profile" = voxy-seedgen ] && [ "$mc" = 1.21.11 ]; then
    # Loader 0.17.3 bundles MixinExtras 0.5.0, which casts Voxy SeedGen's
    # array of @At targets to a single node. Use the branch's test loader for this client only.
    client_loader=$(sed -n 's/^fabric_loader_test_version=//p' gradle.properties | tr -d '[:space:]')
    [[ "$client_loader" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || exit 2
    voxy_env+=("GRADLE_OPTS=${GRADLE_OPTS:-} -Dorg.gradle.project.fabric_loader_version=$client_loader")
    printf 'Voxy client Fabric Loader %s\n' "$client_loader" >> "$evidence/logs/environment.txt"
fi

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
central_init=
probe_dir=
cleanup_playtest() {
    if [ -n "$central_init" ]; then rm -f -- "$central_init"; fi
    if [ -n "$probe_dir" ]; then rm -rf -- "$probe_dir"; fi
}
trap cleanup_playtest EXIT
add_client_agent() {
    local agent=$1 release=$2
    [ -n "$probe_dir" ] || probe_dir=$(mktemp -d)
    javac --release "$release" -proc:none -d "$probe_dir" "$automation_dir/playtest/$agent.java"
    printf 'Premain-Class: %s\n' "$agent" > "$probe_dir/manifest"
    jar --create --file "$probe_dir/$agent.jar" --manifest "$probe_dir/manifest" -C "$probe_dir" "$agent.class"
    client_options+=" \"-javaagent:$probe_dir/$agent.jar\""
}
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
    if [ "$delay" -ne 55 ] && [ "${GITHUB_ACTIONS:-}" = true ] && [ -n "${GRADLE_USER_HOME:-}" ] &&
            grep -Eq '(repo\.maven\.apache\.org|repo1\.maven\.org)/maven2/' "$evidence/logs/build.log" &&
            grep -Fq 'status code 429' "$evidence/logs/build.log"; then
        if [ -z "$central_init" ]; then
            mkdir -p "$GRADLE_USER_HOME/init.d"
            central_init=$(mktemp "$GRADLE_USER_HOME/init.d/rtf-playtest-XXXXXX.gradle")
            cp "$automation_dir/playtest-central.init.gradle" "$central_init"
        fi
        export RTF_PLAYTEST_CENTRAL=repo1
        if grep -Fq 'repo1.maven.org/maven2/' "$evidence/logs/build.log"; then
            export RTF_PLAYTEST_CENTRAL=google
        fi
        echo "Maven Central rate limit. Retrying with $RTF_PLAYTEST_CENTRAL."
    fi
done
[ "$build_ok" = 1 ] || exit 1
# Keep the dedicated-server self-checks and height sampling for every profile.
# The standard run already covers the long weather scan on the same control world.
export SKIP_STRUCTURES=1 WEATHER=1
case "$profile" in
    distant-horizons-seedgen|voxy-seedgen) unset WEATHER ;;
esac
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
            # Hold camera X/Z at 1664/2400 across six 500-tick work intervals.
            # The target names differ so an early gap and its eventual fill can be compared.
            SPOTS='1664,1915,485,12;1664,1916,484,12;1664,1917,483,12;1664,1918,482,12;1664,1919,481,12;1664,1920,480,12'
            SPOTS+=';1664,1922,119,20;1664,1921,120,20'
            ;;
    esac
    # Allow the per-camera three-minute readiness deadline plus launch/IO overhead.
    world_limit=25m
    case "$profile" in distant-horizons-seedgen|voxy-seedgen) world_limit=45m ;; esac
    world_env=("${voxy_env[@]}")
    client_options=${JDK_JAVA_OPTIONS:-}
    case "$profile" in
        distant-horizons-seedgen|voxy-seedgen)
            # Both agents check rtf.clienttest and stay inactive in Gradle.
            if [ "$profile" = distant-horizons-seedgen ]; then add_client_agent SeedGenProbe 21; fi
            case "$mc" in 26.2|26.3) add_client_agent PlaytestPools 25 ;; esac
            if [ -n "$probe_dir" ]; then world_env+=("JDK_JAVA_OPTIONS=$client_options"); fi
            ;;
    esac
    if ! stage world "$world_limit" "${xvfb[@]}" env "${world_env[@]}" bash tools/clienttest.sh "$loader" world; then
        result=1
    fi
    collect_client world
    if [ "$profile" = distant-horizons-seedgen ]; then
        python3 -B "$automation_dir/playtest-lod.py" dh-storage "$loader/run/saves/rtf-test" > "$evidence/logs/dh-storage.json"
    fi
else
    printf 'world\t125\t0\n' >> "$stages"
    result=1
fi

if [ "$suite" = full ]; then
    if ! stage gui 12m "${xvfb[@]}" env "${voxy_env[@]}" bash tools/clienttest.sh "$loader" gui; then
        result=1
    fi
    collect_client gui
fi

exit "$result"
