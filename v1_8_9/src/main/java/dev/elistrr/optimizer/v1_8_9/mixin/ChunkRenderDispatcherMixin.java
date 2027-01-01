package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.ChunkThreads;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(targets = "bho", remap = false)
public abstract class ChunkRenderDispatcherMixin {
    @ModifyConstant(method = "<init>()V", constant = @Constant(intValue = 2), require = 1, remap = false)
    private int optWorkers(int workers) {
        return ChunkThreads.workers();
    }

    @ModifyConstant(method = "<init>()V", constant = @Constant(intValue = 5), require = 2, remap = false)
    private int optBuffers(int buffers) {
        return ChunkThreads.buffers();
    }

    @ModifyConstant(method = "b()V", constant = @Constant(intValue = 5), require = 1, remap = false)
    private int optBuffersToCollect(int buffers) {
        return ChunkThreads.buffers();
    }
}