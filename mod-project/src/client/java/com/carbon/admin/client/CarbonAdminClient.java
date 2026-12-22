package com.carbon.admin.client;

import com.carbon.admin.CarbonAdminMod;
import com.carbon.admin.CarbonSharedConfig;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;

public class CarbonAdminClient implements ClientModInitializer {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
		CarbonAdminMod.id("controls")
	);

	private static KeyMapping openMenuKey;
	private static KeyMapping toggleXrayKey;
	private static KeyMapping toggleFullbrightKey;
	private static KeyMapping toggleHudKey;
	private static KeyMapping toggleMinimapKey;
	private static KeyMapping toggleFreecamKey;
	private static KeyMapping zoomKey;
	private static KeyMapping swapElytraKey;
	private static KeyMapping toggleChestEspKey;
	private static KeyMapping toggleOreEspKey;

	public static boolean isOpenMenuKey(net.minecraft.client.input.KeyEvent event) {
		return openMenuKey != null && openMenuKey.matches(event);
	}

	@Override
	public void onInitializeClient() {
		CarbonConfigManager.load();

		openMenuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.carbonadmin.open_menu",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_M,
			CATEGORY
		));

		toggleXrayKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.carbonadmin.toggle_xray",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_X,
			CATEGORY
		));

		toggleFullbrightKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.carbonadmin.toggle_fullbright",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_B,
			CATEGORY
		));

		toggleHudKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.carbonadmin.toggle_hud",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_H,
			CATEGORY
		));

		toggleMinimapKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.carbonadmin.toggle_minimap",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_N,
			CATEGORY
		));

		toggleFreecamKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.carbonadmin.toggle_freecam",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_V,
			CATEGORY
		));

		zoomKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.carbonadmin.zoom",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_C,
			CATEGORY
		));

		swapElytraKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.carbonadmin.swap_elytra",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_Y,
			CATEGORY
		));

		toggleChestEspKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.carbonadmin.toggle_chest_esp",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_K,
			CATEGORY
		));

		toggleOreEspKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key.carbonadmin.toggle_ore_esp",
			InputConstants.Type.KEYBOARD,
			InputConstants.KEY_O,
			CATEGORY
		));

		HudElementRegistry.attachElementBefore(
			VanillaHudElements.CHAT,
			CarbonAdminMod.id("hud"),
			CarbonHudOverlay::extract
		);

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openMenuKey.consumeClick()) {
				if (client.player != null) {
					client.setScreenAndShow(new CarbonAdminScreen());
				}
			}
			while (toggleXrayKey.consumeClick()) {
				CarbonState.toggleXrayPack(client);
			}
			while (toggleFullbrightKey.consumeClick()) {
				CarbonState.toggleFullbright(client);
			}
			while (toggleHudKey.consumeClick()) {
				CarbonState.hudEnabled = !CarbonState.hudEnabled;
				CarbonConfigManager.save();
				CarbonState.notifyOverlay(client, CarbonState.hudEnabled ? "§a§lCarbon HUD: AÇIK" : "§c§lCarbon HUD: KAPALI");
			}
			while (toggleMinimapKey.consumeClick()) {
				CarbonState.minimapEnabled = !CarbonState.minimapEnabled;
				CarbonConfigManager.save();
				CarbonState.notifyOverlay(client, CarbonState.minimapEnabled ? "§a§lMinimap: AÇIK" : "§c§lMinimap: KAPALI");
			}
			while (toggleFreecamKey.consumeClick()) {
				CarbonState.toggleFreecam(client);
			}
			while (swapElytraKey.consumeClick()) {
				CarbonState.queueServerAction(client, CarbonSharedConfig.ACTION_SWAP_ELYTRA, null);
			}
			while (toggleChestEspKey.consumeClick()) {
				CarbonState.chestEspEnabled = !CarbonState.chestEspEnabled;
				CarbonConfigManager.save();
				CarbonState.notifyOverlay(client, CarbonState.chestEspEnabled ? "§6§l3B Sandık X-Ray: AÇIK" : "§c§l3B Sandık X-Ray: KAPALI");
			}
			while (toggleOreEspKey.consumeClick()) {
				CarbonState.oreEspEnabled = !CarbonState.oreEspEnabled;
				CarbonOreScanner.markDirty();
				CarbonConfigManager.save();
				CarbonState.notifyOverlay(client, CarbonState.oreEspEnabled ? "§b§l3B Maden X-Ray: AÇIK" : "§c§l3B Maden X-Ray: KAPALI");
			}

			CarbonState.zoomActive = (client.gui.screen() == null && zoomKey.isDown());

			CarbonState.onClientTick(client);
		});

		CarbonAdminMod.LOGGER.info("Carbon Admin Client v3.5.1 (Reset Defaults) hazir!");
	}
}
