package raccoonman.reterraforged.world.worldgen.feature.template;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import raccoonman.reterraforged.world.worldgen.feature.template.TreeGeometry.Family;

class WoodlandCheck {
    private static final int[] SIDES = {1, -1, 32, -32, 1024, -1024};

    // Fingerprint wood and foliage positions independent of draw order, rotation and reflection.
    static long verify(int[] shape, boolean bamboo) {
        byte[] cells = new byte[41 * 1024];
        int[] queue = new int[shape.length];
        int logs = 0, end = 0;
        long[] hashes = new long[8];
        for (int voxel : shape) {
            int p = voxel & 65535, code = voxel >>> 16;
            int x = (p & 31) - 15, z = ((p >> 5) & 31) - 15;
            assert Math.abs(x) <= 14 && Math.abs(z) <= 14 && cells[p] == 0 && code <= 8 && (p >>> 10) < 40;
            cells[p] = (byte) (code < 3 ? 1 : code - 1);
            if (code < 3) {
                logs++;
                if (p < 1024) queue[end++] = p;
                if (bamboo) {
                    assert code == 1 && (p < 1024 || cells[p - 1024] == 1);
                    assert cells[p - 1] != 1 && cells[p + 1] != 1 && cells[p - 32] != 1 && cells[p + 32] != 1;
                }
            }
            for (int b = 0; b < 8; b++) {
                int u = (b & 1) == 0 ? x : -x, w = (b & 2) == 0 ? z : -z;
                long a = ((p & ~1023) + (b < 4 ? u : w) * 32 + (b < 4 ? w : u)
                    + (code < 3 ? 65536 : 0)) * 0x9E3779B97F4A7C15L;
                a = (a ^ (a >>> 30)) * 0xbf58476d1ce4e5b9L;
                hashes[b] += a ^ (a >>> 27);
            }
        }
        assert cells[495] == 1 && shape.length > logs;
        for (int voxel : shape) {
            int p = voxel & 65535;
            if (cells[p] == 1) continue;
            boolean supported = false;
            for (int d : SIDES) if (p + d >= 0 && cells[p + d] == cells[p] - 1) supported = true;
            assert supported;
        }
        for (int j = 0; j < end; j++) cells[queue[j]] = 0;
        for (int j = 0; j < end; j++) {
            for (int d : SIDES) {
                int p = queue[j] + d;
                if (p >= 0 && cells[p] == 1) {
                    cells[p] = 0;
                    queue[end++] = p;
                }
            }
        }
        assert end == logs;
        return Arrays.stream(hashes).min().getAsLong();
    }

    public static void main(String[] args) throws Exception {
        Set<String> keys = new HashSet<>();
        int total = 0;
        for (String row : Files.readAllLines(Path.of(args[0]))) {
            String[] v = row.split("\t");
            if (!keys.add(v[0])) continue;
            Family family = Family.valueOf(v[2].toUpperCase(Locale.ROOT));
            Set<Long> hashes = new HashSet<>();
            for (int i = 0; i < TreeForms.STAGES * TreeForms.PER_STAGE; i++) {
                int[] tree = TreeForms.generate(v[0], family, i);
                int[] inherited = TreeForms.generate(v[0], family, i, true);
                verify(inherited, v[0].endsWith(":bamboo_log"));
                assert Arrays.equals(inherited, TreeForms.generate(v[0], family, i, true));
                assert hashes.add(verify(tree, v[0].endsWith(":bamboo_log"))) : v[0] + " " + i;
            }
            assert hashes.size() > 200;
            total += hashes.size();
        }
        int open = 0, core = 0, edge = 0;
        for (int x = -512; x < 512; x++) {
            for (int z = -512; z < 512; z++) {
                double cover = ForestDensity.grove(20261013L, x, z);
                assert cover >= 0 && cover <= 1;
                if (cover == 0) open++;
                else if (cover > 0.55) core++;
                else edge++;
            }
        }
        assert open > 750000 && core > 10000 && edge > core;
        assert ForestDensity.groveStage(1, 0, 99) == 5;
        assert ForestDensity.groveStage(1, 3, 99) <= 1;
        System.out.printf("%d woods, %d legacy and inherited forms each. Plains mask %d open, %d core, %d edge%n", keys.size(), total, open, core, edge);
    }
}
