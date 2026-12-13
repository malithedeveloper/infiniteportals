package com.malidev.infiniteportals.mixin;

// Before 1.15 the exit portal search looked at blocks, not points of interest (see PortalForcerMixin).
//? if >=1.15 {
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets neither portal blocks count as nether portals when the game looks for an exit portal, as in the snapshot. */
@Mixin(PoiTypes.class)
public interface PoiTypesInvoker {
    //? if >=1.19.3 {
    @Invoker("registerBlockStates")
    static void infiniteportals$registerBlockStates(Holder<PoiType> type, Set<BlockState> states) {
        throw new AssertionError();
    }
    //?} else {
    /*// Before 1.19.3 the game only registers a type's own states; Content puts the portal's into this map. Forge 43
    // keeps the type there, the game its holder, hence Object.
    @org.spongepowered.asm.mixin.gen.Accessor("TYPE_BY_STATE")
    static java.util.Map<BlockState, Object> infiniteportals$typeByState() {
        throw new AssertionError();
    }
    *///?}
}
//?}
