package com.freecampro.mixin;

import com.freecampro.Freecam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Freecam açıkken oyuncu vuramaz, kullanamaz, blok seçemez. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void freecam$attack(CallbackInfoReturnable<Boolean> cir) {
        if (Freecam.active) cir.setReturnValue(false);
    }

    @Inject(method = {"startUseItem", "pickBlockOrEntity"}, at = @At("HEAD"), cancellable = true)
    private void freecam$use(CallbackInfo ci) {
        if (Freecam.active) ci.cancel();
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void freecam$mine(boolean down, CallbackInfo ci) {
        if (Freecam.active) ci.cancel();
    }
}
