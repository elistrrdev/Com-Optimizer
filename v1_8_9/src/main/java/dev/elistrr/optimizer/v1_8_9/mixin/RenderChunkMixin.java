package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.ChunkRegions;
import dev.elistrr.optimizer.Handles;
import dev.elistrr.optimizer.v1_8_9.BlockLight;
import dev.elistrr.optimizer.v1_8_9.LitChunk;
import dev.elistrr.optimizer.v1_8_9.RegionVbo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "bht", remap = false)
public abstract class RenderChunkMixin implements ChunkRegions.Chunk, LitChunk {
    @Shadow(remap = false)
    private boolean o;
    private ChunkRegions.Slot[] optSlots;
    private int optX;
    private int optY;
    private int optZ;
    private boolean optOnlyLight;

    @ModifyConstant(method = "m()V", constant = @Constant(floatValue = 1.000001f), remap = false)
    private float optChunkOverlap(float scale) {
        return (float) ChunkRegions.OVERLAP;
    }

    @Inject(method = "a(Lcj;)V", at = @At("RETURN"), remap = false)
    private void optMoved(@Coerce Object pos, CallbackInfo ci) {
        try {
            optX = BlockLight.x(pos);
            optY = BlockLight.y(pos);
            optZ = BlockLight.z(pos);
        } catch (Throwable ex) {
            ChunkRegions.fail(ex);
        }
        if (optSlots != null) {
            for (ChunkRegions.Slot slot : optSlots) {
                ChunkRegions.free(slot);
            }
        }
    }

    @Inject(method = "a(Z)V", at = @At("HEAD"), remap = false)
    private void optWhyChanged(boolean changed, CallbackInfo ci) {
        optOnlyLight = changed && BlockLight.marking && (optOnlyLight || !o);
    }

    @Override
    public boolean optOnlyLight() {
        return optOnlyLight;
    }

    @Override
    public ChunkRegions.Slot optSlot(int layer) {
        if (optSlots == null) {
            optSlots = optFindSlots();
        }
        return optSlots[layer];
    }

    private ChunkRegions.Slot[] optFindSlots() {
        try {
            Object[] vbos = (Object[]) Handles.getter("bht", "m").invoke((Object) this);
            ChunkRegions.Slot[] slots = new ChunkRegions.Slot[vbos.length];
            for (int i = 0; i < slots.length; i++) {
                slots[i] = ((RegionVbo) vbos[i]).optRegionSlot();
            }
            return slots;
        } catch (Throwable ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Override
    public int optX() {
        return optX;
    }

    @Override
    public int optY() {
        return optY;
    }

    @Override
    public int optZ() {
        return optZ;
    }
}