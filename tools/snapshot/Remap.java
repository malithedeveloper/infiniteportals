import java.nio.file.*;
import net.fabricmc.mappingio.MappingReader;
import net.fabricmc.mappingio.MappingWriter;
import net.fabricmc.mappingio.adapter.MappingSourceNsSwitch;
import net.fabricmc.mappingio.format.MappingFormat;
import net.fabricmc.mappingio.tree.MemoryMappingTree;
import net.fabricmc.tinyremapper.*;

public class Remap {
    public static void main(String[] a) throws Exception {
        Path jar = Paths.get(a[0]), map = Paths.get(a[1]), out = Paths.get(a[2]);
        MemoryMappingTree tree = new MemoryMappingTree();
        MappingReader.read(map, MappingFormat.PROGUARD_FILE, new MappingSourceNsSwitch(tree, "target"));
        Path tiny = Paths.get(a[2] + ".tiny");
        try (MappingWriter w = MappingWriter.create(tiny, MappingFormat.TINY_2_FILE)) { tree.accept(w); }
        TinyRemapper r = TinyRemapper.newRemapper()
            .withMappings(TinyUtils.createTinyMappingProvider(tiny, "target", "source"))
            .renameInvalidLocals(true).rebuildSourceFilenames(true).build();
        Files.deleteIfExists(out);
        try (OutputConsumerPath o = new OutputConsumerPath.Builder(out).build()) {
            o.addNonClassFiles(jar, NonClassCopyMode.FIX_META_INF, r);
            r.readInputs(jar);
            r.apply(o);
        } finally { r.finish(); }
    }
}
