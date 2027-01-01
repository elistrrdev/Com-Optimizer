package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.ChunkRegions;
import dev.elistrr.optimizer.v1_8_9.RegionVbo;
import java.nio.ByteBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "bmt", remap = false)
public abstract class VertexBufferMixin implements RegionVbo {
    private ChunkRegions.Slot optSlot;

    @Override
    public ChunkRegions.Slot optRegionSlot() {
        if (optSlot == null) {
            optSlot = new ChunkRegions.Slot();
        }
        return optSlot;
    }

    @Inject(method = "a(Ljava/nio/ByteBuffer;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void optUploadToRegion(ByteBuffer data, CallbackInfo ci) {
        if (ChunkRegions.take(data)) {
            ci.cancel();
        }
    }

    @Inject(method = "c()V", at = @At("HEAD"), remap = false)
    private void optLeaveRegion(CallbackInfo ci) {
        if (optSlot != null) {
            ChunkRegions.free(optSlot);
        }
    }
}