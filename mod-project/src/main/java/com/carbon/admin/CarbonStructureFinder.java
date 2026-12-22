package com.carbon.admin;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class CarbonStructureFinder {
	private static final int[][] RING_OFFSETS = {
		{0, 0}, {1, 0}, {0, 1}, {-1, 0}, {0, -1},
		{1, 1}, {-1, 1}, {1, -1}, {-1, -1}
	};

	private static String lastSearchAction = "";
	private static int repeatIndex = 0;
	private static int lastFoundX = Integer.MIN_VALUE;
	private static int lastFoundZ = Integer.MIN_VALUE;

	private CarbonStructureFinder() {}

	public static boolean handleAction(MinecraftServer server, ServerPlayer sp, String action) {
		if (CarbonSharedConfig.ACTION_FINDER_TELEPORT.equals(action)) {
			teleportToResult(server, sp);
			return true;
		}
		if (!action.startsWith("FIND_")) {
			return false;
		}

		if (action.equals(lastSearchAction) && CarbonSharedConfig.finderHasResult) {
			repeatIndex++;
		} else {
			lastSearchAction = action;
			repeatIndex = 0;
			lastFoundX = Integer.MIN_VALUE;
			lastFoundZ = Integer.MIN_VALUE;
		}

		return switch (action) {
			case CarbonSharedConfig.ACTION_FIND_VILLAGE -> {
				findStructureByTag(server, sp, Level.OVERWORLD, StructureTags.VILLAGE, 80, "Köy", 0xFF00E676, "SURFACE", 72);
				yield true;
			}
			case CarbonSharedConfig.ACTION_FIND_STRONGHOLD -> {
				findStructureByTag(server, sp, Level.OVERWORLD, StructureTags.EYE_OF_ENDER_LOCATED, 100, "End Kalesi", 0xFFC066FF, "UNDERGROUND_STRONGHOLD", 0);
				yield true;
			}
			case CarbonSharedConfig.ACTION_FIND_ANCIENT_CITY -> {
				findStructureByKey(server, sp, Level.OVERWORLD, BuiltinStructures.ANCIENT_CITY, 100, "Antik Şehir", 0xFF00F5FF, "UNDERGROUND_DEEP", -51);
				yield true;
			}
			case CarbonSharedConfig.ACTION_FIND_TRIAL_CHAMBERS -> {
				findStructureByKey(server, sp, Level.OVERWORLD, BuiltinStructures.TRIAL_CHAMBERS, 80, "Deneme Odaları", 0xFFFF7722, "UNDERGROUND_MID", -20);
				yield true;
			}
			case CarbonSharedConfig.ACTION_FIND_TREASURE -> {
				findStructureByKey(server, sp, Level.OVERWORLD, BuiltinStructures.BURIED_TREASURE, 80, "Gömülü Hazine", 0xFFFFD700, "SURFACE", 64);
				yield true;
			}
			case CarbonSharedConfig.ACTION_FIND_MANSION -> {
				findStructureByKey(server, sp, Level.OVERWORLD, BuiltinStructures.WOODLAND_MANSION, 120, "Orman Konağı", 0xFFF59E0B, "SURFACE", 72);
				yield true;
			}
			case CarbonSharedConfig.ACTION_FIND_FORTRESS -> {
				findStructureByKey(server, sp, Level.NETHER, BuiltinStructures.FORTRESS, 80, "Nether Kalesi", 0xFFFF3355, "NETHER_SAFE", 64);
				yield true;
			}
			case CarbonSharedConfig.ACTION_FIND_BASTION -> {
				findStructureByKey(server, sp, Level.NETHER, BuiltinStructures.BASTION_REMNANT, 80, "Bastion Kalıntısı", 0xFFFFB800, "NETHER_SAFE", 64);
				yield true;
			}
			case CarbonSharedConfig.ACTION_FIND_END_CITY -> {
				findStructureByKey(server, sp, Level.END, BuiltinStructures.END_CITY, 100, "End Şehri", 0xFFD946EF, "END_SAFE", 68);
				yield true;
			}
			case CarbonSharedConfig.ACTION_FIND_BIOME_CHERRY -> {
				findBiome(server, sp, Level.OVERWORLD, Biomes.CHERRY_GROVE, "Kiraz Korusu", 0xFFFF77CC, "SURFACE");
				yield true;
			}
			case CarbonSharedConfig.ACTION_FIND_BIOME_MUSHROOM -> {
				findBiome(server, sp, Level.OVERWORLD, Biomes.MUSHROOM_FIELDS, "Mantar Adası", 0xFFA855F7, "SURFACE");
				yield true;
			}
			case CarbonSharedConfig.ACTION_FIND_BIOME_LUSH -> {
				findBiome(server, sp, Level.OVERWORLD, Biomes.LUSH_CAVES, "Gür Mağara", 0xFF22C55E, "BIOME_Y");
				yield true;
			}
			default -> false;
		};
	}

	private static BlockPos progressiveFindStructure(ServerLevel level, TagKey<Structure> tag, BlockPos origin, int maxRadius) {
		int[] steps = {24, 64, maxRadius};
		for (int r : steps) {
			int clamped = Math.min(r, maxRadius);
			BlockPos found = level.findNearestMapStructure(tag, origin, clamped, false);
			if (found != null) {
				return found;
			}
			if (clamped >= maxRadius) {
				break;
			}
		}
		return null;
	}

	private static BlockPos progressiveFindStructure(ServerLevel level, HolderSet<Structure> set, BlockPos origin, int maxRadius) {
		int[] steps = {24, 64, maxRadius};
		for (int r : steps) {
			int clamped = Math.min(r, maxRadius);
			BlockPos found = level.findNearestMapStructure(set, origin, clamped, false);
			if (found != null) {
				return found;
			}
			if (clamped >= maxRadius) {
				break;
			}
		}
		return null;
	}

	private static BlockPos resolveSearchOrigin(ServerPlayer sp, ResourceKey<Level> targetDim) {
		ResourceKey<Level> curDim = sp.level().dimension();
		if (curDim.equals(targetDim)) {
			return sp.blockPosition();
		}
		if (targetDim == Level.OVERWORLD && curDim == Level.NETHER) {
			return new BlockPos(sp.getBlockX() * 8, 64, sp.getBlockZ() * 8);
		}
		if (targetDim == Level.NETHER && curDim == Level.OVERWORLD) {
			return new BlockPos(sp.getBlockX() / 8, 64, sp.getBlockZ() / 8);
		}
		if (targetDim == Level.END) {
			// Dis End adalari merkezden ~1000m sonra baslar
			return new BlockPos(1000, 64, 0);
		}
		return new BlockPos(0, 64, 0);
	}

	private static void findStructureByTag(
		MinecraftServer server,
		ServerPlayer sp,
		ResourceKey<Level> targetDim,
		TagKey<Structure> tag,
		int chunkRadius,
		String title,
		int colorArgb,
		String heightMode,
		int defaultY
	) {
		ServerLevel targetLevel = server.getLevel(targetDim);
		if (targetLevel == null) {
			setNotFound(sp, title);
			return;
		}
		BlockPos baseOrigin = resolveSearchOrigin(sp, targetDim);
		int startStep = Math.floorMod(repeatIndex, RING_OFFSETS.length);
		BlockPos chosen = null;
		int usedStep = 0;

		for (int i = 0; i < RING_OFFSETS.length; i++) {
			int stepIdx = (startStep + i) % RING_OFFSETS.length;
			BlockPos searchOrigin = baseOrigin.offset(RING_OFFSETS[stepIdx][0] * 1200, 0, RING_OFFSETS[stepIdx][1] * 1200);
			BlockPos found = progressiveFindStructure(targetLevel, tag, searchOrigin, chunkRadius);
			if (found == null) continue;
			boolean sameAsLast = lastFoundX != Integer.MIN_VALUE && Math.hypot(found.getX() - lastFoundX, found.getZ() - lastFoundZ) <= 96.0;
			boolean standingInside = repeatIndex == 0 && Math.hypot(found.getX() - baseOrigin.getX(), found.getZ() - baseOrigin.getZ()) < 40.0;
			if (chosen == null) {
				chosen = found;
				usedStep = stepIdx;
			}
			if (!sameAsLast && !standingInside) {
				chosen = found;
				usedStep = stepIdx;
				break;
			}
		}

		if (chosen == null) {
			setNotFound(sp, title);
			return;
		}
		String label = usedStep > 0 ? (title + " #" + (usedStep + 1)) : title;
		lastFoundX = chosen.getX();
		lastFoundZ = chosen.getZ();
		recordFound(sp, targetLevel, baseOrigin, chosen.getX(), defaultY, chosen.getZ(), label, colorArgb, heightMode);
	}

	private static void findStructureByKey(
		MinecraftServer server,
		ServerPlayer sp,
		ResourceKey<Level> targetDim,
		ResourceKey<Structure> key,
		int chunkRadius,
		String title,
		int colorArgb,
		String heightMode,
		int defaultY
	) {
		ServerLevel targetLevel = server.getLevel(targetDim);
		if (targetLevel == null) {
			setNotFound(sp, title);
			return;
		}
		Registry<Structure> reg = targetLevel.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		Holder.Reference<Structure> ref = reg.get(key).orElse(null);
		if (ref == null) {
			setNotFound(sp, title);
			return;
		}
		BlockPos baseOrigin = resolveSearchOrigin(sp, targetDim);
		HolderSet<Structure> holderSet = HolderSet.direct(ref);
		int startStep = Math.floorMod(repeatIndex, RING_OFFSETS.length);
		BlockPos chosen = null;
		int usedStep = 0;

		for (int i = 0; i < RING_OFFSETS.length; i++) {
			int stepIdx = (startStep + i) % RING_OFFSETS.length;
			BlockPos searchOrigin = baseOrigin.offset(RING_OFFSETS[stepIdx][0] * 1200, 0, RING_OFFSETS[stepIdx][1] * 1200);
			BlockPos found = progressiveFindStructure(targetLevel, holderSet, searchOrigin, chunkRadius);
			if (found == null) continue;
			boolean sameAsLast = lastFoundX != Integer.MIN_VALUE && Math.hypot(found.getX() - lastFoundX, found.getZ() - lastFoundZ) <= 96.0;
			boolean standingInside = repeatIndex == 0 && Math.hypot(found.getX() - baseOrigin.getX(), found.getZ() - baseOrigin.getZ()) < 40.0;
			if (chosen == null) {
				chosen = found;
				usedStep = stepIdx;
			}
			if (!sameAsLast && !standingInside) {
				chosen = found;
				usedStep = stepIdx;
				break;
			}
		}

		if (chosen == null) {
			setNotFound(sp, title);
			return;
		}
		String label = usedStep > 0 ? (title + " #" + (usedStep + 1)) : title;
		lastFoundX = chosen.getX();
		lastFoundZ = chosen.getZ();
		recordFound(sp, targetLevel, baseOrigin, chosen.getX(), defaultY, chosen.getZ(), label, colorArgb, heightMode);
	}

	private static void findBiome(
		MinecraftServer server,
		ServerPlayer sp,
		ResourceKey<Level> targetDim,
		ResourceKey<Biome> biomeKey,
		String title,
		int colorArgb,
		String heightMode
	) {
		ServerLevel targetLevel = server.getLevel(targetDim);
		if (targetLevel == null) {
			setNotFound(sp, title);
			return;
		}
		BlockPos baseOrigin = resolveSearchOrigin(sp, targetDim);
		int startStep = Math.floorMod(repeatIndex, RING_OFFSETS.length);
		BlockPos chosen = null;
		int usedStep = 0;

		for (int i = 0; i < RING_OFFSETS.length; i++) {
			int stepIdx = (startStep + i) % RING_OFFSETS.length;
			BlockPos searchOrigin = baseOrigin.offset(RING_OFFSETS[stepIdx][0] * 1800, 0, RING_OFFSETS[stepIdx][1] * 1800);
			Pair<BlockPos, Holder<Biome>> pair = targetLevel.findClosestBiome3d(
				holder -> holder.is(biomeKey),
				searchOrigin,
				6400,
				32,
				64
			);
			if (pair == null) continue;
			BlockPos pos = pair.getFirst();
			boolean sameAsLast = lastFoundX != Integer.MIN_VALUE && Math.hypot(pos.getX() - lastFoundX, pos.getZ() - lastFoundZ) <= 96.0;
			if (chosen == null) {
				chosen = pos;
				usedStep = stepIdx;
			}
			if (!sameAsLast) {
				chosen = pos;
				usedStep = stepIdx;
				break;
			}
		}

		if (chosen == null) {
			setNotFound(sp, title);
			return;
		}
		int y = "BIOME_Y".equals(heightMode) ? chosen.getY() : 72;
		String label = usedStep > 0 ? (title + " #" + (usedStep + 1)) : title;
		lastFoundX = chosen.getX();
		lastFoundZ = chosen.getZ();
		recordFound(sp, targetLevel, baseOrigin, chosen.getX(), y, chosen.getZ(), label, colorArgb, heightMode);
	}

	private static void recordFound(
		ServerPlayer sp,
		ServerLevel targetLevel,
		BlockPos origin,
		int fx,
		int fy,
		int fz,
		String title,
		int colorArgb,
		String heightMode
	) {
		int safeY = fy;
		if ("SURFACE".equals(heightMode) && targetLevel.hasChunk(fx >> 4, fz >> 4)) {
			safeY = targetLevel.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, fx, fz);
		}
		long dist = Math.round(Math.hypot(fx - origin.getX(), fz - origin.getZ()));
		String dimId = targetLevel.dimension().identifier().toString();

		CarbonSharedConfig.finderHasResult = true;
		CarbonSharedConfig.finderTitle = title;
		CarbonSharedConfig.finderX = fx;
		CarbonSharedConfig.finderY = safeY;
		CarbonSharedConfig.finderZ = fz;
		CarbonSharedConfig.finderDimension = dimId;
		CarbonSharedConfig.finderColor = colorArgb;
		CarbonSharedConfig.finderHeightMode = heightMode;
		CarbonSharedConfig.finderStatusText = String.format(Locale.ROOT, "§aXYZ: §f%d, %d, %d §7(%dm)", fx, safeY, fz, dist);
		CarbonSharedConfig.finderRevision++;

		sp.sendSystemMessage(Component.literal(
			String.format(Locale.ROOT, "§b§l[BULUCU] §f%s bulundu: §a%d, %d, %d §7(%dm • %s)", title, fx, safeY, fz, dist, formatDimShort(dimId))
		));
	}

	private static void setNotFound(ServerPlayer sp, String title) {
		CarbonSharedConfig.finderHasResult = false;
		CarbonSharedConfig.finderTitle = "";
		CarbonSharedConfig.finderStatusText = "§c✖ Yakında " + title + " bulunamadı (başka bölgede deneyin).";
		CarbonSharedConfig.finderRevision++;
		sp.sendSystemMessage(Component.literal("§c[BULUCU] Yakında " + title + " bulunamadı."));
	}

	private static void teleportToResult(MinecraftServer server, ServerPlayer sp) {
		if (!CarbonSharedConfig.finderHasResult) {
			sp.sendSystemMessage(Component.literal("§e[BULUCU] Önce bir yapı veya biyom arayın!"));
			return;
		}
		String dimStr = CarbonSharedConfig.finderDimension;
		Identifier dimId = Identifier.tryParse(dimStr);
		ServerLevel targetLevel = dimId != null
			? server.getLevel(ResourceKey.create(Registries.DIMENSION, dimId))
			: null;
		if (targetLevel == null) {
			targetLevel = server.overworld();
		}

		int tx = CarbonSharedConfig.finderX;
		int tz = CarbonSharedConfig.finderZ;
		int ty = CarbonSharedConfig.finderY;
		String mode = CarbonSharedConfig.finderHeightMode;

		// Yalnızca hedef chunk'i yukle
		targetLevel.getChunk(tx >> 4, tz >> 4);

		Map<BlockPos, BlockState> undoSnapshot = new HashMap<>();
		BlockPos safePos = resolveSafeLandingPos(targetLevel, tx, ty, tz, mode, undoSnapshot);
		CarbonBuilder.pushExternalSnapshot(undoSnapshot);
		CarbonSharedConfig.finderY = safePos.getY();
		CarbonSharedConfig.finderStatusText = String.format(Locale.ROOT, "§aXYZ: §f%d, %d, %d §7(Işınlanıldı)", safePos.getX(), safePos.getY(), safePos.getZ());
		CarbonSharedConfig.finderRevision++;

		// Varis guvenligi: kisa sureli tam hasar + ates direnci
		sp.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 4, true, false));
		sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 240, 0, true, false));

		sp.teleportTo(targetLevel, safePos.getX() + 0.5, safePos.getY(), safePos.getZ() + 0.5, Set.of(), sp.getYRot(), sp.getXRot(), true);
		sp.resetFallDistance();
		sp.sendSystemMessage(Component.literal(
			"§a§l[BULUCU] Güvenli ışınlanma tamamlandı: §f" + CarbonSharedConfig.finderTitle
				+ " §7(" + safePos.getX() + ", " + safePos.getY() + ", " + safePos.getZ() + ")"
		));
	}

	private static BlockPos resolveSafeLandingPos(ServerLevel sl, int tx, int ty, int tz, String mode, Map<BlockPos, BlockState> undo) {
		int[][] offsets = {{0, 0}, {3, 0}, {-3, 0}, {0, 3}, {0, -3}};

		if ("SURFACE".equals(mode)) {
			int sy = Math.max(sl.getMinY() + 2, sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, tx, tz));
			BlockPos floor = new BlockPos(tx, sy - 1, tz);
			if (!sl.getFluidState(floor).isEmpty()) {
				CarbonBuilder.recordAndSetBlock(sl, floor, Blocks.GLASS.defaultBlockState(), undo);
			}
			return new BlockPos(tx, sy, tz);
		}

		if ("END_SAFE".equals(mode)) {
			int sy = sl.getHeight(Heightmap.Types.MOTION_BLOCKING, tx, tz);
			if (sy <= 5) {
				buildSafetyPad(sl, tx, 64, tz, undo);
				return new BlockPos(tx, 65, tz);
			}
			return new BlockPos(tx, sy, tz);
		}

		if ("NETHER_SAFE".equals(mode)) {
			for (int[] off : offsets) {
				int x = tx + off[0];
				int z = tz + off[1];
				for (int y = 100; y >= 34; y--) {
					BlockPos candidate = new BlockPos(x, y, z);
					if (isStandableSpot(sl, candidate)) {
						return candidate;
					}
				}
			}
			buildSafetyPad(sl, tx, 63, tz, undo);
			return new BlockPos(tx, 64, tz);
		}

		int minSearchY;
		int maxSearchY;
		if ("UNDERGROUND_DEEP".equals(mode)) {
			minSearchY = -53;
			maxSearchY = -32;
		} else if ("UNDERGROUND_MID".equals(mode)) {
			minSearchY = -36;
			maxSearchY = -4;
		} else if ("UNDERGROUND_STRONGHOLD".equals(mode)) {
			minSearchY = -28;
			maxSearchY = 38;
		} else {
			minSearchY = Math.max(sl.getMinY() + 4, ty - 16);
			maxSearchY = Math.min(sl.getMaxY() - 4, ty + 16);
		}

		for (int[] off : offsets) {
			int x = tx + off[0];
			int z = tz + off[1];
			for (int y = maxSearchY; y >= minSearchY; y--) {
				BlockPos candidate = new BlockPos(x, y, z);
				if (isStandableSpot(sl, candidate)) {
					return candidate;
				}
			}
		}

		// Bosluk bulunamazsa 3x3x3 guvenli oda oy (Undo destekli)
		int safeY = Math.clamp(ty, sl.getMinY() + 4, sl.getMaxY() - 4);
		carveSafePocket(sl, tx, safeY, tz, undo);
		return new BlockPos(tx, safeY, tz);
	}

	private static boolean isStandableSpot(ServerLevel sl, BlockPos feet) {
		if (!sl.isInWorldBounds(feet) || feet.getY() <= sl.getMinY() + 1) {
			return false;
		}
		BlockPos floor = feet.below();
		BlockPos head = feet.above();
		return !sl.getBlockState(floor).getCollisionShape(sl, floor).isEmpty()
			&& sl.getFluidState(floor).isEmpty()
			&& sl.getBlockState(feet).getCollisionShape(sl, feet).isEmpty()
			&& sl.getFluidState(feet).isEmpty()
			&& sl.getBlockState(head).getCollisionShape(sl, head).isEmpty()
			&& sl.getFluidState(head).isEmpty();
	}

	private static void buildSafetyPad(ServerLevel sl, int cx, int floorY, int cz, Map<BlockPos, BlockState> undo) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				BlockPos f = new BlockPos(cx + dx, floorY, cz + dz);
				CarbonBuilder.recordAndSetBlock(sl, f, (dx == 0 && dz == 0) ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.OBSIDIAN.defaultBlockState(), undo);
				setBreakableAir(sl, new BlockPos(cx + dx, floorY + 1, cz + dz), undo);
				setBreakableAir(sl, new BlockPos(cx + dx, floorY + 2, cz + dz), undo);
			}
		}
	}

	private static void carveSafePocket(ServerLevel sl, int cx, int feetY, int cz, Map<BlockPos, BlockState> undo) {
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				BlockPos floor = new BlockPos(cx + dx, feetY - 1, cz + dz);
				if (sl.getBlockState(floor).getCollisionShape(sl, floor).isEmpty() || !sl.getFluidState(floor).isEmpty() || (dx == 0 && dz == 0)) {
					CarbonBuilder.recordAndSetBlock(sl, floor, (dx == 0 && dz == 0) ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState(), undo);
				}
				setBreakableAir(sl, new BlockPos(cx + dx, feetY, cz + dz), undo);
				setBreakableAir(sl, new BlockPos(cx + dx, feetY + 1, cz + dz), undo);
				setBreakableAir(sl, new BlockPos(cx + dx, feetY + 2, cz + dz), undo);
			}
		}
	}

	private static void setBreakableAir(ServerLevel sl, BlockPos pos, Map<BlockPos, BlockState> undo) {
		CarbonBuilder.recordAndSetBlock(sl, pos, Blocks.AIR.defaultBlockState(), undo);
	}

	private static String formatDimShort(String dimId) {
		if ("minecraft:the_nether".equals(dimId)) return "Nether";
		if ("minecraft:the_end".equals(dimId)) return "End";
		return "Dünya";
	}
}
