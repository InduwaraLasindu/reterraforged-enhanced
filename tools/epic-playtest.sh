#!/usr/bin/env bash
# Each renderer gets a separate world and mod directory on its own runner.
set -euo pipefail
mkdir -p run/epic
sed -i '/^org\.gradle\.java\.home=/d' gradle.properties
mc=$(sed -n 's/^minecraft_version=//p' gradle.properties | tr -d '[:space:]')
export JAVA="$JAVA_HOME/bin/java" SKIP_STRUCTURES=1 SKIP_SELFTEST=1 SEED=20261013
chmod +x gradlew
mods=
case "$PROFILE" in
    limits)
        for scale in 1 10; do
            PRESET="wildlands:$scale" PREVIEWMAP_ZOOM=$((14 + 2 * scale)) PREVIEWMAPS="level$scale wildlands:$scale" EXTREMES=1 bash tools/servertest.sh fabric
            python3 tools/epic-check.py fabric "$scale"
            mkdir -p "run/epic/level-$scale"
            cp -r run/server-fabric/{console.log,export.log,reterraforged-preset.zip} run/previewmap-fabric run/heights-fabric.txt "run/epic/level-$scale/"
        done
        exit 0 ;;
    c2me) mods=c2me-fabric ;;
    # A Streams plate calculation can be quiet for minutes before spawn finishes loading.
    streams) mods=streams-reflowing; export STALL=420 ;;
    terrain) ;;
    dh) mods=distanthorizons ;;
    voxy) mods=voxy ;;
    dh-seed) mods='distanthorizons distant-horizons-seedgen' ;;
    voxy-seed) mods='voxy voxy-seedgen' ;;
    *) exit 2 ;;
esac
for mod in $mods; do
    curl -fsSL --retry 3 "https://api.modrinth.com/v2/project/$mod/version?game_versions=%5B%22$mc%22%5D&loaders=%5B%22fabric%22%5D" -o "run/epic/$mod.json"
    if ! python3 -c 'import json,sys; a=json.load(open(sys.argv[1])); assert isinstance(a,list); sys.exit(0 if a else 1)' "run/epic/$mod.json"; then
        echo "UNAVAILABLE  $mod for Fabric $mc" | tee -a run/epic/status.txt "$GITHUB_STEP_SUMMARY"
        exit 0
    fi
done
# DH SeedGen 0.9.1 expects the field layout from the 3.3 release line.
# Pin only this pairing. Standalone DH continues to use the current release.
if [[ "$PROFILE" == dh-seed ]]; then
    case "$mc" in
        1.21.11) mods='distanthorizons@oNqCUHFk distant-horizons-seedgen@Fvs32diL' ;;
        26.3) mods='distanthorizons@TGgEbP9A distant-horizons-seedgen@7hGTqcL4' ;;
        1.21.1) mods='distanthorizons@9w34y8ai distant-horizons-seedgen@eiUO989f' ;;
    esac
fi
echo "$mods" > run/epic/requested.txt
export PRESET=wildlands
if [[ "$PROFILE" == c2me || "$PROFILE" == streams ]]; then
    MODS="$mods" STREAMSFLOW=1 bash tools/servertest.sh fabric
    python3 tools/checkwildlands.py fabric
    ls run/server-fabric/mods > run/epic/installed.txt
else
    bash tools/servertest.sh fabric
    sudo apt-get update -qq
    sudo apt-get install -y --no-install-recommends xvfb xauth mesa-vulkan-drivers libgl1-mesa-dri libglx-mesa0 libegl1 libegl-mesa0 libgles2 libopengl0 mesa-utils libopenal1 libflite1
    export LIBGL_ALWAYS_SOFTWARE=1 ALSOFT_DRIVERS=null STALL=480
    # Use the tested Fabric stack in this disposable client. The minimum loader
    # for 1.21.11 brings MixinExtras 0.5.0, which fails with Voxy SeedGen.
    for key in fabric_loader fabric_api; do
        tested=$(sed -n "s/^${key}_test_version=//p" gradle.properties | tr -d '[:space:]')
        if [[ -n "$tested" ]]; then
            echo "Wildlands client $key $tested"
            sed -i "s/^${key}_version=.*/${key}_version=$tested/" gradle.properties
        fi
    done
    sed -i 's/^networkTimeout=.*/networkTimeout=90000/' gradle/wrapper/gradle-wrapper.properties
    mkdir -p fabric/run
    [[ -f fabric/run/options.txt ]] || printf 'onboardAccessibility:false\ntutorialStep:none\npauseOnLostFocus:false\nguiScale:2\nrenderDistance:16\nsimulationDistance:5\n' > fabric/run/options.txt
    driver=$(find /usr/share/vulkan/icd.d -name 'lvp_icd*.json' -print -quit)
    export VK_DRIVER_FILES="$driver"
    export JDK_JAVA_OPTIONS="${JDK_JAVA_OPTIONS:-} -Drenderpearl.vulkan.allowcpudevice=true -Drtf.epicPreview=true"
    export BIOMES=minecraft:badlands,minecraft:forest,minecraft:beach
    # Use the measured peak in the world just saved as an extra camera target.
    export SPOTS=$(awk '$1=="summit" {print $2 "," $3 ",165,18"}' run/heights-fabric.txt)
    test -n "$SPOTS"
    export MODS="$mods"
    # Use a real software OpenGL implementation for Voxy. Never override the advertised GLSL version.
    if [[ "$PROFILE" == voxy* ]]; then
        export SDL_VIDEO_FORCE_EGL=1 SDL_VIDEO_X11_FORCE_EGL=1
        if [[ -n "$driver" ]]; then
            export MESA_LOADER_DRIVER_OVERRIDE=zink GALLIUM_DRIVER=zink LIBGL_KOPPER_DRI2=true
        fi
    fi
    if [[ "$PROFILE" == voxy* ]]; then
        xvfb-run -a -s '-screen 0 1920x1080x24 +extension GLX' bash -c 'glxinfo -B; eglinfo -B' > run/epic/graphics.log 2>&1 || true
    fi
    client() {
        xvfb-run -a -s '-screen 0 1920x1080x24 +extension GLX +render -noreset' bash tools/clienttest.sh fabric world
    }
    # Keep dependency failures distinct from in-game failures. Use the same
    # Central fallback as the main playtest, only within this hosted runner.
    log=run/clienttest-fabric/client.log
    for attempt in 1 2 3; do
        if client; then break; fi
        if [[ "$attempt" == 3 || ! -f "$log" ]] || grep -qE 'Loading Minecraft|\[RTF clienttest\]' "$log"; then exit 1; fi
        grep -Eiq 'status code (429|502|503)|Download.*(failed|timeout)|SocketTimeoutException|read timed out|connection reset' "$log" || exit 1
        cp "$log" "run/epic/download-$attempt.log"
        if [[ "${GITHUB_ACTIONS:-}" == true ]] && grep -qE 'repo.maven.apache.org.*429|status code 429' "$log" && grep -qF 'repo.maven.apache.org/maven2' "$log"; then
            initdir="${GRADLE_USER_HOME:-$HOME/.gradle}/init.d"
            mkdir -p "$initdir"
            cp tools/playtest-central.init.gradle "$initdir/rtf-playtest-central.init.gradle"
            echo "Retrying dependency resolution on the alternate Maven Central endpoint."
        fi
        sleep $((30 * attempt))
    done
    ls fabric/run/mods > run/epic/installed.txt
    if [[ "$PROFILE" == dh-seed ]]; then
        grep -E 'seedrenderer [0-9]' "$log"
        grep -E 'distanthorizons [0-9]' "$log"
        if grep -Eq 'Mixin apply for mod seedrenderer failed|InvalidAccessorException' "$log"; then exit 1; fi
    fi
    grep -F '[RTF clienttest] done' run/clienttest-fabric/client.log
    if grep -F '[RTF clienttest] FAIL' run/clienttest-fabric/client.log; then exit 1; fi
    for shot in preset-screen overview mountains river desert village minecraft-{badlands,beach,forest} "spot_${SPOTS%%,*}_$(cut -d, -f2 <<<"$SPOTS")"; do
        test -s "run/clienttest-fabric/rtf-$shot.png" || { echo "Missing capture: $shot"; exit 1; }
    done
    if [[ "$PROFILE" == voxy* ]]; then
        grep -Fi 'Initializing voxy instance' "$log" || { echo "No Voxy initialization in the log"; exit 1; }
    fi
fi
echo "Completed $PROFILE on $mc. Review the logs and images for LOD coverage." | tee -a run/epic/status.txt "$GITHUB_STEP_SUMMARY"
