package com.freecampro.mixin;

import com.freecampro.Freecam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private boolean detached;
    @Shadow protected abstract void setPosition(double x, double y, double z);
    @Shadow protected abstract void setRotation(float yRot, float xRot);

    @Inject(method = "alignWithEntity", at = @At("TAIL"))
    private void freecam$setup(float partialTick, CallbackInfo ci) {
        if (!Freecam.active) return;
        Freecam.update(partialTick);
        this.detached = true;
        setRotation(Freecam.yaw, Freecam.pitch);
        setPosition(Freecam.pos.x, Freecam.pos.y, Freecam.pos.z);
    }
}
