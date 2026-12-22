package com.carbon.admin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;

public final class CyberWidgets {
	private CyberWidgets() {}

	public static void drawOutlinedBox(GuiGraphicsExtractor g, int x, int y, int w, int h, int bgArgb, int borderArgb) {
		g.fill(x, y, x + w, y + h, bgArgb);
		g.fill(x, y, x + w, y + 1, borderArgb);
		g.fill(x, y + h - 1, x + w, y + h, borderArgb);
		g.fill(x, y + 1, x + 1, y + h - 1, borderArgb);
		g.fill(x + w - 1, y + 1, x + w, y + h - 1, borderArgb);
	}

	public static void drawGradientBox(
		GuiGraphicsExtractor g,
		int x,
		int y,
		int w,
		int h,
		int topArgb,
		int bottomArgb,
		int borderArgb
	) {
		g.fillGradient(x, y, x + w, y + h, topArgb, bottomArgb);
		g.fill(x, y, x + w, y + 1, borderArgb);
		g.fill(x, y + h - 1, x + w, y + h, borderArgb);
		g.fill(x, y + 1, x + 1, y + h - 1, borderArgb);
		g.fill(x + w - 1, y + 1, x + w, y + h - 1, borderArgb);
	}

	public static int withAlpha(int rgbOrArgb, int alpha) {
		return ((alpha & 0xFF) << 24) | (rgbOrArgb & 0x00FFFFFF);
	}

	public static final class SidebarTabButton extends AbstractButton {
		private final ItemStack icon;
		private final String label;
		private final int accentArgb;
		private final boolean selected;
		private final Runnable action;

		public SidebarTabButton(int x, int y, int w, int h, ItemStack icon, String label, int accentArgb, boolean selected, Runnable action) {
			super(x, y, w, h, Component.literal(label));
			this.icon = icon;
			this.label = label;
			this.accentArgb = accentArgb;
			this.selected = selected;
			this.action = action;
		}

		@Override
		public void onPress(InputWithModifiers input) {
			this.action.run();
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor g) {
			Font font = Minecraft.getInstance().font;
			int x = this.getX();
			int y = this.getY();
			int w = this.getWidth();
			int h = this.getHeight();
			boolean hovered = this.isHovered();

			if (this.selected) {
				drawGradientBox(g, x, y, w, h, 0xEE13243B, 0xEE0D1829, withAlpha(this.accentArgb, 0xAA));
				g.fill(x, y + 1, x + 3, y + h - 1, this.accentArgb);
				g.fill(x + 3, y + 1, x + 4, y + h - 1, withAlpha(this.accentArgb, 0x44));
			} else if (hovered) {
				drawOutlinedBox(g, x, y, w, h, 0xCC111C2E, withAlpha(this.accentArgb, 0x66));
				g.fill(x, y + 3, x + 2, y + h - 3, withAlpha(this.accentArgb, 0xAA));
			} else {
				g.fill(x, y, x + w, y + h, 0x55080E18);
			}

			g.item(this.icon, x + 4, y + (h - 16) / 2);
			int textColor = this.selected ? 0xFFFFFFFF : (hovered ? 0xFFE2E8F0 : 0xFF94A3B8);
			g.text(font, this.label, x + 23, y + (h - 8) / 2, textColor, true);
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}
	}

	public static final class ToggleCardButton extends AbstractButton {
		private final ItemStack icon;
		private final String title;
		private final String subtitle;
		private final boolean enabled;
		private final int accentArgb;
		private final Runnable action;
		private String tooltip;

		public ToggleCardButton(
			int x,
			int y,
			int w,
			int h,
			ItemStack icon,
			String title,
			String subtitle,
			boolean enabled,
			int accentArgb,
			Runnable action
		) {
			super(x, y, w, h, Component.literal(title));
			this.icon = icon;
			this.title = title;
			this.subtitle = subtitle;
			this.enabled = enabled;
			this.accentArgb = accentArgb;
			this.action = action;
		}

		public ToggleCardButton withTooltip(String tooltip) {
			this.tooltip = tooltip;
			return this;
		}

		@Override
		public void onPress(InputWithModifiers input) {
			this.action.run();
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor g) {
			Font font = Minecraft.getInstance().font;
			int x = this.getX();
			int y = this.getY();
			int w = this.getWidth();
			int h = this.getHeight();
			boolean hovered = this.isHovered();

			int bgTop = this.enabled
				? (hovered ? 0xF2152A42 : 0xE4102033)
				: (hovered ? 0xEE142034 : 0xD80D1422);
			int bgBottom = this.enabled
				? (hovered ? 0xF2101F33 : 0xE40B1626)
				: (hovered ? 0xEE0F1929 : 0xD8090F1A);
			int border = hovered
				? this.accentArgb
				: (this.enabled ? withAlpha(this.accentArgb, 0x77) : CarbonTheme.current().borderArgb);

			drawGradientBox(g, x, y, w, h, bgTop, bgBottom, border);

			g.fill(x, y + 1, x + 3, y + h - 1, this.enabled ? this.accentArgb : 0xFF283548);
			if (this.enabled) {
				g.fill(x + 3, y + 2, x + 4, y + h - 2, withAlpha(this.accentArgb, 0x33));
			}

			g.item(this.icon, x + 6, y + (h - 16) / 2);

			int titleY = h < 31 ? y + 5 : y + 6;
			int subY = h < 31 ? y + 16 : y + 18;
			g.text(font, this.title, x + 25, titleY, this.enabled ? 0xFFFFFFFF : 0xFFDCE4EE, true);
			g.text(font, this.subtitle, x + 25, subY, this.enabled ? 0xFFA7F3D0 : 0xFF7E8FA6, false);

			int pw = 22;
			int ph = 12;
			int px = x + w - 27;
			int py = y + (h - ph) / 2;
			int trackBg = this.enabled ? this.accentArgb : 0xFF1E293B;
			int trackBorder = this.enabled ? 0xCCFFFFFF : 0xFF334155;
			drawOutlinedBox(g, px, py, pw, ph, trackBg, trackBorder);

			int knobSize = 8;
			int kx = this.enabled ? (px + pw - knobSize - 2) : (px + 2);
			int ky = py + 2;
			g.fill(kx, ky, kx + knobSize, ky + knobSize, this.enabled ? 0xFFFFFFFF : 0xFF94A3B8);

			if (hovered && this.tooltip != null && !this.tooltip.isEmpty()) {
				g.setTooltipForNextFrame(font, Component.literal(this.tooltip), g.mouseX(), g.mouseY());
			}
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}
	}

	public static final class ActionCardButton extends AbstractButton {
		private final ItemStack icon;
		private final String title;
		private final String subtitle;
		private final int accentArgb;
		private final boolean muted;
		private final Runnable action;
		private String tooltip;

		public ActionCardButton(
			int x,
			int y,
			int w,
			int h,
			ItemStack icon,
			String title,
			String subtitle,
			int accentArgb,
			boolean muted,
			Runnable action
		) {
			super(x, y, w, h, Component.literal(title));
			this.icon = icon;
			this.title = title;
			this.subtitle = subtitle;
			this.accentArgb = accentArgb;
			this.muted = muted;
			this.action = action;
		}

		public ActionCardButton withTooltip(String tooltip) {
			this.tooltip = tooltip;
			return this;
		}

		public static ActionCardButton mini(int x, int y, int w, int h, String label, int accentArgb, boolean muted, Runnable action) {
			return new ActionCardButton(x, y, w, h, null, label, null, accentArgb, muted, action);
		}

		@Override
		public void onPress(InputWithModifiers input) {
			this.action.run();
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor g) {
			Font font = Minecraft.getInstance().font;
			int x = this.getX();
			int y = this.getY();
			int w = this.getWidth();
			int h = this.getHeight();
			boolean hovered = this.isHovered();

			int bgTop = hovered ? 0xEE182840 : (this.muted ? 0xC80B101B : 0xDC10192B);
			int bgBottom = hovered ? 0xEE101C30 : (this.muted ? 0xC8080C15 : 0xDC0B1220);
			int border = hovered
				? this.accentArgb
				: (this.muted ? 0xFF1A2333 : withAlpha(this.accentArgb, 0x66));

			drawGradientBox(g, x, y, w, h, bgTop, bgBottom, border);

			if (this.icon != null) {
				g.fill(x, y + 1, x + 3, y + h - 1, this.muted ? 0xFF334155 : this.accentArgb);
				g.item(this.icon, x + 6, y + (h - 16) / 2);
				int titleColor = this.muted ? 0xFF8A98AC : (hovered ? 0xFFFFFFFF : 0xFFF1F5F9);
				int subColor = this.muted ? 0xFF5D6B80 : (hovered ? 0xFFE2E8F0 : 0xFF8FA3BA);
				g.text(font, this.title, x + 26, y + 6, titleColor, true);
				if (this.subtitle != null) {
					g.text(font, this.subtitle, x + 26, y + 18, subColor, false);
				}
			} else {
				g.fill(x + 2, y + h - 2, x + w - 2, y + h - 1, this.muted ? 0xFF283548 : withAlpha(this.accentArgb, hovered ? 0xFF : 0xAA));
				int textColor = this.muted ? 0xFF7B8799 : (hovered ? 0xFFFFFFFF : 0xFFE2E8F0);
				g.centeredText(font, this.title, x + w / 2, y + (h - 8) / 2, textColor);
			}

			if (hovered && this.tooltip != null && !this.tooltip.isEmpty()) {
				g.setTooltipForNextFrame(font, Component.literal(this.tooltip), g.mouseX(), g.mouseY());
			}
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}
	}

	public static final class CyberSlider extends AbstractWidget {
		private final String label;
		private final int accentArgb;
		private final DoubleFunction<String> formatter;
		private final DoubleConsumer onChange;
		private double value;
		private double scrollStep = 0.05;
		private String tooltip;

		public CyberSlider(
			int x,
			int y,
			int w,
			int h,
			String label,
			double initialNormalized,
			int accentArgb,
			DoubleFunction<String> formatter,
			DoubleConsumer onChange
		) {
			super(x, y, w, h, Component.literal(label));
			this.label = label;
			this.value = Math.clamp(initialNormalized, 0.0, 1.0);
			this.accentArgb = accentArgb;
			this.formatter = formatter;
			this.onChange = onChange;
		}

		public CyberSlider withTooltip(String tooltip) {
			this.tooltip = tooltip;
			return this;
		}

		public CyberSlider withStep(double scrollStep) {
			this.scrollStep = scrollStep;
			return this;
		}

		@Override
		public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
			if (this.isHovered() && scrollY != 0.0) {
				double delta = scrollY > 0.0 ? this.scrollStep : -this.scrollStep;
				this.value = Math.clamp(this.value + delta, 0.0, 1.0);
				this.onChange.accept(this.value);
				CarbonConfigManager.save();
				return true;
			}
			return false;
		}

		private void updateFromMouse(double mouseX) {
			double norm = (mouseX - (this.getX() + 4)) / Math.max(1.0, this.getWidth() - 8.0);
			this.value = Math.clamp(norm, 0.0, 1.0);
			this.onChange.accept(this.value);
		}

		@Override
		public void onClick(MouseButtonEvent event, boolean doubled) {
			updateFromMouse(event.x());
		}

		@Override
		protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
			updateFromMouse(event.x());
		}

		@Override
		public void onRelease(MouseButtonEvent event) {
			CarbonConfigManager.save();
		}

		@Override
		protected void extractWidgetRenderState(GuiGraphicsExtractor g) {
			Font font = Minecraft.getInstance().font;
			int x = this.getX();
			int y = this.getY();
			int w = this.getWidth();
			int h = this.getHeight();
			boolean hovered = this.isHovered();

			drawOutlinedBox(
				g,
				x,
				y,
				w,
				h,
				0xD80B1220,
				hovered ? this.accentArgb : CarbonTheme.current().borderArgb
			);

			int fillW = (int) Math.round((w - 2) * this.value);
			if (fillW > 0) {
				g.fillGradient(
					x + 1,
					y + 1,
					x + 1 + fillW,
					y + h - 1,
					withAlpha(this.accentArgb, 0x66),
					withAlpha(this.accentArgb, 0x33)
				);
			}

			int handleX = x + 3 + (int) Math.round((w - 9) * this.value);
			g.fill(handleX, y + 2, handleX + 3, y + h - 2, hovered ? 0xFFFFFFFF : this.accentArgb);

			g.text(font, this.label, x + 8, y + (h - 8) / 2, 0xFFF1F5F9, true);
			String valStr = this.formatter.apply(this.value);
			g.text(font, valStr, x + w - font.width(valStr) - 8, y + (h - 8) / 2, this.accentArgb, true);
			this.handleCursor(g);

			if (hovered && this.tooltip != null && !this.tooltip.isEmpty()) {
				g.setTooltipForNextFrame(font, Component.literal(this.tooltip), g.mouseX(), g.mouseY());
			}
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}
	}

	public static final class CloseIconButton extends AbstractButton {
		private final Runnable action;

		public CloseIconButton(int x, int y, int w, int h, Runnable action) {
			super(x, y, w, h, Component.literal("Kapat"));
			this.action = action;
		}

		@Override
		public void onPress(InputWithModifiers input) {
			this.action.run();
		}

		@Override
		protected void extractContents(GuiGraphicsExtractor g) {
			Font font = Minecraft.getInstance().font;
			int x = this.getX();
			int y = this.getY();
			int w = this.getWidth();
			int h = this.getHeight();
			boolean hovered = this.isHovered();

			drawOutlinedBox(
				g,
				x,
				y,
				w,
				h,
				hovered ? 0xEECC2244 : 0xAA1A1218,
				hovered ? 0xFFFF6688 : 0xFF472834
			);
			g.centeredText(font, "✕", x + w / 2, y + (h - 8) / 2, hovered ? 0xFFFFFFFF : 0xFFD0A8B4);
		}

		@Override
		protected void updateWidgetNarration(NarrationElementOutput output) {
			this.defaultButtonNarrationText(output);
		}
	}
}
