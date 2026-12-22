package com.carbon.admin.client.mixin;

import com.carbon.admin.client.CarbonState;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public class KeyboardInputFreecamMixin extends ClientInput {

	@Inject(method = "tick", at = @At("TAIL"))
	private void carbon$redirectFreecamInput(CallbackInfo ci) {
		if (CarbonState.freecam) {
			CarbonState.setFreecamInput(this.keyPresses);
			this.keyPresses = Input.EMPTY;
			this.moveVector = Vec2.ZERO;
		} else {
			CarbonState.setFreecamInput(Input.EMPTY);
		}
	}
}
