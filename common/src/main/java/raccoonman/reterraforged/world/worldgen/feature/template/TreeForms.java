package raccoonman.reterraforged.world.worldgen.feature.template;

import java.util.SplittableRandom;
import raccoonman.reterraforged.world.worldgen.feature.template.TreeGeometry.Family;

/** Species-specific silhouettes. The returned voxels use the same axes and leaf distances as RTFT. */
final class TreeForms {
    static final int PER_STAGE = 40;
    static final int STAGES = 6;
    private static final int[] LOW = {2, 5, 9, 14, 19, 27};
    private static final int[] HIGH = {4, 8, 13, 18, 26, 40};
    private static final int[] NEIGHBORS = {1, -1, 32, -32, 1024, -1024};
    private static final double GOLDEN_ANGLE = Math.PI * (3 - Math.sqrt(5));
    private static final byte FOLIAGE = -1;
    private final byte[] blocks = new byte[41 * 1024];
    private final SplittableRandom random;
    private final int height;
    private final Family family;
    private final boolean wisteria;
    private final ForestGenome.Growth growth;
    private final Habit habit;

    // Families are shared with the imported catalogue. Keep its binary layout unchanged.
    enum Habit {
        NORMAL, CANES, FRONDS, JOSHUA, UMBRELLA, COLUMN, BOTTLE, FLOWERING, LOW, STILTS, SPIRE;

        static Habit of(String wood, Family family) {
            String path = wood.substring(wood.indexOf(':') + 1);
            return switch (path) {
                case "bamboo_log" -> CANES;
                case "joshua_log" -> JOSHUA;
                case "socotra_log" -> UMBRELLA;
                case "cypress_log", "sugi_log" -> COLUMN;
                case "baobab_log" -> BOTTLE;
                case "sakura_log", "magnolia_log", "jacaranda_log", "cherry_log" -> FLOWERING;
                case "small_oak_log", "saxaul_log", "olive_log", "holly_log" -> LOW;
                case "white_mangrove_log" -> STILTS;
                case "fir_log", "pine_log", "larch_log", "cedar_log" -> SPIRE;
                default -> family == Family.PALM ? FRONDS : NORMAL;
            };
        }
    }
    private final int stage;
    private int count;

    // Keep shrub features low. Regular forest trees can occasionally become veterans.
    static int stage(int height, int roll) {
        if (height <= 4) return roll < 75 ? 0 : 1;
        if (height >= 16) return roll < 1 ? 0 : roll < 4 ? 1 : roll < 13 ? 2 : roll < 40 ? 3 : roll < 82 ? 4 : 5;
        return roll < 8 ? 0 : roll < 22 ? 1 : roll < 52 ? 2 : roll < 84 ? 3 : roll < 98 ? 4 : 5;
    }

    static int[] generate(String wood, Family family, int index) {
        return generate(wood, family, index, false);
    }

    static int[] generate(String wood, Family family, int index, boolean inherited) {
        TreeForms tree = new TreeForms(wood, family, index, inherited);
        tree.grow();
        return tree.finish();
    }

    private TreeForms(String wood, Family family, int index, boolean inherited) {
        this.growth = inherited ? ForestGenome.sample(family.name(), ((long) wood.hashCode() << 32) ^ index ^ 0x931BF47BL) : null;
        this.random = new SplittableRandom(((long) wood.hashCode() << 32) ^ index ^ 0x4AB58BD15B781349L);
        this.family = family;
        this.habit = Habit.of(wood, family);
        this.wisteria = wood.endsWith(":wisteria_log");
        this.stage = index / PER_STAGE;
        int natural = random.nextInt(LOW[stage], HIGH[stage] + 1);
        this.height = switch (habit) {
            case CANES -> 3 + stage * 3 + random.nextInt(3);
            case JOSHUA -> 4 + stage * 2 + random.nextInt(3);
            case FRONDS -> 4 + stage * 4 + random.nextInt(4);
            case LOW -> 2 + stage * 2 + random.nextInt(2);
            default -> natural;
        };
    }

    private record Point(int x, int y, int z) {
        Point offset(double angle, double length, int rise) {
            return new Point(x + (int) Math.round(Math.cos(angle) * length), y + rise,
                z + (int) Math.round(Math.sin(angle) * length));
        }
    }

    private void grow() {
        Point origin = new Point(0, 0, 0);
        double angle = random.nextDouble(2 * Math.PI);
        if (habit == Habit.CANES) {
            bamboo();
            return;
        }
        if (habit == Habit.JOSHUA) {
            joshua(origin, angle);
            return;
        }
        if (habit == Habit.FRONDS) {
            palm(origin, angle);
            return;
        }
        if (stage == 0) {
            Point center = new Point(0, (height - 1) / 2, 0);
            branch(origin, center);
            tuft(center, random.nextDouble(1.55, 2.6), height - 1 - center.y + 0.45, false);
            for (int i = 0; i < 3; i++) {
                Point side = center.offset(angle + GOLDEN_ANGLE * i, random.nextDouble(0.8, 2.3), 0);
                tuft(side, random.nextDouble(1.15, 1.85), random.nextDouble(1.05, 1.7), false);
            }
            for (int y = center.y + 1; y < height; y++) leaf(0, y, 0);
            return;
        }

        boolean pine = family == Family.CONIFER || family == Family.REDWOOD;
        boolean flat = family == Family.SAVANNA || family == Family.BAOBAB || habit == Habit.UMBRELLA;
        int crownDepth = pine || flat ? 1 : Math.min(3, 1 + stage / 2);
        int top = height - 1 - crownDepth;
        int fork = Math.min(top - 1, Math.max(1, (int) (top * (growth == null ? random.nextDouble(0.33, 0.56) : growth.fork()))));
        if (habit == Habit.UMBRELLA || habit == Habit.BOTTLE) fork = Math.max(1, top * 3 / 5);
        if (habit == Habit.FLOWERING) fork = Math.max(1, top / 3);
        if (growth != null && stage >= 2 && habit != Habit.LOW && habit != Habit.STILTS)
            fork = Math.clamp(fork, Math.min(4, top - 1), Math.max(4, top - 1));
        double lean = pine ? 0 : random.nextDouble(0.1, growth == null ? 0.55 + stage * 0.34 : 0.36 + stage * 0.22);
        Point joint = origin.offset(angle, lean, fork);
        Point leader = joint.offset(angle + random.nextDouble(-1.4, 1.4), lean * 0.7, top - fork);
        branch(origin, joint);
        branch(joint, leader);
        if (stage >= 3 || (stage >= 2 && habit == Habit.STILTS)) {
            // The lower trunk flares around the anchor. Every foot is checked by the placer.
            int feet = stage == 5 || family == Family.BAOBAB || habit == Habit.STILTS ? 4 : growth == null ? stage - 2 : growth.roots();
            if (growth != null && habit != Habit.STILTS && habit != Habit.BOTTLE)
                feet = Math.min(feet, family == Family.SLENDER ? 1 : stage - 2);
            for (int i = 0; i < feet; i++) {
                Point root = origin.offset((i + stage) * Math.PI / 2, 1, 0);
                int rise = random.nextInt(1, stage);
                if (stage == 5 && family != Family.SLENDER) rise += growth == null ? fork / 2 : fork / 4;
                if (growth != null && habit != Habit.BOTTLE && habit != Habit.STILTS) rise = Math.min(rise, stage == 5 ? 4 : 2);
                rise = Math.min(rise, fork);
                Point trunk = along(origin, joint, rise / (double) fork);
                branch(root, new Point(trunk.x + root.x, rise, trunk.z + root.z));
                branch(trunk, new Point(trunk.x + root.x, rise, trunk.z + root.z));
                if (habit == Habit.STILTS) {
                    // A raised arch ending at a second checked contact point.
                    Point foot = new Point(root.x * 2, 0, root.z * 2);
                    branch(foot, new Point(root.x, 2, root.z));
                }
                branch(origin, root);
                if (stage == 5 && (i & 1) == 0) {
                    branch(root, new Point(root.x * 2, 0, root.z * 2));
                }
            }
        }
        if (habit == Habit.BOTTLE && stage >= 2) {
            for (int dy = 0; dy < fork; dy++) {
                Point p = along(origin, joint, dy / (double) fork);
                for (int j = 0; j < 4; j++) branch(p, p.offset(j * Math.PI / 2, 1, 0));
            }
        }
        if (growth != null && pine) {
            whorls(top, angle);
        } else if (growth != null && habit != Habit.LOW && habit != Habit.BOTTLE && habit != Habit.STILTS) {
            canopy(joint, leader, angle, flat);
        } else if (pine) {
            conifer(top, angle);
        } else {
            broadleaf(joint, leader, angle, flat);
        }
        for (int y = top + 1; y < height; y++) leaf(leader.x, y, leader.z);
    }

    // Shape coherent masses along the boughs. The final distance flood removes any unsupported fringe.
    private void canopy(Point joint, Point leader, double angle, boolean flat) {
        boolean birch = family == Family.SLENDER;
        boolean blossom = family == Family.BLOSSOM || habit == Habit.FLOWERING;
        boolean tropical = family == Family.TROPICAL, weeping = family == Family.WILLOW;
        int rise = Math.max(1, leader.y - joint.y);
        double extent = switch (stage) {
            case 1 -> 3.25;
            case 2 -> 4.7;
            case 3 -> 6.65;
            case 4 -> 9.0;
            default -> 11.5;
        };
        double shape = birch ? 0.72 : flat || blossom || family == Family.WIDE ? 1.08 : 0.95;
        double radius = Math.min(extent, Math.max(2.3, height * 0.47 * shape * growth.spread()));
        double leaf = Math.min(3.8, Math.max(1.55, radius * 0.46)) * growth.foliage();
        double depth = leaf * (flat ? 0.51 : birch ? 1.20 : blossom ? 0.64 : 0.84);
        double azimuth = angle + random.nextDouble(-0.5, 0.5);
        int limbs = Math.clamp(growth.branches() + stage + (birch ? 0 : 2), 4, 11);
        for (int i = 0; i < limbs; i++) {
            double t = (i + 0.5) / limbs;
            double a = azimuth + GOLDEN_ANGLE * i + random.nextDouble(-0.20, 0.20);
            Point fork = along(joint, leader, t * (flat ? 0.48 : 0.65));
            // A low, longer scaffold and short upward forks give the outside edge a stepped silhouette.
            double length = Math.max(1, (radius - leaf * 0.80) * (flat ? 1 : 1.12 - 0.39 * t))
                    * random.nextDouble(0.77, 1.18);
            int ty = joint.y + (int) Math.round(rise * (flat ? 0.88 + t * 0.12
                : 0.13 + t * 0.75 + random.nextDouble(-0.07, 0.07)));
            Point tip = fork.offset(a, length, Math.max(0, ty - fork.y));
            Point elbow = fork.offset(a + random.nextDouble(-0.39, 0.39), length * 0.49,
                (int) Math.round((tip.y - fork.y) * (birch ? 0.72 : 0.34)));
            branch(fork, elbow);
            branch(elbow, tip);
            double scale = random.nextDouble(0.83, 1.08);
            spray(tip, leaf * scale, depth * scale, a, weeping || tropical);
            if (stage >= 2) {
                Point pad = along(elbow, tip, 0.35);
                spray(pad, leaf * 0.83, depth * 0.77, a + 0.6, false);
            }
            if (stage >= 3 && (i & 1) == 0) {
                Point spur = elbow.offset(a + (random.nextBoolean() ? 1 : -1) * 0.94,
                        length * 0.57, Math.max(0, (tip.y - elbow.y) / 2));
                branch(elbow, spur);
                spray(spur, 0.70 * leaf, depth * 0.74, a, weeping);
            }
        }
        // Connect the lobes over the leader, leaving the lower fork and the first few trunk blocks readable.
        spray(along(joint, leader, 0.72), leaf * 1.16, Math.max(depth, 0.30 * rise), angle + 1, false);
        spray(leader, leaf * (birch ? 0.94 : 1.08), Math.max(depth, height - leader.y - 0.6), angle, false);
    }

    private void spray(Point centre, double width, double depth, double heading, boolean draped) {
        int r = (int) Math.ceil(width * 1.18);
        int h = (int) Math.ceil(depth);
        double along = Math.cos(heading), across = Math.sin(heading);
        double phase = random.nextDouble(-Math.PI, Math.PI);
        double tilt = random.nextDouble(-0.22, 0.22);
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            int x = centre.x + dx, z = centre.z + dz;
            if (Math.abs(x) > 14 || Math.abs(z) > 14) continue;
            double u = (dx * along + dz * across) / width;
            double v = (dx * across - dz * along) / (width * 0.91);
            double rim = u * u + v * v;
            double edge = 1 + 0.14 * Math.cos(3 * Math.atan2(v, u) + phase) + random.nextDouble(-0.09, 0.09);
            if (rim > edge + 0.04) continue;
            int bottom = height;
            for (int y = Math.max(stage >= 2 ? 3 : 2, centre.y - h); y <= Math.min(height - 1, centre.y + h); y++) {
                double dy = (y - centre.y) / depth - tilt * u;
                if (rim + dy * dy < edge + random.nextDouble(-0.06, 0.06)) {
                    leaf(x, y, z);
                    bottom = Math.min(bottom, y);
                }
            }
            if (draped && bottom < height && rim > 0.38 && stage >= 2
                    && random.nextDouble() < (family == Family.WILLOW ? 0.42 : 0.08)) {
                int end = bottom - random.nextInt(1, family == Family.WILLOW ? 6 : 3);
                for (int y = bottom - 1; y >= Math.max(2, end); y--) leaf(x, y, z);
            }
        }
    }

    private void whorls(int top, double angle) {
        boolean redwood = family == Family.REDWOOD;
        double widest = Math.clamp(height * (redwood ? 0.18 : 0.23) * growth.spread(), 2.05, 6.5);
        if (habit == Habit.COLUMN) widest = Math.min(2.25, widest);
        int start = Math.max(2, (int) Math.round(top * (redwood ? 0.41 : random.nextDouble(0.22, 0.34))));
        int step = height > 21 ? 4 : height > 13 ? 3 : 2;
        for (int y = start; y < top; y += step) {
            Point stem = new Point(0, y, 0);
            double envelope = Math.pow((top - y) / (double) (top - start), 0.76);
            double radius = 0.62 + (widest - 0.62) * envelope;
            int rays = Math.clamp(growth.branches() + (int) radius, 4, 9);
            for (int i = 0; i < rays; i++) {
                double a = angle + i * Math.PI * 2 / rays + random.nextDouble(-0.18, 0.18);
                double length = radius * random.nextDouble(0.8, 1.13);
                int drop = y > 3 && length >= 1.65 && random.nextDouble() < 0.63 ? 1 : 0;
                Point arm = stem.offset(a, Math.max(0, length - 1.68), 0);
                branch(stem, arm);
                // Each limb has a thick inner pad and one drooping, leaf-only tip.
                Point pad = stem.offset(a, length * 0.54, 0);
                spray(pad, Math.max(1.2, length * 0.46) * growth.foliage(), Math.max(1.14, step * 0.46), a, false);
                // Offset the side shoots vertically so young firs never read as a stack of flat discs.
                int side = random.nextBoolean() ? 1 : -1;
                Point tuft = stem.offset(a + 0.26 * side, length * 0.51, 1);
                leaf(tuft.x, y + 1, tuft.z);
                if (y > 3 && random.nextDouble() < 0.58) leaf(pad.x, y - 1, pad.z);
                Point end = stem.offset(a, length, -drop);
                Point mid = along(arm, end, 0.6);
                leaf(mid.x, y, mid.z);
                leaf(end.x, y, end.z);
                leaf(end.x, Math.max(1, end.y), end.z);
            }
            angle += GOLDEN_ANGLE;
        }
        spray(new Point(0, top - 1, 0), 1.21, 1.55, angle, false);
        leaf(0, top + 1, 0);
    }

    private void broadleaf(Point joint, Point leader, double angle, boolean flat) {
        boolean slender = family == Family.SLENDER;
        boolean draped = family == Family.WILLOW || family == Family.TROPICAL;
        double spread = switch (family) {
            case WIDE, BAOBAB, SAVANNA -> 0.42;
            case SLENDER -> 0.33;
            case WILLOW, BLOSSOM -> 0.38;
            default -> 0.38;
        };
        if (habit == Habit.FLOWERING || habit == Habit.UMBRELLA) spread = 0.48;
        if (habit == Habit.LOW) spread = 0.33;
        if (growth != null) spread *= growth.spread();
        double reach = Math.min(9.0, height * spread * random.nextDouble(0.91, 1.18));
        double size = Math.min(3.7, 1.08 + 0.5 * stage);
        double depth = size * (flat ? 0.49 : slender ? 0.92 : draped ? 0.62 : 0.74);
        int limbs = stage + (growth == null ? random.nextInt(2, 5) : growth.branches());
        if (habit == Habit.UMBRELLA) limbs += 3;
        if (habit == Habit.LOW) size *= 0.73;
        boolean forked = slender && random.nextInt(4) != 0;
        for (int i = 0; i < limbs; i++) {
            double heading = angle + i * GOLDEN_ANGLE + random.nextDouble(-0.36, 0.36);
            double length = reach * random.nextDouble(0.77, 1.08);
            double t = i / (double) limbs;
            int rise = leader.y - joint.y;
            int tipY = joint.y + (int) Math.round(rise * (flat ? random.nextDouble(0.73, 1.0)
                : forked ? random.nextDouble(0.59, 1.0) : 0.21 + t * 0.81 + random.nextDouble(-0.07, 0.07)));
            int lift = forked ? 0 : (int) Math.round(rise * t * 0.54);
            Point start = along(joint, leader, lift / (double) rise);
            Point tip = start.offset(heading, length, tipY - start.y);
            Point elbow = start.offset(heading + random.nextDouble(-0.5, 0.5), length * 0.49,
                (int) ((tipY - start.y) * (forked ? 0.76 : 0.36)));
            branch(start, elbow);
            branch(elbow, tip);
            double scale = flat || forked ? 1.04 : 0.68 + 0.5 * t;
            tuft(tip, size * scale * random.nextDouble(0.88, 1.13), depth * scale, draped);
            if (stage >= 3 && i % 2 == 0 && (t > 0.4 || flat || forked)) {
                Point split = elbow.offset(heading + 1.1, length * 0.53, Math.max(1, (tipY - elbow.y) / 2));
                branch(elbow, split);
                tuft(split, size * 0.68, depth * 0.74, draped);
            }
        }
        tuft(leader, size * 1.25, Math.max(depth, height - leader.y - 0.7), draped);
    }

    private void conifer(int top, double angle) {
        int start = (int) (top * (family == Family.REDWOOD ? 0.44 : random.nextDouble(0.2, 0.36)));
        double base = Math.min(5.4, top * random.nextDouble(0.12, 0.21));
        if (growth != null) base *= growth.spread();
        if (stage == 1) base = random.nextDouble(1.65, 2.6);
        if (habit == Habit.SPIRE && stage >= 2) {
            start = Math.max(2, top / 3);
            base *= 0.91;
        }
        if (habit == Habit.COLUMN) {
            start = Math.max(1, top / 7);
            base = Math.min(2.1, base * 0.7);
        }
        int step = stage >= 4 && habit != Habit.COLUMN ? 3 : 2;
        for (int y = Math.max(2, start); y < top; y += step) {
            double length = base * (top - y) / (top - Math.max(2, start));
            Point stem = new Point(0, y, 0);
            int branches = growth == null ? random.nextInt(3, 6) : growth.branches();
            for (int i = 0; i < branches; i++) {
                double heading = angle + i * 2 * Math.PI / branches;
                Point tip = stem.offset(heading, length * random.nextDouble(0.7, 1.15), 0);
                branch(stem, tip);
                tuft(tip, random.nextDouble(1.1, 1.55) + length * 0.24, 1.45 + length * 0.13, false);
            }
            angle += GOLDEN_ANGLE;
        }
        tuft(new Point(0, top, 0), 1.35, 1.85, false);
    }

    private void bamboo() {
        // A small cluster of independent, vertically continuous culms. No woody crossbars.
        int canes = random.nextInt(3, 6);
        int[] sites = {1, 3, 5, 7, 0, 2, 6, 8};
        for (int i = -1; i < canes - 1; i++) {
            int x = 0, z = 0;
            if (i >= 0) {
                int pick = random.nextInt(i, sites.length);
                int site = sites[pick];
                sites[pick] = sites[i];
                x = (site % 3 - 1) * 2;
                z = (site / 3 - 1) * 2;
            }
            int top = i < 0 ? height - 2 : random.nextInt(Math.max(1, height / 2 - 1), height - 1);
            branch(new Point(x, 0, z), new Point(x, top, z));
            leaf(x, top + 1, z);
            for (int y = top; y >= Math.max(1, top - 3); y--) {
                for (int j = 0; j < 4; j++) {
                    if (random.nextDouble() < (y == top ? 0.61 : 0.29)) {
                        Point p = new Point(x, y, z).offset(j * Math.PI / 2, 1, 0);
                        leaf(p.x, p.y, p.z);
                    }
                }
            }
        }
    }

    private void joshua(Point origin, double angle) {
        int shoulder = Math.max(1, height / 3);
        Point joint = new Point(0, shoulder, 0);
        branch(origin, joint);
        int arms = random.nextInt(2, 5);
        for (int i = 0; i < arms; i++) {
            double heading = angle + i * GOLDEN_ANGLE;
            Point elbow = joint.offset(heading, random.nextDouble(1.1, 2.1 + stage * 0.47), 0);
            int y = i == 0 ? height - 2 : random.nextInt(shoulder + 1, height - 1);
            Point tip = new Point(elbow.x, y, elbow.z);
            if (stage > 1 && i % 2 == 0 && y >= shoulder + 3) {
                Point bend = joint.offset(heading, 1, 1);
                elbow = new Point(elbow.x, shoulder + 1, elbow.z);
                branch(joint, bend);
                branch(bend, elbow);
            } else {
                branch(joint, elbow);
            }
            branch(elbow, tip);
            tuft(tip, random.nextDouble(1.12, 1.84), 1.36, false);
            leaf(tip.x, y + 1, tip.z);
        }
    }

    private void palm(Point origin, double angle) {
        // Fronds are foliage. Only a single curved stem is made from wood.
        Point leader = origin.offset(angle, random.nextDouble(0, 0.15 * height), height - 3);
        branch(origin, leader);
        int fronds = random.nextInt(7, 11);
        for (int i = 0; i < fronds; i++) {
            double heading = angle + i * GOLDEN_ANGLE;
            int length = stage == 0 ? random.nextInt(2, 4) : random.nextInt(4, 7);
            Point last = leader;
            for (int j = 1; j <= length; j++) {
                int rise = j < length - 1 ? 1 : j == length && length >= 4 ? -1 : 0;
                Point p = leader.offset(heading, j, rise);
                leaf(p.x, last.y, last.z);
                leaf(p.x, last.y, p.z);
                leaf(p.x, p.y, p.z);
                // A central rib broadens the base, then tapers down to a single tip.
                if (j <= 3 && length >= 4) {
                    leaf(p.x, leader.y, p.z);
                    Point blade = p.offset(heading + Math.PI / 2, 1, 0);
                    leaf(blade.x, blade.y, blade.z);
                }
                if (j == length && p.y > 1 && random.nextBoolean()) leaf(p.x, p.y - 1, p.z);
                last = p;
            }
        }
        leaf(leader.x, leader.y + 1, leader.z);
        leaf(leader.x, leader.y + 2, leader.z);
    }

    private static Point along(Point a, Point b, double fraction) {
        return new Point(a.x + (int) Math.round((b.x - a.x) * fraction),
            a.y + (int) Math.round((b.y - a.y) * fraction), a.z + (int) Math.round((b.z - a.z) * fraction));
    }

    // Connect each step face to face, including diagonals. Axis codes are stored plus one.
    private void branch(Point a, Point b) {
        int steps = Math.max(1, Math.max(Math.abs(a.y - b.y), Math.max(Math.abs(a.x - b.x), Math.abs(a.z - b.z))));
        Point previous = a;
        wood(a.x, a.y, a.z, 2);
        for (int step = 1; step <= steps; step++) {
            Point p = along(a, b, step / (double) steps);
            if (previous.y != p.y) wood(previous.x, p.y, previous.z, 2);
            if (previous.x != p.x) wood(p.x, p.y, previous.z, 1);
            if (previous.z != p.z) wood(p.x, p.y, p.z, 3);
            previous = p;
        }
    }

    private void wood(int x, int y, int z, int axis) {
        int pos = position(x, y, z);
        if (blocks[pos] == 0) count++;
        if (blocks[pos] <= 0) blocks[pos] = (byte) axis;
    }

    private static int position(int x, int y, int z) {
        return (y << 10) | ((z + 15) << 5) | (x + 15);
    }

    private void tuft(Point tip, double width, double depth, boolean draped) {
        if (growth != null) width *= growth.foliage();
        double rz = width * random.nextDouble(0.76, 1.18);
        int radius = (int) Math.ceil(Math.max(width, rz));
        int rise = (int) Math.ceil(depth);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int x = tip.x + dx;
                int z = tip.z + dz;
                if (Math.abs(x) > 14 || Math.abs(z) > 14) continue;
                double rim = dx * dx / (width * width) + dz * dz / (rz * rz);
                if (rim > 1.25) continue;
                int bottom = height;
                for (int y = Math.max(stage == 0 ? 0 : 1, tip.y - rise); y <= Math.min(height - 1, tip.y + rise); y++) {
                    double dy = (y - tip.y) / depth;
                    if (rim + dy * dy <= random.nextDouble(0.79, 1.24)) {
                        leaf(x, y, z);
                        bottom = Math.min(bottom, y);
                    }
                }
                if (draped && stage >= 2 && bottom < height && rim > 0.22
                        && random.nextDouble() < (family == Family.WILLOW ? 0.54 : 0.15)) {
                    int length = random.nextInt(wisteria ? 1 : 2, wisteria ? 6 : 7);
                    for (int y = bottom - 1; y >= Math.max(1, bottom - length); y--) leaf(x, y, z);
                }
            }
        }
    }

    private void leaf(int x, int y, int z) {
        int pos = position(x, y, z);
        if (blocks[pos] == 0) {
            blocks[pos] = FOLIAGE;
            count++;
        }
    }

    // Multi-source flood from all logs. Emit only foliage supported within Minecraft's six-block limit.
    private int[] finish() {
        int[] queue = new int[count];
        int tail = 0;
        for (int pos = 0; pos < height * 1024; pos++) {
            if (blocks[pos] > 0) queue[tail++] = pos;
        }
        for (int head = 0; head < tail; head++) {
            int pos = queue[head];
            int state = blocks[pos];
            int next = state <= 3 ? 4 : state + 1;
            if (next <= 9) {
                for (int delta : NEIGHBORS) {
                    int adjacent = pos + delta;
                    if (adjacent >= 0 && blocks[adjacent] == FOLIAGE) {
                        blocks[adjacent] = (byte) next;
                        queue[tail++] = adjacent;
                    }
                }
            }
            queue[head] = ((state - 1) << 16) | pos;
        }
        return java.util.Arrays.copyOf(queue, tail);
    }
}
