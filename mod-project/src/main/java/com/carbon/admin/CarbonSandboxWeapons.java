package com.carbon.admin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CarbonSandboxWeapons {
	public static final String LIGHTNING_NAME = "§e§l⚡ Yıldırım Asası";
	public static final String BLINK_NAME = "§d§l🌀 Işınlanma Kılıcı";
	public static final String EXPLOSIVE_BOW_NAME = "§c§l💥 Patlayıcı Yay";
	private static final String EXPLOSIVE_TAG = "carbon_explosive";
	private static final String NBT_WEAPON_KEY = "carbon_weapon";
	private static final String WEAPON_LIGHTNING = "lightning";
	private static final String WEAPON_BLINK = "blink";
	private static final String WEAPON_EXPLOSIVE_BOW = "explosive_bow";
	private static final Map<UUID, Long> LAST_USE_TICK = new HashMap<>();

	private CarbonSandboxWeapons() {}

	public static void giveLightningStaff(MinecraftServer server, ServerPlayer sp) {
		ItemStack stack = new ItemStack(Items.BLAZE_ROD);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(LIGHTNING_NAME));
		tagWeapon(stack, WEAPON_LIGHTNING);
		Registry<Enchantment> reg = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		stack.enchant(reg.getOrThrow(Enchantments.UNBREAKING), 10);
		giveItem(sp, stack);
		sp.sendSystemMessage(Component.literal("§e§l⚡ Yıldırım Asası verildi! §7(Sağ tık: Şimşek çaktır)"));
	}

	public static void giveBlinkBlade(MinecraftServer server, ServerPlayer sp) {
		ItemStack stack = new ItemStack(Items.NETHERITE_SWORD);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(BLINK_NAME));
		tagWeapon(stack, WEAPON_BLINK);
		Registry<Enchantment> reg = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		stack.enchant(reg.getOrThrow(Enchantments.SHARPNESS), 10);
		stack.enchant(reg.getOrThrow(Enchantments.UNBREAKING), 10);
		giveItem(sp, stack);
		sp.sendSystemMessage(Component.literal("§d§l🌀 Işınlanma Kılıcı verildi! §7(Sağ tık: +32m güvenli ışınlan)"));
	}

	public static void giveExplosiveBow(MinecraftServer server, ServerPlayer sp) {
		ItemStack stack = new ItemStack(Items.BOW);
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(EXPLOSIVE_BOW_NAME));
		tagWeapon(stack, WEAPON_EXPLOSIVE_BOW);
		Registry<Enchantment> reg = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		stack.enchant(reg.getOrThrow(Enchantments.POWER), 10);
		stack.enchant(reg.getOrThrow(Enchantments.UNBREAKING), 10);
		giveItem(sp, stack);
		sp.sendSystemMessage(Component.literal("§c§l💥 Patlayıcı Yay verildi! §7(Sağ tık: Anında patlayan ok)"));
	}

	private static void tagWeapon(ItemStack stack, String weaponId) {
		CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putString(NBT_WEAPON_KEY, weaponId));
	}

	private static String resolveWeaponType(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data != null && !data.isEmpty()) {
			CompoundTag tag = data.copyTag();
			String id = tag.getStringOr(NBT_WEAPON_KEY, "");
			if (!id.isEmpty()) {
				return id;
			}
		}
		// Eski v3.0 esyalari icin isim bazli geriye donuk uyumluluk
		String name = stack.getHoverName().getString();
		if (name.contains("Yıldırım Asası")) return WEAPON_LIGHTNING;
		if (name.contains("Işınlanma Kılıcı")) return WEAPON_BLINK;
		if (name.contains("Patlayıcı Yay")) return WEAPON_EXPLOSIVE_BOW;
		return "";
	}

	private static void giveItem(ServerPlayer sp, ItemStack stack) {
		if (!sp.getInventory().add(stack)) {
			sp.drop(stack, false, Prediction.SERVER_ONLY);
		}
	}

	private static void grantBriefBlastShield(ServerPlayer sp) {
		sp.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 25, 4, true, false));
		sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false));
	}

	private static boolean isSafeTeleportSpot(ServerLevel sl, BlockPos bp) {
		if (!sl.isInWorldBounds(bp) || bp.getY() <= sl.getMinY()) {
			return false;
		}
		return sl.getBlockState(bp).getCollisionShape(sl, bp).isEmpty()
			&& sl.getBlockState(bp.above()).getCollisionShape(sl, bp.above()).isEmpty();
	}

	public static InteractionResult handleUseItem(Player player, Level level, InteractionHand hand) {
		if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) {
			return InteractionResult.PASS;
		}
		ItemStack stack = sp.getItemInHand(hand);
		if (stack.isEmpty()) {
			return InteractionResult.PASS;
		}

		String weaponType = resolveWeaponType(stack);
		if (weaponType.isEmpty()) {
			return InteractionResult.PASS;
		}

		long nowTick = sl.getGameTime();
		Long lastTick = LAST_USE_TICK.get(sp.getUUID());
		if (lastTick != null && nowTick >= lastTick && (nowTick - lastTick) < 4L) {
			return InteractionResult.SUCCESS;
		}
		LAST_USE_TICK.put(sp.getUUID(), nowTick);

		if (WEAPON_LIGHTNING.equals(weaponType)) {
			HitResult hit = sp.pick(80.0, 0.0f, false);
			Vec3 hitLoc = hit.getLocation();
			if (hitLoc.distanceToSqr(sp.position()) <= 49.0) {
				grantBriefBlastShield(sp);
			}
			LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(sl, EntitySpawnReason.COMMAND);
			if (bolt != null) {
				bolt.setPos(hitLoc);
				sl.addFreshEntity(bolt);
			}
			return InteractionResult.SUCCESS;
		}

		if (WEAPON_BLINK.equals(weaponType)) {
			Vec3 origin = sp.position();
			Vec3 look = sp.getLookAngle();
			HitResult hit = sp.pick(32.0, 0.0f, false);
			Vec3 hitLoc = hit.getLocation();

			Vec3 chosen = null;
			double[] backSteps = {0.6, 1.3, 2.0, 2.7};
			int[] dyOffsets = {0, 1, -1};
			outer:
			for (double back : backSteps) {
				Vec3 base = hitLoc.subtract(look.scale(back));
				double baseY = Math.max(sl.getMinY() + 1.0, base.y);
				for (int dy : dyOffsets) {
					BlockPos bp = BlockPos.containing(base.x, baseY + dy, base.z);
					if (isSafeTeleportSpot(sl, bp)) {
						chosen = new Vec3(base.x, bp.getY(), base.z);
						break outer;
					}
				}
			}
			if (chosen == null) {
				Vec3 fallback = hitLoc.subtract(look.scale(1.2));
				chosen = new Vec3(fallback.x, Math.max(sl.getMinY() + 1.0, fallback.y), fallback.z);
			}

			sl.sendParticles(ParticleTypes.PORTAL, origin.x, origin.y + 1.0, origin.z, 20, 0.35, 0.55, 0.35, 0.15);
			sp.teleportTo(chosen.x, chosen.y, chosen.z);
			sp.resetFallDistance();
			sl.sendParticles(ParticleTypes.PORTAL, chosen.x, chosen.y + 1.0, chosen.z, 24, 0.35, 0.55, 0.35, 0.15);
			sl.playSound(null, chosen.x, chosen.y, chosen.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.85f, 1.1f);
			return InteractionResult.SUCCESS;
		}

		if (WEAPON_EXPLOSIVE_BOW.equals(weaponType)) {
			AbstractArrow arrow = EntityTypes.ARROW.create(sl, EntitySpawnReason.COMMAND);
			if (arrow != null) {
				Vec3 eye = sp.getEyePosition();
				Vec3 dir = sp.getLookAngle();
				arrow.setPos(eye.x + dir.x * 0.6, eye.y + dir.y * 0.6 - 0.1, eye.z + dir.z * 0.6);
				arrow.setOwner(sp);
				arrow.setDeltaMovement(dir.scale(2.8));
				arrow.addTag(EXPLOSIVE_TAG);
				arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
				sl.addFreshEntity(arrow);
			}
			return InteractionResult.SUCCESS;
		}

		return InteractionResult.PASS;
	}

	public static void tickExplosiveArrows(ServerLevel sl) {
		List<AbstractArrow> toExplode = new ArrayList<>();
		for (Entity e : sl.getAllEntities()) {
			if (e instanceof AbstractArrow arrow && arrow.entityTags().contains(EXPLOSIVE_TAG) && arrow.tickCount > 1) {
				boolean slow = arrow.getDeltaMovement().lengthSqr() < 0.02
					|| arrow.position().distanceToSqr(arrow.xo, arrow.yo, arrow.zo) < 0.003;
				boolean expired = arrow.tickCount > 120;
				boolean hitMob = false;
				if (!slow && !expired) {
					AABB box = arrow.getBoundingBox().inflate(1.5);
					Entity owner = arrow.getOwner();
					for (LivingEntity mob : sl.getEntitiesOfClass(LivingEntity.class, box)) {
						if (mob != owner && mob.isAlive()) {
							hitMob = true;
							break;
						}
					}
				}
				if (slow || expired || hitMob) {
					toExplode.add(arrow);
				}
			}
		}

		for (AbstractArrow arrow : toExplode) {
			Entity owner = arrow.getOwner();
			if (owner instanceof ServerPlayer sp && sp.distanceToSqr(arrow) <= 64.0) {
				grantBriefBlastShield(sp);
			}
			sl.explode(owner, null, null, arrow.getX(), arrow.getY(), arrow.getZ(), 2.8f, false, Level.ExplosionInteraction.TNT);
			arrow.discard();
		}
	}

	public static void spawnIronGolems(ServerPlayer sp) {
		if (!(sp.level() instanceof ServerLevel sl)) return;
		BlockPos base = sp.blockPosition();
		int spawned = 0;
		int[][] offsets = {{2, 0}, {-2, 0}, {0, 2}};
		for (int[] off : offsets) {
			IronGolem golem = EntityTypes.IRON_GOLEM.spawn(sl, base.offset(off[0], 0, off[1]), EntitySpawnReason.COMMAND);
			if (golem != null) {
				golem.setPlayerCreated(true);
				spawned++;
			}
		}
		sp.sendSystemMessage(Component.literal("§f§l🛡 " + spawned + " Koruma Demir Golemi çağrıldı!"));
	}

	public static void spawnTamedWolves(ServerPlayer sp) {
		if (!(sp.level() instanceof ServerLevel sl)) return;
		BlockPos base = sp.blockPosition();
		int spawned = 0;
		int[][] offsets = {{2, 1}, {-2, 1}, {1, -2}, {-1, -2}, {0, 2}};
		for (int[] off : offsets) {
			Wolf wolf = EntityTypes.WOLF.spawn(sl, base.offset(off[0], 0, off[1]), EntitySpawnReason.COMMAND);
			if (wolf != null) {
				wolf.tame(sp);
				spawned++;
			}
		}
		sp.sendSystemMessage(Component.literal("§a§l🐺 " + spawned + " Sadık Kurt sürüsü çağrıldı!"));
	}

	public static void spawnBoss(ServerPlayer sp, boolean warden) {
		if (!(sp.level() instanceof ServerLevel sl)) return;
		Vec3 ahead = sp.position().add(sp.getLookAngle().multiply(14.0, 0.0, 14.0));
		BlockPos pos = new BlockPos((int) Math.floor(ahead.x), sp.blockPosition().getY(), (int) Math.floor(ahead.z));
		if (warden) {
			EntityTypes.WARDEN.spawn(sl, pos, EntitySpawnReason.COMMAND);
			sp.sendSystemMessage(Component.literal("§3§l☠ WARDEN Boss çağrıldı! (14m ileride)"));
		} else {
			EntityTypes.WITHER.spawn(sl, pos.above(2), EntitySpawnReason.COMMAND);
			sp.sendSystemMessage(Component.literal("§c§l☠ WITHER Boss çağrıldı! (14m ileride)"));
		}
	}
}
