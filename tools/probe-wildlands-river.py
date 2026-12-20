"""Add a paired river probe to a disposable Minecraft dev client. Never package the instrumented code."""
from pathlib import Path
root = Path("common/src/main/java/raccoonman/reterraforged")
client = root / "client/RTFClientTest.java"
s = client.read_text()
s = s.replace("mc.options.renderDistance().set(16);", "mc.options.renderDistance().set(8);")
s = s.replace('command(mc, "gamemode spectator");', 'command(mc, "gamemode creative");')
s = s.replace("search = server.submit(() -> findSpots(server));", """names = new String[]{"bend-a", "bend-b", "bend-return"};
					search = CompletableFuture.completedFuture(new float[][]{
						{2272.5F, 67, 64.5F, 180, 34}, {2080.5F, 67, 40.5F, 180, 34}, {2272.5F, 67, 64.5F, 180, 34}
					});""")
s = s.replace("if (wait > 0) {", """if (step >= 7 && step <= 11 && (step & 1) != 0 && wait > 0 && wait % 12 == 0) {
			float[] target = spots[(step-6) / 2];
			command(mc, String.format(java.util.Locale.ROOT, "tp @s %.1f 67 %.1f 180 34", target[0], target[2]));
		}
		if (wait > 0) {""")
s = s.replace("shoot(mc, names[i / 2]);", """if (measurement == null) {
							MinecraftServer server = mc.getSingleplayerServer();
							measurement = server.submit(() -> raccoonman.reterraforged.server.WildlandsFlowProbe.read(server.overworld(), (int) spot[0], (int) spot[2]));
							return;
						}
						if (!measurement.isDone()) return;
						RTFCommon.LOGGER.info("[RTF flow probe] {} {}", names[i / 2], measurement.join());
						measurement = null;
						shoot(mc, names[i / 2]);""")
s = s.replace("private static int step;", "private static CompletableFuture<String> measurement;\n	private static int step;")
assert s.count("[RTF flow probe]") == 1 and s.count("bend-return") == 1
client.write_text(s)
mixin = root / "mixin/current/MixinFlowingFluid.java"
text = mixin.read_text()
line = "Vec3 flow = callback.getReturnValue();"
assert text.count(line) == 1
mixin.write_text(text.replace(line,line+'\n		raccoonman.reterraforged.server.WildlandsFlowProbe.observe(flow);'))
(root / "server/WildlandsFlowProbe.java").write_text("""package raccoonman.reterraforged.server;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import raccoonman.reterraforged.world.current.RiverCurrentServer;
import raccoonman.reterraforged.world.current.RiverCurrent;

public final class WildlandsFlowProbe {
    private static volatile Thread reading;
    private static Vec3 before;
    public static void observe(Vec3 flow) {
        if (Thread.currentThread() == reading) before = flow;
    }
    public static String read(ServerLevel level, int x, int z) {
        var current = RiverCurrentServer.of(level);
        if (current == null || level.players().isEmpty()) return "FAIL no player or current";
        var player = level.players().get(0);
        if (Math.abs(player.getX()-x)>8 || Math.abs(player.getZ()-z)>8) return "FAIL outside river";
        int wet = 0, incoming = 0, reversed = 0, forward = 0, adverse = 0, noData = 0;
        for (int dx=-10; dx<=10; dx++) for (int dz=-10; dz<=10; dz++) {
            BlockPos p = new BlockPos(x+dx, 62, z+dz);
            var fluid = level.getFluidState(p);
            if (!fluid.isSource() || fluid.getType()!=Fluids.WATER) continue;
            boolean flat = true;
            for (Direction d:Direction.Plane.HORIZONTAL) {
                var adjacent = level.getFluidState(p.relative(d));
                if (!adjacent.isSource() || adjacent.getType()!=Fluids.WATER) flat=false;
            }
            if (!flat) continue;
            byte[] data = current.get(p.getX() >> 4, p.getZ() >> 4);
            int at = RiverCurrent.index(p.getX(), p.getZ());
            if (data == null || data.length==0 || (data[at]==0 && data[at+1]==0)) {noData++;continue;}
            before = null;
            reading = Thread.currentThread();
            Vec3 after;
            try { after = fluid.getFlow(level, p); } finally { reading = null; }
            if (before == null || before.y != 0) {noData++;continue;}
            wet++;
            if (before.x!=0 || before.z!=0) incoming++;
            if (before.x*data[at]+before.z*data[at+1]<0) reversed++;
            double dot = after.x*data[at]+after.z*data[at+1];
            if (dot>0) forward++;
            if (dot<0) adverse++;
        }
        return "x="+x+" z="+z+" flat="+wet+" incoming="+incoming+" reversed="+reversed+" downstream="+forward+" upstream="+adverse+" unsampled="+noData;
    }
}
""")
script = Path("tools/epic-playtest.sh")
text = script.read_text().replace("    terrain) ;;", "    terrain) mods=streams-reflowing ;;")
text = text.replace("    bash tools/servertest.sh fabric","    MODS=\"$mods\" STALL=420 bash tools/servertest.sh fabric")
start = text.index("    for shot in preset-screen")
end = text.index('    if [[ "$PROFILE" == voxy* ]]; then', start)
text = text[:start]+'''    for shot in preset-screen bend-a bend-b bend-return; do
        test -s "run/clienttest-fabric/rtf-$shot.png" || exit 1
    done
    grep -F '[RTF flow probe]' "$log" | tee run/epic/flow-probe.txt
    test "$(grep -c 'flat=[1-9]' run/epic/flow-probe.txt)" -eq 3
    if [[ "$EDITION" == updated ]]; then
        test "$(grep -c ' upstream=0 ' run/epic/flow-probe.txt)" -eq 3
    fi
''' + text[end:]
script.write_text(text)
