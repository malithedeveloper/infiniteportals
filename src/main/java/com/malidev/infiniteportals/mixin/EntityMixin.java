package com.malidev.infiniteportals.mixin;

//? if <1.21 && >=1.16 {
/*import com.malidev.infiniteportals.block.NeitherPortalBlock;
import com.malidev.infiniteportals.core.Portals;
import com.malidev.infiniteportals.world.GeneratedLevels;
import java.util.Optional;
import net.minecraft.BlockUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/^*
 * Before 1.21 the entity, not the portal, decides where a portal leads. As in the snapshot: a neither portal leads to
 * the dimension it stores and a nether portal in a generated dimension to the overworld; the exit is the nearest
 * portal within 128 blocks, only players build one, and x and z only change between the overworld and the nether.
 ^/
@Mixin(Entity.class)
abstract class EntityMixin {
    @Shadow protected BlockPos portalEntrancePos;

    //? if >=1.20 {
    @Shadow public abstract Level level();
    //?} else if >=1.18 {
    @Shadow public abstract Level getLevel();

    // Entity.level() came with 1.20.
    @Unique
    private Level level() {
        return getLevel();
    }
    //?} else {
    @Shadow public Level level;

    // Before 1.18 the level was only a field.
    @Unique
    private Level level() {
        return level;
    }
    //?}
    @Shadow public abstract double getX();
    @Shadow public abstract double getY();
    @Shadow public abstract double getZ();
    @Shadow public abstract Vec3 getDeltaMovement();
    //? if >=1.17 {
    @Shadow public abstract float getYRot();
    @Shadow public abstract float getXRot();
    //?} else {
    @Shadow public float yRot;
    @Shadow public float xRot;

    // Before 1.17 the rotations were only fields.
    @Unique
    private float getYRot() {
        return yRot;
    }

    @Unique
    private float getXRot() {
        return xRot;
    }
    //?}
    //? if >=1.18 {
    @Shadow protected abstract Optional<BlockUtil.FoundRectangle> getExitPortal(ServerLevel level, BlockPos from, boolean toNether, WorldBorder border);
    //?} else {
    @Shadow protected abstract Optional<BlockUtil.FoundRectangle> getExitPortal(ServerLevel level, BlockPos from, boolean toNether);
    //?}
    @Shadow protected abstract Vec3 getRelativePortalPosition(Direction.Axis axis, BlockUtil.FoundRectangle portal);
    //? if <1.19.3 {
    @Shadow public abstract net.minecraft.world.entity.EntityDimensions getDimensions(net.minecraft.world.entity.Pose pose);
    @Shadow public abstract net.minecraft.world.entity.Pose getPose();
    //?}

    /^* The portal the entity is going through, while it goes: what it stores, or the overworld; 0 for the game's rules. ^/
    @Unique private int infiniteportals$portal;

    @Redirect(method = "handleNetherPortal", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/server/MinecraftServer;getLevel(Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/server/level/ServerLevel;"))
    private ServerLevel infiniteportals$target(MinecraftServer server, ResourceKey<Level> key) {
        ServerLevel level = (ServerLevel) level();
        int portal = NeitherPortalBlock.Hooks.dimension(level, portalEntrancePos);
        if (portal == 0 && GeneratedLevels.isGenerated(level)) portal = Portals.OVERWORLD;
        infiniteportals$portal = portal;
        return portal == 0 ? server.getLevel(key) : GeneratedLevels.target(level, portal);
    }

    @Inject(method = "handleNetherPortal", at = @At("TAIL"))
    private void infiniteportals$done(CallbackInfo ci) {
        infiniteportals$portal = 0;
    }

    @Inject(method = "findDimensionEntryPoint", at = @At("HEAD"), cancellable = true)
    private void infiniteportals$exit(ServerLevel target, CallbackInfoReturnable<PortalInfo> cir) {
        int portal = infiniteportals$portal;
        // The end keeps the game's arrival on its platform.
        if (portal == 0 || target.dimension() == Level.END) return;
        int from = GeneratedLevels.id(level().dimension());
        double scale = Portals.scale(from, Portals.target(from, portal));
        WorldBorder border = target.getWorldBorder();
        //? if >=1.18 {
        BlockPos exit = border.clampToBounds(getX() * scale, getY(), getZ() * scale);
        cir.setReturnValue(getExitPortal(target, exit, false, border).map(found -> {
        //?} else {
        // Before 1.18 the game kept the exit 16 blocks inside the border itself.
        BlockPos exit = new BlockPos(net.minecraft.util.Mth.clamp(getX() * scale, Math.max(-2.9999872E7, border.getMinX() + 16.0), Math.min(2.9999872E7, border.getMaxX() - 16.0)),
            getY(), net.minecraft.util.Mth.clamp(getZ() * scale, Math.max(-2.9999872E7, border.getMinZ() + 16.0), Math.min(2.9999872E7, border.getMaxZ() - 16.0)));
        cir.setReturnValue(getExitPortal(target, exit, false).map(found -> {
        //?}
            BlockState entrance = level().getBlockState(portalEntrancePos);
            Direction.Axis axis = entrance.getOptionalValue(BlockStateProperties.HORIZONTAL_AXIS).orElse(Direction.Axis.X);
            BlockUtil.FoundRectangle around = BlockUtil.getLargestRectangleAround(portalEntrancePos, axis, 21, Direction.Axis.Y, 21,
                pos -> level().getBlockState(pos) == entrance);
            //? if >=1.19.3 {
            return PortalShape.createPortalInfo(target, found, axis, getRelativePortalPosition(axis, around), (Entity) (Object) this,
                getDeltaMovement(), getYRot(), getXRot());
            //?} else {
            return PortalShape.createPortalInfo(target, found, axis, getRelativePortalPosition(axis, around), getDimensions(getPose()),
                getDeltaMovement(), getYRot(), getXRot());
            //?}
        }).orElse(null));
    }
}
*///?} else if <1.16 {
/*import com.malidev.infiniteportals.block.NeitherPortalBlock;
import com.malidev.infiniteportals.core.Portals;
import com.malidev.infiniteportals.world.GeneratedLevels;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.pattern.BlockPattern;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/^*
 * Before 1.16 the game's portal travel was the snapshot's own: the entity notes the portal it walks into, then changes
 * dimension. As in the snapshot, a neither portal's shape is found with its own block, it leads to the dimension it
 * stores, and a nether portal in a generated dimension leads to the overworld; the game finds or builds the exit.
 ^/
@Mixin(Entity.class)
abstract class EntityMixin {
    @Shadow public Level level;

    /^* The number of the neither portal the entity walked into, until it goes through; 0 for any other portal. ^/
    @Unique private int infiniteportals$portal;

    @Redirect(method = "handleInsidePortal", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/NetherPortalBlock;getPortalShape(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/pattern/BlockPattern$BlockPatternMatch;"))
    //? if >=1.15 {
    private BlockPattern.BlockPatternMatch infiniteportals$entered(LevelAccessor world, BlockPos pos) {
    //?} else {
    // Before 1.15 the shape was a method of the portal block.
    private BlockPattern.BlockPatternMatch infiniteportals$entered(net.minecraft.world.level.block.NetherPortalBlock block, LevelAccessor world, BlockPos pos) {
    //?}
        infiniteportals$portal = NeitherPortalBlock.Hooks.dimension(level, pos);
        return NeitherPortalBlock.Hooks.shape(world, pos);
    }

    @Redirect(method = "handleNetherPortal", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;changeDimension(Lnet/minecraft/world/level/dimension/DimensionType;)Lnet/minecraft/world/entity/Entity;"))
    private Entity infiniteportals$travel(Entity entity, DimensionType type) {
        int portal = infiniteportals$portal;
        infiniteportals$portal = 0;
        if (portal == 0 && GeneratedLevels.isGenerated(level)) portal = Portals.OVERWORLD;
        if (portal == 0) return entity.changeDimension(type);
        DimensionType target = GeneratedLevels.target((ServerLevel) level, portal);
        return target == null ? null : entity.changeDimension(target);
    }
}
*///?}
