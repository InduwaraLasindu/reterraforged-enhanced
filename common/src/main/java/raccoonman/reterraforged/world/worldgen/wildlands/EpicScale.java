package raccoonman.reterraforged.world.worldgen.wildlands;

/** Top is exclusive. Minecraft reserves a section at either end of its packed Y range. */
public record EpicScale(int level, int top, int depth, int biomeSize) {
    private static final EpicScale[] LEVELS = {
        new EpicScale(1, 320, 64, 225),     new EpicScale(2, 432, 80, 340),
        new EpicScale(3, 576, 112, 480),    new EpicScale(4, 720, 160, 680),
        new EpicScale(5, 896, 240, 960),    new EpicScale(6, 1088, 352, 1320),
        new EpicScale(7, 1312, 544, 1780),  new EpicScale(8, 1552, 800, 2320),
        new EpicScale(9, 1792, 1248, 3050), new EpicScale(10, 2032, 2032, 4096)
    };

    public static EpicScale of(int level) {
        if (level < 1 || level > LEVELS.length) throw new IllegalArgumentException("Wildlands scale must be 1–10");
        return LEVELS[level - 1];
    }

    public int snowLine(int sea) {
        return sea + Math.round((top - sea) * 0.54F);
    }
}
