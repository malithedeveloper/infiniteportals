import com.mojang.datafixers.Dynamic;
import java.lang.reflect.Field;
import net.minecraft.SharedConstants;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.BlockStateData;
import net.minecraft.util.datafix.fixes.References;

/**
 * Prints the snapshot's state for every block of the numbered worlds before 1.13: "ID:META STATE" per line, the
 * number and metadata as Minecraft 1.7.10 to 1.12.2 stored them and the state as the snapshot names it. It is the
 * game's own flattening (BlockStateData), brought up to the snapshot by its data fixer. The legacy build reads the
 * lines the other way round, to place the snapshot's blocks in those versions:
 *
 *   python3 tools/snapshot/snapshot.py oracle Legacy.java > legacy/src/main/resources/infiniteportals/legacy_blocks.txt
 */
public class Legacy {
    /** The data version BlockStateData writes, the first one with flattened blocks. */
    private static final int FLATTENED = 1451;

    public static void main(String[] args) throws Exception {
        java.io.PrintStream out = System.out;
        SharedConstants.IS_RUNNING_IN_IDE = true;
        Bootstrap.bootStrap();
        Field field = BlockStateData.class.getDeclaredField("MAP");
        field.setAccessible(true);
        Dynamic<?>[] map = (Dynamic<?>[]) field.get(null);
        int version = SharedConstants.getCurrentVersion().getWorldVersion();
        for (int key = 0; key < map.length; key++) {
            if (map[key] == null) continue;
            Dynamic<?> fixed = DataFixers.getDataFixer().update(References.BLOCK_STATE, map[key].convert(NbtOps.INSTANCE), FLATTENED, version);
            CompoundTag state = (CompoundTag) fixed.getValue();
            // The fixer marks states whose block entity decides the block (skulls, flower pots) for a later step.
            if (state.getString("Name").contains("%%")) continue;
            out.println((key >> 4) + ":" + (key & 15) + " " + BlockStateParser.serialize(NbtUtils.readBlockState(state)));
        }
    }
}
