package com.carbon.admin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

public final class CarbonBuilder {
	private static final int MAX_UNDO_SNAPSHOTS = 8;
	private static final int MAX_VOLUME = 32768;
	private static final Deque<Map<BlockPos, BlockState>> UNDO_STACK = new ArrayDeque<>();

	private CarbonBuilder() {}

	public static void setPos1(ServerPlayer sp) {
		String dim = sp.level().dimension().identifier().toString();
		if (!dim.equals(CarbonSharedConfig.weDimension)) {
			CarbonSharedConfig.wePos2 = null;
			CarbonSharedConfig.weDimension = dim;
		}
		CarbonSharedConfig.wePos1 = sp.blockPosition();
		CarbonSharedConfig.undoStackSize = UNDO_STACK.size();
		sp.sendSystemMessage(Component.literal(
			"§b§l[WE] Pos1 ayarlandı: §f"
				+ CarbonSharedConfig.wePos1.getX() + ", "
				+ CarbonSharedConfig.wePos1.getY() + ", "
				+ CarbonSharedConfig.wePos1.getZ()
				+ " §7| " + CarbonSharedConfig.getSelectionSummary()
		));
	}

	public static void setPos2(ServerPlayer sp) {
		String dim = sp.level().dimension().identifier().toString();
		if (!dim.equals(CarbonSharedConfig.weDimension)) {
			CarbonSharedConfig.wePos1 = null;
			CarbonSharedConfig.weDimension = dim;
		}
		CarbonSharedConfig.wePos2 = sp.blockPosition();
		CarbonSharedConfig.undoStackSize = UNDO_STACK.size();
		sp.sendSystemMessage(Component.literal(
			"§b§l[WE] Pos2 ayarlandı: §f"
				+ CarbonSharedConfig.wePos2.getX() + ", "
				+ CarbonSharedConfig.wePos2.getY() + ", "
				+ CarbonSharedConfig.wePos2.getZ()
				+ " §7| " + CarbonSharedConfig.getSelectionSummary()
		));
	}

	public static boolean recordAndSetBlock(ServerLevel sl, BlockPos pos, BlockState target, Map<BlockPos, BlockState> snapshot) {
		return setBlockWithUndo(sl, pos, target, snapshot);
	}

	public static void pushExternalSnapshot(Map<BlockPos, BlockState> snapshot) {
		pushSnapshot(snapshot);
		CarbonSharedConfig.oreScanDirty = true;
	}

	public static BlockState resolveFillState(ServerPlayer sp) {
		ItemStack main = sp.getMainHandItem();
		if (!main.isEmpty() && main.getItem() instanceof BlockItem bi) {
			return bi.getBlock().defaultBlockState();
		}
		return Blocks.STONE_BRICKS.defaultBlockState();
	}

	public static void fillSelection(ServerPlayer sp) {
		if (!(sp.level() instanceof ServerLevel sl)) return;
		if (!validateSelection(sp)) return;
		BlockPos p1 = CarbonSharedConfig.wePos1;
		BlockPos p2 = CarbonSharedConfig.wePos2;
		BlockState target = resolveFillState(sp);

		Map<BlockPos, BlockState> snapshot = new HashMap<>();
		int changed = 0;
		for (int x = Math.min(p1.getX(), p2.getX()); x <= Math.max(p1.getX(), p2.getX()); x++) {
			for (int y = Math.min(p1.getY(), p2.getY()); y <= Math.max(p1.getY(), p2.getY()); y++) {
				for (int z = Math.min(p1.getZ(), p2.getZ()); z <= Math.max(p1.getZ(), p2.getZ()); z++) {
					BlockPos pos = new BlockPos(x, y, z);
					if (setBlockWithUndo(sl, pos, target, snapshot)) changed++;
				}
			}
		}
		pushSnapshot(snapshot);
		sp.sendSystemMessage(Component.literal("§a§l[WE] Alan dolduruldu: §f" + changed + " blok"));
	}

	public static void clearSelection(ServerPlayer sp) {
		if (!(sp.level() instanceof ServerLevel sl)) return;
		if (!validateSelection(sp)) return;
		BlockPos p1 = CarbonSharedConfig.wePos1;
		BlockPos p2 = CarbonSharedConfig.wePos2;
		BlockState air = Blocks.AIR.defaultBlockState();

		Map<BlockPos, BlockState> snapshot = new HashMap<>();
		int changed = 0;
		for (int x = Math.min(p1.getX(), p2.getX()); x <= Math.max(p1.getX(), p2.getX()); x++) {
			for (int y = Math.min(p1.getY(), p2.getY()); y <= Math.max(p1.getY(), p2.getY()); y++) {
				for (int z = Math.min(p1.getZ(), p2.getZ()); z <= Math.max(p1.getZ(), p2.getZ()); z++) {
					BlockPos pos = new BlockPos(x, y, z);
					if (setBlockWithUndo(sl, pos, air, snapshot)) changed++;
				}
			}
		}
		pushSnapshot(snapshot);
		sp.sendSystemMessage(Component.literal("§e§l[WE] Alan temizlendi: §f" + changed + " blok"));
	}

	public static void wallsSelection(ServerPlayer sp) {
		if (!(sp.level() instanceof ServerLevel sl)) return;
		if (!validateSelection(sp)) return;
		BlockPos p1 = CarbonSharedConfig.wePos1;
		BlockPos p2 = CarbonSharedConfig.wePos2;
		int minX = Math.min(p1.getX(), p2.getX());
		int maxX = Math.max(p1.getX(), p2.getX());
		int minY = Math.min(p1.getY(), p2.getY());
		int maxY = Math.max(p1.getY(), p2.getY());
		int minZ = Math.min(p1.getZ(), p2.getZ());
		int maxZ = Math.max(p1.getZ(), p2.getZ());
		BlockState target = resolveFillState(sp);

		Map<BlockPos, BlockState> snapshot = new HashMap<>();
		int changed = 0;
		for (int x = minX; x <= maxX; x++) {
			for (int y = minY; y <= maxY; y++) {
				for (int z = minZ; z <= maxZ; z++) {
					if (x == minX || x == maxX || z == minZ || z == maxZ) {
						if (setBlockWithUndo(sl, new BlockPos(x, y, z), target, snapshot)) changed++;
					}
				}
			}
		}
		pushSnapshot(snapshot);
		sp.sendSystemMessage(Component.literal("§b§l[WE] Duvar örüldü: §f" + changed + " blok"));
	}

	public static void buildGlassDome(ServerPlayer sp, int radius) {
		if (!(sp.level() instanceof ServerLevel sl)) return;
		BlockPos origin = sp.blockPosition();
		Map<BlockPos, BlockState> snapshot = new HashMap<>();
		double innerSq = (radius - 0.8) * (radius - 0.8);
		double outerSq = (radius + 0.4) * (radius + 0.4);
		int changed = 0;

		for (int dx = -radius; dx <= radius; dx++) {
			for (int dy = 0; dy <= radius; dy++) {
				for (int dz = -radius; dz <= radius; dz++) {
					double distSq = dx * dx + dy * dy + dz * dz;
					if (distSq > outerSq) continue;
					BlockPos pos = origin.offset(dx, dy, dz);
					BlockState target;
					if (distSq >= innerSq) {
						target = (dy == 0 && ((dx + dz) % 2 == 0))
							? Blocks.SEA_LANTERN.defaultBlockState()
							: Blocks.GLASS.defaultBlockState();
					} else {
						target = Blocks.AIR.defaultBlockState();
					}
					if (setBlockWithUndo(sl, pos, target, snapshot)) changed++;
				}
			}
		}
		pushSnapshot(snapshot);
		sp.sendSystemMessage(Component.literal("§b§l[WE] Cam Kubbe (r=" + radius + ") kuruldu: §f" + changed + " blok"));
	}

	public static void buildInstantBase(ServerPlayer sp) {
		if (!(sp.level() instanceof ServerLevel sl)) return;
		BlockPos origin = sp.blockPosition();
		Map<BlockPos, BlockState> snapshot = new HashMap<>();

		for (int dx = -3; dx <= 3; dx++) {
			for (int dy = -1; dy <= 4; dy++) {
				for (int dz = -3; dz <= 3; dz++) {
					BlockPos p = origin.offset(dx, dy, dz);
					BlockState target;
					if (dy == -1) {
						target = (dx == 0 && dz == 0)
							? Blocks.SEA_LANTERN.defaultBlockState()
							: Blocks.POLISHED_DEEPSLATE.defaultBlockState();
					} else if (dy == 4) {
						target = (Math.abs(dx) <= 1 && Math.abs(dz) <= 1)
							? Blocks.SEA_LANTERN.defaultBlockState()
							: Blocks.OBSIDIAN.defaultBlockState();
					} else if (Math.abs(dx) == 3 || Math.abs(dz) == 3) {
						if (dz == 3 && dx == 0 && (dy == 0 || dy == 1)) {
							target = Blocks.AIR.defaultBlockState();
						} else if (Math.abs(dx) == 3 && Math.abs(dz) == 3) {
							target = Blocks.OBSIDIAN.defaultBlockState();
						} else if (dy == 1 || dy == 2) {
							target = Blocks.TINTED_GLASS.defaultBlockState();
						} else {
							target = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
						}
					} else {
						target = Blocks.AIR.defaultBlockState();
					}
					setBlockWithUndo(sl, p, target, snapshot);
				}
			}
		}

		setBlockWithUndo(sl, origin.offset(-2, 0, -2), Blocks.CRAFTING_TABLE.defaultBlockState(), snapshot);
		setBlockWithUndo(sl, origin.offset(2, 0, -2), Blocks.ENDER_CHEST.defaultBlockState(), snapshot);
		setBlockWithUndo(sl, origin.offset(-2, 0, 2), Blocks.ANVIL.defaultBlockState(), snapshot);
		setBlockWithUndo(sl, origin.offset(2, 0, 2), Blocks.ENCHANTING_TABLE.defaultBlockState(), snapshot);

		pushSnapshot(snapshot);
		sp.sendSystemMessage(Component.literal("§a§lKorumalı Obsidyen & Cam Üs (7×5×7) kuruldu! §7(Undo hazır)"));
	}

	public static void buildEnchantRoom(ServerPlayer sp) {
		if (!(sp.level() instanceof ServerLevel sl)) return;
		BlockPos origin = sp.blockPosition();
		Map<BlockPos, BlockState> snapshot = new HashMap<>();

		for (int dx = -3; dx <= 3; dx++) {
			for (int dy = -1; dy <= 4; dy++) {
				for (int dz = -3; dz <= 3; dz++) {
					BlockPos p = origin.offset(dx, dy, dz);
					BlockState target;
					if (dy == -1) {
						target = ((dx + dz) % 2 == 0)
							? Blocks.DARK_OAK_PLANKS.defaultBlockState()
							: Blocks.POLISHED_DEEPSLATE.defaultBlockState();
					} else if (dy == 4) {
						target = (Math.abs(dx) <= 1 && Math.abs(dz) <= 1)
							? Blocks.SEA_LANTERN.defaultBlockState()
							: Blocks.DARK_OAK_PLANKS.defaultBlockState();
					} else if (Math.abs(dx) == 3 || Math.abs(dz) == 3) {
						if (dz == 3 && dx == 0 && (dy == 0 || dy == 1)) {
							target = Blocks.AIR.defaultBlockState();
						} else if (Math.abs(dx) == 3 && Math.abs(dz) == 3) {
							target = Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
						} else {
							target = Blocks.STONE_BRICKS.defaultBlockState();
						}
					} else {
						target = Blocks.AIR.defaultBlockState();
					}
					setBlockWithUndo(sl, p, target, snapshot);
				}
			}
		}

		// Tam 15 kitaplik (Lv.30 icin optimum halka, on kapi acik)
		int[][] shelves = {
			{-2, -2}, {-1, -2}, {0, -2}, {1, -2}, {2, -2},
			{-2, -1}, {2, -1},
			{-2, 0}, {2, 0},
			{-2, 1}, {2, 1},
			{-2, 2}, {-1, 2}, {1, 2}, {2, 2}
		};
		for (int[] s : shelves) {
			setBlockWithUndo(sl, origin.offset(s[0], 0, s[1]), Blocks.BOOKSHELF.defaultBlockState(), snapshot);
		}
		setBlockWithUndo(sl, origin, Blocks.ENCHANTING_TABLE.defaultBlockState(), snapshot);
		setBlockWithUndo(sl, origin.offset(-2, 1, -2), Blocks.ANVIL.defaultBlockState(), snapshot);
		setBlockWithUndo(sl, origin.offset(2, 1, -2), Blocks.GRINDSTONE.defaultBlockState(), snapshot);

		pushSnapshot(snapshot);
		sp.sendSystemMessage(Component.literal("§d§lLv.30 Büyü Odası kuruldu (15 kitaplık, Örs & Biley taşı)!"));
	}

	public static void buildDiamondMineStairs(ServerPlayer sp) {
		if (!(sp.level() instanceof ServerLevel sl)) return;
		Direction dir = sp.getDirection();
		BlockPos start = sp.blockPosition();
		Map<BlockPos, BlockState> snapshot = new HashMap<>();
		int steps = 0;

		for (int i = 1; i <= 24; i++) {
			BlockPos stepPos = start.relative(dir, i).below(i);
			if (stepPos.getY() <= -54 || stepPos.getY() <= sl.getMinY() + 2) {
				break;
			}
			// Guvenli basamak ve 3 blok yuksek tunel
			setBlockWithUndo(sl, stepPos.below(), Blocks.COBBLESTONE.defaultBlockState(), snapshot);
			setBlockWithUndo(sl, stepPos, Blocks.AIR.defaultBlockState(), snapshot);
			setBlockWithUndo(sl, stepPos.above(), Blocks.AIR.defaultBlockState(), snapshot);
			setBlockWithUndo(sl, stepPos.above(2), Blocks.AIR.defaultBlockState(), snapshot);
			if (i % 6 == 0) {
				setBlockWithUndo(sl, stepPos, Blocks.TORCH.defaultBlockState(), snapshot);
			}
			steps++;
		}
		pushSnapshot(snapshot);
		sp.sendSystemMessage(Component.literal("§b§lGüvenli Maden Merdiveni açıldı: §f" + steps + " basamak"));
	}

	public static void undo(ServerPlayer sp) {
		if (!(sp.level() instanceof ServerLevel sl)) return;
		Map<BlockPos, BlockState> snapshot = UNDO_STACK.pollLast();
		CarbonSharedConfig.undoStackSize = UNDO_STACK.size();
		if (snapshot == null || snapshot.isEmpty()) {
			sp.sendSystemMessage(Component.literal("§e[WE] Geri alınacak işlem yok."));
			return;
		}
		for (Map.Entry<BlockPos, BlockState> entry : snapshot.entrySet()) {
			sl.setBlock(entry.getKey(), entry.getValue(), 3);
		}
		CarbonSharedConfig.oreScanDirty = true;
		sp.sendSystemMessage(Component.literal("§a§l[WE] Geri alındı: §f" + snapshot.size() + " blok restore edildi!"));
	}

	private static boolean validateSelection(ServerPlayer sp) {
		BlockPos p1 = CarbonSharedConfig.wePos1;
		BlockPos p2 = CarbonSharedConfig.wePos2;
		if (p1 == null || p2 == null) {
			sp.sendSystemMessage(Component.literal("§e[WE] Önce Pos1 ve Pos2 noktalarını işaretleyin!"));
			return false;
		}
		long vol = (long) (Math.abs(p2.getX() - p1.getX()) + 1)
			* (Math.abs(p2.getY() - p1.getY()) + 1)
			* (Math.abs(p2.getZ() - p1.getZ()) + 1);
		if (vol > MAX_VOLUME) {
			sp.sendSystemMessage(Component.literal("§c[WE] Seçim çok büyük (" + vol + " > " + MAX_VOLUME + ")! Alanı küçültün."));
			return false;
		}
		return true;
	}

	private static boolean setBlockWithUndo(ServerLevel sl, BlockPos pos, BlockState target, Map<BlockPos, BlockState> snapshot) {
		BlockState current = sl.getBlockState(pos);
		if (current.getDestroySpeed(sl, pos) < 0.0f) {
			return false;
		}
		if (current.equals(target)) {
			return false;
		}
		snapshot.putIfAbsent(pos.immutable(), current);
		sl.setBlock(pos, target, 3);
		return true;
	}

	private static void pushSnapshot(Map<BlockPos, BlockState> snapshot) {
		if (snapshot.isEmpty()) return;
		if (UNDO_STACK.size() >= MAX_UNDO_SNAPSHOTS) {
			UNDO_STACK.pollFirst();
		}
		UNDO_STACK.addLast(snapshot);
		CarbonSharedConfig.undoStackSize = UNDO_STACK.size();
		CarbonSharedConfig.oreScanDirty = true;
	}
}
