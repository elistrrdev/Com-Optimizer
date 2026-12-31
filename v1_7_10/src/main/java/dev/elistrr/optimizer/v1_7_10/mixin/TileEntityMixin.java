package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.CullHolder;
import dev.elistrr.optimizer.CullState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(targets = "aor", remap = false)
public abstract class TileEntityMixin implements CullHolder {
    private CullState optCull;

    @Override
    public CullState optCullState() {
        if (optCull == null) {
            optCull = new CullState();
        }
        return optCull;
    }
}