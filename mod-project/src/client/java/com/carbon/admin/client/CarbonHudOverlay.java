package com.carbon.admin.client;

import com.carbon.admin.CarbonSharedConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CarbonHudOverlay {
	private static final EquipmentSlot[] ARMOR_SLOTS = {
		EquipmentSlot.HEAD,
		EquipmentSlot.CHEST,
		EquipmentSlot.LEGS,
		EquipmentSlot.FEET
	};

	public static int lastRenderedWidth = 184;
	public static int lastRenderedHeight = 120;

	private CarbonHudOverlay() {}

	public static void extract(GuiGraphicsExtractor graphics) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			return;
		}
		if (mc.getDebugOverlay().showDebugScreen()) {
			return;
		}

		// 3B dunya isin sutunlari, can barlari ve hasar sayilari (HUD kutularinin arkasinda)
		CarbonWorldOverlay3D.extract(graphics, mc);
		extractPanelsOnly(graphics, mc);
	}

	public static void extractPanelsOnly(GuiGraphicsExtractor graphics, Minecraft mc) {
		if (mc.player == null || mc.level == null) {
			return;
		}

		if (CarbonState.minimapEnabled) {
			CarbonMinimapRenderer.extract(graphics, mc);
		}

		if (!CarbonState.hudEnabled) {
			return;
		}

		LocalPlayer player = mc.player;
		Font font = mc.font;
		CarbonTheme theme = CarbonTheme.current();

		int x = Math.clamp(CarbonState.hudX, 2, Math.max(2, graphics.guiWidth() - lastRenderedWidth - 2));
		int y = Math.clamp(CarbonState.hudY, 2, Math.max(2, graphics.guiHeight() - lastRenderedHeight - 2));

		List<Line> lines = new ArrayList<>();

		// 1. Baslik & Aktif Moduller (4 rozetten fazlasi otomatik 2. satira sarilir)
		List<String> activeBadges = new ArrayList<>();
		if (CarbonState.fullbright) activeBadges.add("§a[FB]");
		if (CarbonState.isXrayPackActive(mc)) activeBadges.add("§b[X-RAY]");
		if (CarbonSharedConfig.veinMinerEnabled) activeBadges.add("§6[VM]");
		if (CarbonSharedConfig.hammer3x3Enabled) activeBadges.add("§e[3x3]");
		if (CarbonSharedConfig.itemMagnetEnabled) activeBadges.add("§3[MAG]");
		if (CarbonSharedConfig.scaffoldEnabled) activeBadges.add("§a[SCAF]");
		if (CarbonState.oreEspEnabled) activeBadges.add("§b[MADEN]");
		if (CarbonState.chestEspEnabled) activeBadges.add("§6[ESP-S]");
		if (CarbonState.entityGlow) activeBadges.add("§d[ESP]");
		if (CarbonState.freecam) activeBadges.add("§d[CAM]");
		if (CarbonState.zoomActive) activeBadges.add(String.format(Locale.ROOT, "§f[%.1fx]", CarbonState.zoomLevel));
		if (player.getAbilities().mayfly) activeBadges.add("§e[FLY]");

		StringBuilder firstRow = new StringBuilder();
		StringBuilder secondRow = new StringBuilder();
		for (int i = 0; i < activeBadges.size(); i++) {
			if (i < 4) {
				firstRow.append(' ').append(activeBadges.get(i));
			} else {
				if (secondRow.length() > 0) secondRow.append(' ');
				secondRow.append(activeBadges.get(i));
			}
		}
		lines.add(new Line("§f§lCARBON v3.5.1" + firstRow + " §8| §7[M]", theme.primaryArgb));
		if (secondRow.length() > 0) {
			lines.add(new Line("§8Aktif: " + secondRow, 0xFFE2E8F0));
		}

		// 2. FPS + Anlik Hiz (m/s) + Zirh Puani
		int fps = mc.getFps();
		String fpsColor = fps >= 60 ? "§a" : (fps >= 30 ? "§e" : "§c");
		double dx = player.getX() - player.xo;
		double dz = player.getZ() - player.zo;
		double speedBps = Math.hypot(dx, dz) * 20.0;
		lines.add(new Line(
			String.format(Locale.ROOT, "FPS: %s%d §8| §fHız: §b%.1f m/s §8| §fZırh: §e%d", fpsColor, fps, speedBps, player.getArmorValue()),
			0xFFE0E8F0
		));

		// 3. Koordinatlar & Bakis Yonu
		BlockPos bp = player.blockPosition();
		String facing = getCardinalDirection(player.getYRot());
		lines.add(new Line(
			String.format(Locale.ROOT, "XYZ: §b%d §f/ §b%d §f/ §b%d §7(%s)", bp.getX(), bp.getY(), bp.getZ(), facing),
			0xFFFFFFFF
		));

		// 4. Nether <-> Dunya karsilik koordinati
		if (mc.level.dimension() == Level.NETHER) {
			lines.add(new Line(
				String.format(Locale.ROOT, "Dünya Karşılığı: §a%d §7/ §a%d", bp.getX() * 8, bp.getZ() * 8),
				0xFFB8C4D0
			));
		} else if (mc.level.dimension() == Level.OVERWORLD) {
			lines.add(new Line(
				String.format(Locale.ROOT, "Nether Karşılığı: §d%d §7/ §d%d", bp.getX() / 8, bp.getZ() / 8),
				0xFFB8C4D0
			));
		}

		// 5. WorldEdit secim ozeti (varsa)
		if (CarbonSharedConfig.wePos1 != null || CarbonSharedConfig.wePos2 != null) {
			lines.add(new Line("§b[WE] §f" + CarbonSharedConfig.getSelectionSummary(), 0xFF93C5FD));
		}

		// 6. Son Olum Noktasi (boyut duyarli)
		if (CarbonState.hasDeathPos) {
			String curDim = CarbonState.getCurrentDimensionId(mc);
			String suffix;
			if (curDim.equals(CarbonState.deathDimension)) {
				double dDist = Math.sqrt(
					Math.pow(CarbonState.deathX - player.getX(), 2)
						+ Math.pow(CarbonState.deathY - player.getY(), 2)
						+ Math.pow(CarbonState.deathZ - player.getZ(), 2)
				);
				suffix = String.format(Locale.ROOT, "§7(%.0fm)", dDist);
			} else {
				suffix = CarbonState.formatDimensionBadge(CarbonState.deathDimension);
			}
			lines.add(new Line(
				String.format(
					Locale.ROOT,
					"§c☠ Son Ölüm: §f%.0f %.0f %.0f %s",
					CarbonState.deathX,
					CarbonState.deathY,
					CarbonState.deathZ,
					suffix
				),
				0xFFFF77AA
			));
		}

		int panelWidth = 182;
		for (Line line : lines) {
			panelWidth = Math.max(panelWidth, font.width(line.text) + 12);
		}
		int panelHeight = 8 + lines.size() * 11;

		drawGlassBox(graphics, x, y, panelWidth, panelHeight, theme.primaryArgb);

		int ty = y + 5;
		for (Line line : lines) {
			graphics.text(font, line.text, x + 6, ty, line.color, true);
			ty += 11;
		}

		int nextY = y + panelHeight + 4;

		nextY = renderEquipmentBar(graphics, font, player, x, nextY, panelWidth, theme.secondaryArgb);

		if (CarbonState.chestRadar) {
			nextY = renderChestRadar(graphics, font, x, nextY, panelWidth);
		}

		int endY = nextY;
		if (CarbonState.mobRadar) {
			endY = renderMobRadar(graphics, font, x, nextY, panelWidth);
		}
		lastRenderedWidth = panelWidth;
		lastRenderedHeight = Math.max(40, endY - y);
	}

	private static int renderEquipmentBar(GuiGraphicsExtractor graphics, Font font, LocalPlayer player, int x, int y, int width, int accent) {
		List<ItemStack> items = new ArrayList<>();
		for (EquipmentSlot slot : ARMOR_SLOTS) {
			ItemStack stack = player.getItemBySlot(slot);
			if (!stack.isEmpty()) {
				items.add(stack);
			}
		}
		ItemStack mainHand = player.getMainHandItem();
		if (!mainHand.isEmpty() && mainHand.isDamageableItem()) {
			items.add(mainHand);
		}

		if (items.isEmpty()) {
			return y;
		}

		int boxH = 26;
		drawGlassBox(graphics, x, y, width, boxH, accent);

		int ix = x + 6;
		for (ItemStack stack : items) {
			graphics.item(stack, ix, y + 3);
			if (stack.isDamageableItem()) {
				int max = stack.getMaxDamage();
				int rem = Math.max(0, max - stack.getDamageValue());
				int pct = max > 0 ? Math.round((rem * 100.0f) / max) : 100;
				int col = pct > 50 ? 0xFF55FF55 : (pct > 20 ? 0xFFFFDD44 : 0xFFFF4444);
				String txt = pct + "%";
				graphics.text(font, txt, ix + 9 - font.width(txt) / 2, y + 17, col, true);
			}
			ix += 33;
			if (ix + 24 > x + width) {
				break;
			}
		}

		return y + boxH + 4;
	}

	private static int renderChestRadar(GuiGraphicsExtractor graphics, Font font, int x, int y, int width) {
		int count = CarbonState.totalContainersNearby + CarbonState.totalSpawnersNearby;
		List<CarbonState.RadarEntry> list = CarbonState.nearestContainers;
		int rows = 1 + Math.max(1, list.size());
		int boxH = 7 + rows * 10;

		drawGlassBox(graphics, x, y, width, boxH, 0xFFFFD700);
		String header = String.format(
			Locale.ROOT,
			"§6§lGANİMET RADARI §7(Sandık:%d Spawner:%d)",
			CarbonState.totalContainersNearby,
			CarbonState.totalSpawnersNearby
		);
		graphics.text(font, header, x + 6, y + 4, 0xFFFFD700, true);

		int ry = y + 15;
		if (count == 0) {
			graphics.text(font, "§8• 64m içinde sandık/spawner yok", x + 6, ry, 0xFF8892A0, true);
		} else {
			for (CarbonState.RadarEntry e : list) {
				String prefix = e.highAlert() ? "§c★ " : "§e• ";
				String row = String.format(Locale.ROOT, "%s§f%s §7- §e%.0fm §b%s", prefix, e.label(), e.dist(), e.arrow());
				graphics.text(font, row, x + 6, ry, e.color(), true);
				ry += 10;
			}
		}
		return y + boxH + 4;
	}

	private static int renderMobRadar(GuiGraphicsExtractor graphics, Font font, int x, int y, int width) {
		int count = CarbonState.totalHostilesNearby;
		List<CarbonState.RadarEntry> list = CarbonState.nearestMobs;
		int rows = 1 + Math.max(1, list.size());
		int boxH = 7 + rows * 10;

		int accent = count > 0 ? 0xFFFF3355 : 0xFF4A5568;
		drawGlassBox(graphics, x, y, width, boxH, accent);
		String header = String.format(Locale.ROOT, "§c§lTEHDİT RADARI §7(48m Düşman: %d)", count);
		graphics.text(font, header, x + 6, y + 4, 0xFFFF5566, true);

		int ry = y + 15;
		if (count == 0) {
			graphics.text(font, "§a✓ Yakında düşman canavar yok", x + 6, ry, 0xFF66DD88, true);
		} else {
			for (CarbonState.RadarEntry e : list) {
				String prefix = e.highAlert() ? "§4⚠ " : "§c• ";
				String row = String.format(Locale.ROOT, "%s%s §7- §f%.0fm §e%s", prefix, e.label(), e.dist(), e.arrow());
				graphics.text(font, row, x + 6, ry, e.color(), true);
				ry += 10;
			}
		}
		return y + boxH;
	}

	private static void drawGlassBox(GuiGraphicsExtractor g, int x, int y, int w, int h, int topAccentArgb) {
		g.fill(x, y, x + w, y + h, 0xB40B101B);
		g.fill(x, y, x + w, y + 1, topAccentArgb);
		g.fill(x, y + h - 1, x + w, y + h, 0x66253348);
		g.fill(x, y, x + 1, y + h, 0x881C283A);
		g.fill(x + w - 1, y, x + w, y + h, 0x881C283A);
	}

	private static String getCardinalDirection(float yaw) {
		float wrapped = Mth.wrapDegrees(yaw);
		if (wrapped >= -45.0f && wrapped < 45.0f) return "Güney +Z";
		if (wrapped >= 45.0f && wrapped < 135.0f) return "Batı -X";
		if (wrapped >= -135.0f && wrapped < -45.0f) return "Doğu +X";
		return "Kuzey -Z";
	}

	private record Line(String text, int color) {}
}
