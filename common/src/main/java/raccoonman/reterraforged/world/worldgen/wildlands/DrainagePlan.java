package raccoonman.reterraforged.world.worldgen.wildlands;

import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Set;
import java.util.function.IntConsumer;
import java.util.zip.CRC32C;
import com.mojang.serialization.JsonOps;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;

/**
 * Optional Overworld cache for the existing finite upstream solver. A miss must
 * produce identical doubles, including at a plan boundary. No Minecraft chunks.
 */
public final class DrainagePlan {
    private static final int MAGIC=0x52544601;
    static final int SIDE=16;
    private static final int COUNT=SIDE*SIDE;
    // header, provider input digest, six doubles and one D8 link per node, CRC
    private static final int BYTES=12+32+COUNT*49+8;
    private final Path directory;
    // One directory snapshot per context. Distant terrain never probes the
    // filesystem on a hot cache miss. Missing tiles use the same solver.
    private static final int MAX_PAGES=4096;
    private static final Object PUBLISH_LOCK=new Object();
    private final Set<String> available=ConcurrentHashMap.newKeySet();
    private final Hillslope slopes;
    private final java.util.concurrent.atomic.AtomicReferenceArray<Page> pages =
        new java.util.concurrent.atomic.AtomicReferenceArray<>(64);
    private record Page(int x,int z,Hillslope.Soil[] soil,byte[] links) {}

    DrainagePlan(Path directory,Hillslope slopes) {
        this.directory=directory;
        this.slopes=slopes;
        if(Files.isDirectory(directory)) {
            try(var stream=Files.newDirectoryStream(directory,"*.bin")) {
                for(Path file:stream) {
                    if(available.size()>=MAX_PAGES)break;
                    available.add(file.getFileName().toString());
                }
            } catch(IOException | DirectoryIteratorException ignored) {
                available.clear();
            }
        }
    }

    private static MessageDigest digest() {
        try { return MessageDigest.getInstance("SHA-256"); }
        catch(NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }

    /** Called only for a requested map or an existing cache. The solver sees the folded terrain seed. */
    public static void attach(GeneratorContext ctx, boolean preview, int x, int z, IntConsumer progress) {
        var p=ctx.preset;
        var map=ctx.generator.getHeightmap();
        if(!p.miscellaneous().headwaters.continuousClimate() || !p.miscellaneous().epic()
            || map.landforms()==null) return;
        Path root=Path.of("reterraforged-cache","overworld","runoff-v1");
        if(!preview && !Files.isDirectory(root))return;
        var json=Preset.DIRECT_CODEC.encodeStart(JsonOps.INSTANCE,p).result();
        if(json.isEmpty())return;
        String key=ctx.seed.root()+"|"+json.get();
        Path dir=root.resolve(HexFormat.of().formatHex(digest().digest(key.getBytes(java.nio.charset.StandardCharsets.UTF_8))));
        if(!preview && !Files.isDirectory(dir))return;
        Hillslope slopes=map.landforms().transport(map);
        var plan=new DrainagePlan(dir,slopes);
        if(preview)plan.prepare(x,z,progress);
        slopes.plan=plan;
    }

    void prepare(int x,int z,IntConsumer progress) {
        int span=SIDE*slopes.pitch;
        int left=Math.floorDiv(x-span/2,span), north=Math.floorDiv(z-span/2,span);
        for(int n=0;n<4;n++) {
            int i=left+n%2,j=north+n/2;
            int base=n*SIDE;
            progress.accept(base);
            Page page=read(i,j);
            if(page==null) {
                page=new Page(i,j,new Hillslope.Soil[COUNT],new byte[COUNT]);
                for(int row=0;row<SIDE;row++) {
                    progress.accept(base+row);
                    for(int col=0;col<SIDE;col++) {
                        int a=i*SIDE+col,b=j*SIDE+row;
                        page.soil[row*SIDE+col]=slopes.node(a,b);
                        page.links[row*SIDE+col]=slopes.direction(a,b);
                    }
                }
                progress.accept(base+SIDE);
                write(page);
            }
            pages.set(slot(i,j),page);
        }
        progress.accept(4*SIDE);
    }

    private static int slot(int i,int j){return (i&7)+8*(j&7);}
    Hillslope.Soil lookup(int i,int j) {
        int x=Math.floorDiv(i,SIDE),z=Math.floorDiv(j,SIDE);
        int slot=slot(x,z);
        Page p=pages.get(slot);
        if(p==null || p.x!=x || p.z!=z) {
            p=read(x,z);
            if(p==null)p=new Page(x,z,null,null);
            pages.set(slot,p);
        }
        return p.soil==null?null:p.soil[Math.floorMod(j,SIDE)*SIDE+Math.floorMod(i,SIDE)];
    }

    private Path path(int x,int z){return directory.resolve(x+"_"+z+".bin");}

    // Include every resolved input, even with a datapack overriding noise under
    // the same ID. Incoming sediment adds one ring, the lee stencil reaches five west.
    private byte[] inputs(int x,int z) {
        MessageDigest md=digest();
        int r=slopes.steps+1;
        for(int j=-r-1;j<SIDE+r+1;j++)for(int i=-r-5;i<SIDE+r+1;i++) {
            long bits=Double.doubleToLongBits(slopes.height(x*SIDE+i,z*SIDE+j));
            for(int k=0;k<8;k++)md.update((byte)(bits>>>(8*k)));
        }
        return md.digest();
    }

    private Page read(int x,int z) {
        Path file=path(x,z);
        if(!available.contains(file.getFileName().toString()))return null;
        try(var stream=Files.newInputStream(file)) {
            byte[] raw=stream.readNBytes(BYTES+1);
            if(raw.length!=BYTES)return null;
            CRC32C crc=new CRC32C();
            crc.update(raw,0,BYTES-8);
            var b=java.nio.ByteBuffer.wrap(raw);
            if(crc.getValue()!=b.getLong(BYTES-8) || b.getInt()!=MAGIC || b.getInt()!=x || b.getInt()!=z)return null;
            byte[] signature=new byte[32];
            b.get(signature);
            if(!MessageDigest.isEqual(signature,inputs(x,z)))return null;
            var page=new Page(x,z,new Hillslope.Soil[COUNT],new byte[COUNT]);
            for(int n=0;n<COUNT;n++) {
                page.soil[n]=new Hillslope.Soil(b.getDouble(),b.getDouble(),b.getDouble(),b.getDouble(),b.getDouble(),b.getDouble());
                page.links[n]=b.get();
            }
            return page;
        } catch(IOException e) { return null; }
    }

    private void write(Page p) {
        var b=java.nio.ByteBuffer.allocate(BYTES);
        b.putInt(MAGIC).putInt(p.x).putInt(p.z).put(inputs(p.x,p.z));
        for(int n=0;n<COUNT;n++) {
            var s=p.soil[n];
            b.putDouble(s.cut()).putDouble(s.deposit()).putDouble(s.flow()).putDouble(s.lee())
                .putDouble(s.hard()).putDouble(s.slope()).put(p.links[n]);
        }
        CRC32C crc=new CRC32C();
        crc.update(b.array(),0,b.position());
        b.putLong(crc.getValue());
        try {
            Files.createDirectories(directory);
            Path tmp=Files.createTempFile(directory,"page-", ".tmp");
            try {
                Files.write(tmp,b.array());
                Path target=path(p.x,p.z);
                // Multiple editor jobs can start from the same directory snapshot.
                // Serialize only admission and publication, never terrain sampling.
                synchronized(PUBLISH_LOCK) {
                    if(!Files.exists(target) && full())return;
                    Files.move(tmp,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
                    if(available.size()<MAX_PAGES)available.add(target.getFileName().toString());
                }
            } finally { Files.deleteIfExists(tmp); }
        } catch(IOException | DirectoryIteratorException ignored) {
            // Read-only installations keep the exact in-memory solution.
        }
    }

    private boolean full() throws IOException {
        try(var files=Files.newDirectoryStream(directory,"*.bin")) {
            int count=0;
            for(Path ignored:files)if(++count>=MAX_PAGES)return true;
            return false;
        }
    }
}
