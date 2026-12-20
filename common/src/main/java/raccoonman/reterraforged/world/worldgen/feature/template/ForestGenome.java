package raccoonman.reterraforged.world.worldgen.feature.template;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.SplittableRandom;

/** A versioned, immutable trait catalogue. Only the procedural provider samples it. */
final class ForestGenome {
    record Range(int min, int max) {
        static Range read(String column, int low, int high) {
            String[] pair = column.split("-", -1);
            if (pair.length != 2) throw new IllegalArgumentException("Expected min-max");
            int min = Integer.parseInt(pair[0]), max = Integer.parseInt(pair[1]);
            if (min < low || max > high || min > max) throw new IllegalArgumentException("Invalid trait " + column);
            return new Range(min, max);
        }

        int draw(SplittableRandom rng) {
            return rng.nextInt(min, max + 1);
        }
    }

    record Traits(Range roots, Range fork, Range branches, Range spread, Range leaves) {
        Growth sample(long seed) {
            var rng = new SplittableRandom(seed);
            return new Growth(roots.draw(rng), fork.draw(rng) * 0.01, branches.draw(rng),
                spread.draw(rng) * 0.01, leaves.draw(rng) * 0.01);
        }
    }

    record Growth(int roots, double fork, int branches, double spread, double foliage) {}

    private ForestGenome() {}

    static Map<String, Traits> parse(BufferedReader in) throws IOException {
        if (!"RTF-forest-v1".equals(in.readLine())) throw new IllegalArgumentException("Unknown genome schema");
        Map<String, Traits> profiles = new HashMap<>();
        String line;
        while ((line = in.readLine()) != null) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] p = line.split("\\s+");
            if (p.length != 7 || profiles.size() >= 128 || profiles.containsKey(p[0]))
                throw new IllegalArgumentException("Invalid or duplicate genome " + line);
            // A parent must already be resolved. Forward references and cycles are impossible.
            Traits parent = profiles.get(p[1]);
            if (parent == null && !p[1].equals("-")) throw new IllegalArgumentException("Unknown parent " + p[1]);
            profiles.put(p[0], new Traits(
                p[2].equals("*") && parent != null ? parent.roots : Range.read(p[2], 1, 4),
                p[3].equals("*") && parent != null ? parent.fork : Range.read(p[3], 25, 70),
                p[4].equals("*") && parent != null ? parent.branches : Range.read(p[4], 2, 7),
                p[5].equals("*") && parent != null ? parent.spread : Range.read(p[5], 65, 115),
                p[6].equals("*") && parent != null ? parent.leaves : Range.read(p[6], 75, 115)));
        }
        if (!profiles.containsKey("BASE")) throw new IllegalArgumentException("Missing BASE");
        return Map.copyOf(profiles);
    }

    private static final class Library {
        static final Map<String, Traits> PROFILES = load();

        private static Map<String, Traits> load() {
            var stream = ForestGenome.class.getResourceAsStream("/reterraforged/enhanced_trees/genomes.tsv");
            if (stream != null) {
                try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    return parse(reader);
                } catch (IOException | IllegalArgumentException ex) {
                    System.getLogger(ForestGenome.class.getName()).log(System.Logger.Level.WARNING,
                        "Invalid tree genome catalogue, using the built-in growth ranges", ex);
                }
            }
            return Map.of();
        }
    }

    static Growth sample(String family, long seed) {
        var map = Library.PROFILES;
        var traits = map.getOrDefault(family, map.get("BASE"));
        return traits == null ? null : traits.sample(seed);
    }
}
