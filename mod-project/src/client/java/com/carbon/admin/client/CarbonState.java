package com.carbon.admin.client;

import com.carbon.admin.CarbonSharedConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.entity.TrappedChestBlockEntity;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class CarbonState {
	// Tema & Arayuz
	public static int themeIndex = 0;
	public static int activeAdminTab = 0;
	public static int explorerSubTab = 0; // 0 = 3B Maden X-Ray, 1 = Yapi & Biyom Bulucu
	public static int waypointPage = 0;

	// Gorsel, 3B & HUD
	public static boolean hudEnabled = true;
	public static boolean minimapEnabled = true;
	public static boolean fullbright = false;
	public static boolean entityGlow = false;
	public static boolean chestRadar = true;
	public static boolean mobRadar = true;
	public static boolean chestEspEnabled = true;
	public static boolean oreEspEnabled = true;
	public static int oreEspRadius = 32; // 16..48
	public static volatile boolean oreFilterDiamond = true;
	public static volatile boolean oreFilterDebris = true;
	public static volatile boolean oreFilterEmerald = true;
	public static volatile boolean oreFilterRare = true;      // Budding Amethyst & End Portal Frame
	public static volatile boolean oreFilterGold = false;
	public static volatile boolean oreFilterIron = false;
	public static volatile boolean oreFilterRedLapis = false; // Redstone & Lapis
	public static volatile boolean oreFilterCopperCoal = false;
	public static boolean beamsEnabled = true;
	public static boolean healthBarsEnabled = true;
	public static boolean autoToolEnabled = true;
	public static int minimapScale = 2; // 1=45m, 2=90m, 3=135m

	// Ozel HUD & Minimap ekran konumlari (-1 = otomatik sag ust)
	public static int hudX = 6;
	public static int hudY = 6;
	public static int minimapX = -1;
	public static int minimapY = 8;

	// Freecam
	public static boolean freecam = false;
	public static double freecamX = 0.0;
	public static double freecamY = 64.0;
	public static double freecamZ = 0.0;
	public static double prevFreecamX = 0.0;
	public static double prevFreecamY = 64.0;
	public static double prevFreecamZ = 0.0;
	public static float freecamYaw = 0.0f;
	public static float freecamPitch = 0.0f;
	public static float freecamSpeed = 0.85f;
	private static Input freecamInput = Input.EMPTY;

	// Zoom (yumusak gecisli)
	public static boolean zoomActive = false;
	public static float zoomLevel = 4.0f;
	public static float currentZoomFactor = 1.0f;
	private static long lastZoomUpdateNs = 0L;

	// X-Ray & Fullbright bellegi ve onbellek
	private static int fullbrightDirtyFrames = 0;
	private static boolean fullbrightBeforeXray = false;
	private static volatile boolean xrayPackActiveCached = false;
	private static boolean xrayCacheInitialized = false;
	private static float lastObservedPlayerHp = -1.0f;

	// Dunya bazli sinirsiz waypointler
	public static final Map<String, List<Waypoint>> worldWaypoints = new HashMap<>();
	public static final int[] WAYPOINT_COLORS = {
		0xFF00F5FF, 0xFF00E676, 0xFFFFB800, 0xFFC066FF, 0xFFFF3355, 0xFF60A5FA
	};
	public static int selectedWaypointColorIndex = 0;

	// Otomatik Olum Noktasi
	public static boolean hasDeathPos = false;
	public static double deathX = 0.0;
	public static double deathY = 64.0;
	public static double deathZ = 0.0;
	public static String deathDimension = "minecraft:overworld";
	private static boolean recordedCurrentDeath = false;

	// Radar onbellegi (her 10 tick)
	private static int tickCounter = 0;
	public static int totalContainersNearby = 0;
	public static int totalSpawnersNearby = 0;
	public static int totalHostilesNearby = 0;
	public static final List<RadarEntry> nearestContainers = new ArrayList<>();
	public static final List<RadarEntry> nearestMobs = new ArrayList<>();
	public static final List<RadarDot> containerPositions = new ArrayList<>();
	public static final List<RadarDot> mobPositions = new ArrayList<>();
	public static final List<ContainerBox> containerBoxes = new ArrayList<>();

	// Hasar sayisi popuplari (Pillar 3)
	private static final Map<Integer, Float> lastEntityHealth = new HashMap<>();
	public static final List<DamagePopup> damagePopups = new ArrayList<>();

	public record RadarEntry(String label, double dist, String arrow, int color, boolean highAlert) {}
	public record RadarDot(double x, double z, int color, boolean highAlert) {}
	public record ContainerBox(
		BlockPos pos,
		double minX, double minY, double minZ,
		double maxX, double maxY, double maxZ,
		String label,
		int color,
		boolean highAlert,
		boolean isChestBlock
	) {}

	public static final class Waypoint {
		public String name = "Nokta";
		public double x;
		public double y;
		public double z;
		public int color = 0xFF00F5FF;
		public String dimension = "minecraft:overworld";

		public Waypoint() {}

		public Waypoint(String name, double x, double y, double z, int color, String dimension) {
			this.name = name;
			this.x = x;
			this.y = y;
			this.z = z;
			this.color = color;
			this.dimension = dimension;
		}
	}

	public static final class DamagePopup {
		public double x;
		public double y;
		public double z;
		public final float amount;
		public int ticksLeft;
		public final int maxTicks;

		public DamagePopup(double x, double y, double z, float amount, int ticks) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.amount = amount;
			this.ticksLeft = ticks;
			this.maxTicks = ticks;
		}
	}

	private CarbonState() {}

	public static String getActiveWorldKey(Minecraft mc) {
		if (mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null) {
			String name = mc.getSingleplayerServer().getWorldData().getLevelName();
			if (name != null && !name.isBlank()) {
				return "sp:" + name;
			}
		}
		if (mc.getCurrentServer() != null && mc.getCurrentServer().ip != null) {
			return "mp:" + mc.getCurrentServer().ip;
		}
		return "default";
	}

	public static String getCurrentDimensionId(Minecraft mc) {
		if (mc.level == null) {
			return "minecraft:overworld";
		}
		return mc.level.dimension().identifier().toString();
	}

	public static List<Waypoint> getCurrentWorldWaypoints(Minecraft mc) {
		return worldWaypoints.computeIfAbsent(getActiveWorldKey(mc), k -> new ArrayList<>());
	}

	public static void addNamedWaypoint(Minecraft mc, String rawName, int customColor) {
		if (mc.player == null || mc.level == null) {
			return;
		}
		List<Waypoint> list = getCurrentWorldWaypoints(mc);
		String name = (rawName == null || rawName.isBlank())
			? "Nokta " + (list.size() + 1)
			: rawName.trim();
		if (name.length() > 20) {
			name = name.substring(0, 20);
		}
		int color = customColor != 0 ? customColor : WAYPOINT_COLORS[list.size() % WAYPOINT_COLORS.length];
		Waypoint wp = new Waypoint(
			name,
			mc.player.getX(),
			mc.player.getY(),
			mc.player.getZ(),
			color,
			getCurrentDimensionId(mc)
		);
		list.add(wp);
		CarbonConfigManager.save();
		notifyOverlay(mc, String.format(Locale.ROOT, "§b◈ Waypoint kaydedildi: §f%s (%.0f, %.0f, %.0f)", name, wp.x, wp.y, wp.z));
	}

	public static void addCustomWaypoint(Minecraft mc, String rawName, double x, double y, double z, String dimension, int customColor) {
		List<Waypoint> list = getCurrentWorldWaypoints(mc);
		String name = (rawName == null || rawName.isBlank())
			? "Nokta " + (list.size() + 1)
			: rawName.trim();
		if (name.length() > 20) {
			name = name.substring(0, 20);
		}
		String dim = (dimension == null || dimension.isBlank()) ? getCurrentDimensionId(mc) : dimension;
		int color = customColor != 0 ? customColor : WAYPOINT_COLORS[list.size() % WAYPOINT_COLORS.length];
		Waypoint wp = new Waypoint(name, x, y, z, color, dim);
		list.add(wp);
		CarbonConfigManager.save();
		notifyOverlay(mc, String.format(Locale.ROOT, "§b◈ Waypoint eklendi: §f%s %s", name, formatDimensionBadge(dim)));
	}

	public static void removeWaypoint(Minecraft mc, int index) {
		List<Waypoint> list = getCurrentWorldWaypoints(mc);
		if (index >= 0 && index < list.size()) {
			Waypoint removed = list.remove(index);
			CarbonConfigManager.save();
			notifyOverlay(mc, "§7Waypoint silindi: §f" + removed.name);
		}
	}

	public static int getSelectedWaypointColor() {
		return WAYPOINT_COLORS[Math.floorMod(selectedWaypointColorIndex, WAYPOINT_COLORS.length)];
	}

	public static int cycleWaypointColor() {
		selectedWaypointColorIndex = Math.floorMod(selectedWaypointColorIndex + 1, WAYPOINT_COLORS.length);
		CarbonConfigManager.save();
		return getSelectedWaypointColor();
	}

	public static String formatDimensionBadge(String dimId) {
		if (dimId == null || dimId.isBlank() || dimId.equals("minecraft:overworld")) {
			return "§a[Dünya]";
		}
		if (dimId.equals("minecraft:the_nether")) {
			return "§c[Nether]";
		}
		if (dimId.equals("minecraft:the_end")) {
			return "§d[End]";
		}
		return "§7[" + dimId + "]";
	}

	public static boolean hasLocalIntegratedServer(Minecraft mc) {
		return mc != null && mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null;
	}

	public static void runAdminAction(Minecraft mc, String serverAction, String fallbackCommand, String feedback) {
		if (hasLocalIntegratedServer(mc)) {
			queueServerAction(mc, serverAction, feedback);
		} else if (fallbackCommand != null && !fallbackCommand.isBlank()) {
			sendAdminCommand(mc, fallbackCommand, feedback);
		}
	}

	public static void teleportToCoords(Minecraft mc, double x, double y, double z, String targetDim, String feedback) {
		if (hasLocalIntegratedServer(mc)) {
			CarbonSharedConfig.pendingTeleport = new CarbonSharedConfig.TeleportRequest(x, y, z, targetDim);
			if (feedback != null && !feedback.isEmpty()) {
				notifyOverlay(mc, feedback);
			}
			return;
		}
		String curDim = getCurrentDimensionId(mc);
		String cmd;
		if (targetDim != null && !targetDim.isBlank() && !targetDim.equals(curDim)) {
			cmd = String.format(Locale.ROOT, "execute in %s run tp @s %.2f %.2f %.2f", targetDim, x, y, z);
		} else {
			cmd = String.format(Locale.ROOT, "tp @s %.2f %.2f %.2f", x, y, z);
		}
		sendAdminCommand(mc, cmd, feedback);
	}

	public static void teleportToWaypoint(Minecraft mc, Waypoint wp) {
		if (wp == null) return;
		teleportToCoords(
			mc,
			wp.x,
			wp.y,
			wp.z,
			wp.dimension,
			"§a◈ " + wp.name + " noktasına ışınlandınız! " + formatDimensionBadge(wp.dimension)
		);
	}

	public static void teleportToLastDeath(Minecraft mc) {
		if (!hasDeathPos) {
			notifyOverlay(mc, "§eKayıtlı ölüm noktası yok.");
			return;
		}
		teleportToCoords(
			mc,
			deathX,
			deathY,
			deathZ,
			deathDimension,
			"§d☠ Son ölüm noktanıza ışınlandınız! " + formatDimensionBadge(deathDimension)
		);
	}

	public static void updateSmoothZoom() {
		long now = System.nanoTime();
		float dt = (lastZoomUpdateNs == 0L)
			? 0.016f
			: Math.clamp((now - lastZoomUpdateNs) / 1_000_000_000.0f, 0.0005f, 0.1f);
		lastZoomUpdateNs = now;

		float target = zoomActive ? zoomLevel : 1.0f;
		float lerp = 1.0f - (float) Math.exp(-16.0f * dt);
		currentZoomFactor += (target - currentZoomFactor) * lerp;
		if (!zoomActive && currentZoomFactor < 1.01f) {
			currentZoomFactor = 1.0f;
		}
	}

	public static void setFreecamInput(Input input) {
		freecamInput = input != null ? input : Input.EMPTY;
	}

	public static void toggleFreecam(Minecraft mc) {
		if (mc.player == null) {
			freecam = false;
			return;
		}
		freecam = !freecam;
		if (freecam) {
			Vec3 eye = mc.player.getEyePosition();
			freecamX = eye.x;
			freecamY = eye.y;
			freecamZ = eye.z;
			prevFreecamX = eye.x;
			prevFreecamY = eye.y;
			prevFreecamZ = eye.z;
			freecamYaw = mc.player.getYRot();
			freecamPitch = mc.player.getXRot();
			freecamInput = Input.EMPTY;
			notifyOverlay(mc, "§d§lFreecam: AÇIK §7(WASD + Space/Shift, Tekerlek: Hız)");
		} else {
			freecamInput = Input.EMPTY;
			notifyOverlay(mc, "§c§lFreecam: KAPALI");
		}
	}

	public static void toggleFullbright(Minecraft mc) {
		fullbright = !fullbright;
		fullbrightDirtyFrames = 4;
		CarbonConfigManager.save();
		notifyOverlay(mc, fullbright ? "§a§lFullbright: AÇIK" : "§c§lFullbright: KAPALI");
	}

	public static boolean consumeFullbrightDirty() {
		if (fullbrightDirtyFrames > 0) {
			fullbrightDirtyFrames--;
			return true;
		}
		return false;
	}

	public static void refreshXrayPackCache(Minecraft mc) {
		PackRepository repo = mc.getResourcePackRepository();
		boolean active = false;
		for (String id : repo.getSelectedIds()) {
			String lower = id.toLowerCase(Locale.ROOT);
			if (lower.contains("xray") || lower.contains("x-ray")) {
				active = true;
				break;
			}
		}
		xrayPackActiveCached = active;
		xrayCacheInitialized = true;
	}

	public static boolean isXrayActiveFast() {
		return xrayPackActiveCached;
	}

	public static void reloadChunksIfXrayActive(Minecraft mc) {
		if (mc != null && isXrayPackActive(mc) && mc.levelExtractor != null) {
			mc.levelExtractor.allChanged();
		}
	}

	public static void resetOreFiltersToDefaults(Minecraft mc) {
		oreEspEnabled = true;
		oreEspRadius = 32;
		oreFilterDiamond = true;
		oreFilterDebris = true;
		oreFilterEmerald = true;
		oreFilterRare = true;
		oreFilterGold = false;
		oreFilterIron = false;
		oreFilterRedLapis = false;
		oreFilterCopperCoal = false;
		CarbonOreScanner.markDirty();
		reloadChunksIfXrayActive(mc);
		CarbonConfigManager.save();
		notifyOverlay(mc, "§b§l↺ Maden filtreleri varsayılana döndürüldü!");
	}

	public static void enableAllOreFilters(Minecraft mc) {
		oreFilterDiamond = true;
		oreFilterDebris = true;
		oreFilterEmerald = true;
		oreFilterRare = true;
		oreFilterGold = true;
		oreFilterIron = true;
		oreFilterRedLapis = true;
		oreFilterCopperCoal = true;
		CarbonOreScanner.markDirty();
		reloadChunksIfXrayActive(mc);
		CarbonConfigManager.save();
		notifyOverlay(mc, "§a§l✓ Tüm maden filtreleri açıldı!");
	}

	public static void resetAllSettingsToDefaults(Minecraft mc) {
		themeIndex = 0;
		hudEnabled = true;
		minimapEnabled = true;
		if (fullbright) {
			fullbright = false;
			fullbrightDirtyFrames = 4;
		}
		fullbrightBeforeXray = false;
		entityGlow = false;
		chestRadar = true;
		mobRadar = true;
		chestEspEnabled = true;
		beamsEnabled = true;
		healthBarsEnabled = true;
		autoToolEnabled = true;
		minimapScale = 2;
		freecam = false;
		freecamInput = Input.EMPTY;
		freecamSpeed = 0.85f;
		zoomLevel = 4.0f;

		hudX = 6;
		hudY = 6;
		minimapX = -1;
		minimapY = 8;

		oreEspEnabled = true;
		oreEspRadius = 32;
		oreFilterDiamond = true;
		oreFilterDebris = true;
		oreFilterEmerald = true;
		oreFilterRare = true;
		oreFilterGold = false;
		oreFilterIron = false;
		oreFilterRedLapis = false;
		oreFilterCopperCoal = false;

		CarbonSharedConfig.veinMinerEnabled = true;
		CarbonSharedConfig.hammer3x3Enabled = false;
		CarbonSharedConfig.noFallEnabled = true;
		CarbonSharedConfig.liquidWalkEnabled = false;
		CarbonSharedConfig.itemMagnetEnabled = true;
		CarbonSharedConfig.autoTorchEnabled = false;
		CarbonSharedConfig.autoTotemEnabled = true;
		CarbonSharedConfig.autoReplantEnabled = true;
		CarbonSharedConfig.scaffoldEnabled = false;
		CarbonSharedConfig.veinMinerLimit = 64;
		CarbonSharedConfig.magnetRadius = 16;
		CarbonSharedConfig.flySpeedMultiplier = 1.0f;

		CarbonOreScanner.markDirty();
		reloadChunksIfXrayActive(mc);
		CarbonConfigManager.save();
		notifyOverlay(mc, "§a§l↺ Tüm ayarlar varsayılana döndürüldü! §7(Waypointler korundu)");
	}

	public static boolean isXrayPackActive(Minecraft mc) {
		if (!xrayCacheInitialized) {
			refreshXrayPackCache(mc);
		}
		return xrayPackActiveCached;
	}

	public static void toggleXrayPack(Minecraft mc) {
		PackRepository repo = mc.getResourcePackRepository();
		repo.reload();

		Pack targetPack = null;
		for (Pack pack : repo.getAvailablePacks()) {
			String idLower = pack.getId().toLowerCase(Locale.ROOT);
			String titleLower = pack.getTitle().getString().toLowerCase(Locale.ROOT);
			if ((idLower.contains("xray") || idLower.contains("x-ray") || titleLower.contains("x-ray") || titleLower.contains("xray"))
				&& !idLower.contains("fullbright")) {
				targetPack = pack;
				break;
			}
		}

		if (targetPack == null) {
			notifyOverlay(mc, "§eX-Ray paketi bulunamadı! resourcepacks içine Carbon-XRay-Ultimate.zip ekleyin.");
			return;
		}

		Set<String> selected = new LinkedHashSet<>(repo.getSelectedIds());
		boolean enabling;
		if (selected.contains(targetPack.getId())) {
			selected.remove(targetPack.getId());
			enabling = false;
			if (fullbright != fullbrightBeforeXray) {
				fullbright = fullbrightBeforeXray;
				fullbrightDirtyFrames = 4;
			}
		} else {
			selected.add(targetPack.getId());
			enabling = true;
			fullbrightBeforeXray = fullbright;
			if (!fullbright) {
				fullbright = true;
				fullbrightDirtyFrames = 4;
			}
		}

		repo.setSelected(selected);
		mc.options.updateResourcePacks(repo);
		refreshXrayPackCache(mc);
		CarbonConfigManager.save();
		if (enabling) {
			notifyOverlay(mc, "§b§lX-Ray: AÇIK §7(+Fullbright)");
		} else {
			notifyOverlay(mc, fullbright ? "§c§lX-Ray: KAPALI §7(Fullbright korundu)" : "§c§lX-Ray: KAPALI");
		}
	}

	public static void sendAdminCommand(Minecraft mc, String commandWithoutSlash, String feedback) {
		if (mc.player == null || mc.getConnection() == null) {
			return;
		}
		String clean = commandWithoutSlash.startsWith("/") ? commandWithoutSlash.substring(1) : commandWithoutSlash;
		mc.getConnection().sendCommand(clean);
		if (feedback != null && !feedback.isEmpty()) {
			notifyOverlay(mc, feedback);
		}
	}

	public static void queueServerAction(Minecraft mc, String action, String feedback) {
		CarbonSharedConfig.SERVER_ACTIONS.offer(action);
		if (feedback != null && !feedback.isEmpty()) {
			notifyOverlay(mc, feedback);
		}
	}

	public static void notifyOverlay(Minecraft mc, String msg) {
		if (mc.player != null) {
			mc.player.sendOverlayMessage(Component.literal(msg));
		}
	}

	public static void onClientTick(Minecraft mc) {
		if (mc.player == null || mc.level == null) {
			freecam = false;
			zoomActive = false;
			currentZoomFactor = 1.0f;
			lastObservedPlayerHp = -1.0f;
			nearestContainers.clear();
			nearestMobs.clear();
			containerPositions.clear();
			mobPositions.clear();
			containerBoxes.clear();
			lastEntityHealth.clear();
			damagePopups.clear();
			totalContainersNearby = 0;
			totalSpawnersNearby = 0;
			totalHostilesNearby = 0;
			CarbonOreScanner.clear();
			return;
		}

		LocalPlayer player = mc.player;
		ClientLevel level = mc.level;

		// 1. Otomatik Olum Noktasi Takibi (Tum Boyutlar + Kalici Kayit)
		if (player.isDeadOrDying()) {
			if (!recordedCurrentDeath) {
				deathX = player.getX();
				deathY = player.getY();
				deathZ = player.getZ();
				deathDimension = getCurrentDimensionId(mc);
				hasDeathPos = true;
				recordedCurrentDeath = true;
				CarbonConfigManager.save();
			}
		} else {
			recordedCurrentDeath = false;
			if (!hasDeathPos) {
				Optional<GlobalPos> lastDeath = player.getLastDeathLocation();
				if (lastDeath.isPresent()) {
					GlobalPos gp = lastDeath.get();
					BlockPos dp = gp.pos();
					deathX = dp.getX() + 0.5;
					deathY = dp.getY();
					deathZ = dp.getZ() + 0.5;
					deathDimension = gp.dimension().identifier().toString();
					hasDeathPos = true;
					CarbonConfigManager.save();
				}
			}
		}

		// 1b. Freecam Guvenlik: Hasar Alindiginda Otomatik Cikis
		float curHp = player.getHealth() + player.getAbsorptionAmount();
		if (freecam && lastObservedPlayerHp > 0.0f && curHp < lastObservedPlayerHp - 0.1f) {
			freecam = false;
			freecamInput = Input.EMPTY;
			notifyOverlay(mc, "§c§l⚠ Hasar aldınız! Güvenlik için Freecam kapatıldı.");
		}
		lastObservedPlayerHp = curHp;

		// 2. Freecam Hareket Guncellemesi
		if (freecam) {
			prevFreecamX = freecamX;
			prevFreecamY = freecamY;
			prevFreecamZ = freecamZ;

			double yawRad = Math.toRadians(freecamYaw);
			double fwdX = -Math.sin(yawRad);
			double fwdZ = Math.cos(yawRad);
			double leftX = Math.cos(yawRad);
			double leftZ = Math.sin(yawRad);

			double mx = 0.0;
			double my = 0.0;
			double mz = 0.0;
			if (freecamInput.forward()) { mx += fwdX; mz += fwdZ; }
			if (freecamInput.backward()) { mx -= fwdX; mz -= fwdZ; }
			if (freecamInput.left()) { mx += leftX; mz += leftZ; }
			if (freecamInput.right()) { mx -= leftX; mz -= leftZ; }
			if (freecamInput.jump()) { my += 1.0; }
			if (freecamInput.shift()) { my -= 1.0; }

			double len = Math.sqrt(mx * mx + my * my + mz * mz);
			if (len > 0.001) {
				double spd = freecamSpeed * (freecamInput.sprint() ? 2.0 : 1.0);
				freecamX += (mx / len) * spd;
				freecamY += (my / len) * spd;
				freecamZ += (mz / len) * spd;
			}
		}

		// 3. Liquid Walk (Su ve Lav Ustunde Yurume)
		if (CarbonSharedConfig.liquidWalkEnabled && !player.isShiftKeyDown() && !player.getAbilities().flying && !freecam) {
			BlockPos feet = player.blockPosition();
			BlockPos below = BlockPos.containing(player.getX(), player.getY() - 0.08, player.getZ());
			if (!level.getFluidState(feet).isEmpty()) {
				Vec3 v = player.getDeltaMovement();
				player.setDeltaMovement(v.x, 0.14, v.z);
			} else if (!level.getFluidState(below).isEmpty() && player.getDeltaMovement().y <= 0.0) {
				Vec3 v = player.getDeltaMovement();
				player.setDeltaMovement(v.x, 0.0, v.z);
				player.setOnGround(true);
			}
		}

		// 4. Akilli Alet Degistirici (Auto-Tool - Pillar 2)
		if (autoToolEnabled
			&& mc.options.keyAttack.isDown()
			&& mc.gui.screen() == null
			&& !freecam
			&& mc.hitResult instanceof BlockHitResult bhr) {
			BlockState targetState = level.getBlockState(bhr.getBlockPos());
			if (!targetState.isAir()) {
				Inventory inv = player.getInventory();
				int curSlot = inv.getSelectedSlot();
				float curSpeed = inv.getItem(curSlot).getDestroySpeed(targetState);
				int bestSlot = curSlot;
				float bestSpeed = curSpeed;
				for (int i = 0; i < 9; i++) {
					ItemStack st = inv.getItem(i);
					if (st.isEmpty()) continue;
					float sp = st.getDestroySpeed(targetState);
					if (sp > bestSpeed + 0.5f) {
						bestSpeed = sp;
						bestSlot = i;
					}
				}
				if (bestSlot != curSlot) {
					inv.setSelectedSlot(bestSlot);
				}
			}
		}

		// 5. Hasar Sayisi Popuplari Takibi (Pillar 3) & 3B Maden Tarayici (v3.3)
		tickDamagePopups(player, level);
		CarbonOreScanner.tick(mc);

		// 6. Radar (her 10 tick) ve X-Ray paket onbellegi (her 20 tick)
		tickCounter++;
		if (tickCounter % 20 == 0) {
			refreshXrayPackCache(mc);
		}
		if (tickCounter % 10 != 0) {
			return;
		}
		updateRadars(player, level);
	}

	private static void tickDamagePopups(LocalPlayer player, ClientLevel level) {
		Iterator<DamagePopup> it = damagePopups.iterator();
		while (it.hasNext()) {
			DamagePopup p = it.next();
			p.y += 0.045;
			p.ticksLeft--;
			if (p.ticksLeft <= 0) {
				it.remove();
			}
		}

		if (!healthBarsEnabled) {
			lastEntityHealth.clear();
			return;
		}

		Set<Integer> seenIds = new HashSet<>();
		for (Entity e : level.entitiesForRendering()) {
			if (e == player || !(e instanceof LivingEntity living)) {
				continue;
			}
			if (e.distanceToSqr(player) > 1024.0) {
				continue;
			}
			int id = e.getId();
			seenIds.add(id);
			float hp = living.getHealth();
			Float prev = lastEntityHealth.put(id, hp);
			if (prev != null && prev - hp >= 0.25f) {
				damagePopups.add(new DamagePopup(
					e.getX(),
					e.getY() + e.getBbHeight() + 0.35,
					e.getZ(),
					prev - hp,
					24
				));
				if (damagePopups.size() > 30) {
					damagePopups.remove(0);
				}
			}
		}
		lastEntityHealth.keySet().retainAll(seenIds);
	}

	private static void updateRadars(LocalPlayer player, ClientLevel level) {
		nearestContainers.clear();
		nearestMobs.clear();
		containerPositions.clear();
		mobPositions.clear();
		containerBoxes.clear();
		totalContainersNearby = 0;
		totalSpawnersNearby = 0;
		totalHostilesNearby = 0;

		if (!hudEnabled && !minimapEnabled && !chestEspEnabled) {
			return;
		}

		double px = player.getX();
		double py = player.getY();
		double pz = player.getZ();
		float playerYaw = player.getYRot();

		if (chestRadar || minimapEnabled || chestEspEnabled) {
			List<RadarEntry> foundContainers = new ArrayList<>();
			int centerCx = Mth.floor(px) >> 4;
			int centerCz = Mth.floor(pz) >> 4;
			int chunkRadius = 4;

			for (int cx = centerCx - chunkRadius; cx <= centerCx + chunkRadius; cx++) {
				for (int cz = centerCz - chunkRadius; cz <= centerCz + chunkRadius; cz++) {
					if (!level.hasChunk(cx, cz)) {
						continue;
					}
					LevelChunk chunk = level.getChunk(cx, cz);
					for (Map.Entry<BlockPos, BlockEntity> entry : chunk.getBlockEntities().entrySet()) {
						BlockPos pos = entry.getKey();
						BlockEntity be = entry.getValue();
						double dx = (pos.getX() + 0.5) - px;
						double dy = (pos.getY() + 0.5) - py;
						double dz = (pos.getZ() + 0.5) - pz;
						double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
						if (dist > 68.0) {
							continue;
						}

						String label = null;
						int color = 0xFFFFD700;
						boolean alert = false;
						boolean isChestBlock = false;
						boolean insetChestBounds = false;

						if (be instanceof SpawnerBlockEntity || be instanceof TrialSpawnerBlockEntity) {
							label = "Spawner";
							color = 0xFFFF3355;
							alert = true;
							totalSpawnersNearby++;
						} else if (be instanceof VaultBlockEntity) {
							label = "Hazine Kasası";
							color = 0xFF00F5FF;
							alert = true;
							totalContainersNearby++;
						} else if (be instanceof EnderChestBlockEntity) {
							label = "Ender Sandık";
							color = 0xFFD580FF;
							insetChestBounds = true;
							totalContainersNearby++;
						} else if (be instanceof ShulkerBoxBlockEntity) {
							label = "Shulker";
							color = 0xFFFF66CC;
							totalContainersNearby++;
						} else if (be instanceof TrappedChestBlockEntity) {
							label = "Tuzaklı Sandık";
							color = 0xFFFF8822;
							alert = true;
							isChestBlock = true;
							insetChestBounds = true;
							totalContainersNearby++;
						} else if (be instanceof ChestBlockEntity) {
							label = "Sandık";
							color = 0xFFFFD700;
							isChestBlock = true;
							insetChestBounds = true;
							totalContainersNearby++;
						} else if (be instanceof BarrelBlockEntity) {
							label = "Fıçı";
							color = 0xFFFFB347;
							totalContainersNearby++;
						}

						if (label != null) {
							containerPositions.add(new RadarDot(pos.getX() + 0.5, pos.getZ() + 0.5, color, alert));
							if (insetChestBounds) {
								containerBoxes.add(new ContainerBox(
									pos.immutable(),
									pos.getX() + 0.0625, pos.getY(), pos.getZ() + 0.0625,
									pos.getX() + 0.9375, pos.getY() + 0.875, pos.getZ() + 0.9375,
									label, color, alert, isChestBlock
								));
							} else {
								containerBoxes.add(new ContainerBox(
									pos.immutable(),
									pos.getX() + 0.02, pos.getY() + 0.02, pos.getZ() + 0.02,
									pos.getX() + 0.98, pos.getY() + 0.98, pos.getZ() + 0.98,
									label, color, alert, false
								));
							}
							String arrow = relativeArrow(dx, dz, playerYaw);
							foundContainers.add(new RadarEntry(label, dist, arrow, color, alert));
						}
					}
				}
			}

			// Sandikli vagon / tekne (ContainerEntity) taramasi
			for (Entity e : level.entitiesForRendering()) {
				if (!e.isAlive() || !(e instanceof ContainerEntity)) {
					continue;
				}
				double dx = e.getX() - px;
				double dy = e.getY() - py;
				double dz = e.getZ() - pz;
				double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
				if (dist > 68.0) {
					continue;
				}
				totalContainersNearby++;
				containerPositions.add(new RadarDot(e.getX(), e.getZ(), 0xFFFFD700, false));
				foundContainers.add(new RadarEntry(
					e.getType().getDescription().getString(),
					dist,
					relativeArrow(dx, dz, playerYaw),
					0xFFFFD700,
					false
				));
			}

			foundContainers.sort(Comparator.comparingDouble(RadarEntry::dist));
			for (int i = 0; i < Math.min(4, foundContainers.size()); i++) {
				nearestContainers.add(foundContainers.get(i));
			}
		}

		if (mobRadar || minimapEnabled) {
			List<RadarEntry> foundMobs = new ArrayList<>();
			for (Entity entity : level.entitiesForRendering()) {
				if (entity == player || !entity.isAlive()) {
					continue;
				}
				if (!(entity instanceof Enemy)) {
					continue;
				}
				double dx = entity.getX() - px;
				double dy = entity.getY() - py;
				double dz = entity.getZ() - pz;
				double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
				if (dist > 48.0) {
					continue;
				}

				totalHostilesNearby++;
				boolean danger = (entity instanceof Creeper) || (entity instanceof Warden) || dist < 10.0;
				int color = (entity instanceof Warden) ? 0xFF00E5FF
					: (entity instanceof Creeper) ? 0xFFFF3333
					: (dist < 12.0 ? 0xFFFF7744 : 0xFFFFBB88);

				mobPositions.add(new RadarDot(entity.getX(), entity.getZ(), 0xFFFF2244, danger));

				String name = entity.getType().getDescription().getString();
				if (entity instanceof LivingEntity living) {
					name = name + " §7(" + Math.round(living.getHealth()) + "♥)";
				}
				String arrow = relativeArrow(dx, dz, playerYaw);
				foundMobs.add(new RadarEntry(name, dist, arrow, color, danger));
			}

			foundMobs.sort(Comparator.comparingDouble(RadarEntry::dist));
			for (int i = 0; i < Math.min(4, foundMobs.size()); i++) {
				nearestMobs.add(foundMobs.get(i));
			}
		}
	}

	private static String relativeArrow(double dx, double dz, float playerYaw) {
		double targetAngle = Math.toDegrees(Math.atan2(-dx, dz));
		double diff = Mth.wrapDegrees(targetAngle - playerYaw);
		if (diff >= -22.5 && diff < 22.5) return "↑";
		if (diff >= 22.5 && diff < 67.5) return "↗";
		if (diff >= 67.5 && diff < 112.5) return "→";
		if (diff >= 112.5 && diff < 157.5) return "↘";
		if (diff >= -67.5 && diff < -22.5) return "↖";
		if (diff >= -112.5 && diff < -67.5) return "←";
		if (diff >= -157.5 && diff < -112.5) return "↙";
		return "↓";
	}
}
