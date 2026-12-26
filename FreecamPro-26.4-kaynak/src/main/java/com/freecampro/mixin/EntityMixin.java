package com.freecampro.mixin;

import com.freecampro.Freecam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void freecam$turn(double dYaw, double dPitch, CallbackInfo ci) {
        if (!Freecam.active || (Object) this != Minecraft.getInstance().player) return;
        Freecam.yaw += (float) (dYaw * 0.15 * Freecam.zoom);
        Freecam.pitch = Math.clamp(Freecam.pitch + (float) (dPitch * 0.15 * Freecam.zoom), -90f, 90f);
        ci.cancel();
    }
}
