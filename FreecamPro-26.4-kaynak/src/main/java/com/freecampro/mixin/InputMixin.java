package com.freecampro.mixin;

import com.freecampro.Freecam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;

@Mixin(KeyboardInput.class)
public abstract class InputMixin extends ClientInput {
    @Inject(method = "tick", at = @At("TAIL"))
    private void freecam$freeze(CallbackInfo ci) {
        if (!Freecam.active) return;
        this.keyPresses = new Input(false, false, false, false, false, Freecam.sneakAtStart, false);
        this.moveVector = Vec2.ZERO;
    }
}
