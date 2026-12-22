package com.carbon.admin;

import net.minecraft.core.BlockPos;

import java.util.concurrent.ConcurrentLinkedQueue;

public final class CarbonSharedConfig {
	// Maden & Fizik
	public static volatile boolean veinMinerEnabled = true;
	public static volatile boolean hammer3x3Enabled = false;
	public static volatile boolean noFallEnabled = true;
	public static volatile boolean liquidWalkEnabled = false;

	// Otomasyon & QoL (Pillar 2)
	public static volatile boolean itemMagnetEnabled = true;
	public static volatile boolean autoTorchEnabled = false;
	public static volatile boolean autoTotemEnabled = true;
	public static volatile boolean autoReplantEnabled = true;

	// WorldEdit & Insa (Pillar 4)
	public static volatile boolean scaffoldEnabled = false;
	public static volatile BlockPos wePos1 = null;
	public static volatile BlockPos wePos2 = null;
	public static volatile String weDimension = "minecraft:overworld";
	public static volatile int undoStackSize = 0;
	public static volatile boolean oreScanDirty = false;

	// Dogrudan sunucu isinlanma istegi (komut izni gerekmez)
	public record TeleportRequest(double x, double y, double z, String dimension) {}
	public static volatile TeleportRequest pendingTeleport = null;

	// Kaydirici parametreleri (Pillar 1)
	public static volatile int veinMinerLimit = 64;        // 16..128
	public static volatile int magnetRadius = 16;          // 6..24
	public static volatile float flySpeedMultiplier = 1.0f; // 1.0f..5.0f

	// Sunucu aksiyon kuyrugu
	public static final String ACTION_SUPER_ENCHANT = "SUPER_ENCHANT";
	public static final String ACTION_INSTANT_BASE = "INSTANT_BASE";
	public static final String ACTION_SWAP_ELYTRA = "SWAP_ELYTRA";

	// WorldEdit & Hazir Yapilar
	public static final String ACTION_WE_POS1 = "WE_POS1";
	public static final String ACTION_WE_POS2 = "WE_POS2";
	public static final String ACTION_WE_FILL = "WE_FILL";
	public static final String ACTION_WE_CLEAR = "WE_CLEAR";
	public static final String ACTION_WE_WALLS = "WE_WALLS";
	public static final String ACTION_WE_DOME = "WE_DOME";
	public static final String ACTION_WE_UNDO = "WE_UNDO";
	public static final String ACTION_BUILD_ENCHANT_ROOM = "BUILD_ENCHANT_ROOM";
	public static final String ACTION_BUILD_MINE_STAIRS = "BUILD_MINE_STAIRS";

	// Yapi & Biyom Bulucu ortak sonuc durumu (v3.3)
	public static volatile boolean finderHasResult = false;
	public static volatile String finderStatusText = "§7Aramak için aşağıdan bir yapı veya biyom seçin.";
	public static volatile String finderTitle = "";
	public static volatile int finderX = 0;
	public static volatile int finderY = 64;
	public static volatile int finderZ = 0;
	public static volatile String finderDimension = "minecraft:overworld";
	public static volatile int finderColor = 0xFF00F5FF;
	public static volatile String finderHeightMode = "SURFACE";
	public static volatile int finderRevision = 0;

	// Admin Silahlari & Boss/Koruma Ordusu (Pillar 5)
	public static final String ACTION_GIVE_LIGHTNING_STAFF = "GIVE_LIGHTNING_STAFF";
	public static final String ACTION_GIVE_BLINK_BLADE = "GIVE_BLINK_BLADE";
	public static final String ACTION_GIVE_EXPLOSIVE_BOW = "GIVE_EXPLOSIVE_BOW";
	public static final String ACTION_SPAWN_GOLEMS = "SPAWN_GOLEMS";
	public static final String ACTION_SPAWN_WOLVES = "SPAWN_WOLVES";
	public static final String ACTION_SPAWN_WARDEN = "SPAWN_WARDEN";
	public static final String ACTION_SPAWN_WITHER = "SPAWN_WITHER";

	// Yapi & Biyom Bulucu aksiyonlari (v3.3)
	public static final String ACTION_FIND_VILLAGE = "FIND_VILLAGE";
	public static final String ACTION_FIND_ANCIENT_CITY = "FIND_ANCIENT_CITY";
	public static final String ACTION_FIND_TRIAL_CHAMBERS = "FIND_TRIAL_CHAMBERS";
	public static final String ACTION_FIND_STRONGHOLD = "FIND_STRONGHOLD";
	public static final String ACTION_FIND_TREASURE = "FIND_TREASURE";
	public static final String ACTION_FIND_MANSION = "FIND_MANSION";
	public static final String ACTION_FIND_FORTRESS = "FIND_FORTRESS";
	public static final String ACTION_FIND_BASTION = "FIND_BASTION";
	public static final String ACTION_FIND_END_CITY = "FIND_END_CITY";
	public static final String ACTION_FIND_BIOME_CHERRY = "FIND_BIOME_CHERRY";
	public static final String ACTION_FIND_BIOME_MUSHROOM = "FIND_BIOME_MUSHROOM";
	public static final String ACTION_FIND_BIOME_LUSH = "FIND_BIOME_LUSH";
	public static final String ACTION_FINDER_TELEPORT = "FINDER_TELEPORT";

	// Dogrudan sunucu admin aksiyonlari (komut izni gerekmez - v3.4)
	public static final String ACTION_TOGGLE_FLY = "TOGGLE_FLY";
	public static final String ACTION_GM_CREATIVE = "GM_CREATIVE";
	public static final String ACTION_GM_SURVIVAL = "GM_SURVIVAL";
	public static final String ACTION_GM_SPECTATOR = "GM_SPECTATOR";
	public static final String ACTION_HEAL_FEED = "HEAL_FEED";
	public static final String ACTION_GOD_POWERS = "GOD_POWERS";
	public static final String ACTION_CLEAR_EFFECTS = "CLEAR_EFFECTS";
	public static final String ACTION_KIT_MINER_ELYTRA = "KIT_MINER_ELYTRA";
	public static final String ACTION_KILL_HOSTILES = "KILL_HOSTILES";
	public static final String ACTION_KILL_ITEMS = "KILL_ITEMS";
	public static final String ACTION_TIME_DAY = "TIME_DAY";
	public static final String ACTION_TIME_NIGHT = "TIME_NIGHT";
	public static final String ACTION_TP_SURFACE = "TP_SURFACE";

	public static final ConcurrentLinkedQueue<String> SERVER_ACTIONS = new ConcurrentLinkedQueue<>();

	private CarbonSharedConfig() {}

	public static String getSelectionSummary() {
		BlockPos p1 = wePos1;
		BlockPos p2 = wePos2;
		if (p1 == null && p2 == null) {
			return "Seçim Yok";
		}
		if (p1 != null && p2 == null) {
			return "P1 hazır (P2 bekleniyor)";
		}
		if (p1 == null) {
			return "P2 hazır (P1 bekleniyor)";
		}
		int dx = Math.abs(p2.getX() - p1.getX()) + 1;
		int dy = Math.abs(p2.getY() - p1.getY()) + 1;
		int dz = Math.abs(p2.getZ() - p1.getZ()) + 1;
		return dx + "×" + dy + "×" + dz + " (" + ((long) dx * dy * dz) + ")";
	}
}
