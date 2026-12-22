package com.carbon.admin.client.mixin;

import com.carbon.admin.client.CarbonState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class EntityGlowMixin {

	@Shadow
	public LocalPlayer player;

	@Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
	private void carbon$highlightNearbyEntities(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (this.player == null || entity == this.player || !entity.isAlive()) {
			return;
		}
		if (entity instanceof ContainerEntity
			&& (CarbonState.chestEspEnabled || CarbonState.entityGlow)
			&& entity.distanceToSqr(this.player) <= 4624.0) {
			cir.setReturnValue(true);
			return;
		}
		if (CarbonState.entityGlow
			&& (entity instanceof Enemy || entity instanceof Player)
			&& entity.distanceToSqr(this.player) <= 4096.0) {
			cir.setReturnValue(true);
		}
	}
}
