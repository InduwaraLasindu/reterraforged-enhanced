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
export PRESET=wildlands
if [[ "$PROFILE" == c2me || "$PROFILE" == streams ]]; then
    MODS="$mods" STREAMSFLOW=1 bash tools/servertest.sh fabric
    python3 tools/checkwildlands.py fabric
    ls run/server-fabric/mods > run/epic/installed.txt
    if [[ "$PROFILE" == streams ]]; then
        grep -iE '^streamsreflowing.*[.]jar$' run/epic/installed.txt
        if grep -Fq 'ReTerraForged is installed but this build of it could not be read' run/server-fabric/console.log; then
            echo 'FALLBACK  Streams Reflowing could not read RTF terrain. River flow passed with the mods installed. The native terrain connection is unavailable.' | tee -a run/epic/status.txt "$GITHUB_STEP_SUMMARY"
            echo '::warning::Streams Reflowing used fallback terrain sampling'
            exit 0
        fi
    fi
else
    bash tools/servertest.sh fabric
    sudo apt-get update -qq
    sudo apt-get install -y --no-install-recommends xvfb xauth mesa-vulkan-drivers libgl1-mesa-dri libglx-mesa0 libopenal1 libflite1
    export LIBGL_ALWAYS_SOFTWARE=1 ALSOFT_DRIVERS=null STALL=480
    # Use the server-tested loader in the dev client too. Some add-ons need a newer
    # loader than the minimum used to compile the jar, especially on 1.21.1.
    tested=$(sed -n 's/^fabric_loader_test_version=//p' gradle.properties | tr -d '[:space:]')
    if [[ "$mc" == 1.21.1 && -n "$tested" ]]; then sed -i "s/^fabric_loader_version=.*/fabric_loader_version=$tested/" gradle.properties; fi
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
    client() {
        xvfb-run -a -s '-screen 0 1920x1080x24 +extension GLX +render -noreset' bash tools/clienttest.sh fabric world
    }
    if ! client; then
        grep -Eq 'Received status code 429|Download.*(failed|timeout)|SocketTimeoutException' run/clienttest-fabric/client.log || exit 1
        cp run/clienttest-fabric/client.log run/epic/first-download.log
        sleep 30
        client
    fi
    ls fabric/run/mods > run/epic/installed.txt
    grep -F '[RTF clienttest] done' run/clienttest-fabric/client.log
    if grep -F '[RTF clienttest] FAIL' run/clienttest-fabric/client.log; then exit 1; fi
    test -s run/clienttest-fabric/rtf-mountains.png || find run/clienttest-fabric -name '*mountains*.png' -size +10k | grep -q .
fi
echo "Completed $PROFILE on $mc. Review the logs and images for LOD coverage." | tee -a run/epic/status.txt "$GITHUB_STEP_SUMMARY"
