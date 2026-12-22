package com.carbon.admin.client.mixin;

import com.carbon.admin.client.CarbonState;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
public class LightmapFullbrightMixin {

	@Inject(method = "extract", at = @At("TAIL"))
	private void carbon$applyInstantFullbright(LightmapRenderState state, float partialTick, CallbackInfo ci) {
		if (CarbonState.fullbright) {
			state.needsUpdate = true;
			state.brightness = 15.0f;
			state.nightVisionEffectIntensity = 1.0f;
			state.nightVisionColor = LightmapRenderStateExtractor.WHITE;
			state.darknessEffectScale = 0.0f;
		} else if (CarbonState.consumeFullbrightDirty()) {
			state.needsUpdate = true;
		}
	}
}
