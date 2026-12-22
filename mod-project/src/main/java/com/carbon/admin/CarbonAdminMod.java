package com.carbon.admin;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Prediction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class CarbonAdminMod implements ModInitializer {
	public static final String MOD_ID = "carbonadmin";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final ThreadLocal<Boolean> BREAK_GUARD = ThreadLocal.withInitial(() -> false);
	private static final Map<UUID, Integer> SCAFFOLD_FLOOR_Y = new HashMap<>();
	private static int serverTickCounter = 0;

	private static final Item[] CHESTPLATE_PRIORITY = {
		Items.NETHERITE_CHESTPLATE,
		Items.DIAMOND_CHESTPLATE,
		Items.IRON_CHESTPLATE,
		Items.GOLDEN_CHESTPLATE,
		Items.CHAINMAIL_CHESTPLATE,
		Items.LEATHER_CHESTPLATE
	};

	@Override
	public void onInitialize() {
		PlayerBlockBreakEvents.AFTER.register(CarbonAdminMod::onAfterBlockBreak);
		UseItemCallback.EVENT.register(CarbonSandboxWeapons::handleUseItem);
		ServerTickEvents.END_SERVER_TICK.register(CarbonAdminMod::onServerTick);
		LOGGER.info("Carbon Admin & Radar Mod v3.5.1 (26.4) baslatildi!");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	private static void onAfterBlockBreak(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity) {
		if (BREAK_GUARD.get()) {
			return;
		}
		if (!(player instanceof ServerPlayer sp)) {
			return;
		}
		CarbonSharedConfig.oreScanDirty = true;

		// Otomatik Yeniden Ekme (Auto-Replant + Nether Wart, gercek tohum tuketimli)
		if (CarbonSharedConfig.autoReplantEnabled && level instanceof ServerLevel sl && tryAutoReplant(sl, sp, pos, state)) {
			return;
		}

		if (sp.isShiftKeyDown()) {
			return;
		}

		// 1. VeinMiner & TreeCapitator (dinamik limit + tas/deepslate birlesik damar + kirilma korumasi)
		if (CarbonSharedConfig.veinMinerEnabled) {
			boolean isLog = state.is(BlockTags.LOGS);
			boolean isOre = state.is(BlockTags.ORES)
				|| state.is(Blocks.ANCIENT_DEBRIS)
				|| state.is(Blocks.GILDED_BLACKSTONE);

			if (isLog || isOre) {
				if (shouldProtectTool(sp)) {
					notifyToolProtected(sp);
					return;
				}
				int limit = Math.clamp(CarbonSharedConfig.veinMinerLimit, 16, 128);
				List<BlockPos> targets = collectConnectedBlocks(level, pos, state, isLog, limit);
				if (!targets.isEmpty()) {
					BREAK_GUARD.set(true);
					try {
						for (BlockPos target : targets) {
							if (shouldProtectTool(sp)) {
								notifyToolProtected(sp);
								break;
							}
							sp.gameMode.destroyBlock(target);
						}
					} finally {
						BREAK_GUARD.set(false);
					}
				}
				return;
			}
		}

		// 2. 3x3 Hammer Mode (kirilma korumali)
		if (CarbonSharedConfig.hammer3x3Enabled && state.getDestroySpeed(level, pos) > 0.0f) {
			if (shouldProtectTool(sp)) {
				notifyToolProtected(sp);
				return;
			}
			Direction dir = Direction.orderedByNearest(sp)[0];
			Direction.Axis axis = dir.getAxis();
			List<BlockPos> targets = new ArrayList<>(8);

			for (int a = -1; a <= 1; a++) {
				for (int b = -1; b <= 1; b++) {
					if (a == 0 && b == 0) {
						continue;
					}
					BlockPos np = switch (axis) {
						case X -> pos.offset(0, a, b);
						case Y -> pos.offset(a, 0, b);
						case Z -> pos.offset(a, b, 0);
					};
					if (level.getBlockEntity(np) != null) {
						continue;
					}
					BlockState ns = level.getBlockState(np);
					if (ns.isAir() || !ns.getFluidState().isEmpty() || ns.getDestroySpeed(level, np) <= 0.0f) {
						continue;
					}
					targets.add(np);
				}
			}

			if (!targets.isEmpty()) {
				BREAK_GUARD.set(true);
				try {
					for (BlockPos target : targets) {
						if (shouldProtectTool(sp)) {
							notifyToolProtected(sp);
							break;
						}
						sp.gameMode.destroyBlock(target);
					}
				} finally {
					BREAK_GUARD.set(false);
				}
			}
		}
	}

	private static boolean shouldProtectTool(ServerPlayer sp) {
		if (sp.isCreative()) {
			return false;
		}
		ItemStack held = sp.getMainHandItem();
		return !held.isEmpty() && held.isDamageableItem() && (held.getMaxDamage() - held.getDamageValue()) <= 2;
	}

	private static void notifyToolProtected(ServerPlayer sp) {
		sp.sendOverlayMessage(Component.literal("§e§l⚠ Kırılma Koruması: §fAlet son 2 dayanıklılıkta korundu!"));
	}

	private static boolean tryAutoReplant(ServerLevel sl, ServerPlayer sp, BlockPos pos, BlockState state) {
		BlockState replantState = null;
		Item seedItem;

		if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
			replantState = crop.getStateForAge(0);
			seedItem = resolveCropSeed(state);
		} else if (state.getBlock() instanceof NetherWartBlock && state.getValue(NetherWartBlock.AGE) >= NetherWartBlock.MAX_AGE) {
			replantState = state.setValue(NetherWartBlock.AGE, 0);
			seedItem = Items.NETHER_WART;
		} else {
			return false;
		}

		boolean hasSeed = sp.isCreative();
		if (!hasSeed && seedItem != Items.AIR) {
			// Once yere yeni dusen tohumdan 1 tane dus
			for (ItemEntity ie : sl.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2.0))) {
				ItemStack st = ie.getItem();
				if (ie.isAlive() && st.is(seedItem) && !st.isEmpty()) {
					st.shrink(1);
					if (st.isEmpty()) {
						ie.discard();
					}
					hasSeed = true;
					break;
				}
			}
			// Yerde yoksa envanterden 1 tohum kullan
			if (!hasSeed) {
				hasSeed = consumeItem(sp.getInventory(), seedItem);
			}
		}

		if (hasSeed && replantState != null) {
			sl.setBlock(pos, replantState, 3);
		}
		return true;
	}

	private static Item resolveCropSeed(BlockState state) {
		if (state.is(Blocks.WHEAT)) return Items.WHEAT_SEEDS;
		if (state.is(Blocks.CARROTS)) return Items.CARROT;
		if (state.is(Blocks.POTATOES)) return Items.POTATO;
		if (state.is(Blocks.BEETROOTS)) return Items.BEETROOT_SEEDS;
		if (state.is(Blocks.NETHER_WART)) return Items.NETHER_WART;
		return state.getBlock().asItem();
	}

	private static boolean areSameOreFamily(BlockState a, BlockState b) {
		if (b.is(a.getBlock())) return true;
		if (a.is(BlockTags.IRON_ORES) && b.is(BlockTags.IRON_ORES)) return true;
		if (a.is(BlockTags.GOLD_ORES) && b.is(BlockTags.GOLD_ORES)) return true;
		if (a.is(BlockTags.COPPER_ORES) && b.is(BlockTags.COPPER_ORES)) return true;
		if ((a.is(Blocks.DIAMOND_ORE) || a.is(Blocks.DEEPSLATE_DIAMOND_ORE))
			&& (b.is(Blocks.DIAMOND_ORE) || b.is(Blocks.DEEPSLATE_DIAMOND_ORE))) return true;
		if ((a.is(Blocks.COAL_ORE) || a.is(Blocks.DEEPSLATE_COAL_ORE))
			&& (b.is(Blocks.COAL_ORE) || b.is(Blocks.DEEPSLATE_COAL_ORE))) return true;
		if ((a.is(Blocks.REDSTONE_ORE) || a.is(Blocks.DEEPSLATE_REDSTONE_ORE))
			&& (b.is(Blocks.REDSTONE_ORE) || b.is(Blocks.DEEPSLATE_REDSTONE_ORE))) return true;
		if ((a.is(Blocks.LAPIS_ORE) || a.is(Blocks.DEEPSLATE_LAPIS_ORE))
			&& (b.is(Blocks.LAPIS_ORE) || b.is(Blocks.DEEPSLATE_LAPIS_ORE))) return true;
		if ((a.is(Blocks.EMERALD_ORE) || a.is(Blocks.DEEPSLATE_EMERALD_ORE))
			&& (b.is(Blocks.EMERALD_ORE) || b.is(Blocks.DEEPSLATE_EMERALD_ORE))) return true;
		return false;
	}

	private static List<BlockPos> collectConnectedBlocks(Level level, BlockPos start, BlockState originState, boolean isLog, int maxBlocks) {
		List<BlockPos> result = new ArrayList<>();
		Set<BlockPos> visited = new HashSet<>();
		ArrayDeque<BlockPos> queue = new ArrayDeque<>();
		visited.add(start);
		queue.add(start);

		while (!queue.isEmpty() && result.size() < maxBlocks) {
			BlockPos current = queue.poll();
			for (int dx = -1; dx <= 1; dx++) {
				for (int dy = -1; dy <= 1; dy++) {
					for (int dz = -1; dz <= 1; dz++) {
						if (dx == 0 && dy == 0 && dz == 0) {
							continue;
						}
						BlockPos next = current.offset(dx, dy, dz);
						if (!visited.add(next)) {
							continue;
						}
						BlockState ns = level.getBlockState(next);
						boolean matches = isLog ? ns.is(BlockTags.LOGS) : areSameOreFamily(originState, ns);
						if (matches) {
							result.add(next);
							queue.add(next);
							if (result.size() >= maxBlocks) {
								return result;
							}
						}
					}
				}
			}
		}
		return result;
	}

	private static void onServerTick(MinecraftServer server) {
		serverTickCounter++;

		for (ServerLevel sl : server.getAllLevels()) {
			CarbonSandboxWeapons.tickExplosiveArrows(sl);
		}

		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		if (players.isEmpty()) {
			CarbonSharedConfig.SERVER_ACTIONS.clear();
			return;
		}

		for (ServerPlayer sp : players) {
			tickPlayerPowers(sp);
		}

		// Dogrudan sunucu isinlanma (komut izni gerekmez)
		CarbonSharedConfig.TeleportRequest tpReq = CarbonSharedConfig.pendingTeleport;
		if (tpReq != null) {
			CarbonSharedConfig.pendingTeleport = null;
			ServerPlayer sp = players.get(0);
			performDirectTeleport(server, sp, tpReq);
		}

		String action;
		while ((action = CarbonSharedConfig.SERVER_ACTIONS.poll()) != null) {
			ServerPlayer sp = players.get(0);
			if (CarbonStructureFinder.handleAction(server, sp, action)) {
				continue;
			}
			switch (action) {
				case CarbonSharedConfig.ACTION_SUPER_ENCHANT -> applySuperEnchant(server, sp);
				case CarbonSharedConfig.ACTION_INSTANT_BASE -> CarbonBuilder.buildInstantBase(sp);
				case CarbonSharedConfig.ACTION_SWAP_ELYTRA -> swapElytraChestplate(sp);
				case CarbonSharedConfig.ACTION_WE_POS1 -> CarbonBuilder.setPos1(sp);
				case CarbonSharedConfig.ACTION_WE_POS2 -> CarbonBuilder.setPos2(sp);
				case CarbonSharedConfig.ACTION_WE_FILL -> CarbonBuilder.fillSelection(sp);
				case CarbonSharedConfig.ACTION_WE_CLEAR -> CarbonBuilder.clearSelection(sp);
				case CarbonSharedConfig.ACTION_WE_WALLS -> CarbonBuilder.wallsSelection(sp);
				case CarbonSharedConfig.ACTION_WE_DOME -> CarbonBuilder.buildGlassDome(sp, 8);
				case CarbonSharedConfig.ACTION_WE_UNDO -> CarbonBuilder.undo(sp);
				case CarbonSharedConfig.ACTION_BUILD_ENCHANT_ROOM -> CarbonBuilder.buildEnchantRoom(sp);
				case CarbonSharedConfig.ACTION_BUILD_MINE_STAIRS -> CarbonBuilder.buildDiamondMineStairs(sp);
				case CarbonSharedConfig.ACTION_GIVE_LIGHTNING_STAFF -> CarbonSandboxWeapons.giveLightningStaff(server, sp);
				case CarbonSharedConfig.ACTION_GIVE_BLINK_BLADE -> CarbonSandboxWeapons.giveBlinkBlade(server, sp);
				case CarbonSharedConfig.ACTION_GIVE_EXPLOSIVE_BOW -> CarbonSandboxWeapons.giveExplosiveBow(server, sp);
				case CarbonSharedConfig.ACTION_SPAWN_GOLEMS -> CarbonSandboxWeapons.spawnIronGolems(sp);
				case CarbonSharedConfig.ACTION_SPAWN_WOLVES -> CarbonSandboxWeapons.spawnTamedWolves(sp);
				case CarbonSharedConfig.ACTION_SPAWN_WARDEN -> CarbonSandboxWeapons.spawnBoss(sp, true);
				case CarbonSharedConfig.ACTION_SPAWN_WITHER -> CarbonSandboxWeapons.spawnBoss(sp, false);
				case CarbonSharedConfig.ACTION_TOGGLE_FLY -> toggleFlyServer(sp);
				case CarbonSharedConfig.ACTION_GM_CREATIVE -> {
					sp.setGameMode(GameType.CREATIVE);
					sp.sendOverlayMessage(Component.literal("§e§lOyun Modu: Yaratıcı"));
				}
				case CarbonSharedConfig.ACTION_GM_SURVIVAL -> {
					sp.setGameMode(GameType.SURVIVAL);
					sp.sendOverlayMessage(Component.literal("§a§lOyun Modu: Hayatta Kalma"));
				}
				case CarbonSharedConfig.ACTION_GM_SPECTATOR -> {
					sp.setGameMode(GameType.SPECTATOR);
					sp.sendOverlayMessage(Component.literal("§d§lOyun Modu: İzleyici"));
				}
				case CarbonSharedConfig.ACTION_HEAL_FEED -> healAndFeed(sp);
				case CarbonSharedConfig.ACTION_GOD_POWERS -> applyGodPowers(sp);
				case CarbonSharedConfig.ACTION_CLEAR_EFFECTS -> {
					sp.removeAllEffects();
					sp.sendOverlayMessage(Component.literal("§7Tüm iksir efektleri temizlendi."));
				}
				case CarbonSharedConfig.ACTION_KIT_MINER_ELYTRA -> giveMinerElytraKit(server, sp);
				case CarbonSharedConfig.ACTION_KILL_HOSTILES -> killNearbyHostiles(sp);
				case CarbonSharedConfig.ACTION_KILL_ITEMS -> killNearbyItems(sp);
				case CarbonSharedConfig.ACTION_TIME_DAY -> setWorldTimeWeather(server, sp, true);
				case CarbonSharedConfig.ACTION_TIME_NIGHT -> setWorldTimeWeather(server, sp, false);
				case CarbonSharedConfig.ACTION_TP_SURFACE -> teleportToSurface(sp);
				default -> {}
			}
		}
	}

	private static void tickPlayerPowers(ServerPlayer sp) {
		if (!(sp.level() instanceof ServerLevel sl)) {
			return;
		}
		BlockPos feet = sp.blockPosition();

		// No-Fall
		if (CarbonSharedConfig.noFallEnabled) {
			sp.resetFallDistance();
		}

		// Liquid Walk Fire Resistance
		if (CarbonSharedConfig.liquidWalkEnabled) {
			if (sl.getFluidState(feet).is(FluidTags.LAVA) || sl.getFluidState(feet.below()).is(FluidTags.LAVA)) {
				sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false));
			}
		}

		// Ucus Hizi Senkronizasyonu
		float targetFly = 0.05f * Math.clamp(CarbonSharedConfig.flySpeedMultiplier, 1.0f, 5.0f);
		if (Math.abs(sp.getAbilities().getFlyingSpeed() - targetFly) > 0.001f) {
			sp.getAbilities().setFlyingSpeed(targetFly);
			sp.onUpdateAbilities();
		}

		// Esya Miknatisi (Item Magnet)
		if (CarbonSharedConfig.itemMagnetEnabled) {
			int radius = Math.clamp(CarbonSharedConfig.magnetRadius, 6, 24);
			Vec3 target = sp.position().add(0.0, 0.5, 0.0);
			List<ItemEntity> items = sl.getEntitiesOfClass(ItemEntity.class, sp.getBoundingBox().inflate(radius));
			for (ItemEntity item : items) {
				if (item.hasPickUpDelay()) {
					item.setNoPickUpDelay();
				}
				Vec3 diff = target.subtract(item.position());
				double distSq = diff.lengthSqr();
				if (distSq > 0.25) {
					Vec3 pull = diff.normalize().scale(0.55);
					item.setDeltaMovement(pull);
				}
			}
		}

		// Otomatik Mesale (her 10 tick)
		if (CarbonSharedConfig.autoTorchEnabled && serverTickCounter % 10 == 0 && sp.onGround()) {
			if (sl.getBrightness(LightLayer.BLOCK, feet) <= 1
				&& sl.getBrightness(LightLayer.SKY, feet) <= 4
				&& sl.getBlockState(feet).isAir()
				&& sl.getBlockState(feet.below()).isFaceSturdy(sl, feet.below(), Direction.UP)) {
				if (sp.isCreative() || consumeItem(sp.getInventory(), Items.TORCH)) {
					sl.setBlock(feet, Blocks.TORCH.defaultBlockState(), 3);
				}
			}
		}

		// Otomatik Totem
		if (CarbonSharedConfig.autoTotemEnabled) {
			ItemStack offhand = sp.getOffhandItem();
			if (!offhand.is(Items.TOTEM_OF_UNDYING) && (offhand.isEmpty() || sp.getHealth() <= 10.0f)) {
				Inventory inv = sp.getInventory();
				for (int i = 0; i < inv.getContainerSize(); i++) {
					ItemStack slot = inv.getItem(i);
					if (slot.is(Items.TOTEM_OF_UNDYING)) {
						ItemStack totem = slot.copy();
						totem.setCount(1);
						slot.shrink(1);
						if (!offhand.isEmpty() && !inv.add(offhand.copy())) {
							sp.drop(offhand.copy(), false, Prediction.SERVER_ONLY);
						}
						sp.setItemSlot(EquipmentSlot.OFFHAND, totem);
						break;
					}
				}
			}
		}

		// Akilli Otomatik Kopru (Yatay duzlem kilidi + yerinde dikey kule + saglam blok onceligi)
		if (!CarbonSharedConfig.scaffoldEnabled) {
			SCAFFOLD_FLOOR_Y.clear();
		} else {
			if (sp.onGround()) {
				SCAFFOLD_FLOOR_Y.put(sp.getUUID(), feet.getY() - 1);
			}
			if (!sp.isShiftKeyDown()) {
				double horizSpeed = Math.hypot(sp.getX() - sp.xo, sp.getZ() - sp.zo);
				boolean toweringUp = horizSpeed < 0.06 && sp.getDeltaMovement().y > 0.05;
				int currentFloorY = feet.getY() - 1;
				int trackedY = SCAFFOLD_FLOOR_Y.getOrDefault(sp.getUUID(), currentFloorY);
				if (currentFloorY < trackedY) {
					trackedY = currentFloorY;
					SCAFFOLD_FLOOR_Y.put(sp.getUUID(), trackedY);
				}

				if (toweringUp || currentFloorY == trackedY) {
					BlockPos below = feet.below();
					BlockState belowState = sl.getBlockState(below);
					if (belowState.isAir() || !belowState.getFluidState().isEmpty()) {
						if (placeScaffoldBlock(sl, sp, below) && toweringUp) {
							SCAFFOLD_FLOOR_Y.put(sp.getUUID(), below.getY());
						}
					}
				}
			}
		}
	}

	private static boolean placeScaffoldBlock(ServerLevel sl, ServerPlayer sp, BlockPos below) {
		if (sp.isCreative()) {
			sl.setBlock(below, Blocks.COBBLESTONE.defaultBlockState(), 3);
			return true;
		}
		Inventory inv = sp.getInventory();
		int sturdySlot = -1;
		int fallbackSlot = -1;
		for (int i = 0; i < 9; i++) {
			ItemStack stack = inv.getItem(i);
			if (!stack.isEmpty() && stack.getItem() instanceof BlockItem bi) {
				BlockState bs = bi.getBlock().defaultBlockState();
				if (bs.isFaceSturdy(sl, below, Direction.UP)) {
					sturdySlot = i;
					break;
				}
				if (fallbackSlot == -1) {
					fallbackSlot = i;
				}
			}
		}
		int chosen = sturdySlot != -1 ? sturdySlot : fallbackSlot;
		if (chosen == -1) {
			return false;
		}
		ItemStack stack = inv.getItem(chosen);
		if (stack.getItem() instanceof BlockItem bi) {
			sl.setBlock(below, bi.getBlock().defaultBlockState(), 3);
			stack.shrink(1);
			return true;
		}
		return false;
	}

	private static boolean consumeItem(Inventory inv, Item target) {
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack stack = inv.getItem(i);
			if (stack.is(target)) {
				stack.shrink(1);
				return true;
			}
		}
		return false;
	}

	private static void swapElytraChestplate(ServerPlayer sp) {
		ItemStack chest = sp.getItemBySlot(EquipmentSlot.CHEST);
		Inventory inv = sp.getInventory();
		int swapSlot = -1;

		if (chest.is(Items.ELYTRA)) {
			// Envanterdeki en iyi goguslugu bul
			for (Item armorItem : CHESTPLATE_PRIORITY) {
				for (int i = 0; i < inv.getContainerSize(); i++) {
					if (inv.getItem(i).is(armorItem)) {
						swapSlot = i;
						break;
					}
				}
				if (swapSlot != -1) break;
			}
			if (swapSlot == -1) {
				sp.sendSystemMessage(Component.literal("§eEnvanterde değiştirilecek bir göğüslük bulunamadı!"));
				return;
			}
		} else {
			// Envanterdeki Elytra'yi bul
			for (int i = 0; i < inv.getContainerSize(); i++) {
				if (inv.getItem(i).is(Items.ELYTRA)) {
					swapSlot = i;
					break;
				}
			}
			if (swapSlot == -1) {
				sp.sendSystemMessage(Component.literal("§eEnvanterde Elytra bulunamadı!"));
				return;
			}
		}

		ItemStack newChest = inv.getItem(swapSlot).copy();
		inv.setItem(swapSlot, chest.copy());
		sp.setItemSlot(EquipmentSlot.CHEST, newChest);
		sp.sendSystemMessage(Component.literal(
			newChest.is(Items.ELYTRA) ? "§b§lElytra kuşanıldı!" : "§a§lGöğüslük kuşanıldı!"
		));
	}

	private static void performDirectTeleport(MinecraftServer server, ServerPlayer sp, CarbonSharedConfig.TeleportRequest req) {
		ServerLevel targetLevel = sp.level() instanceof ServerLevel sl ? sl : server.overworld();
		if (req.dimension() != null && !req.dimension().isBlank()) {
			Identifier dimId = Identifier.tryParse(req.dimension());
			if (dimId != null) {
				ServerLevel resolved = server.getLevel(ResourceKey.create(Registries.DIMENSION, dimId));
				if (resolved != null) {
					targetLevel = resolved;
				}
			}
		}
		targetLevel.getChunk( ((int) Math.floor(req.x())) >> 4, ((int) Math.floor(req.z())) >> 4 );
		sp.teleportTo(targetLevel, req.x(), req.y(), req.z(), Set.of(), sp.getYRot(), sp.getXRot(), true);
		sp.resetFallDistance();
	}

	private static void toggleFlyServer(ServerPlayer sp) {
		Abilities ab = sp.getAbilities();
		boolean next = !ab.mayfly;
		ab.mayfly = next;
		if (!next) {
			ab.flying = false;
		}
		sp.onUpdateAbilities();
		sp.sendOverlayMessage(Component.literal(next ? "§a§lUçuş Yetkisi: AÇIK" : "§c§lUçuş Yetkisi: KAPALI"));
	}

	private static void healAndFeed(ServerPlayer sp) {
		sp.setHealth(sp.getMaxHealth());
		sp.getFoodData().setFoodLevel(20);
		sp.getFoodData().setSaturation(20.0f);
		sp.clearFire();
		sp.sendOverlayMessage(Component.literal("§a§l♥ Can ve Açlık tamamen dolduruldu!"));
	}

	private static void applyGodPowers(ServerPlayer sp) {
		sp.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, -1, 4, true, false));
		sp.addEffect(new MobEffectInstance(MobEffects.SPEED, -1, 2, true, false));
		sp.addEffect(new MobEffectInstance(MobEffects.HASTE, -1, 2, true, false));
		sp.addEffect(new MobEffectInstance(MobEffects.STRENGTH, -1, 3, true, false));
		sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, -1, 0, true, false));
		sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, true, false));
		sp.sendOverlayMessage(Component.literal("§6§l⚡ Tanrı Gücü aktif!"));
	}

	private static void giveMinerElytraKit(MinecraftServer server, ServerPlayer sp) {
		Registry<Enchantment> reg = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);

		ItemStack pick = new ItemStack(Items.NETHERITE_PICKAXE);
		pick.enchant(reg.getOrThrow(Enchantments.EFFICIENCY), 5);
		pick.enchant(reg.getOrThrow(Enchantments.FORTUNE), 3);
		pick.enchant(reg.getOrThrow(Enchantments.UNBREAKING), 3);
		pick.enchant(reg.getOrThrow(Enchantments.MENDING), 1);

		ItemStack elytra = new ItemStack(Items.ELYTRA);
		elytra.enchant(reg.getOrThrow(Enchantments.UNBREAKING), 3);
		elytra.enchant(reg.getOrThrow(Enchantments.MENDING), 1);

		giveOrDrop(sp, pick);
		giveOrDrop(sp, elytra);
		giveOrDrop(sp, new ItemStack(Items.FIREWORK_ROCKET, 64));
		giveOrDrop(sp, new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 16));
		sp.sendSystemMessage(Component.literal("§b§lMadenci + Elytra Paketi verildi!"));
	}

	private static void giveOrDrop(ServerPlayer sp, ItemStack stack) {
		if (!sp.getInventory().add(stack)) {
			sp.drop(stack, false, Prediction.SERVER_ONLY);
		}
	}

	private static void killNearbyHostiles(ServerPlayer sp) {
		if (!(sp.level() instanceof ServerLevel sl)) return;
		List<Entity> targets = sl.getEntitiesOfClass(Entity.class, sp.getBoundingBox().inflate(48.0), e -> e instanceof Enemy && e.isAlive());
		for (Entity e : targets) {
			e.kill(sl);
		}
		sp.sendOverlayMessage(Component.literal("§c§l✖ " + targets.size() + " düşman canavar temizlendi!"));
	}

	private static void killNearbyItems(ServerPlayer sp) {
		if (!(sp.level() instanceof ServerLevel sl)) return;
		List<ItemEntity> items = sl.getEntitiesOfClass(ItemEntity.class, sp.getBoundingBox().inflate(64.0));
		for (ItemEntity ie : items) {
			ie.discard();
		}
		sp.sendOverlayMessage(Component.literal("§7Yerdeki " + items.size() + " eşya temizlendi."));
	}

	private static void setWorldTimeWeather(MinecraftServer server, ServerPlayer sp, boolean day) {
		if (!(sp.level() instanceof ServerLevel sl)) return;
		CommandSourceStack src = server.createCommandSourceStack(sl)
			.withEntity(sp)
			.withPosition(sp.position())
			.withSuppressedOutput();
		if (day) {
			server.getCommands().performPrefixedCommand(src, "time set day");
			server.getCommands().performPrefixedCommand(src, "weather clear");
			sp.sendOverlayMessage(Component.literal("§e§l☀ Gündüz ve açık hava ayarlandı!"));
		} else {
			server.getCommands().performPrefixedCommand(src, "time set midnight");
			sp.sendOverlayMessage(Component.literal("§9§l☾ Gece yarısı ayarlandı!"));
		}
	}

	private static void teleportToSurface(ServerPlayer sp) {
		if (!(sp.level() instanceof ServerLevel sl)) return;
		int bx = sp.getBlockX();
		int bz = sp.getBlockZ();
		int sy = Math.max(sl.getMinY() + 2, sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz));
		BlockPos floor = new BlockPos(bx, sy - 1, bz);
		if (!sl.getFluidState(floor).isEmpty()) {
			sl.setBlock(floor, Blocks.GLASS.defaultBlockState(), 3);
		}
		sp.teleportTo(bx + 0.5, sy, bz + 0.5);
		sp.resetFallDistance();
		sp.sendOverlayMessage(Component.literal("§a§l▲ En üst yüzeye ışınlandınız!"));
	}

	private static void applySuperEnchant(MinecraftServer server, ServerPlayer sp) {
		ItemStack stack = sp.getMainHandItem();
		if (stack.isEmpty()) {
			sp.sendSystemMessage(Component.literal("§eBüyü basmak için elinize bir eşya alın!"));
			return;
		}

		if (stack.isDamageableItem()) {
			stack.setDamageValue(0);
		}

		Registry<Enchantment> reg = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		stack.enchant(reg.getOrThrow(Enchantments.UNBREAKING), 10);
		stack.enchant(reg.getOrThrow(Enchantments.MENDING), 1);

		String itemPath = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
		String profileName;

		if (itemPath.contains("mace")) {
			stack.enchant(reg.getOrThrow(Enchantments.DENSITY), 10);
			stack.enchant(reg.getOrThrow(Enchantments.BREACH), 5);
			stack.enchant(reg.getOrThrow(Enchantments.WIND_BURST), 3);
			stack.enchant(reg.getOrThrow(Enchantments.FIRE_ASPECT), 5);
			profileName = "Gürz (Mace)";
		} else if (stack.is(ItemTags.AXES)) {
			stack.enchant(reg.getOrThrow(Enchantments.EFFICIENCY), 10);
			stack.enchant(reg.getOrThrow(Enchantments.FORTUNE), 10);
			stack.enchant(reg.getOrThrow(Enchantments.SHARPNESS), 10);
			stack.enchant(reg.getOrThrow(Enchantments.LOOTING), 10);
			profileName = "Balta (Keskinlik + Verimlilik)";
		} else if (stack.is(ItemTags.LUNGE_ENCHANTABLE)) {
			stack.enchant(reg.getOrThrow(Enchantments.SHARPNESS), 10);
			stack.enchant(reg.getOrThrow(Enchantments.LUNGE), 5);
			stack.enchant(reg.getOrThrow(Enchantments.LOOTING), 10);
			stack.enchant(reg.getOrThrow(Enchantments.FIRE_ASPECT), 5);
			profileName = "Mızrak (Savaş)";
		} else if (stack.is(ItemTags.SWORDS) || (stack.is(ItemTags.SHARP_WEAPON_ENCHANTABLE) && !stack.is(ItemTags.MINING_ENCHANTABLE))) {
			stack.enchant(reg.getOrThrow(Enchantments.SHARPNESS), 10);
			stack.enchant(reg.getOrThrow(Enchantments.LOOTING), 10);
			stack.enchant(reg.getOrThrow(Enchantments.FIRE_ASPECT), 5);
			if (stack.is(ItemTags.SWEEPING_ENCHANTABLE)) {
				stack.enchant(reg.getOrThrow(Enchantments.SWEEPING_EDGE), 5);
			}
			profileName = "Kılıç (Savaş)";
		} else if (stack.is(ItemTags.MINING_ENCHANTABLE)) {
			stack.enchant(reg.getOrThrow(Enchantments.EFFICIENCY), 10);
			stack.enchant(reg.getOrThrow(Enchantments.FORTUNE), 10);
			profileName = "Madenci Aleti";
		} else if (stack.is(ItemTags.BOW_ENCHANTABLE)) {
			stack.enchant(reg.getOrThrow(Enchantments.POWER), 10);
			stack.enchant(reg.getOrThrow(Enchantments.PUNCH), 3);
			stack.enchant(reg.getOrThrow(Enchantments.FLAME), 1);
			stack.enchant(reg.getOrThrow(Enchantments.INFINITY), 1);
			profileName = "Yay (Okçuluk)";
		} else if (stack.is(ItemTags.CROSSBOW_ENCHANTABLE)) {
			stack.enchant(reg.getOrThrow(Enchantments.QUICK_CHARGE), 3);
			stack.enchant(reg.getOrThrow(Enchantments.MULTISHOT), 1);
			stack.enchant(reg.getOrThrow(Enchantments.PIERCING), 10);
			profileName = "Arbalet";
		} else if (stack.is(ItemTags.TRIDENT_ENCHANTABLE)) {
			stack.enchant(reg.getOrThrow(Enchantments.IMPALING), 10);
			stack.enchant(reg.getOrThrow(Enchantments.LOYALTY), 3);
			stack.enchant(reg.getOrThrow(Enchantments.CHANNELING), 1);
			profileName = "Üçlü Mızrak";
		} else if (stack.is(ItemTags.FISHING_ENCHANTABLE)) {
			stack.enchant(reg.getOrThrow(Enchantments.LUCK_OF_THE_SEA), 10);
			stack.enchant(reg.getOrThrow(Enchantments.LURE), 5);
			profileName = "Olta";
		} else if (stack.is(ItemTags.ARMOR_ENCHANTABLE)) {
			stack.enchant(reg.getOrThrow(Enchantments.PROTECTION), 10);
			stack.enchant(reg.getOrThrow(Enchantments.THORNS), 5);
			if (stack.is(ItemTags.HEAD_ARMOR_ENCHANTABLE)) {
				stack.enchant(reg.getOrThrow(Enchantments.RESPIRATION), 5);
				stack.enchant(reg.getOrThrow(Enchantments.AQUA_AFFINITY), 1);
			}
			if (stack.is(ItemTags.LEG_ARMOR_ENCHANTABLE)) {
				stack.enchant(reg.getOrThrow(Enchantments.SWIFT_SNEAK), 5);
			}
			if (stack.is(ItemTags.FOOT_ARMOR_ENCHANTABLE)) {
				stack.enchant(reg.getOrThrow(Enchantments.FEATHER_FALLING), 10);
				stack.enchant(reg.getOrThrow(Enchantments.DEPTH_STRIDER), 3);
				stack.enchant(reg.getOrThrow(Enchantments.SOUL_SPEED), 3);
			}
			profileName = "Zırh (Koruma)";
		} else if (stack.is(Items.ELYTRA) || stack.is(Items.SHIELD)) {
			profileName = "Dayanıklılık & Tamir";
		} else {
			stack.enchant(reg.getOrThrow(Enchantments.SHARPNESS), 10);
			stack.enchant(reg.getOrThrow(Enchantments.EFFICIENCY), 10);
			profileName = "Evrensel Süper Büyü";
		}

		sp.sendSystemMessage(Component.literal("§d§l✦ " + profileName + " (Seviye X + Tamir) basıldı!"));
	}
}
