package com.carbon.admin.client;

import com.carbon.admin.CarbonSharedConfig;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CarbonWorldOverlay3D {
	private CarbonWorldOverlay3D() {}

	public static void extract(GuiGraphicsExtractor g, Minecraft mc) {
		if (mc.player == null || mc.level == null) {
			return;
		}
		boolean hasWe = (CarbonSharedConfig.wePos1 != null || CarbonSharedConfig.wePos2 != null);
		if (!CarbonState.beamsEnabled && !CarbonState.healthBarsEnabled && !CarbonState.chestEspEnabled && !CarbonState.oreEspEnabled && !hasWe) {
			return;
		}

		Camera cam = mc.gameRenderer.mainCamera();
		if (cam == null || !cam.isInitialized()) {
			return;
		}

		Vec3 camPos = cam.position();
		Matrix4f vp = cam.getViewRotationProjectionMatrix(new Matrix4f());
		int guiW = g.guiWidth();
		int guiH = g.guiHeight();
		Font font = mc.font;
		LocalPlayer player = mc.player;
		String curDim = CarbonState.getCurrentDimensionId(mc);
		List<int[]> placedRects = new ArrayList<>();

		if (hasWe && curDim.equals(CarbonSharedConfig.weDimension)) {
			renderWorldEditSelection(g, font, placedRects, vp, camPos, player, guiW, guiH);
		}

		if (CarbonState.oreEspEnabled) {
			renderOreEsp(g, font, mc, placedRects, vp, camPos, guiW, guiH);
		}

		if (CarbonState.chestEspEnabled) {
			renderChestEsp(g, font, mc, player, placedRects, vp, camPos, guiW, guiH);
		}

		if (CarbonState.beamsEnabled) {
			for (CarbonState.Waypoint wp : CarbonState.getCurrentWorldWaypoints(mc)) {
				if (wp.dimension != null && !wp.dimension.equals(curDim)) {
					continue;
				}
				double dist = Math.sqrt(
					Math.pow(wp.x - player.getX(), 2)
						+ Math.pow(wp.y - player.getY(), 2)
						+ Math.pow(wp.z - player.getZ(), 2)
				);
				drawBeamAndBadge(g, font, placedRects, vp, camPos, guiW, guiH, wp.x, wp.y, wp.z, wp.color, "◈ " + wp.name + " • " + Math.round(dist) + "m");
			}

			if (CarbonState.hasDeathPos && curDim.equals(CarbonState.deathDimension)) {
				double dist = Math.sqrt(
					Math.pow(CarbonState.deathX - player.getX(), 2)
						+ Math.pow(CarbonState.deathY - player.getY(), 2)
						+ Math.pow(CarbonState.deathZ - player.getZ(), 2)
				);
				drawBeamAndBadge(g, font, placedRects, vp, camPos, guiW, guiH,
					CarbonState.deathX, CarbonState.deathY, CarbonState.deathZ,
					0xFFFF44FF, "☠ Son Ölüm • " + Math.round(dist) + "m");
			}
		}

		if (CarbonState.healthBarsEnabled) {
			Entity aimed = mc.crosshairPickEntity;
			List<LivingEntity> candidates = new ArrayList<>();
			for (Entity e : mc.level.entitiesForRendering()) {
				if (e == player || !e.isAlive() || e.isInvisible()) continue;
				if (!(e instanceof LivingEntity mob)) continue;
				double dSq = e.distanceToSqr(player);
				if (dSq > 1024.0) continue;
				// ESP kapaliysa duvar arkasi uzak magara canavarlarini gizle
				if (!CarbonState.entityGlow && e != aimed && dSq > 100.0 && !player.hasLineOfSight(mob)) {
					continue;
				}
				candidates.add(mob);
			}

			candidates.sort((a, b) -> {
				boolean aAim = (a == aimed);
				boolean bAim = (b == aimed);
				if (aAim != bAim) {
					return aAim ? -1 : 1;
				}
				return Double.compare(a.distanceToSqr(player), b.distanceToSqr(player));
			});

			int drawn = 0;
			for (LivingEntity mob : candidates) {
				if (drawn >= 16) break;
				boolean isAimed = (mob == aimed);

				int[] pt = project(vp, camPos, guiW, guiH, mob.getX(), mob.getY() + mob.getBbHeight() + 0.45, mob.getZ());
				if (pt == null) continue;
				int sx = pt[0];
				int sy = pt[1];
				if (sx < -40 || sx > guiW + 40 || sy < -20 || sy > guiH + 20) continue;

				float maxHp = Math.max(1.0f, mob.getMaxHealth());
				float hp = Math.clamp(mob.getHealth(), 0.0f, maxHp);
				float ratio = hp / maxHp;

				int barW = isAimed ? 46 : 40;
				int barH = isAimed ? 5 : 4;
				int bx = sx - barW / 2;
				int by = sy;
				int fillW = Math.round(barW * ratio);
				int fillColor = ratio > 0.5f ? 0xFF00E676 : (ratio > 0.25f ? 0xFFFFD700 : 0xFFFF3355);

				g.fill(bx - 1, by - 1, bx + barW + 1, by + barH + 1, isAimed ? 0xEE00F5FF : 0xCC06090F);
				g.fill(bx, by, bx + barW, by + barH, 0xAA1F2937);
				if (fillW > 0) {
					g.fill(bx, by, bx + fillW, by + barH, fillColor);
				}

				String mobTxt = (isAimed ? "§b▸ §f" : "") + mob.getType().getDescription().getString() + " " + Math.round(hp) + "♥";
				g.centeredText(font, mobTxt, sx, by - 9, 0xFFF1F5F9);
				drawn++;
			}

			for (CarbonState.DamagePopup p : CarbonState.damagePopups) {
				int[] pt = project(vp, camPos, guiW, guiH, p.x, p.y, p.z);
				if (pt == null) continue;
				float life = Math.clamp((float) p.ticksLeft / (float) Math.max(1, p.maxTicks), 0.0f, 1.0f);
				int alpha = Math.clamp(Math.round(life * 255.0f), 40, 255);
				int baseRgb = p.amount >= 8.0f ? 0xFF3355 : 0xFFDD44;
				String txt = String.format(Locale.ROOT, "-%.1f", p.amount);
				g.centeredText(font, txt, pt[0], pt[1], (alpha << 24) | baseRgb);
			}
		}
	}

	private static void drawBeamAndBadge(
		GuiGraphicsExtractor g,
		Font font,
		List<int[]> placedRects,
		Matrix4f vp,
		Vec3 camPos,
		int guiW,
		int guiH,
		double wx,
		double wy,
		double wz,
		int colorArgb,
		String label
	) {
		int[] base = project(vp, camPos, guiW, guiH, wx, wy, wz);
		if (base == null) {
			return;
		}
		int[] top = project(vp, camPos, guiW, guiH, wx, wy + 120.0, wz);
		int sx = base[0];
		int sy = base[1];
		if (sx < -60 || sx > guiW + 60) {
			return;
		}

		int topY = (top != null) ? Math.min(top[1], sy) : 0;
		int yStart = Math.clamp(topY, 0, guiH);
		int yEnd = Math.clamp(sy, 0, guiH);
		int rgb = colorArgb & 0x00FFFFFF;

		if (yEnd > yStart) {
			g.fill(sx - 2, yStart, sx + 3, yEnd, 0x38000000 | rgb);
			g.fill(sx - 1, yStart, sx + 2, yEnd, 0x99000000 | rgb);
			g.fill(sx, yStart, sx + 1, yEnd, 0xEEFFFFFF);
		}

		int clampedY = Math.clamp(sy - 2, 26, Math.max(26, guiH - 12));
		drawSmartBadge(g, font, placedRects, sx, clampedY, guiW, guiH, 0.0, colorArgb, label, true);
	}

	private static final float NEAR_W = 0.08f;
	private static final int MAX_CHEST_WIREFRAMES = 40;
	private static final int MAX_CHEST_LABELS = 16;

	private record RenderableBox(
		BlockPos pos,
		double minX, double minY, double minZ,
		double maxX, double maxY, double maxZ,
		String label,
		int color,
		boolean highAlert,
		boolean isChestBlock,
		double distSq
	) {}

	private static void renderWorldEditSelection(
		GuiGraphicsExtractor g,
		Font font,
		List<int[]> placedRects,
		Matrix4f vp,
		Vec3 camPos,
		LocalPlayer player,
		int guiW,
		int guiH
	) {
		BlockPos p1 = CarbonSharedConfig.wePos1;
		BlockPos p2 = CarbonSharedConfig.wePos2;
		if (p1 != null) {
			drawWireframeBox3D(g, vp, camPos, guiW, guiH,
				p1.getX() + 0.01, p1.getY() + 0.01, p1.getZ() + 0.01,
				p1.getX() + 0.99, p1.getY() + 0.99, p1.getZ() + 0.99,
				0xFF00F5FF);
		}
		if (p2 != null) {
			drawWireframeBox3D(g, vp, camPos, guiW, guiH,
				p2.getX() + 0.01, p2.getY() + 0.01, p2.getZ() + 0.01,
				p2.getX() + 0.99, p2.getY() + 0.99, p2.getZ() + 0.99,
				0xFFC066FF);
		}
		if (p1 != null && p2 != null) {
			double minX = Math.min(p1.getX(), p2.getX());
			double minY = Math.min(p1.getY(), p2.getY());
			double minZ = Math.min(p1.getZ(), p2.getZ());
			double maxX = Math.max(p1.getX(), p2.getX()) + 1.0;
			double maxY = Math.max(p1.getY(), p2.getY()) + 1.0;
			double maxZ = Math.max(p1.getZ(), p2.getZ()) + 1.0;
			drawWireframeBox3D(g, vp, camPos, guiW, guiH, minX, minY, minZ, maxX, maxY, maxZ, 0xFF38BDF8);
			double cx = (minX + maxX) * 0.5;
			double cz = (minZ + maxZ) * 0.5;
			int[] pt = project(vp, camPos, guiW, guiH, cx, maxY + 0.35, cz);
			if (pt != null) {
				double dist = Math.sqrt(Math.pow(cx - player.getX(), 2) + Math.pow(maxY - player.getY(), 2) + Math.pow(cz - player.getZ(), 2));
				drawSmartBadge(g, font, placedRects, pt[0], pt[1], guiW, guiH, dist, 0xFF38BDF8, "§b✦ WE: §f" + CarbonSharedConfig.getSelectionSummary(), true);
			}
		}
	}

	private static void renderOreEsp(
		GuiGraphicsExtractor g,
		Font font,
		Minecraft mc,
		List<int[]> placedRects,
		Matrix4f vp,
		Vec3 camPos,
		int guiW,
		int guiH
	) {
		BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();
		boolean removedAny = false;
		for (CarbonOreScanner.OreBlockBox b : CarbonOreScanner.renderBlocks) {
			if (mc.level.getBlockState(mpos.set(b.x(), b.y(), b.z())).isAir()) {
				removedAny = true;
				continue;
			}
			drawWireframeBox3D(
				g, vp, camPos, guiW, guiH,
				b.x() + 0.03, b.y() + 0.03, b.z() + 0.03,
				b.x() + 0.97, b.y() + 0.97, b.z() + 0.97,
				b.category().colorArgb
			);
		}
		if (removedAny) {
			CarbonOreScanner.markDirty();
		}

		for (CarbonOreScanner.OreVeinCluster c : CarbonOreScanner.renderClusters) {
			int[] pt = project(vp, camPos, guiW, guiH, c.cx(), c.topY() + 0.3, c.cz());
			if (pt == null) continue;
			double dist = Math.sqrt(c.minDistSq());
			String countTxt = c.count() > 1 ? " ×" + c.count() : "";
			String badge = "§f◆ " + c.category().displayName + countTxt + " §7• " + Math.round(dist) + "m";
			drawSmartBadge(g, font, placedRects, pt[0], pt[1], guiW, guiH, dist, c.category().colorArgb, badge, false);
		}
	}

	private static void renderChestEsp(
		GuiGraphicsExtractor g,
		Font font,
		Minecraft mc,
		LocalPlayer player,
		List<int[]> placedRects,
		Matrix4f vp,
		Vec3 camPos,
		int guiW,
		int guiH
	) {
		double px = player.getX();
		double py = player.getY();
		double pz = player.getZ();

		List<RenderableBox> boxes = new ArrayList<>(CarbonState.containerBoxes.size() + 8);
		for (CarbonState.ContainerBox b : CarbonState.containerBoxes) {
			// Kirilan sandik/spawner 0ms icinde gizlenir
			if (b.pos() != null && mc.level.getBlockState(b.pos()).isAir()) {
				continue;
			}
			double cx = (b.minX() + b.maxX()) * 0.5;
			double cy = (b.minY() + b.maxY()) * 0.5;
			double cz = (b.minZ() + b.maxZ()) * 0.5;
			double dx = cx - px;
			double dy = cy - py;
			double dz = cz - pz;
			double dSq = dx * dx + dy * dy + dz * dz;
			if (dSq > 4624.0) continue;
			boxes.add(new RenderableBox(
				b.pos(), b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ(),
				b.label(), b.color(), b.highAlert(), b.isChestBlock(), dSq
			));
		}

		for (Entity e : mc.level.entitiesForRendering()) {
			if (!e.isAlive() || !(e instanceof ContainerEntity)) continue;
			double dSq = e.distanceToSqr(player);
			if (dSq > 4624.0) continue;
			AABB bb = e.getBoundingBox();
			boxes.add(new RenderableBox(
				null, bb.minX, bb.minY, bb.minZ, bb.maxX, bb.maxY, bb.maxZ,
				e.getType().getDescription().getString(), 0xFFFFD700, false, false, dSq
			));
		}

		if (boxes.isEmpty()) {
			return;
		}

		boxes.sort((a, b) -> Double.compare(a.distSq(), b.distSq()));

		List<BlockPos> labeledChests = new ArrayList<>();
		int labelsDrawn = 0;
		int count = Math.min(MAX_CHEST_WIREFRAMES, boxes.size());
		for (int i = 0; i < count; i++) {
			RenderableBox b = boxes.get(i);
			drawWireframeBox3D(g, vp, camPos, guiW, guiH, b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ(), b.color());

			if (labelsDrawn >= MAX_CHEST_LABELS) {
				continue;
			}
			// Cift sandiklarda iki ayri yazi cikmasini engelle (iki kutu yine tam cizilir)
			if (b.isChestBlock() && b.pos() != null) {
				boolean duplicateHalf = false;
				for (BlockPos other : labeledChests) {
					int md = Math.abs(other.getX() - b.pos().getX())
						+ Math.abs(other.getY() - b.pos().getY())
						+ Math.abs(other.getZ() - b.pos().getZ());
					if (md <= 1) {
						duplicateHalf = true;
						break;
					}
				}
				if (duplicateHalf) {
					continue;
				}
				labeledChests.add(b.pos());
			}

			double cx = (b.minX() + b.maxX()) * 0.5;
			double cz = (b.minZ() + b.maxZ()) * 0.5;
			int[] pt = project(vp, camPos, guiW, guiH, cx, b.maxY() + 0.35, cz);
			if (pt == null) continue;
			double dist = Math.sqrt(b.distSq());
			String prefix = b.highAlert() ? "§c★ " : "§e■ ";
			String badge = prefix + "§f" + b.label() + " §7• " + Math.round(dist) + "m";
			if (drawSmartBadge(g, font, placedRects, pt[0], pt[1], guiW, guiH, dist, b.color(), badge, b.highAlert())) {
				labelsDrawn++;
			}
		}
	}

	private static boolean drawSmartBadge(
		GuiGraphicsExtractor g,
		Font font,
		List<int[]> placedRects,
		int sx,
		int sy,
		int guiW,
		int guiH,
		double distMeters,
		int borderArgb,
		String badge,
		boolean alwaysFullAlpha
	) {
		if (sx < -48 || sx > guiW + 48 || sy < -20 || sy > guiH + 20) {
			return false;
		}
		int tw = font.width(badge);
		int bw = tw + 6;
		int bh = 11;
		int bx = Math.clamp(sx - bw / 2, 2, Math.max(2, guiW - bw - 2));
		int by = Math.clamp(sy - bh, 2, Math.max(2, guiH - bh - 2));

		// Ust uste binmeyi engelleyen dikey kaydirma (en fazla 4 kez)
		boolean overlaps = true;
		for (int attempt = 0; attempt < 4; attempt++) {
			overlaps = false;
			for (int[] r : placedRects) {
				if (bx < r[2] + 2 && bx + bw > r[0] - 2 && by < r[3] + 1 && by + bh > r[1] - 1) {
					overlaps = true;
					by = r[1] - bh - 2;
					if (by < 2) {
						return false;
					}
					break;
				}
			}
			if (!overlaps) break;
		}
		if (overlaps) {
			return false;
		}

		double centerDist = Math.hypot(sx - guiW * 0.5, sy - guiH * 0.5);
		float opacity = 1.0f;
		if (!alwaysFullAlpha && centerDist >= 80.0 && distMeters >= 20.0) {
			float t = (float) Math.clamp((distMeters - 20.0) / 110.0, 0.0, 1.0);
			opacity = 1.0f - 0.28f * t;
		}

		int bgAlpha = Math.clamp(Math.round(0xBB * opacity), 0x55, 0xCC);
		int borderAlpha = Math.clamp(Math.round(0xCC * opacity), 0x66, 0xEE);
		int txtAlpha = Math.clamp(Math.round(0xFF * opacity), 0x99, 0xFF);
		int rgb = borderArgb & 0x00FFFFFF;

		placedRects.add(new int[]{bx, by, bx + bw, by + bh});
		CyberWidgets.drawOutlinedBox(g, bx, by, bw, bh, (bgAlpha << 24) | 0x080D16, (borderAlpha << 24) | rgb);
		g.text(font, badge, bx + 3, by + 2, (txtAlpha << 24) | 0xFFFFFF, true);
		return true;
	}

	private static void drawWireframeBox3D(
		GuiGraphicsExtractor g,
		Matrix4f vp,
		Vec3 camPos,
		int guiW,
		int guiH,
		double minX, double minY, double minZ,
		double maxX, double maxY, double maxZ,
		int colorArgb
	) {
		int rgb = colorArgb & 0x00FFFFFF;
		int halo = 0x3E000000 | rgb;
		int core = 0xEE000000 | rgb;

		Vector4f[] corners = {
			toClip(vp, camPos, minX, minY, minZ),
			toClip(vp, camPos, maxX, minY, minZ),
			toClip(vp, camPos, maxX, minY, maxZ),
			toClip(vp, camPos, minX, minY, maxZ),
			toClip(vp, camPos, minX, maxY, minZ),
			toClip(vp, camPos, maxX, maxY, minZ),
			toClip(vp, camPos, maxX, maxY, maxZ),
			toClip(vp, camPos, minX, maxY, maxZ)
		};

		int[][] edges = {
			{0, 1}, {1, 2}, {2, 3}, {3, 0},
			{4, 5}, {5, 6}, {6, 7}, {7, 4},
			{0, 4}, {1, 5}, {2, 6}, {3, 7}
		};

		for (int[] e : edges) {
			drawClippedEdge(g, corners[e[0]], corners[e[1]], guiW, guiH, 2.6f, halo);
			drawClippedEdge(g, corners[e[0]], corners[e[1]], guiW, guiH, 1.15f, core);
		}
	}

	private static Vector4f toClip(Matrix4f vp, Vec3 camPos, double wx, double wy, double wz) {
		Vector4f clip = new Vector4f(
			(float) (wx - camPos.x),
			(float) (wy - camPos.y),
			(float) (wz - camPos.z),
			1.0f
		);
		return vp.transform(clip);
	}

	private static void drawClippedEdge(
		GuiGraphicsExtractor g,
		Vector4f a,
		Vector4f b,
		int guiW,
		int guiH,
		float thickness,
		int argb
	) {
		float ax = a.x, ay = a.y, aw = a.w;
		float bx = b.x, by = b.y, bw = b.w;

		if (aw < NEAR_W && bw < NEAR_W) {
			return;
		}
		if (aw < NEAR_W) {
			float t = (NEAR_W - aw) / (bw - aw);
			ax = ax + (bx - ax) * t;
			ay = ay + (by - ay) * t;
			aw = NEAR_W;
		} else if (bw < NEAR_W) {
			float t = (NEAR_W - bw) / (aw - bw);
			bx = bx + (ax - bx) * t;
			by = by + (ay - by) * t;
			bw = NEAR_W;
		}

		float sx0 = (ax / aw * 0.5f + 0.5f) * guiW;
		float sy0 = (0.5f - ay / aw * 0.5f) * guiH;
		float sx1 = (bx / bw * 0.5f + 0.5f) * guiW;
		float sy1 = (0.5f - by / bw * 0.5f) * guiH;

		// Tamamen ekran disindaki cizgileri atla
		if ((sx0 < -80 && sx1 < -80) || (sx0 > guiW + 80 && sx1 > guiW + 80)
			|| (sy0 < -80 && sy1 < -80) || (sy0 > guiH + 80 && sy1 > guiH + 80)) {
			return;
		}

		drawLine2D(g, sx0, sy0, sx1, sy1, thickness, argb);
	}

	private static void drawLine2D(GuiGraphicsExtractor g, float x0, float y0, float x1, float y1, float thickness, int argb) {
		float dx = x1 - x0;
		float dy = y1 - y0;
		float len = (float) Math.hypot(dx, dy);
		if (len < 0.5f || len > 2400.0f) {
			return;
		}
		float angle = (float) Math.atan2(dy, dx);
		g.pose().pushMatrix();
		g.pose().translate(x0, y0);
		g.pose().rotate(angle);
		g.pose().scale(len / 64.0f, thickness * 0.5f);
		g.fill(0, -1, 64, 1, argb);
		g.pose().popMatrix();
	}

	private static int[] project(Matrix4f vp, Vec3 camPos, int guiW, int guiH, double wx, double wy, double wz) {
		Vector4f clip = new Vector4f(
			(float) (wx - camPos.x),
			(float) (wy - camPos.y),
			(float) (wz - camPos.z),
			1.0f
		);
		vp.transform(clip);
		if (clip.w <= 0.05f) {
			return null;
		}
		float ndcX = clip.x / clip.w;
		float ndcY = clip.y / clip.w;
		int sx = Math.round((ndcX * 0.5f + 0.5f) * guiW);
		int sy = Math.round((0.5f - ndcY * 0.5f) * guiH);
		return new int[]{sx, sy};
	}
}
