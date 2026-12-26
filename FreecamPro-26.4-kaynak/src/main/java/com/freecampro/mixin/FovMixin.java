package com.freecampro.mixin;

import com.freecampro.Freecam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class FovMixin {
    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void freecam$zoom(float partialTick, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue((float) (cir.getReturnValueF() * Freecam.updateZoom()));
    }
}
