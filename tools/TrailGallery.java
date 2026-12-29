import java.util.*;
import java.io.*;
import java.nio.file.*;
import java.util.zip.GZIPOutputStream;
import raccoonman.reterraforged.world.worldgen.feature.template.SculptedCrown;

/** Emit compressed little-endian voxel triples for the standalone shape viewer. */
public class TrailGallery {
    public static void main(String[] args) throws IOException {
        var rows = new TreeMap<String,String>();
        for (String line : Files.readAllLines(Path.of("common/src/main/resources/reterraforged/enhanced_trees/palettes.tsv"))) {
            var f=line.split("\t");
            rows.putIfAbsent(f[0],f[2].toUpperCase(Locale.ROOT));
        }
        rows.put("minecraft:mangrove_log","ROUND");
        rows.put("minecraft:pale_oak_log","ROUND");
        for (var entry:rows.entrySet()) {
            String id=entry.getKey();
            var style=SculptedCrown.style(id,entry.getValue());
            for(int b=0;b<6;b++) for(int v=0;v<SculptedCrown.VARIANTS;v++) {
                var bytes=new ByteArrayOutputStream();
                try(var out=new GZIPOutputStream(bytes)) {
                    for(int cell:SculptedCrown.grove(style,b,v,id)) {
                        out.write(cell);
                        out.write(cell>>>8);
                        out.write(cell>>>16);
                    }
                }
                System.out.println(id+" "+Base64.getEncoder().encodeToString(bytes.toByteArray()));
            }
        }
    }
}
