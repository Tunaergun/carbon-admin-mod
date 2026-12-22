package com.carbon.admin.client.mixin;

import com.carbon.admin.client.CarbonState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerZoomFreecamMixin {

	@Shadow
	@Final
	private Minecraft minecraft;

	@Shadow
	private double accumulatedDX;

	@Shadow
	private double accumulatedDY;

	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void carbon$handleZoomOrFreecamScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
		if (this.minecraft.gui.screen() != null) {
			return;
		}
		if (CarbonState.zoomActive && vertical != 0.0) {
			float factor = vertical > 0.0 ? 1.25f : 0.8f;
			CarbonState.zoomLevel = Math.clamp(CarbonState.zoomLevel * factor, 1.5f, 25.0f);
			ci.cancel();
			return;
		}
		if (CarbonState.freecam && vertical != 0.0) {
			CarbonState.freecamSpeed = Math.clamp(CarbonState.freecamSpeed + (float) (vertical * 0.15), 0.15f, 4.0f);
			CarbonState.notifyOverlay(this.minecraft, String.format("§dFreecam Hızı: §f%.2f", CarbonState.freecamSpeed));
			ci.cancel();
		}
	}

	@Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
	private void carbon$handleFreecamLook(double movementTime, CallbackInfo ci) {
		if (this.minecraft.gui.screen() != null) {
			return;
		}
		double zoomSens = CarbonState.currentZoomFactor > 1.05f
			? (1.0 / Math.pow(CarbonState.currentZoomFactor, 0.7))
			: 1.0;

		if (CarbonState.freecam) {
			double sens = 0.15 * zoomSens;
			CarbonState.freecamYaw += (float) (this.accumulatedDX * sens);
			CarbonState.freecamPitch = Math.clamp(CarbonState.freecamPitch + (float) (this.accumulatedDY * sens), -90.0f, 90.0f);
			this.accumulatedDX = 0.0;
			this.accumulatedDY = 0.0;
			ci.cancel();
		} else if (zoomSens < 0.999) {
			this.accumulatedDX *= zoomSens;
			this.accumulatedDY *= zoomSens;
		}
	}
}
