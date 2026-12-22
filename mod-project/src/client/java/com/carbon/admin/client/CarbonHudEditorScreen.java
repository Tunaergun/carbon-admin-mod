package com.carbon.admin.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class CarbonHudEditorScreen extends Screen {
	private static final int MAP_PREVIEW_W = CarbonMinimapRenderer.MAP_SIZE;
	private static final int MAP_PREVIEW_H = CarbonMinimapRenderer.MAP_SIZE + 13;
	private static final int SNAP_DIST = 8;
	private static final int MARGIN = 6;

	private int draggingTarget = 0; // 0 = yok, 1 = HUD, 2 = Minimap
	private int selectedTarget = 1;
	private int dragOffsetX = 0;
	private int dragOffsetY = 0;
	private int snapLineX = -1;
	private int snapLineY = -1;

	public CarbonHudEditorScreen() {
		super(Component.literal("HUD & Minimap Konum Düzenleyici"));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private int getHudW() {
		return Math.max(120, CarbonHudOverlay.lastRenderedWidth);
	}

	private int getHudH() {
		return Math.max(48, CarbonHudOverlay.lastRenderedHeight);
	}

	@Override
	protected void init() {
		super.init();
		int cx = this.width / 2;
		int by = this.height - 28;
		CarbonTheme theme = CarbonTheme.current();

		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			cx - 122, by, 118, 20, "Varsayılana Sıfırla", 0xFFFFB800, false,
			() -> {
				CarbonState.hudX = 6;
				CarbonState.hudY = 6;
				CarbonState.minimapX = -1;
				CarbonState.minimapY = 8;
				this.snapLineX = -1;
				this.snapLineY = -1;
				CarbonConfigManager.save();
			}
		));

		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			cx + 4, by, 118, 20, "Kaydet & Dön", theme.primaryArgb, false,
			() -> {
				CarbonConfigManager.save();
				this.minecraft.setScreenAndShow(new CarbonAdminScreen());
			}
		));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		if (event.isLeftMouse()) {
			double mx = event.x();
			double my = event.y();

			int mapX = CarbonMinimapRenderer.resolveX(this.width);
			int mapY = CarbonMinimapRenderer.resolveY(this.height);
			if (mx >= mapX - 2 && mx <= mapX + MAP_PREVIEW_W + 2 && my >= mapY - 2 && my <= mapY + MAP_PREVIEW_H + 2) {
				this.draggingTarget = 2;
				this.selectedTarget = 2;
				this.dragOffsetX = (int) Math.round(mx) - mapX;
				this.dragOffsetY = (int) Math.round(my) - mapY;
				return true;
			}

			int hw = getHudW();
			int hh = getHudH();
			int hx = Math.clamp(CarbonState.hudX, 2, Math.max(2, this.width - hw - 2));
			int hy = Math.clamp(CarbonState.hudY, 2, Math.max(2, this.height - hh - 2));
			if (mx >= hx && mx <= hx + hw && my >= hy && my <= hy + hh) {
				this.draggingTarget = 1;
				this.selectedTarget = 1;
				this.dragOffsetX = (int) Math.round(mx) - hx;
				this.dragOffsetY = (int) Math.round(my) - hy;
				return true;
			}
		}
		return super.mouseClicked(event, doubled);
	}

	private int snapX(int rawX, int boxW) {
		int maxLeft = Math.max(2, this.width - boxW - 2);
		int x = Math.clamp(rawX, 2, maxLeft);
		int rightSnap = Math.max(2, this.width - boxW - MARGIN);
		int centerSnap = Math.max(2, (this.width - boxW) / 2);

		if (Math.abs(x - MARGIN) <= SNAP_DIST) {
			this.snapLineX = MARGIN;
			return MARGIN;
		}
		if (Math.abs(x - rightSnap) <= SNAP_DIST) {
			this.snapLineX = this.width - MARGIN;
			return rightSnap;
		}
		if (Math.abs(x - centerSnap) <= SNAP_DIST) {
			this.snapLineX = this.width / 2;
			return centerSnap;
		}
		this.snapLineX = -1;
		return x;
	}

	private int snapY(int rawY, int boxH) {
		int maxTop = Math.max(2, this.height - boxH - 2);
		int y = Math.clamp(rawY, 2, maxTop);
		int bottomSnap = Math.max(2, this.height - boxH - MARGIN);

		if (Math.abs(y - MARGIN) <= SNAP_DIST) {
			this.snapLineY = MARGIN;
			return MARGIN;
		}
		if (Math.abs(y - bottomSnap) <= SNAP_DIST) {
			this.snapLineY = this.height - MARGIN;
			return bottomSnap;
		}
		this.snapLineY = -1;
		return y;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		if (this.draggingTarget == 1) {
			CarbonState.hudX = snapX((int) Math.round(event.x()) - this.dragOffsetX, getHudW());
			CarbonState.hudY = snapY((int) Math.round(event.y()) - this.dragOffsetY, getHudH());
			return true;
		}
		if (this.draggingTarget == 2) {
			CarbonState.minimapX = snapX((int) Math.round(event.x()) - this.dragOffsetX, MAP_PREVIEW_W);
			CarbonState.minimapY = snapY((int) Math.round(event.y()) - this.dragOffsetY, MAP_PREVIEW_H);
			return true;
		}
		return super.mouseDragged(event, dragX, dragY);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (this.draggingTarget != 0) {
			this.draggingTarget = 0;
			this.snapLineX = -1;
			this.snapLineY = -1;
			CarbonConfigManager.save();
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int step = event.hasShiftDown() ? 8 : 1;
		int dx = 0;
		int dy = 0;
		if (event.key() == InputConstants.KEY_LEFT) dx = -step;
		else if (event.key() == InputConstants.KEY_RIGHT) dx = step;
		else if (event.key() == InputConstants.KEY_UP) dy = -step;
		else if (event.key() == InputConstants.KEY_DOWN) dy = step;

		if (dx != 0 || dy != 0) {
			if (this.selectedTarget == 2) {
				int curX = CarbonMinimapRenderer.resolveX(this.width);
				int curY = CarbonMinimapRenderer.resolveY(this.height);
				CarbonState.minimapX = Math.clamp(curX + dx, 2, Math.max(2, this.width - MAP_PREVIEW_W - 2));
				CarbonState.minimapY = Math.clamp(curY + dy, 2, Math.max(2, this.height - MAP_PREVIEW_H - 2));
			} else {
				int hw = getHudW();
				int hh = getHudH();
				CarbonState.hudX = Math.clamp(CarbonState.hudX + dx, 2, Math.max(2, this.width - hw - 2));
				CarbonState.hudY = Math.clamp(CarbonState.hudY + dy, 2, Math.max(2, this.height - hh - 2));
			}
			CarbonConfigManager.save();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		CarbonTheme theme = CarbonTheme.current();
		g.fill(0, 0, this.width, this.height, 0x7704070D);

		// Canli HUD ve Minimap onizlemesi
		if (this.minecraft != null) {
			CarbonHudOverlay.extractPanelsOnly(g, this.minecraft);
		}

		// Manyetik hizalama klavuz cizgileri
		if (this.snapLineX >= 0) {
			g.fill(this.snapLineX, 0, this.snapLineX + 1, this.height, 0xAA00F5FF);
		}
		if (this.snapLineY >= 0) {
			g.fill(0, this.snapLineY, this.width, this.snapLineY + 1, 0xAA00F5FF);
		}

		// Ust bilgi bandi
		CyberWidgets.drawOutlinedBox(g, this.width / 2 - 165, 8, 330, 20, 0xDD0B1220, theme.primaryArgb);
		g.centeredText(this.font, "§fSürükleyin §7(mıknatıslı hizalama) • §bOk Tuşları§7: ince ayar (Shift=8px)", this.width / 2, 14, 0xFFFFFFFF);

		// HUD secim cercevesi
		int hw = getHudW();
		int hh = getHudH();
		int hx = Math.clamp(CarbonState.hudX, 2, Math.max(2, this.width - hw - 2));
		int hy = Math.clamp(CarbonState.hudY, 2, Math.max(2, this.height - hh - 2));
		int hudBorder = this.draggingTarget == 1 ? 0xFFFFFFFF : (this.selectedTarget == 1 ? theme.primaryArgb : 0x8800F5FF);
		CyberWidgets.drawOutlinedBox(g, hx - 1, hy - 1, hw + 2, hh + 2, 0x22000000, hudBorder);
		g.text(this.font, "§bHUD (" + hx + "," + hy + ")", hx + 4, Math.max(2, hy - 10), 0xFFFFFFFF, true);

		// Minimap secim cercevesi
		int mapX = CarbonMinimapRenderer.resolveX(this.width);
		int mapY = CarbonMinimapRenderer.resolveY(this.height);
		int mapBorder = this.draggingTarget == 2 ? 0xFFFFFFFF : (this.selectedTarget == 2 ? theme.secondaryArgb : 0x88C066FF);
		CyberWidgets.drawOutlinedBox(g, mapX - 3, mapY - 3, MAP_PREVIEW_W + 6, MAP_PREVIEW_H + 6, 0x22000000, mapBorder);
		g.text(this.font, "§dMAP (" + mapX + "," + mapY + ")", mapX, Math.max(2, mapY - 12), 0xFFFFFFFF, true);
	}
}
