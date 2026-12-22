package com.carbon.admin.client;

import com.carbon.admin.CarbonSharedConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class CarbonOreScanner {
	private static final int MAX_RENDER_BLOCKS = 72;
	private static final int MAX_CLUSTER_INPUT = 240;
	private static final int MAX_RENDER_CLUSTERS = 14;
	private static final int SCAN_INTERVAL_TICKS = 12;

	public enum OreCategory {
		DIAMOND("Elmas", 0xFF00F5FF),
		DEBRIS("Antik Kalıntı", 0xFFFF00CC),
		EMERALD("Zümrüt", 0xFF00FF66),
		RARE("Nadir Kristal/Portal", 0xFFC066FF),
		GOLD("Altın", 0xFFFFD700),
		IRON("Demir", 0xFFFFB07C),
		LAPIS("Lapis", 0xFF3B82F6),
		REDSTONE("Kızıltaş", 0xFFFF2828),
		COPPER("Bakır", 0xFFFF7722),
		COAL("Kömür", 0xFF94A3B8),
		QUARTZ("Nether Kuvarsı", 0xFFF1F5F9);

		public final String displayName;
		public final int colorArgb;

		OreCategory(String displayName, int colorArgb) {
			this.displayName = displayName;
			this.colorArgb = colorArgb;
		}
	}

	public record OreBlockBox(int x, int y, int z, OreCategory category, double distSq) {}
	public record OreVeinCluster(double cx, double topY, double cz, OreCategory category, int count, double minDistSq) {}

	public static final List<OreBlockBox> renderBlocks = new ArrayList<>();
	public static final List<OreVeinCluster> renderClusters = new ArrayList<>();
	public static int totalDetectedBlocks = 0;
	public static int totalDetectedVeins = 0;

	private static int scanTickCounter = 0;
	private static boolean dirty = true;

	private CarbonOreScanner() {}

	public static void markDirty() {
		dirty = true;
	}

	public static void clear() {
		renderBlocks.clear();
		renderClusters.clear();
		totalDetectedBlocks = 0;
		totalDetectedVeins = 0;
		dirty = true;
	}

	public static boolean anyFilterEnabled() {
		return CarbonState.oreFilterDiamond
			|| CarbonState.oreFilterDebris
			|| CarbonState.oreFilterEmerald
			|| CarbonState.oreFilterRare
			|| CarbonState.oreFilterGold
			|| CarbonState.oreFilterIron
			|| CarbonState.oreFilterRedLapis
			|| CarbonState.oreFilterCopperCoal;
	}

	public static void tick(Minecraft mc) {
		if (!CarbonState.oreEspEnabled) {
			if (!renderBlocks.isEmpty() || !renderClusters.isEmpty() || totalDetectedBlocks != 0) {
				renderBlocks.clear();
				renderClusters.clear();
				totalDetectedBlocks = 0;
				totalDetectedVeins = 0;
			}
			return;
		}

		LocalPlayer player = mc.player;
		ClientLevel level = mc.level;
		if (player == null || level == null) {
			return;
		}

		if (CarbonSharedConfig.oreScanDirty) {
			CarbonSharedConfig.oreScanDirty = false;
			dirty = true;
		}
		scanTickCounter++;
		if (!dirty && scanTickCounter % SCAN_INTERVAL_TICKS != 0) {
			return;
		}
		dirty = false;

		scanNearbyOres(player, level);
	}

	private static void scanNearbyOres(LocalPlayer player, ClientLevel level) {
		renderBlocks.clear();
		renderClusters.clear();
		totalDetectedBlocks = 0;
		totalDetectedVeins = 0;

		if (!anyFilterEnabled()) {
			return;
		}

		double px = CarbonState.freecam ? CarbonState.freecamX : player.getX();
		double py = CarbonState.freecam ? CarbonState.freecamY : player.getY();
		double pz = CarbonState.freecam ? CarbonState.freecamZ : player.getZ();
		int radius = Math.clamp(CarbonState.oreEspRadius, 16, 64);
		double radiusSq = radius * radius;

		int minX = Mth.floor(px) - radius;
		int maxX = Mth.floor(px) + radius;
		// Yatay yaricap icinde katman kayasina (Y=-64) kadar tum derinligi tara!
		int minY = level.getMinY();
		int maxY = Math.min(level.getMinY() + level.getHeight() - 1, Mth.floor(py) + radius);
		int minZ = Mth.floor(pz) - radius;
		int maxZ = Mth.floor(pz) + radius;

		int minCx = minX >> 4;
		int maxCx = maxX >> 4;
		int minCz = minZ >> 4;
		int maxCz = maxZ >> 4;

		List<OreBlockBox> found = new ArrayList<>();

		for (int cx = minCx; cx <= maxCx; cx++) {
			int baseX = cx << 4;
			int lxStart = Math.max(0, minX - baseX);
			int lxEnd = Math.min(15, maxX - baseX);

			for (int cz = minCz; cz <= maxCz; cz++) {
				if (!level.hasChunk(cx, cz)) {
					continue;
				}
				LevelChunk chunk = level.getChunk(cx, cz);
				LevelChunkSection[] sections = chunk.getSections();
				int secStart = Math.max(0, chunk.getSectionIndex(minY));
				int secEnd = Math.min(sections.length - 1, chunk.getSectionIndex(maxY));

				int baseZ = cz << 4;
				int lzStart = Math.max(0, minZ - baseZ);
				int lzEnd = Math.min(15, maxZ - baseZ);

				for (int si = secStart; si <= secEnd; si++) {
					LevelChunkSection sec = sections[si];
					if (sec == null || sec.hasOnlyAir()) {
						continue;
					}
					// Hizli palet on kontrolu: bolumde aranan maden yoksa tum 4096 blogu atla
					if (!sec.maybeHas(CarbonOreScanner::matchesActiveFilter)) {
						continue;
					}

					int secBaseY = chunk.getSectionYFromSectionIndex(si) << 4;
					int lyStart = Math.max(0, minY - secBaseY);
					int lyEnd = Math.min(15, maxY - secBaseY);

					for (int ly = lyStart; ly <= lyEnd; ly++) {
						int wy = secBaseY + ly;
						double dy = (wy + 0.5) - py;
						double dySq = dy * dy;
						for (int lz = lzStart; lz <= lzEnd; lz++) {
							int wz = baseZ + lz;
							double dz = (wz + 0.5) - pz;
							double dzSq = dz * dz;
							if (dzSq > radiusSq) {
								continue;
							}
							for (int lx = lxStart; lx <= lxEnd; lx++) {
								BlockState bs = sec.getBlockState(lx, ly, lz);
								OreCategory cat = classifyActive(bs);
								if (cat == null) {
									continue;
								}
								int wx = baseX + lx;
								double dx = (wx + 0.5) - px;
								double horizSq = dx * dx + dzSq;
								if (horizSq <= radiusSq) {
									found.add(new OreBlockBox(wx, wy, wz, cat, horizSq + dySq));
								}
							}
						}
					}
				}
			}
		}

		totalDetectedBlocks = found.size();
		if (found.isEmpty()) {
			return;
		}

		found.sort(Comparator.comparingDouble(OreBlockBox::distSq));

		int blockCount = Math.min(MAX_RENDER_BLOCKS, found.size());
		for (int i = 0; i < blockCount; i++) {
			renderBlocks.add(found.get(i));
		}

		// Tam BFS bagli bilesen damar birlestirme (L sekilli / capraz damarlar tek etiket olur)
		int clusterInput = Math.min(MAX_CLUSTER_INPUT, found.size());
		boolean[] visited = new boolean[clusterInput];
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		List<ClusterBuilder> builders = new ArrayList<>();

		for (int i = 0; i < clusterInput; i++) {
			if (visited[i]) continue;
			visited[i] = true;
			OreBlockBox seed = found.get(i);
			ClusterBuilder cb = new ClusterBuilder(seed);
			queue.add(i);

			while (!queue.isEmpty()) {
				int curIdx = queue.poll();
				OreBlockBox cur = found.get(curIdx);
				for (int j = 0; j < clusterInput; j++) {
					if (visited[j]) continue;
					OreBlockBox cand = found.get(j);
					if (cand.category == cur.category
						&& Math.abs(cand.x - cur.x) <= 2
						&& Math.abs(cand.y - cur.y) <= 2
						&& Math.abs(cand.z - cur.z) <= 2) {
						visited[j] = true;
						cb.add(cand);
						queue.add(j);
					}
				}
			}
			builders.add(cb);
		}

		builders.sort(Comparator.comparingDouble(c -> c.minDistSq));
		totalDetectedVeins = builders.size();

		int veinCount = Math.min(MAX_RENDER_CLUSTERS, builders.size());
		for (int i = 0; i < veinCount; i++) {
			renderClusters.add(builders.get(i).toCluster());
		}
	}

	private static boolean matchesActiveFilter(BlockState bs) {
		return classifyActive(bs) != null;
	}

	public static boolean shouldHideInXray(BlockState bs) {
		if (bs.is(Blocks.DIAMOND_ORE) || bs.is(Blocks.DEEPSLATE_DIAMOND_ORE) || bs.is(Blocks.DIAMOND_BLOCK)) {
			return !CarbonState.oreFilterDiamond;
		}
		if (bs.is(Blocks.ANCIENT_DEBRIS) || bs.is(Blocks.NETHERITE_BLOCK)) {
			return !CarbonState.oreFilterDebris;
		}
		if (bs.is(Blocks.EMERALD_ORE) || bs.is(Blocks.DEEPSLATE_EMERALD_ORE) || bs.is(Blocks.EMERALD_BLOCK)) {
			return !CarbonState.oreFilterEmerald;
		}
		if (bs.is(Blocks.BUDDING_AMETHYST) || bs.is(Blocks.AMETHYST_BLOCK) || bs.is(Blocks.END_PORTAL_FRAME)
			|| bs.is(Blocks.SCULK_CATALYST) || bs.is(Blocks.SUSPICIOUS_SAND) || bs.is(Blocks.SUSPICIOUS_GRAVEL)) {
			return !CarbonState.oreFilterRare;
		}
		if (bs.is(Blocks.GOLD_ORE) || bs.is(Blocks.DEEPSLATE_GOLD_ORE) || bs.is(Blocks.NETHER_GOLD_ORE)
			|| bs.is(Blocks.GILDED_BLACKSTONE) || bs.is(Blocks.RAW_GOLD_BLOCK) || bs.is(Blocks.GOLD_BLOCK)) {
			return !CarbonState.oreFilterGold;
		}
		if (bs.is(Blocks.IRON_ORE) || bs.is(Blocks.DEEPSLATE_IRON_ORE) || bs.is(Blocks.RAW_IRON_BLOCK) || bs.is(Blocks.IRON_BLOCK)) {
			return !CarbonState.oreFilterIron;
		}
		if (bs.is(Blocks.LAPIS_ORE) || bs.is(Blocks.DEEPSLATE_LAPIS_ORE) || bs.is(Blocks.LAPIS_BLOCK)
			|| bs.is(Blocks.REDSTONE_ORE) || bs.is(Blocks.DEEPSLATE_REDSTONE_ORE) || bs.is(Blocks.REDSTONE_BLOCK)) {
			return !CarbonState.oreFilterRedLapis;
		}
		if (bs.is(Blocks.COPPER_ORE) || bs.is(Blocks.DEEPSLATE_COPPER_ORE) || bs.is(Blocks.RAW_COPPER_BLOCK)
			|| bs.is(Blocks.COAL_ORE) || bs.is(Blocks.DEEPSLATE_COAL_ORE) || bs.is(Blocks.COAL_BLOCK)
			|| bs.is(Blocks.NETHER_QUARTZ_ORE)) {
			return !CarbonState.oreFilterCopperCoal;
		}
		return false;
	}

	private static OreCategory classifyActive(BlockState bs) {
		if (CarbonState.oreFilterDiamond) {
			if (bs.is(Blocks.DIAMOND_ORE) || bs.is(Blocks.DEEPSLATE_DIAMOND_ORE)) {
				return OreCategory.DIAMOND;
			}
		}
		if (CarbonState.oreFilterDebris) {
			if (bs.is(Blocks.ANCIENT_DEBRIS)) {
				return OreCategory.DEBRIS;
			}
		}
		if (CarbonState.oreFilterEmerald) {
			if (bs.is(Blocks.EMERALD_ORE) || bs.is(Blocks.DEEPSLATE_EMERALD_ORE)) {
				return OreCategory.EMERALD;
			}
		}
		if (CarbonState.oreFilterRare) {
			if (bs.is(Blocks.BUDDING_AMETHYST) || bs.is(Blocks.END_PORTAL_FRAME)) {
				return OreCategory.RARE;
			}
		}
		if (CarbonState.oreFilterGold) {
			if (bs.is(Blocks.GOLD_ORE) || bs.is(Blocks.DEEPSLATE_GOLD_ORE) || bs.is(Blocks.NETHER_GOLD_ORE) || bs.is(Blocks.GILDED_BLACKSTONE)) {
				return OreCategory.GOLD;
			}
		}
		if (CarbonState.oreFilterIron) {
			if (bs.is(Blocks.IRON_ORE) || bs.is(Blocks.DEEPSLATE_IRON_ORE) || bs.is(Blocks.RAW_IRON_BLOCK)) {
				return OreCategory.IRON;
			}
		}
		if (CarbonState.oreFilterRedLapis) {
			if (bs.is(Blocks.LAPIS_ORE) || bs.is(Blocks.DEEPSLATE_LAPIS_ORE)) {
				return OreCategory.LAPIS;
			}
			if (bs.is(Blocks.REDSTONE_ORE) || bs.is(Blocks.DEEPSLATE_REDSTONE_ORE)) {
				return OreCategory.REDSTONE;
			}
		}
		if (CarbonState.oreFilterCopperCoal) {
			if (bs.is(Blocks.COPPER_ORE) || bs.is(Blocks.DEEPSLATE_COPPER_ORE) || bs.is(Blocks.RAW_COPPER_BLOCK)) {
				return OreCategory.COPPER;
			}
			if (bs.is(Blocks.COAL_ORE) || bs.is(Blocks.DEEPSLATE_COAL_ORE)) {
				return OreCategory.COAL;
			}
			if (bs.is(Blocks.NETHER_QUARTZ_ORE)) {
				return OreCategory.QUARTZ;
			}
		}
		return null;
	}

	private static final class ClusterBuilder {
		final OreCategory category;
		final List<OreBlockBox> members = new ArrayList<>();
		double sumX = 0.0;
		double sumZ = 0.0;
		double maxY = Double.NEGATIVE_INFINITY;
		double minDistSq = Double.POSITIVE_INFINITY;

		ClusterBuilder(OreBlockBox first) {
			this.category = first.category;
			add(first);
		}

		boolean isAdjacentTo(OreBlockBox b) {
			for (OreBlockBox m : members) {
				if (Math.abs(m.x - b.x) <= 2 && Math.abs(m.y - b.y) <= 2 && Math.abs(m.z - b.z) <= 2) {
					return true;
				}
			}
			return false;
		}

		void add(OreBlockBox b) {
			members.add(b);
			sumX += b.x + 0.5;
			sumZ += b.z + 0.5;
			if (b.y + 1.0 > maxY) {
				maxY = b.y + 1.0;
			}
			if (b.distSq < minDistSq) {
				minDistSq = b.distSq;
			}
		}

		OreVeinCluster toCluster() {
			int n = members.size();
			return new OreVeinCluster(sumX / n, maxY, sumZ / n, category, n, minDistSq);
		}
	}
}
