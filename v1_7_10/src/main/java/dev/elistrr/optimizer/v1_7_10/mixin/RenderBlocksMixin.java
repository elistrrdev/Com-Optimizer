package dev.elistrr.optimizer.v1_7_10.mixin;

import dev.elistrr.optimizer.v1_7_10.BlockIcons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "blm", remap = false)
public abstract class RenderBlocksMixin {
    @Inject(method = "b(Laji;III)Z", at = @At("HEAD"), remap = false)
    private void optBeginBlock(@Coerce Object block, int x, int y, int z, CallbackInfoReturnable<Boolean> cir) {
        BlockIcons.begin(block, x, y, z);
    }

    @Inject(method = "b(Laji;III)Z", at = @At("RETURN"), remap = false)
    private void optEndBlock(@Coerce Object block, int x, int y, int z, CallbackInfoReturnable<Boolean> cir) {
        BlockIcons.end(this, block, x, y, z);
    }

    @Inject(method = "a(Laji;Lahl;IIII)Lrf;", at = @At("RETURN"), cancellable = true, remap = false)
    private void optBlockIcon(@Coerce Object block, @Coerce Object world, int x, int y, int z, int side, CallbackInfoReturnable<Object> cir) {
        Object icon = cir.getReturnValue();
        Object changed = BlockIcons.change(this, block, world, x, y, z, side, icon);
        if (changed != icon) {
            cir.setReturnValue(changed);
        }
    }

    @Inject(method = "a(Laji;II)Lrf;", at = @At("RETURN"), cancellable = true, remap = false)
    private void optPaneIcon(@Coerce Object block, int side, int meta, CallbackInfoReturnable<Object> cir) {
        Object icon = cir.getReturnValue();
        Object changed = BlockIcons.pane(this, icon);
        if (changed != icon) {
            cir.setReturnValue(changed);
        }
    }

    @Redirect(method = "k(Laji;III)Z", at = @At(value = "INVOKE", target = "Lbmh;a(DDDDD)V"), remap = false)
    private void optPaneVertex(@Coerce Object tessellator, double x, double y, double z, double u, double v) throws Throwable {
        BlockIcons.paneVertex(tessellator, x, y, z, u, v);
    }

    @Inject(method = {"c(Laji;DDDLrf;)V", "d(Laji;DDDLrf;)V"}, at = @At("HEAD"), remap = false)
    private void optTintNorthSouth(@Coerce Object block, double x, double y, double z, @Coerce Object icon, CallbackInfo ci) {
        BlockIcons.tintFace(this, icon, 0.8f);
    }

    @Inject(method = {"e(Laji;DDDLrf;)V", "f(Laji;DDDLrf;)V"}, at = @At("HEAD"), remap = false)
    private void optTintWestEast(@Coerce Object block, double x, double y, double z, @Coerce Object icon, CallbackInfo ci) {
        BlockIcons.tintFace(this, icon, 0.6f);
    }
}