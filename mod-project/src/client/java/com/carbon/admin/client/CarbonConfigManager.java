package com.carbon.admin.client;

import com.carbon.admin.CarbonAdminMod;
import com.carbon.admin.CarbonSharedConfig;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CarbonConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("carbonadmin.json");

	public static final class ConfigData {
		public int themeIndex = 0;

		// Gorsel & 3B
		public boolean hudEnabled = true;
		public boolean minimapEnabled = true;
		public boolean fullbright = false;
		public boolean entityGlow = false;
		public boolean chestRadar = true;
		public boolean mobRadar = true;
		public boolean chestEspEnabled = true;
		public boolean oreEspEnabled = true;
		public int oreEspRadius = 32;
		public boolean oreFilterDiamond = true;
		public boolean oreFilterDebris = true;
		public boolean oreFilterEmerald = true;
		public boolean oreFilterRare = true;
		public boolean oreFilterGold = false;
		public boolean oreFilterIron = false;
		public boolean oreFilterRedLapis = false;
		public boolean oreFilterCopperCoal = false;
		public boolean beamsEnabled = true;
		public boolean healthBarsEnabled = true;
		public boolean autoToolEnabled = true;

		// Sunucu & Fizik
		public boolean veinMinerEnabled = true;
		public boolean hammer3x3Enabled = false;
		public boolean noFallEnabled = true;
		public boolean liquidWalkEnabled = false;
		public boolean itemMagnetEnabled = true;
		public boolean autoTorchEnabled = false;
		public boolean autoTotemEnabled = true;
		public boolean autoReplantEnabled = true;
		public boolean scaffoldEnabled = false;

		// Kaydiricilar
		public float flySpeedMultiplier = 1.0f;
		public float freecamSpeed = 0.85f;
		public int veinMinerLimit = 64;
		public int magnetRadius = 16;
		public int minimapScale = 2;

		// HUD & Minimap Konumlari (-1 = otomatik sag ust)
		public int hudX = 6;
		public int hudY = 6;
		public int minimapX = -1;
		public int minimapY = 8;

		// Dunya bazli sinirsiz waypointler & secili renk
		public int selectedWaypointColorIndex = 0;
		public Map<String, List<CarbonState.Waypoint>> worldWaypoints = new HashMap<>();

		// Son olum noktasi (boyut destekli)
		public boolean hasDeathPos = false;
		public double deathX = 0.0;
		public double deathY = 64.0;
		public double deathZ = 0.0;
		public String deathDimension = "minecraft:overworld";
	}

	private CarbonConfigManager() {}

	public static void load() {
		if (!Files.exists(CONFIG_PATH)) {
			return;
		}
		try {
			String raw = Files.readString(CONFIG_PATH, StandardCharsets.UTF_8);
			ConfigData d = GSON.fromJson(raw, ConfigData.class);
			if (d == null) {
				return;
			}

			CarbonState.themeIndex = Math.floorMod(d.themeIndex, CarbonTheme.values().length);
			CarbonState.hudEnabled = d.hudEnabled;
			CarbonState.minimapEnabled = d.minimapEnabled;
			CarbonState.fullbright = d.fullbright;
			CarbonState.entityGlow = d.entityGlow;
			CarbonState.chestRadar = d.chestRadar;
			CarbonState.mobRadar = d.mobRadar;
			CarbonState.chestEspEnabled = d.chestEspEnabled;
			CarbonState.oreEspEnabled = d.oreEspEnabled;
			CarbonState.oreEspRadius = Math.clamp(d.oreEspRadius, 16, 64);
			CarbonState.oreFilterDiamond = d.oreFilterDiamond;
			CarbonState.oreFilterDebris = d.oreFilterDebris;
			CarbonState.oreFilterEmerald = d.oreFilterEmerald;
			CarbonState.oreFilterRare = d.oreFilterRare;
			CarbonState.oreFilterGold = d.oreFilterGold;
			CarbonState.oreFilterIron = d.oreFilterIron;
			CarbonState.oreFilterRedLapis = d.oreFilterRedLapis;
			CarbonState.oreFilterCopperCoal = d.oreFilterCopperCoal;
			CarbonState.beamsEnabled = d.beamsEnabled;
			CarbonState.healthBarsEnabled = d.healthBarsEnabled;
			CarbonState.autoToolEnabled = d.autoToolEnabled;

			CarbonSharedConfig.veinMinerEnabled = d.veinMinerEnabled;
			CarbonSharedConfig.hammer3x3Enabled = d.hammer3x3Enabled;
			CarbonSharedConfig.noFallEnabled = d.noFallEnabled;
			CarbonSharedConfig.liquidWalkEnabled = d.liquidWalkEnabled;
			CarbonSharedConfig.itemMagnetEnabled = d.itemMagnetEnabled;
			CarbonSharedConfig.autoTorchEnabled = d.autoTorchEnabled;
			CarbonSharedConfig.autoTotemEnabled = d.autoTotemEnabled;
			CarbonSharedConfig.autoReplantEnabled = d.autoReplantEnabled;
			CarbonSharedConfig.scaffoldEnabled = d.scaffoldEnabled;

			CarbonSharedConfig.flySpeedMultiplier = Math.clamp(d.flySpeedMultiplier, 1.0f, 5.0f);
			CarbonState.freecamSpeed = Math.clamp(d.freecamSpeed, 0.15f, 4.0f);
			CarbonSharedConfig.veinMinerLimit = Math.clamp(d.veinMinerLimit, 16, 128);
			CarbonSharedConfig.magnetRadius = Math.clamp(d.magnetRadius, 6, 24);
			CarbonState.minimapScale = Math.clamp(d.minimapScale, 1, 3);

			CarbonState.hudX = Math.max(0, d.hudX);
			CarbonState.hudY = Math.max(0, d.hudY);
			CarbonState.minimapX = d.minimapX;
			CarbonState.minimapY = Math.max(0, d.minimapY);

			CarbonState.selectedWaypointColorIndex = Math.floorMod(d.selectedWaypointColorIndex, CarbonState.WAYPOINT_COLORS.length);
			CarbonState.hasDeathPos = d.hasDeathPos;
			CarbonState.deathX = d.deathX;
			CarbonState.deathY = d.deathY;
			CarbonState.deathZ = d.deathZ;
			CarbonState.deathDimension = (d.deathDimension == null || d.deathDimension.isBlank())
				? "minecraft:overworld"
				: d.deathDimension;

			CarbonState.worldWaypoints.clear();
			if (d.worldWaypoints != null) {
				for (Map.Entry<String, List<CarbonState.Waypoint>> e : d.worldWaypoints.entrySet()) {
					if (e.getValue() != null) {
						CarbonState.worldWaypoints.put(e.getKey(), new ArrayList<>(e.getValue()));
					}
				}
			}
			CarbonAdminMod.LOGGER.info("Carbon v3.5.1 ayarlari yuklendi: {}", CONFIG_PATH);
		} catch (Exception ex) {
			CarbonAdminMod.LOGGER.warn("Carbon ayar dosyasi okunamadi: {}", ex.getMessage());
		}
	}

	public static void save() {
		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			ConfigData d = new ConfigData();

			d.themeIndex = CarbonState.themeIndex;
			d.hudEnabled = CarbonState.hudEnabled;
			d.minimapEnabled = CarbonState.minimapEnabled;
			d.fullbright = CarbonState.fullbright;
			d.entityGlow = CarbonState.entityGlow;
			d.chestRadar = CarbonState.chestRadar;
			d.mobRadar = CarbonState.mobRadar;
			d.chestEspEnabled = CarbonState.chestEspEnabled;
			d.oreEspEnabled = CarbonState.oreEspEnabled;
			d.oreEspRadius = CarbonState.oreEspRadius;
			d.oreFilterDiamond = CarbonState.oreFilterDiamond;
			d.oreFilterDebris = CarbonState.oreFilterDebris;
			d.oreFilterEmerald = CarbonState.oreFilterEmerald;
			d.oreFilterRare = CarbonState.oreFilterRare;
			d.oreFilterGold = CarbonState.oreFilterGold;
			d.oreFilterIron = CarbonState.oreFilterIron;
			d.oreFilterRedLapis = CarbonState.oreFilterRedLapis;
			d.oreFilterCopperCoal = CarbonState.oreFilterCopperCoal;
			d.beamsEnabled = CarbonState.beamsEnabled;
			d.healthBarsEnabled = CarbonState.healthBarsEnabled;
			d.autoToolEnabled = CarbonState.autoToolEnabled;

			d.veinMinerEnabled = CarbonSharedConfig.veinMinerEnabled;
			d.hammer3x3Enabled = CarbonSharedConfig.hammer3x3Enabled;
			d.noFallEnabled = CarbonSharedConfig.noFallEnabled;
			d.liquidWalkEnabled = CarbonSharedConfig.liquidWalkEnabled;
			d.itemMagnetEnabled = CarbonSharedConfig.itemMagnetEnabled;
			d.autoTorchEnabled = CarbonSharedConfig.autoTorchEnabled;
			d.autoTotemEnabled = CarbonSharedConfig.autoTotemEnabled;
			d.autoReplantEnabled = CarbonSharedConfig.autoReplantEnabled;
			d.scaffoldEnabled = CarbonSharedConfig.scaffoldEnabled;

			d.flySpeedMultiplier = CarbonSharedConfig.flySpeedMultiplier;
			d.freecamSpeed = CarbonState.freecamSpeed;
			d.veinMinerLimit = CarbonSharedConfig.veinMinerLimit;
			d.magnetRadius = CarbonSharedConfig.magnetRadius;
			d.minimapScale = CarbonState.minimapScale;

			d.hudX = CarbonState.hudX;
			d.hudY = CarbonState.hudY;
			d.minimapX = CarbonState.minimapX;
			d.minimapY = CarbonState.minimapY;

			d.selectedWaypointColorIndex = CarbonState.selectedWaypointColorIndex;
			d.hasDeathPos = CarbonState.hasDeathPos;
			d.deathX = CarbonState.deathX;
			d.deathY = CarbonState.deathY;
			d.deathZ = CarbonState.deathZ;
			d.deathDimension = CarbonState.deathDimension;

			d.worldWaypoints = new HashMap<>(CarbonState.worldWaypoints);

			Files.writeString(CONFIG_PATH, GSON.toJson(d), StandardCharsets.UTF_8);
		} catch (Exception ex) {
			CarbonAdminMod.LOGGER.warn("Carbon ayar dosyasi kaydedilemedi: {}", ex.getMessage());
		}
	}
}
