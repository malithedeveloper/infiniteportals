package com.malidev.infiniteportals.mixin.client;

// Entities have render states from 1.21.2.
//? if >=1.21.2 {
import com.malidev.infiniteportals.client.EntityTint;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
abstract class LivingEntityRenderStateMixin implements EntityTint {
    @Unique private int infiniteportals$tint = -1;

    @Override
    public int infiniteportals$tint() {
        return infiniteportals$tint;
    }

    @Override
    public void infiniteportals$setTint(int tint) {
        infiniteportals$tint = tint;
    }
}
//?}
