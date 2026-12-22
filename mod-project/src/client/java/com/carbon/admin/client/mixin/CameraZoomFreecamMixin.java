package com.carbon.admin.client.mixin;

import com.carbon.admin.client.CarbonState;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
public abstract class CameraZoomFreecamMixin {

	@Shadow
	@Final
	private Minecraft minecraft;

	@Shadow
	private boolean detached;

	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	@Shadow
	protected abstract void setPosition(double x, double y, double z);

	@Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
	private void carbon$applyZoomFov(float partialTick, CallbackInfoReturnable<Float> cir) {
		CarbonState.updateSmoothZoom();
		if (CarbonState.currentZoomFactor > 1.01f) {
			float zoomed = cir.getReturnValueF() / CarbonState.currentZoomFactor;
			cir.setReturnValue(Math.clamp(zoomed, 1.8f, 110.0f));
		}
	}

	@Inject(method = "alignWithEntity", at = @At("TAIL"))
	private void carbon$applyFreecam(float partialTick, CallbackInfo ci) {
		if (CarbonState.freecam) {
			this.detached = true;
			double fx = Mth.lerp(partialTick, CarbonState.prevFreecamX, CarbonState.freecamX);
			double fy = Mth.lerp(partialTick, CarbonState.prevFreecamY, CarbonState.freecamY);
			double fz = Mth.lerp(partialTick, CarbonState.prevFreecamZ, CarbonState.freecamZ);
			this.setRotation(CarbonState.freecamYaw, CarbonState.freecamPitch);
			this.setPosition(fx, fy, fz);
		}
	}

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void carbon$disableOcclusionCullForXrayOrFreecam(CameraRenderState state, DeltaTracker deltaTracker, CallbackInfo ci) {
		if (CarbonState.freecam || CarbonState.isXrayPackActive(this.minecraft)) {
			state.smartCull = false;
		}
	}
}
