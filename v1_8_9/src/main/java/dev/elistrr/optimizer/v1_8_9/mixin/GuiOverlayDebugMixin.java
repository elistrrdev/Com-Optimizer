package dev.elistrr.optimizer.v1_8_9.mixin;

import dev.elistrr.optimizer.AllocationTracker;
import dev.elistrr.optimizer.ComModBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(targets = "avv", remap = false)
public abstract class GuiOverlayDebugMixin {
    @Inject(method = "c()Ljava/util/List;", at = @At("RETURN"), remap = false)
    private void optFixAllocTracker(CallbackInfoReturnable<List<String>> cir) {
        if (!ComModBridge.fixF3AllocationRateTracker()) {
            return;
        }
        List<String> lines = cir.getReturnValue();
        if (lines == null) {
            return;
        }
        long rate = AllocationTracker.getAllocationRateMb();
        String label = "Allocation rate: " + rate + "MB/s";
        for (int i = 0; i < lines.size(); i++) {
            String s = lines.get(i);
            if (s != null && s.startsWith("Allocated:")) {
                lines.add(i + 1, label);
                return;
            }
        }
    }
}