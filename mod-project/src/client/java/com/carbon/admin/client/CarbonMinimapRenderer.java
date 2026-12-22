package com.carbon.admin.client;

import com.carbon.admin.CarbonSharedConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

public final class CarbonMinimapRenderer {
	public static final int GRID = 45;
	public static final int CELL = 2;
	private static final int HALF = GRID / 2;
	public static final int MAP_SIZE = GRID * CELL; // 90x90 px

	private static final int WORLD_RADIUS = 34;
	private static final int WORLD_GRID = WORLD_RADIUS * 2 + 1; // 69x69 kuzeye hizali dunya onbellegi
	private static final int[] worldCache = new int[WORLD_GRID * WORLD_GRID];
	private static final int[] colorGrid = new int[GRID * GRID];
	private static long lastScanTick = -999L;
	private static double lastPx = Double.NaN;
	private static double lastPz = Double.NaN;
	private static int lastPy = Integer.MIN_VALUE;
	private static int cacheCenterBx = 0;
	private static int cacheCenterBz = 0;
	private static int lastScale = -1;
	private static String lastDimensionId = "";
	private static boolean lastCaveMode = false;

	private CarbonMinimapRenderer() {}

	public static int resolveX(int guiWidth) {
		return CarbonState.minimapX < 0
			? Math.max(2, guiWidth - MAP_SIZE - 8)
			: Math.clamp(CarbonState.minimapX, 2, Math.max(2, guiWidth - MAP_SIZE - 2));
	}

	public static int resolveY(int guiHeight) {
		return Math.clamp(CarbonState.minimapY, 2, Math.max(2, guiHeight - MAP_SIZE - 14));
	}

	public static void extract(GuiGraphicsExtractor g, Minecraft mc) {
		LocalPlayer player = mc.player;
		ClientLevel level = mc.level;
		if (player == null || level == null) {
			return;
		}

		int scale = Math.clamp(CarbonState.minimapScale, 1, 3);
		double px = CarbonState.freecam ? CarbonState.freecamX : player.getX();
		double py = CarbonState.freecam ? CarbonState.freecamY : player.getY();
		double pz = CarbonState.freecam ? CarbonState.freecamZ : player.getZ();
		int pyInt = Mth.floor(py);
		float yaw = CarbonState.freecam ? CarbonState.freecamYaw : player.getYRot();
		String curDim = CarbonState.getCurrentDimensionId(mc);

		long gameTime = level.getGameTime();
		boolean needsWorldRefresh = Double.isNaN(lastPx)
			|| lastScale != scale
			|| !curDim.equals(lastDimensionId)
			|| Math.abs(px - lastPx) >= 1.5
			|| Math.abs(pz - lastPz) >= 1.5
			|| (lastCaveMode && Math.abs(pyInt - lastPy) >= 1)
			|| (gameTime - lastScanTick) >= 6L
			|| gameTime < lastScanTick;

		if (needsWorldRefresh) {
			cacheCenterBx = Mth.floor(px);
			cacheCenterBz = Mth.floor(pz);
			rebuildWorldCache(level, cacheCenterBx, pyInt, cacheCenterBz, scale);
			lastScanTick = gameTime;
			lastPx = px;
			lastPz = pz;
			lastPy = pyInt;
			lastScale = scale;
			lastDimensionId = curDim;
		}

		// Kamera donusunu yalnizca bellekteki kuzey-hizali onbellekten ornekle (0 dunya erisimi)
		double rad = Math.toRadians(yaw);
		double cos = Math.cos(rad);
		double sin = Math.sin(rad);
		double offX = px - cacheCenterBx;
		double offZ = pz - cacheCenterBz;
		for (int gz = 0; gz < GRID; gz++) {
			double relForward = (HALF - gz) * scale;
			int rowOffset = gz * GRID;
			for (int gx = 0; gx < GRID; gx++) {
				double relRight = (gx - HALF) * scale;
				double dxBlocks = offX + relForward * (-sin) + relRight * (-cos);
				double dzBlocks = offZ + relForward * cos + relRight * (-sin);
				int ix = Math.clamp((int) Math.round(dxBlocks / scale) + WORLD_RADIUS, 0, WORLD_GRID - 1);
				int iz = Math.clamp((int) Math.round(dzBlocks / scale) + WORLD_RADIUS, 0, WORLD_GRID - 1);
				colorGrid[rowOffset + gx] = worldCache[iz * WORLD_GRID + ix];
			}
		}

		int mx = resolveX(g.guiWidth());
		int my = resolveY(g.guiHeight());
		int centerX = mx + MAP_SIZE / 2;
		int centerY = my + MAP_SIZE / 2;

		CarbonTheme theme = CarbonTheme.current();
		int accent = lastCaveMode ? 0xFFFF7722 : theme.primaryArgb;
		g.fill(mx - 2, my - 2, mx + MAP_SIZE + 2, my + MAP_SIZE + 13, 0xCC0B101B);
		g.fill(mx - 2, my - 2, mx + MAP_SIZE + 2, my - 1, accent);
		g.fill(mx - 2, my + MAP_SIZE + 12, mx + MAP_SIZE + 2, my + MAP_SIZE + 13, 0x88253348);
		g.fill(mx - 2, my - 2, mx - 1, my + MAP_SIZE + 13, 0x881C283A);
		g.fill(mx + MAP_SIZE + 1, my - 2, mx + MAP_SIZE + 2, my + MAP_SIZE + 13, 0x881C283A);

		// Hizli yatay span cizimi
		for (int gz = 0; gz < GRID; gz++) {
			int rowOffset = gz * GRID;
			int sy = my + gz * CELL;
			int runStart = 0;
			int runColor = colorGrid[rowOffset];
			for (int gx = 1; gx < GRID; gx++) {
				int col = colorGrid[rowOffset + gx];
				if (col != runColor) {
					g.fill(mx + runStart * CELL, sy, mx + gx * CELL, sy + CELL, runColor);
					runStart = gx;
					runColor = col;
				}
			}
			g.fill(mx + runStart * CELL, sy, mx + GRID * CELL, sy + CELL, runColor);
		}

		double pxPerBlock = (double) CELL / (double) scale;

		// Sandik / Spawner noktalari
		for (CarbonState.RadarDot dot : CarbonState.containerPositions) {
			drawDot(g, mx, my, centerX, centerY, dot.x() - px, dot.z() - pz, sin, cos, pxPerBlock, dot.color(), 3);
		}

		// Dusman canavar noktalari
		for (CarbonState.RadarDot dot : CarbonState.mobPositions) {
			drawDot(g, mx, my, centerX, centerY, dot.x() - px, dot.z() - pz, sin, cos, pxPerBlock, 0xFFFF2244, 3);
		}

		// Dunya bazli waypoint noktalari
		for (CarbonState.Waypoint wp : CarbonState.getCurrentWorldWaypoints(mc)) {
			if (wp.dimension != null && !wp.dimension.equals(curDim)) {
				continue;
			}
			drawDot(g, mx, my, centerX, centerY, wp.x - px, wp.z - pz, sin, cos, pxPerBlock, wp.color, 3);
		}

		// Bulunan yapi/biyom hedef gostergesi (ayni boyuttaysa)
		if (CarbonSharedConfig.finderHasResult && curDim.equals(CarbonSharedConfig.finderDimension)) {
			drawFinderStar(g, mx, my, centerX, centerY, CarbonSharedConfig.finderX + 0.5 - px, CarbonSharedConfig.finderZ + 0.5 - pz, sin, cos, pxPerBlock, CarbonSharedConfig.finderColor);
		}

		// Son olum noktasi (yalnizca ayni boyuttaysa)
		if (CarbonState.hasDeathPos && curDim.equals(CarbonState.deathDimension)) {
			drawDot(g, mx, my, centerX, centerY, CarbonState.deathX - px, CarbonState.deathZ - pz, sin, cos, pxPerBlock, 0xFFFF44FF, 4);
		}

		// Oyuncu merkez isareti
		g.fill(centerX - 1, centerY - 2, centerX + 2, centerY + 3, theme.primaryArgb);
		g.fill(centerX - 2, centerY - 1, centerX + 3, centerY + 2, theme.primaryArgb);
		g.fill(centerX, centerY, centerX + 1, centerY + 1, 0xFFFFFFFF);

		// Donen Kuzey (K) gostergesi
		Font font = mc.font;
		double nFwd = -cos;
		double nRight = sin;
		int nx = Math.clamp(centerX + (int) Math.round(nRight * 41.0), mx + 4, mx + MAP_SIZE - 5);
		int ny = Math.clamp(centerY - (int) Math.round(nFwd * 41.0), my + 4, my + MAP_SIZE - 5);
		g.fill(nx - 4, ny - 4, nx + 5, ny + 5, 0xDD0B101B);
		g.text(font, "K", nx - 2, ny - 3, 0xFFFF4455, true);

		// Alt etiket
		String footer = (lastCaveMode ? "§6Mağara Kesiti" : "§bYüzey") + " §7(" + (GRID * scale) + "m)";
		g.centeredText(font, footer, centerX, my + MAP_SIZE + 2, 0xFFE0E8F0);
	}

	private static void drawFinderStar(
		GuiGraphicsExtractor g,
		int mx,
		int my,
		int centerX,
		int centerY,
		double dx,
		double dz,
		double sin,
		double cos,
		double pxPerBlock,
		int argb
	) {
		double relForward = dx * (-sin) + dz * cos;
		double relRight = dx * (-cos) + dz * (-sin);
		int sx = Math.clamp(centerX + (int) Math.round(relRight * pxPerBlock), mx + 3, mx + MAP_SIZE - 4);
		int sy = Math.clamp(centerY - (int) Math.round(relForward * pxPerBlock), my + 3, my + MAP_SIZE - 4);
		g.fill(sx - 2, sy - 2, sx + 3, sy + 3, argb);
		g.fill(sx, sy, sx + 1, sy + 1, 0xFFFFFFFF);
	}

	private static void drawDot(
		GuiGraphicsExtractor g,
		int mx,
		int my,
		int centerX,
		int centerY,
		double dx,
		double dz,
		double sin,
		double cos,
		double pxPerBlock,
		int argb,
		int size
	) {
		double relForward = dx * (-sin) + dz * cos;
		double relRight = dx * (-cos) + dz * (-sin);
		int sx = Math.clamp(centerX + (int) Math.round(relRight * pxPerBlock), mx + 2, mx + MAP_SIZE - size);
		int sy = Math.clamp(centerY - (int) Math.round(relForward * pxPerBlock), my + 2, my + MAP_SIZE - size);
		int half = size / 2;
		g.fill(sx - half, sy - half, sx - half + size, sy - half + size, argb);
	}

	private static void rebuildWorldCache(ClientLevel level, int centerBx, int py, int centerBz, int blocksPerCell) {
		BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();
		boolean caveMode = level.dimension() == Level.NETHER
			|| !level.canSeeSky(mpos.set(centerBx, py + 1, centerBz));
		lastCaveMode = caveMode;

		for (int iz = 0; iz < WORLD_GRID; iz++) {
			int wz = centerBz + (iz - WORLD_RADIUS) * blocksPerCell;
			int rowOffset = iz * WORLD_GRID;

			for (int ix = 0; ix < WORLD_GRID; ix++) {
				int wx = centerBx + (ix - WORLD_RADIUS) * blocksPerCell;

				if (!level.hasChunk(wx >> 4, wz >> 4)) {
					worldCache[rowOffset + ix] = 0xFF0E1420;
					continue;
				}

				if (!caveMode) {
					int topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, wx, wz) - 1;
					BlockState bs = level.getBlockState(mpos.set(wx, topY, wz));
					MapColor mc = bs.getMapColor(level, mpos);
					int rgb = mc.col;
					if (mc == MapColor.NONE || rgb == 0) {
						worldCache[rowOffset + ix] = 0xFF1A2230;
					} else {
						int shade = 0;
						if (level.hasChunk(wx >> 4, (wz - 1) >> 4)) {
							int northY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, wx, wz - 1) - 1;
							if (topY > northY) {
								shade = 18;
							} else if (topY < northY) {
								shade = -18;
							}
						}
						int r = Math.clamp(((rgb >> 16) & 0xFF) + shade, 0, 255);
						int gr = Math.clamp(((rgb >> 8) & 0xFF) + shade, 0, 255);
						int b = Math.clamp((rgb & 0xFF) + shade, 0, 255);
						worldCache[rowOffset + ix] = 0xFF000000 | (r << 16) | (gr << 8) | b;
					}
				} else {
					worldCache[rowOffset + ix] = sampleCaveColor(level, mpos, wx, py, wz);
				}
			}
		}
	}

	private static int sampleCaveColor(ClientLevel level, BlockPos.MutableBlockPos mpos, int wx, int py, int wz) {
		boolean sawWater = false;
		for (int dy = -2; dy <= 2; dy++) {
			BlockState bs = level.getBlockState(mpos.set(wx, py + dy, wz));
			if (bs.getFluidState().is(FluidTags.LAVA)) {
				return 0xFFFF5500;
			}
			if (bs.getFluidState().is(FluidTags.WATER)) {
				sawWater = true;
			}
		}
		if (sawWater) {
			return 0xFF2277FF;
		}
		boolean openHere = level.getBlockState(mpos.set(wx, py, wz)).isAir()
			|| level.getBlockState(mpos.set(wx, py + 1, wz)).isAir();
		if (openHere) {
			boolean hasFloor = !level.getBlockState(mpos.set(wx, py - 1, wz)).isAir()
				|| !level.getBlockState(mpos.set(wx, py - 2, wz)).isAir();
			return hasFloor ? 0xFF2B374B : 0xFF121824;
		}
		return 0xFF4A5568;
	}
}
