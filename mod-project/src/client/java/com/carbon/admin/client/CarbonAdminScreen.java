package com.carbon.admin.client;

import com.carbon.admin.CarbonSharedConfig;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;

public class CarbonAdminScreen extends Screen {
	private static final int TAB_VISUAL = 0;
	private static final int TAB_EXPLORER = 1;
	private static final int TAB_AUTOMATION = 2;
	private static final int TAB_PHYSICS = 3;
	private static final int TAB_WORLDEDIT = 4;
	private static final int TAB_WEAPONS = 5;
	private static final int TAB_WAYPOINTS = 6;
	private static final int TAB_SETTINGS = 7;

	private static final String[] SIDEBAR_LABELS = {
		"Görsel & 3B",
		"Maden & Keşif",
		"Otomasyon",
		"Fizik & Güç",
		"WorldEdit",
		"Silah & Boss",
		"Waypoints",
		"Ayar & Tema"
	};

	private static final String[] SECTION_TITLES = {
		"Görsel, Harita & 3B Çizimler",
		"Maden Filtresi & Yapı Bulucu",
		"Süper Maden & Otomasyon",
		"Fizik, Oyun Modu & Büyü",
		"Mini WorldEdit & Hazır Yapılar",
		"Admin Silahları, Ordu & Boss",
		"Sınırsız Waypoint & Işınlanma",
		"Tema, Düzenleyici & Kaydırıcılar"
	};

	private static final int WAYPOINTS_PER_PAGE = 3;

	private final long openTimeNs = System.nanoTime();

	private int panelX;
	private int panelY;
	private int panelW;
	private int panelH;
	private int sidebarW;
	private int contentX;
	private int contentW;
	private EditBox waypointInput;
	private int observedUndoSize = -1;
	private BlockPos observedPos1 = null;
	private BlockPos observedPos2 = null;
	private boolean observedXray = false;
	private boolean observedDeathPos = false;
	private int observedFinderRevision = -1;

	public CarbonAdminScreen() {
		super(Component.literal("Carbon Admin Kontrol Paneli v3.5.1"));
	}

	@Override
	public void tick() {
		super.tick();
		if (this.minecraft == null) return;
		boolean curXray = CarbonState.isXrayPackActive(this.minecraft);
		boolean changed = observedUndoSize != CarbonSharedConfig.undoStackSize
			|| !java.util.Objects.equals(observedPos1, CarbonSharedConfig.wePos1)
			|| !java.util.Objects.equals(observedPos2, CarbonSharedConfig.wePos2)
			|| observedXray != curXray
			|| observedDeathPos != CarbonState.hasDeathPos
			|| observedFinderRevision != CarbonSharedConfig.finderRevision;
		if (changed) {
			String draft = this.waypointInput != null ? this.waypointInput.getValue() : null;
			boolean focused = this.waypointInput != null && this.waypointInput.isFocused();
			this.rebuildWidgets();
			if (draft != null && this.waypointInput != null) {
				this.waypointInput.setValue(draft);
				this.waypointInput.setFocused(focused);
			}
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		boolean typingWaypoint = (this.waypointInput != null && this.waypointInput.isFocused());
		if (CarbonState.activeAdminTab == TAB_WAYPOINTS && typingWaypoint && event.isConfirmation()) {
			saveWaypointFromInput(this.minecraft);
			return true;
		}
		if (!typingWaypoint) {
			if (CarbonAdminClient.isOpenMenuKey(event)) {
				this.onClose();
				return true;
			}
			int k = event.key();
			int targetTab = switch (k) {
				case InputConstants.KEY_1 -> 0;
				case InputConstants.KEY_2 -> 1;
				case InputConstants.KEY_3 -> 2;
				case InputConstants.KEY_4 -> 3;
				case InputConstants.KEY_5 -> 4;
				case InputConstants.KEY_6 -> 5;
				case InputConstants.KEY_7 -> 6;
				case InputConstants.KEY_8 -> 7;
				default -> -1;
			};
			if (targetTab != -1) {
				CarbonState.activeAdminTab = targetTab;
				this.rebuildWidgets();
				return true;
			}
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	protected void init() {
		super.init();

		this.waypointInput = null;
		this.panelW = Math.min(468, this.width - 12);
		this.panelH = Math.min(256, this.height - 10);
		this.panelX = (this.width - this.panelW) / 2;
		this.panelY = (this.height - this.panelH) / 2;
		this.sidebarW = 112;
		this.contentX = this.panelX + this.sidebarW + 8;
		this.contentW = this.panelW - this.sidebarW - 16;

		CarbonTheme theme = CarbonTheme.current();
		int[] tabAccents = {
			theme.primaryArgb,
			0xFF00F5FF,
			0xFF00E676,
			0xFFC066FF,
			0xFF60A5FA,
			0xFFFF4466,
			0xFFFFB800,
			theme.secondaryArgb
		};

		this.addRenderableWidget(new CyberWidgets.CloseIconButton(
			this.panelX + this.panelW - 23,
			this.panelY + 4,
			18,
			18,
			this::onClose
		));

		ItemStack[] tabIcons = {
			new ItemStack(Items.ENDER_EYE),
			new ItemStack(Items.DIAMOND),
			new ItemStack(Items.NETHERITE_PICKAXE),
			new ItemStack(Items.ENCHANTED_BOOK),
			new ItemStack(Items.BRICKS),
			new ItemStack(Items.TRIDENT),
			new ItemStack(Items.ENDER_PEARL),
			new ItemStack(Items.COMPARATOR)
		};

		int tabStartY = this.panelY + 29;
		for (int i = 0; i < SIDEBAR_LABELS.length; i++) {
			final int idx = i;
			this.addRenderableWidget(new CyberWidgets.SidebarTabButton(
				this.panelX + 5,
				tabStartY + i * 21,
				this.sidebarW - 10,
				19,
				tabIcons[i],
				SIDEBAR_LABELS[i],
				tabAccents[i],
				CarbonState.activeAdminTab == i,
				() -> {
					CarbonState.activeAdminTab = idx;
					this.rebuildWidgets();
				}
			));
		}

		int colGap = 8;
		int colW = (this.contentW - colGap) / 2;
		int c1 = this.contentX;
		int c2 = c1 + colW + colGap;
		int startY = this.panelY + 51;
		int cardH = 32;
		int stepY = 38;

		Minecraft mc = this.minecraft;
		// Bolum basligi sag ust hizli butonlari (Varsayilana Dondur / Tumu)
		if (CarbonState.activeAdminTab == TAB_EXPLORER && CarbonState.explorerSubTab == 0) {
			this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
				this.contentX + this.contentW - 134, this.panelY + 30, 54, 14, "✓ Tümü", 0xFF00E676, false, () -> {
					CarbonState.enableAllOreFilters(mc);
					this.rebuildWidgets();
				}
			).withTooltip("§aTüm maden türlerini açar."));
			this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
				this.contentX + this.contentW - 76, this.panelY + 30, 76, 14, "↺ Varsayılan", 0xFFFFB800, false, () -> {
					CarbonState.resetOreFiltersToDefaults(mc);
					this.rebuildWidgets();
				}
			).withTooltip("§eMaden filtrelerini ve menzili (32m) varsayılan ayara döndürür."));
		} else {
			this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
				this.contentX + this.contentW - 76, this.panelY + 30, 76, 14, "↺ Varsayılan", 0xFFFFB800, false, () -> {
					CarbonState.resetAllSettingsToDefaults(mc);
					this.rebuildWidgets();
				}
			).withTooltip("§eTüm mod ayarlarını, kaydırıcıları ve temayı varsayılana döndürür. §aWaypointler korunur!"));
		}

		this.observedUndoSize = CarbonSharedConfig.undoStackSize;
		this.observedPos1 = CarbonSharedConfig.wePos1;
		this.observedPos2 = CarbonSharedConfig.wePos2;
		this.observedXray = CarbonState.isXrayPackActive(mc);
		this.observedDeathPos = CarbonState.hasDeathPos;
		this.observedFinderRevision = CarbonSharedConfig.finderRevision;

		switch (CarbonState.activeAdminTab) {
			case TAB_VISUAL -> buildVisual3DTab(mc, c1, c2, colW, startY, cardH, stepY, theme.primaryArgb);
			case TAB_EXPLORER -> buildExplorerTab(mc, c1, c2, colW, startY, theme);
			case TAB_AUTOMATION -> buildMiningAutoTab(mc, c1, c2, colW, startY, cardH, stepY);
			case TAB_PHYSICS -> buildPhysicsPowerTab(mc, c1, c2, colW, startY, cardH, stepY);
			case TAB_WORLDEDIT -> buildWorldEditTab(mc, c1, c2, colW, startY, cardH, stepY);
			case TAB_WEAPONS -> buildWeaponsBossTab(mc, c1, c2, colW, startY, cardH, stepY);
			case TAB_WAYPOINTS -> buildWaypointsTab(mc, c1, c2, colW, startY);
			default -> buildSettingsThemeTab(mc, c1, c2, colW, startY, theme);
		}
	}

	private void buildVisual3DTab(Minecraft mc, int c1, int c2, int w, int y, int h, int step, int accent) {
		int hc = 29;
		int sc = 34;

		addToggle(c1, y, w, hc, Items.DIAMOND_ORE, "X-Ray Görüşü", "[X] Maden Kafesi", CarbonState.isXrayPackActive(mc), accent, () -> {
			CarbonState.toggleXrayPack(mc);
			this.rebuildWidgets();
		}).withTooltip("§b[X] §fX-Ray paketini açar; kapanınca önceki Fullbright ayarını geri yükler.");
		addToggle(c2, y, w, hc, Items.CHEST, "Sandık X-Ray", "[K] 3B Duvar Arkası", CarbonState.chestEspEnabled, 0xFFFFD700, () -> {
			CarbonState.chestEspEnabled = !CarbonState.chestEspEnabled;
			CarbonConfigManager.save();
			CarbonState.notifyOverlay(mc, CarbonState.chestEspEnabled ? "§6§l3B Sandık X-Ray: AÇIK" : "§c§l3B Sandık X-Ray: KAPALI");
			this.rebuildWidgets();
		}).withTooltip("§6[K] §fSandık, Fıçı, Ender, Shulker, Spawner ve Vagon Sandıkları duvar arkasından 3B neon kutu olarak gösterir.");

		addToggle(c1, y + sc, w, hc, Items.SEA_LANTERN, "Fullbright", "[B] 0ms Tam Işık", CarbonState.fullbright, accent, () -> {
			CarbonState.toggleFullbright(mc);
			this.rebuildWidgets();
		}).withTooltip("§e[B] §fMağaraları ve geceyi anında tam aydınlık yapar.");
		addToggle(c2, y + sc, w, hc, Items.ENDER_EYE, "Entity Glow", "Canavar & Oyuncu ESP", CarbonState.entityGlow, 0xFFC066FF, () -> {
			CarbonState.entityGlow = !CarbonState.entityGlow;
			CarbonConfigManager.save();
			CarbonState.notifyOverlay(mc, CarbonState.entityGlow ? "§d§lEntity Glow (ESP): AÇIK" : "§c§lEntity Glow (ESP): KAPALI");
			this.rebuildWidgets();
		}).withTooltip("§dESP açıkken §fcanavarlar ve 3B can barları duvar arkasından görünür.");

		addToggle(c1, y + sc * 2, w, hc, Items.CLOCK, "Canlı HUD", "[H] Sol Üst Bilgi", CarbonState.hudEnabled, accent, () -> {
			CarbonState.hudEnabled = !CarbonState.hudEnabled;
			CarbonConfigManager.save();
			this.rebuildWidgets();
		}).withTooltip("§f[H] §7FPS, koordinat, hız, zırh ve radar kutularını açıp kapatır.");
		addToggle(c2, y + sc * 2, w, hc, Items.COMPASS, "Canlı Minimap", "[N] Harita Paneli", CarbonState.minimapEnabled, accent, () -> {
			CarbonState.minimapEnabled = !CarbonState.minimapEnabled;
			CarbonConfigManager.save();
			this.rebuildWidgets();
		}).withTooltip("§f[N] §7Kuzey-hizalı hızlı önbellekli dönen haritayı gösterir.");

		addToggle(c1, y + sc * 3, w, hc, Items.SPYGLASS, "Freecam", "[V] Hayalet Kamera", CarbonState.freecam, 0xFFC066FF, () -> {
			CarbonState.toggleFreecam(mc);
			this.rebuildWidgets();
		}).withTooltip("§d[V] §fHasar alırsanız güvenlik için otomatik kapanır.");
		addToggle(c2, y + sc * 3, w, hc, Items.BEACON, "3B Işık Sütunu", "Waypoint Beacon", CarbonState.beamsEnabled, 0xFFFFB800, () -> {
			CarbonState.beamsEnabled = !CarbonState.beamsEnabled;
			CarbonConfigManager.save();
			this.rebuildWidgets();
		}).withTooltip("§6Aynı boyuttaki waypoint ve son ölüm noktasında göğe ışık çizer.");

		addToggle(c1, y + sc * 4, w, hc, Items.CREEPER_HEAD, "Can Barları", "3B HP & Hasar", CarbonState.healthBarsEnabled, 0xFFFF4466, () -> {
			CarbonState.healthBarsEnabled = !CarbonState.healthBarsEnabled;
			CarbonConfigManager.save();
			this.rebuildWidgets();
		}).withTooltip("§cNişan alınan hedefi öne çıkarır; ESP kapalıyken uzak mağaraları gizler.");
		addToggle(c2, y + sc * 4, w, hc, Items.BARREL, "Sandık Radarı", "HUD Ganimet Listesi", CarbonState.chestRadar, 0xFFFFB800, () -> {
			CarbonState.chestRadar = !CarbonState.chestRadar;
			CarbonConfigManager.save();
			this.rebuildWidgets();
		}).withTooltip("§eSol üst HUD panelindeki yakın sandık/spawner yön listesini açar.");
	}

	private void onOreFilterChanged(Minecraft mc) {
		CarbonOreScanner.markDirty();
		CarbonConfigManager.save();
		CarbonState.reloadChunksIfXrayActive(mc);
		this.rebuildWidgets();
	}

	private void buildExplorerTab(Minecraft mc, int c1, int c2, int colW, int startY, CarbonTheme theme) {
		int subY = this.panelY + 50;
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			c1, subY, colW, 18, "⛏ X-Ray & 3B Maden Filtresi",
			CarbonState.explorerSubTab == 0 ? 0xFF00F5FF : 0xFF64748B,
			CarbonState.explorerSubTab != 0,
			() -> {
				CarbonState.explorerSubTab = 0;
				this.rebuildWidgets();
			}
		).withTooltip("§bHem [X] X-Ray görünümünde hem [O] 3B kutularda sadece seçili madenleri gösterir!"));

		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			c2, subY, colW, 18, "🧭 Yapı & Biyom Bulucu",
			CarbonState.explorerSubTab == 1 ? 0xFFFFB800 : 0xFF64748B,
			CarbonState.explorerSubTab != 1,
			() -> {
				CarbonState.explorerSubTab = 1;
				this.rebuildWidgets();
			}
		).withTooltip("§6Köy, Antik Şehir, End Kalesi, Bastion ve nadir biyom radarı"));

		if (CarbonState.explorerSubTab == 0) {
			buildOreEspSubTab(mc, c1, c2, colW);
		} else {
			buildStructureFinderSubTab(mc);
		}
	}

	private void buildOreEspSubTab(Minecraft mc, int c1, int c2, int colW) {
		int masterY = this.panelY + 72;
		int hc = 27;
		int sc = 31;

		addToggle(c1, masterY, colW, hc, Items.DIAMOND_ORE, "3B Maden X-Ray", "[O] Kaynak Paketsiz", CarbonState.oreEspEnabled, 0xFF00F5FF, () -> {
			CarbonState.oreEspEnabled = !CarbonState.oreEspEnabled;
			CarbonOreScanner.markDirty();
			CarbonConfigManager.save();
			CarbonState.notifyOverlay(mc, CarbonState.oreEspEnabled ? "§b§l3B Maden X-Ray: AÇIK" : "§c§l3B Maden X-Ray: KAPALI");
			this.rebuildWidgets();
		}).withTooltip("§b[O] §fTaşları gizlemeden duvar arkasındaki madenleri 3B neon küp + ×adet olarak gösterir.");

		double radNorm = (CarbonState.oreEspRadius - 16.0) / 48.0;
		this.addRenderableWidget(new CyberWidgets.CyberSlider(
			c2, masterY, colW, hc, "Menzil", radNorm, 0xFF00F5FF,
			v -> (16 + (int) Math.round(v * 48.0)) + "m",
			v -> {
				CarbonState.oreEspRadius = 16 + (int) Math.round(v * 48.0);
				CarbonOreScanner.markDirty();
			}
		).withStep(1.0 / 48.0).withTooltip("§7Yatay tarama yarıçapı (16m–64m, dikey Y=-64 katman kayasına kadar tam tarar!)."));

		int fy = this.panelY + 103;
		addToggle(c1, fy, colW, hc, Items.DIAMOND, "Elmas", "Taş & Deepslate", CarbonState.oreFilterDiamond, 0xFF00F5FF, () -> {
			CarbonState.oreFilterDiamond = !CarbonState.oreFilterDiamond;
			onOreFilterChanged(mc);
		});
		addToggle(c2, fy, colW, hc, Items.ANCIENT_DEBRIS, "Antik Kalıntı", "Netherite Damarı", CarbonState.oreFilterDebris, 0xFFFF00CC, () -> {
			CarbonState.oreFilterDebris = !CarbonState.oreFilterDebris;
			onOreFilterChanged(mc);
		});

		addToggle(c1, fy + sc, colW, hc, Items.EMERALD, "Zümrüt", "Dağ & Derin Cevher", CarbonState.oreFilterEmerald, 0xFF00FF66, () -> {
			CarbonState.oreFilterEmerald = !CarbonState.oreFilterEmerald;
			onOreFilterChanged(mc);
		});
		addToggle(c2, fy + sc, colW, hc, Items.AMETHYST_SHARD, "Kristal & Portal", "Ametist & End Portal", CarbonState.oreFilterRare, 0xFFC066FF, () -> {
			CarbonState.oreFilterRare = !CarbonState.oreFilterRare;
			onOreFilterChanged(mc);
		});

		addToggle(c1, fy + sc * 2, colW, hc, Items.GOLD_INGOT, "Altın", "Dünya & Nether", CarbonState.oreFilterGold, 0xFFFFD700, () -> {
			CarbonState.oreFilterGold = !CarbonState.oreFilterGold;
			onOreFilterChanged(mc);
		});
		addToggle(c2, fy + sc * 2, colW, hc, Items.IRON_INGOT, "Demir", "Damar & Ham Blok", CarbonState.oreFilterIron, 0xFFFFB07C, () -> {
			CarbonState.oreFilterIron = !CarbonState.oreFilterIron;
			onOreFilterChanged(mc);
		});

		addToggle(c1, fy + sc * 3, colW, hc, Items.REDSTONE, "Lapis & Kızıltaş", "Büyü & Devre", CarbonState.oreFilterRedLapis, 0xFF3B82F6, () -> {
			CarbonState.oreFilterRedLapis = !CarbonState.oreFilterRedLapis;
			onOreFilterChanged(mc);
		});
		addToggle(c2, fy + sc * 3, colW, hc, Items.COPPER_INGOT, "Bakır & Kömür", "Yaygın Madenler", CarbonState.oreFilterCopperCoal, 0xFFFF7722, () -> {
			CarbonState.oreFilterCopperCoal = !CarbonState.oreFilterCopperCoal;
			onOreFilterChanged(mc);
		});
	}

	private void buildStructureFinderSubTab(Minecraft mc) {
		int btnY = this.panelY + 80;
		int wpW = 64;
		int tpW = 68;
		int wpX = this.contentX + this.contentW - wpW - 4;
		int tpX = wpX - tpW - 4;

		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			tpX, btnY, tpW, 20, "⚡ Güvenli TP", 0xFF00E676, !CarbonSharedConfig.finderHasResult, () -> {
				if (CarbonSharedConfig.finderHasResult) {
					CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_FINDER_TELEPORT, "§a⏳ Güvenli noktaya ışınlanılıyor...");
				} else {
					CarbonState.notifyOverlay(mc, "§eÖnce bir yapı veya biyom arayın!");
				}
			}
		).withTooltip("§aBulunan yapı/biyoma sıkışmasız ve 10sn hasar kalkanıyla ışınlar."));

		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			wpX, btnY, wpW, 20, "◈ Waypoint", 0xFF00F5FF, !CarbonSharedConfig.finderHasResult, () -> {
				if (CarbonSharedConfig.finderHasResult) {
					CarbonState.addCustomWaypoint(
						mc,
						CarbonSharedConfig.finderTitle,
						CarbonSharedConfig.finderX + 0.5,
						CarbonSharedConfig.finderY,
						CarbonSharedConfig.finderZ + 0.5,
						CarbonSharedConfig.finderDimension,
						CarbonSharedConfig.finderColor
					);
				} else {
					CarbonState.notifyOverlay(mc, "§eKaydedilecek arama sonucu yok.");
				}
			}
		).withTooltip("§bSonucu 3B Waypoint ve Minimap noktası olarak kalıcı kaydeder."));

		String[] labels = {
			"🏘 Köy", "🏛 Antik Şehir", "⚔ Deneme", "👁 End Kalesi",
			"💰 Hazine", "🏰 Konak", "🔥 Kalesi", "🐷 Bastion",
			"🔮 End Şehri", "🌸 Kiraz", "🍄 Mantar", "🌿 Gür Mağara"
		};
		String[] actions = {
			CarbonSharedConfig.ACTION_FIND_VILLAGE,
			CarbonSharedConfig.ACTION_FIND_ANCIENT_CITY,
			CarbonSharedConfig.ACTION_FIND_TRIAL_CHAMBERS,
			CarbonSharedConfig.ACTION_FIND_STRONGHOLD,
			CarbonSharedConfig.ACTION_FIND_TREASURE,
			CarbonSharedConfig.ACTION_FIND_MANSION,
			CarbonSharedConfig.ACTION_FIND_FORTRESS,
			CarbonSharedConfig.ACTION_FIND_BASTION,
			CarbonSharedConfig.ACTION_FIND_END_CITY,
			CarbonSharedConfig.ACTION_FIND_BIOME_CHERRY,
			CarbonSharedConfig.ACTION_FIND_BIOME_MUSHROOM,
			CarbonSharedConfig.ACTION_FIND_BIOME_LUSH
		};
		int[] accents = {
			0xFF00E676, 0xFF00F5FF, 0xFFFF7722, 0xFFC066FF,
			0xFFFFD700, 0xFFF59E0B, 0xFFFF3355, 0xFFFFB800,
			0xFFD946EF, 0xFFFF77CC, 0xFFA855F7, 0xFF22C55E
		};
		String[] tips = {
			"§a[Dünya] §fEn yakın köyü bulur.",
			"§b[Dünya] §fEn yakın Ancient City (Derin Karanlık) yapısını bulur.",
			"§6[Dünya] §fEn yakın Trial Chambers (Deneme Odaları) yapısını bulur.",
			"§d[Dünya] §fEnd Portalı bulunan Stronghold'u bulur.",
			"§e[Dünya] §fEn yakın Gömülü Hazine sandığını bulur.",
			"§6[Dünya] §fOrman Konağı (Woodland Mansion) bulur.",
			"§c[Nether] §fNether Kalesi (Fortress) bulur.",
			"§e[Nether] §fBastion Kalıntısı bulur.",
			"§d[End] §fDış End adalarındaki End Şehrini (Elytra!) bulur.",
			"§d[Dünya] §fNadir Kiraz Korusu (Cherry Grove) biyomunu bulur.",
			"§5[Dünya] §fNadir Mantar Adası (Mushroom Fields) biyomunu bulur.",
			"§a[Dünya] §fYeraltı Gür Mağara (Lush Caves) biyomunu bulur."
		};

		int gap = 4;
		int bw = (this.contentW - gap * 3) / 4;
		int startGridY = this.panelY + 114;
		int bh = 34;
		int stepY = 39;

		for (int i = 0; i < labels.length; i++) {
			int col = i % 4;
			int row = i / 4;
			int bx = this.contentX + col * (bw + gap);
			int by = startGridY + row * stepY;
			int w = (col == 3) ? (this.contentX + this.contentW - bx) : bw;
			final String act = actions[i];
			final String lbl = labels[i];

			this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
				bx, by, w, bh, lbl, accents[i], false, () -> {
					CarbonSharedConfig.finderStatusText = "§e⏳ Aranıyor: §f" + lbl + "...";
					CarbonState.queueServerAction(mc, act, "§e⏳ Aranıyor: §f" + lbl + "...");
					this.rebuildWidgets();
				}
			).withTooltip(tips[i]));
		}
	}

	private void buildMiningAutoTab(Minecraft mc, int c1, int c2, int w, int y, int h, int step) {
		addToggle(c1, y, w, h, Items.DIAMOND_PICKAXE, "VeinMiner", "Damar & Ağaç (" + CarbonSharedConfig.veinMinerLimit + ")", CarbonSharedConfig.veinMinerEnabled, 0xFF00E676, () -> {
			CarbonSharedConfig.veinMinerEnabled = !CarbonSharedConfig.veinMinerEnabled;
			CarbonConfigManager.save();
			this.rebuildWidgets();
		}).withTooltip("§aTaş+Deepslate birleşik damar kırar. §eSon 2 dayanıklılıkta aleti korur! Shift=tek blok.");
		addToggle(c2, y, w, h, Items.NETHERITE_PICKAXE, "3x3 Tünel", "Çekiç Kazma Modu", CarbonSharedConfig.hammer3x3Enabled, 0xFFFFD700, () -> {
			CarbonSharedConfig.hammer3x3Enabled = !CarbonSharedConfig.hammer3x3Enabled;
			CarbonConfigManager.save();
			this.rebuildWidgets();
		}).withTooltip("§eSon 2 dayanıklılıkta aleti korur! Shift basılı tutarak tek blok kırın.");

		addToggle(c1, y + step, w, h, Items.COMPASS, "Eşya Mıknatısı", CarbonSharedConfig.magnetRadius + "m Ganimet Çek", CarbonSharedConfig.itemMagnetEnabled, 0xFF00F5FF, () -> {
			CarbonSharedConfig.itemMagnetEnabled = !CarbonSharedConfig.itemMagnetEnabled;
			CarbonConfigManager.save();
			this.rebuildWidgets();
		}).withTooltip("§bYerdeki eşyaları beklemeden envantere çeker (menzil: Ayarlar sekmesi).");
		addToggle(c2, y + step, w, h, Items.DIAMOND_PICKAXE, "Akıllı Alet", "Auto-Tool Seçici", CarbonState.autoToolEnabled, 0xFF60A5FA, () -> {
			CarbonState.autoToolEnabled = !CarbonState.autoToolEnabled;
			CarbonConfigManager.save();
			this.rebuildWidgets();
		}).withTooltip("§9Kazılan bloğa göre hotbar'daki en hızlı aleti otomatik seçer.");

		addToggle(c1, y + step * 2, w, h, Items.TORCH, "Oto Meşale", "Karanlıkta Aydınlat", CarbonSharedConfig.autoTorchEnabled, 0xFFFFB800, () -> {
			CarbonSharedConfig.autoTorchEnabled = !CarbonSharedConfig.autoTorchEnabled;
			CarbonConfigManager.save();
			this.rebuildWidgets();
		});
		addToggle(c2, y + step * 2, w, h, Items.TOTEM_OF_UNDYING, "Oto Totem", "Sol Ele Otomatik", CarbonSharedConfig.autoTotemEnabled, 0xFF00E676, () -> {
			CarbonSharedConfig.autoTotemEnabled = !CarbonSharedConfig.autoTotemEnabled;
			CarbonConfigManager.save();
			this.rebuildWidgets();
		});

		addToggle(c1, y + step * 3, w, h, Items.WHEAT_SEEDS, "Oto Ekme", "Hasatta Geri Ek", CarbonSharedConfig.autoReplantEnabled, 0xFF00E676, () -> {
			CarbonSharedConfig.autoReplantEnabled = !CarbonSharedConfig.autoReplantEnabled;
			CarbonConfigManager.save();
			this.rebuildWidgets();
		}).withTooltip("§aTarım ve Nether Wart'ı 1 gerçek tohum düşerek yeniden eker (çoğaltma yapmaz).");
		addAction(c2, y + step * 3, w, h, Items.NETHERITE_CHESTPLATE, "Zırh ↔ Elytra", "[Y] Anında Takas", 0xFFC066FF, false,
			() -> CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_SWAP_ELYTRA, null))
			.withTooltip("§d[Y] §fEnvanterdeki en iyi göğüslük ile Elytra'yı anında değiştirir.");
	}

	private void buildPhysicsPowerTab(Minecraft mc, int c1, int c2, int w, int y, int h, int step) {
		boolean flyOn = mc.player != null && mc.player.getAbilities().mayfly;
		int half = (w - 4) / 2;

		addToggle(c1, y, w, h, Items.FEATHER, "No-Fall", "Düşme Hasarı Yok", CarbonSharedConfig.noFallEnabled, 0xFF00E676, () -> {
			CarbonSharedConfig.noFallEnabled = !CarbonSharedConfig.noFallEnabled;
			CarbonConfigManager.save();
			this.rebuildWidgets();
		});
		addToggle(c2, y, w, h, Items.LAVA_BUCKET, "Liquid Walk", "Su & Lavda Yürü", CarbonSharedConfig.liquidWalkEnabled, 0xFFFF7722, () -> {
			CarbonSharedConfig.liquidWalkEnabled = !CarbonSharedConfig.liquidWalkEnabled;
			CarbonConfigManager.save();
			this.rebuildWidgets();
		});

		addToggle(c1, y + step, w, h, Items.ELYTRA, "Uçuş (Fly)", "Hız: " + String.format(Locale.ROOT, "%.1fx", CarbonSharedConfig.flySpeedMultiplier), flyOn, 0xFF00F5FF, () -> {
			CarbonState.runAdminAction(mc, CarbonSharedConfig.ACTION_TOGGLE_FLY, null, null);
			this.rebuildWidgets();
		}).withTooltip("§bKomut izni kapalı olsa bile sunucu üzerinden uçuş açıp kapatır.");
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			c2, y + step, half, h, "Yaratıcı", 0xFFFFB800, false,
			() -> CarbonState.runAdminAction(mc, CarbonSharedConfig.ACTION_GM_CREATIVE, "gamemode creative", "§eOyun Modu: Yaratıcı")
		));
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			c2 + half + 4, y + step, w - half - 4, h, "Survival", 0xFF00E676, false,
			() -> CarbonState.runAdminAction(mc, CarbonSharedConfig.ACTION_GM_SURVIVAL, "gamemode survival", "§aOyun Modu: Hayatta Kalma")
		));

		addAction(c1, y + step * 2, w, h, Items.ENCHANTED_BOOK, "Akıllı Seviye X", "Eşyaya Özel + Tamir", 0xFFC066FF, false,
			() -> CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_SUPER_ENCHANT, null))
			.withTooltip("§dKazma/Kılıç/Balta/Yay/Arbalet/Zırh/Gürz için en uygun Seviye X büyüleri basar ve tamir eder!");
		addAction(c2, y + step * 2, w, h, Items.ENDER_EYE, "İzleyici Modu", "Duvarlardan Geç", 0xFF60A5FA, false,
			() -> CarbonState.runAdminAction(mc, CarbonSharedConfig.ACTION_GM_SPECTATOR, "gamemode spectator", "§dOyun Modu: İzleyici"));

		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			c1, y + step * 3, half, h, "♥ Can/Açlık", 0xFFFF4466, false,
			() -> CarbonState.runAdminAction(mc, CarbonSharedConfig.ACTION_HEAL_FEED, "effect give @s minecraft:instant_health 1 10 true", "§a♥ Can ve Açlık dolduruldu!")
		));
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			c1 + half + 4, y + step * 3, w - half - 4, h, "⚡ Tanrı Gücü", 0xFFFFB800, false,
			() -> CarbonState.runAdminAction(mc, CarbonSharedConfig.ACTION_GOD_POWERS, "effect give @s minecraft:resistance infinite 4 true", "§6⚡ Tanrı Gücü aktif!")
		));
		addAction(c2, y + step * 3, w, h, Items.EXPERIENCE_BOTTLE, "Efekt Sıfırla", "Tüm iksirleri temizle", 0xFF94A3B8, false,
			() -> CarbonState.runAdminAction(mc, CarbonSharedConfig.ACTION_CLEAR_EFFECTS, "effect clear @s", "§7Tüm iksir efektleri temizlendi."));
	}

	private void buildWorldEditTab(Minecraft mc, int c1, int c2, int w, int y, int h, int step) {
		int half = (w - 4) / 2;

		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			c1, y, half, h, "Pos1 İşaret", 0xFF00F5FF, false,
			() -> CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_WE_POS1, null)
		));
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			c1 + half + 4, y, w - half - 4, h, "Pos2 İşaret", 0xFF00F5FF, false,
			() -> CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_WE_POS2, null)
		));
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			c2, y, half, h, "Alan Doldur", 0xFF00E676, false,
			() -> CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_WE_FILL, null)
		));
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			c2 + half + 4, y, w - half - 4, h, "Alan Boşalt", 0xFFFF4466, false,
			() -> CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_WE_CLEAR, null)
		));

		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			c1, y + step, half, h, "Duvar Ör", 0xFF60A5FA, false,
			() -> CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_WE_WALLS, null)
		));
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			c1 + half + 4, y + step, w - half - 4, h, "Geri Al (" + CarbonSharedConfig.undoStackSize + ")", 0xFFFFB800, CarbonSharedConfig.undoStackSize == 0,
			() -> CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_WE_UNDO, null)
		));
		addToggle(c2, y + step, w, h, Items.SCAFFOLDING, "Oto Köprü", "Scaffold Modu", CarbonSharedConfig.scaffoldEnabled, 0xFF00E676, () -> {
			CarbonSharedConfig.scaffoldEnabled = !CarbonSharedConfig.scaffoldEnabled;
			CarbonConfigManager.save();
			this.rebuildWidgets();
		}).withTooltip("§aYatay düzlem kilitli: yürürken zıplarsanız boşuna sütun örmez; sağlam blokları öncelikler.");

		addAction(c1, y + step * 2, w, h, Items.GLASS, "Cam Kubbe (r=8)", "Deniz Fenerli Kubbe", 0xFF00F5FF, false,
			() -> CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_WE_DOME, null));
		addAction(c2, y + step * 2, w, h, Items.BOOKSHELF, "Büyü Odası", "15 Kitaplık (Lv.30)", 0xFFC066FF, false,
			() -> CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_BUILD_ENCHANT_ROOM, null));

		addAction(c1, y + step * 3, w, h, Items.BEACON, "7x5x7 Hazır Üs", "Obsidyen Güvenli Oda", 0xFF00E676, false,
			() -> CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_INSTANT_BASE, null));
		addAction(c2, y + step * 3, w, h, Items.COBBLESTONE, "Maden Merdiveni", "Y=-54 Işıklı Tünel", 0xFFFFB800, false,
			() -> CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_BUILD_MINE_STAIRS, null));
	}

	private void buildWeaponsBossTab(Minecraft mc, int c1, int c2, int w, int y, int h, int step) {
		int half = (w - 4) / 2;

		addAction(c1, y, w, h, Items.BLAZE_ROD, "Yıldırım Asası", "Sağ Tık: 80m Şimşek", 0xFFFFB800, false,
			() -> CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_GIVE_LIGHTNING_STAFF, null))
			.withTooltip("§eNBT etiketli özel silah. Yakın vuruşta sahibini korur.");
		addAction(c2, y, w, h, Items.NETHERITE_SWORD, "Işınlanma Kılıcı", "Sağ Tık: +32m Blink", 0xFFC066FF, false,
			() -> CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_GIVE_BLINK_BLADE, null))
			.withTooltip("§dBlok içine sıkıştırmaz; Portal parçacıkları ve Enderman sesiyle ışınlar.");

		addAction(c1, y + step, w, h, Items.BOW, "Patlayıcı Yay", "Sağ Tık: Bomba Ok", 0xFFFF4466, false,
			() -> CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_GIVE_EXPLOSIVE_BOW, null))
			.withTooltip("§cPatlama anında yakın mesafede sahibine tam koruma kalkanı verir.");
		addAction(c2, y + step, w, h, Items.ELYTRA, "Madenci + Elytra", "Elit Set + 64 Fişek", 0xFF00F5FF, false,
			() -> CarbonState.runAdminAction(mc, CarbonSharedConfig.ACTION_KIT_MINER_ELYTRA, "give @s minecraft:elytra 1", null))
			.withTooltip("§bKomut izni gerekmeden büyülü Netherite Kazma, Elytra, 64 Fişek ve 16 Büyülü Elma verir.");

		addAction(c1, y + step * 2, w, h, Items.IRON_BLOCK, "3 Demir Golem", "Sadık Koruma Ekibi", 0xFFE2E8F0, false,
			() -> CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_SPAWN_GOLEMS, null));
		addAction(c2, y + step * 2, w, h, Items.NAME_TAG, "5 Sadık Kurt", "Evcil Savaş Sürüsü", 0xFF00E676, false,
			() -> CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_SPAWN_WOLVES, null));

		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			c1, y + step * 3, half, h, "☠ Warden", 0xFF00E5FF, false,
			() -> CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_SPAWN_WARDEN, null)
		));
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			c1 + half + 4, y + step * 3, w - half - 4, h, "☠ Wither", 0xFFFF3355, false,
			() -> CarbonState.queueServerAction(mc, CarbonSharedConfig.ACTION_SPAWN_WITHER, null)
		));
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			c2, y + step * 3, half, h, "✖ Düşman Sil", 0xFFFF4466, false,
			() -> CarbonState.runAdminAction(mc, CarbonSharedConfig.ACTION_KILL_HOSTILES, null, null)
		).withTooltip("§cYalnızca 48m içindeki düşman canavarları temizler (evcil hayvanlar/köylüler güvende!)."));
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			c2 + half + 4, y + step * 3, w - half - 4, h, "Eşya Sil", 0xFF94A3B8, false,
			() -> CarbonState.runAdminAction(mc, CarbonSharedConfig.ACTION_KILL_ITEMS, "kill @e[type=minecraft:item,distance=..64]", null)
		));
	}

	private void saveWaypointFromInput(Minecraft mc) {
		String name = this.waypointInput != null ? this.waypointInput.getValue() : "";
		CarbonState.addNamedWaypoint(mc, name, CarbonState.getSelectedWaypointColor());
		if (this.waypointInput != null) {
			this.waypointInput.setValue("");
		}
		List<CarbonState.Waypoint> list = CarbonState.getCurrentWorldWaypoints(mc);
		CarbonState.waypointPage = Math.max(0, (list.size() - 1) / WAYPOINTS_PER_PAGE);
		this.rebuildWidgets();
	}

	private void buildWaypointsTab(Minecraft mc, int c1, int c2, int w, int y) {
		// Ust satir: Yeni Waypoint Adi EditBox + Renk Secici + Kaydet + Son Olum TP
		int colorW = 22;
		int saveW = 60;
		int deathW = 74;
		int inputW = Math.max(100, this.contentW - (colorW + saveW + deathW + 12));

		this.waypointInput = new EditBox(this.font, c1, y, inputW, 20, Component.literal("Waypoint Adı"));
		this.waypointInput.setValue("");
		this.addRenderableWidget(this.waypointInput);

		int colorX = c1 + inputW + 4;
		int selColor = CarbonState.getSelectedWaypointColor();
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			colorX, y, colorW, 20, "◈", selColor, false, () -> {
				CarbonState.cycleWaypointColor();
				String draft = this.waypointInput != null ? this.waypointInput.getValue() : "";
				this.rebuildWidgets();
				if (this.waypointInput != null) {
					this.waypointInput.setValue(draft);
				}
			}
		).withTooltip("§bIşın ve nokta rengini değiştir"));

		int saveX = colorX + colorW + 4;
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			saveX, y, saveW, 20, "+ Kaydet", 0xFF00E676, false, () -> saveWaypointFromInput(mc)
		).withTooltip("§aİsim kutusundayken §fEnter §atuşuyla da kaydedebilirsiniz."));

		int deathX = saveX + saveW + 4;
		int actualDeathW = Math.max(58, this.contentX + this.contentW - deathX);
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			deathX, y, actualDeathW, 20, CarbonState.hasDeathPos ? "☠ Ölüm TP" : "Ölüm Yok", 0xFFC066FF, !CarbonState.hasDeathPos,
			() -> CarbonState.teleportToLastDeath(mc)
		).withTooltip(CarbonState.hasDeathPos
			? "§dBoyutlar arası otomatik TP: " + CarbonState.formatDimensionBadge(CarbonState.deathDimension)
			: "§7Henüz kayıtlı ölüm noktası yok."));

		// Orta: Sayfalanmis Waypoint satirlari (sayfa basi 3)
		List<CarbonState.Waypoint> list = CarbonState.getCurrentWorldWaypoints(mc);
		int totalPages = Math.max(1, (list.size() + WAYPOINTS_PER_PAGE - 1) / WAYPOINTS_PER_PAGE);
		CarbonState.waypointPage = Math.clamp(CarbonState.waypointPage, 0, totalPages - 1);
		int startIdx = CarbonState.waypointPage * WAYPOINTS_PER_PAGE;

		for (int i = 0; i < WAYPOINTS_PER_PAGE; i++) {
			int idx = startIdx + i;
			if (idx >= list.size()) break;
			CarbonState.Waypoint wp = list.get(idx);
			int rowY = y + 28 + i * 30;
			int tpX = this.contentX + this.contentW - 72;
			int delX = this.contentX + this.contentW - 24;
			this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
				tpX, rowY + 3, 44, 20, "TP", wp.color, false,
				() -> CarbonState.teleportToWaypoint(mc, wp)
			));
			this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
				delX, rowY + 3, 22, 20, "✕", 0xFFFF4466, false, () -> {
					CarbonState.removeWaypoint(mc, idx);
					this.rebuildWidgets();
				}
			));
		}

		// Sayfa gecis satiri
		int pageY = y + 119;
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			this.contentX, pageY, 72, 18, "< Önceki", 0xFF94A3B8, CarbonState.waypointPage <= 0, () -> {
				if (CarbonState.waypointPage > 0) {
					CarbonState.waypointPage--;
					this.rebuildWidgets();
				}
			}
		));
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			this.contentX + this.contentW - 72, pageY, 72, 18, "Sonraki >", 0xFF94A3B8, CarbonState.waypointPage >= totalPages - 1, () -> {
				if (CarbonState.waypointPage < totalPages - 1) {
					CarbonState.waypointPage++;
					this.rebuildWidgets();
				}
			}
		));

		// Alt hizli TP ve Dunya kontrolleri
		int qY = y + 143;
		int qGap = 4;
		int qW = (this.contentW - qGap * 3) / 4;
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			this.contentX, qY, qW, 24, "» +15m İleri", 0xFF00F5FF, false,
			() -> teleportForward(mc, 15.0)
		));
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			this.contentX + qW + qGap, qY, qW, 24, "▲ Yüzey", 0xFF00E676, false,
			() -> CarbonState.runAdminAction(mc, CarbonSharedConfig.ACTION_TP_SURFACE, "spreadplayers ~ ~ 0 1 false @s", null)
		));
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			this.contentX + (qW + qGap) * 2, qY, qW, 24, "☀ Gündüz", 0xFFFFB800, false,
			() -> CarbonState.runAdminAction(mc, CarbonSharedConfig.ACTION_TIME_DAY, "time set day", null)
		));
		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			this.contentX + (qW + qGap) * 3, qY, this.contentW - (qW + qGap) * 3, 24, "☾ Gece", 0xFF6366F1, false,
			() -> CarbonState.runAdminAction(mc, CarbonSharedConfig.ACTION_TIME_NIGHT, "time set midnight", null)
		));
	}

	private void buildSettingsThemeTab(Minecraft mc, int c1, int c2, int w, int y, CarbonTheme theme) {
		addAction(c1, y, w, 30, Items.PAINTING, "Tema Değiştir", theme.displayName, theme.primaryArgb, false, () -> {
			CarbonTheme next = CarbonTheme.cycle();
			CarbonConfigManager.save();
			CarbonState.notifyOverlay(mc, "§bTema: §f" + next.displayName);
			this.rebuildWidgets();
		});
		addAction(c2, y, w, 30, Items.COMPASS, "HUD Düzenleyici", "Sürükle & Bırak Konum", theme.secondaryArgb, false,
			() -> mc.setScreenAndShow(new CarbonHudEditorScreen()));

		addToggle(c1, y + 34, w, 30, Items.CHEST, "Sandık Radarı", "64m Ganimet Okları", CarbonState.chestRadar, 0xFFFFB800, () -> {
			CarbonState.chestRadar = !CarbonState.chestRadar;
			CarbonConfigManager.save();
			this.rebuildWidgets();
		});
		addToggle(c2, y + 34, w, 30, Items.CREEPER_HEAD, "Canavar Radarı", "48m Tehdit Uyarı", CarbonState.mobRadar, 0xFFFF4466, () -> {
			CarbonState.mobRadar = !CarbonState.mobRadar;
			CarbonConfigManager.save();
			this.rebuildWidgets();
		});

		// 4 Ozel CyberSlider (fare tekerlegi ile ince ayar destekli)
		double flyNorm = (CarbonSharedConfig.flySpeedMultiplier - 1.0) / 4.0;
		this.addRenderableWidget(new CyberWidgets.CyberSlider(
			this.contentX, y + 69, this.contentW, 18, "Uçuş Hızı", flyNorm, theme.primaryArgb,
			v -> String.format(Locale.ROOT, "%.1fx", 1.0 + v * 4.0),
			v -> CarbonSharedConfig.flySpeedMultiplier = (float) (1.0 + v * 4.0)
		).withStep(0.1 / 4.0).withTooltip("§7Fare tekerleğiyle hassas ayar yapabilirsiniz."));

		double veinNorm = (CarbonSharedConfig.veinMinerLimit - 16.0) / 112.0;
		this.addRenderableWidget(new CyberWidgets.CyberSlider(
			this.contentX, y + 90, this.contentW, 18, "VeinMiner Limiti", veinNorm, 0xFF00E676,
			v -> (16 + (int) Math.round(v * 112.0)) + " blok",
			v -> CarbonSharedConfig.veinMinerLimit = 16 + (int) Math.round(v * 112.0)
		).withStep(4.0 / 112.0).withTooltip("§7Fare tekerleğiyle 4'er blok ayarlayın."));

		double magNorm = (CarbonSharedConfig.magnetRadius - 6.0) / 18.0;
		this.addRenderableWidget(new CyberWidgets.CyberSlider(
			this.contentX, y + 111, this.contentW, 18, "Mıknatıs Menzili", magNorm, 0xFFC066FF,
			v -> (6 + (int) Math.round(v * 18.0)) + "m",
			v -> CarbonSharedConfig.magnetRadius = 6 + (int) Math.round(v * 18.0)
		).withStep(1.0 / 18.0).withTooltip("§7Fare tekerleğiyle 1m adımlarla ayarlayın."));

		double mapNorm = (CarbonState.minimapScale - 1.0) / 2.0;
		this.addRenderableWidget(new CyberWidgets.CyberSlider(
			this.contentX, y + 132, this.contentW, 18, "Minimap Ölçeği", mapNorm, 0xFFFFB800,
			v -> (1 + (int) Math.round(v * 2.0)) + "x",
			v -> CarbonState.minimapScale = 1 + (int) Math.round(v * 2.0)
		).withStep(0.5).withTooltip("§7Fare tekerleğiyle 1x / 2x / 3x değiştirin."));

		this.addRenderableWidget(CyberWidgets.ActionCardButton.mini(
			this.contentX, y + 155, this.contentW, 21, "↺ Tüm Ayarları Varsayılana Döndür", 0xFFFFB800, false, () -> {
				CarbonState.resetAllSettingsToDefaults(mc);
				this.rebuildWidgets();
			}
		).withTooltip("§eTüm modülleri, maden filtrelerini, kaydırıcıları, temayı ve HUD konumunu sıfırlar. §aWaypointleriniz korunur!"));
	}

	private CyberWidgets.ToggleCardButton addToggle(int x, int y, int w, int h, Item item, String title, String subtitle, boolean enabled, int accentArgb, Runnable action) {
		return this.addRenderableWidget(new CyberWidgets.ToggleCardButton(
			x, y, w, h, new ItemStack(item), title, subtitle, enabled, accentArgb, action
		));
	}

	private CyberWidgets.ActionCardButton addAction(int x, int y, int w, int h, Item item, String title, String subtitle, int accentArgb, boolean muted, Runnable action) {
		return this.addRenderableWidget(new CyberWidgets.ActionCardButton(
			x, y, w, h, new ItemStack(item), title, subtitle, accentArgb, muted, action
		));
	}

	private int countActivePowers() {
		int c = 0;
		if (CarbonState.isXrayPackActive(this.minecraft)) c++;
		if (CarbonState.fullbright) c++;
		if (CarbonState.hudEnabled) c++;
		if (CarbonState.minimapEnabled) c++;
		if (CarbonState.chestEspEnabled) c++;
		if (CarbonState.oreEspEnabled) c++;
		if (CarbonState.entityGlow) c++;
		if (CarbonState.freecam) c++;
		if (CarbonState.beamsEnabled) c++;
		if (CarbonState.healthBarsEnabled) c++;
		if (CarbonState.autoToolEnabled) c++;
		if (CarbonState.chestRadar) c++;
		if (CarbonState.mobRadar) c++;
		if (CarbonSharedConfig.veinMinerEnabled) c++;
		if (CarbonSharedConfig.hammer3x3Enabled) c++;
		if (CarbonSharedConfig.noFallEnabled) c++;
		if (CarbonSharedConfig.liquidWalkEnabled) c++;
		if (CarbonSharedConfig.itemMagnetEnabled) c++;
		if (CarbonSharedConfig.autoTorchEnabled) c++;
		if (CarbonSharedConfig.autoTotemEnabled) c++;
		if (CarbonSharedConfig.autoReplantEnabled) c++;
		if (CarbonSharedConfig.scaffoldEnabled) c++;
		if (this.minecraft.player != null && this.minecraft.player.getAbilities().mayfly) c++;
		return c;
	}

	private static void teleportForward(Minecraft mc, double dist) {
		LocalPlayer p = mc.player;
		if (p == null) return;
		float yawRad = p.getYRot() * ((float) Math.PI / 180.0f);
		float pitchRad = p.getXRot() * ((float) Math.PI / 180.0f);
		double dx = -Mth.sin(yawRad) * Mth.cos(pitchRad) * dist;
		double dy = -Mth.sin(pitchRad) * dist;
		double dz = Mth.cos(yawRad) * Mth.cos(pitchRad) * dist;
		CarbonState.teleportToCoords(
			mc,
			p.getX() + dx, p.getY() + dy, p.getZ() + dz,
			CarbonState.getCurrentDimensionId(mc),
			"§b» +15 blok ileri ışınlandınız!"
		);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		CarbonTheme theme = CarbonTheme.current();
		float elapsed = Math.clamp((System.nanoTime() - this.openTimeNs) / 120_000_000.0f, 0.0f, 1.0f);
		int bgAlpha = Math.round(0x88 * elapsed);
		g.fill(0, 0, this.width, this.height, (bgAlpha << 24) | 0x04070D);

		int px = this.panelX;
		int py = this.panelY;
		int pw = this.panelW;
		int ph = this.panelH;

		// Dis neon halo ve koyu cam govde
		g.fill(px - 2, py - 2, px + pw + 2, py + ph + 2, theme.haloArgb);
		CyberWidgets.drawOutlinedBox(g, px, py, pw, ph, theme.panelBgArgb, theme.borderArgb);

		// Ust baslik cubugu
		g.fill(px + 1, py + 1, px + pw - 1, py + 26, 0xD8050910);
		g.fill(px + 1, py + 26, px + pw - 1, py + 27, theme.borderArgb);
		int midX = px + pw / 2;
		g.fill(px, py, midX, py + 2, theme.primaryArgb);
		g.fill(midX, py, px + pw, py + 2, theme.secondaryArgb);

		// Sol kenar cubugu arka plani
		g.fill(px + 1, py + 27, px + this.sidebarW, py + ph - 1, theme.sidebarBgArgb);
		g.fill(px + this.sidebarW, py + 27, px + this.sidebarW + 1, py + ph - 1, theme.borderArgb);

		// Elmas amblemi
		int ex = px + 14;
		int ey = py + 13;
		g.fill(ex - 1, ey - 5, ex + 2, ey + 6, theme.primaryArgb);
		g.fill(ex - 3, ey - 3, ex + 4, ey + 4, theme.primaryArgb);
		g.fill(ex - 5, ey - 1, ex + 6, ey + 2, theme.primaryArgb);
		g.fill(ex - 1, ey - 1, ex + 2, ey + 2, 0xFFFFFFFF);

		// Marka + v3.5.1 rozeti
		String brandTitle = "§f§lCARBON ADMIN";
		g.text(this.font, brandTitle, px + 24, py + 9, 0xFFFFFFFF, true);
		int badgeX = px + 24 + this.font.width(brandTitle) + 6;
		CyberWidgets.drawOutlinedBox(g, badgeX, py + 7, 34, 12, CyberWidgets.withAlpha(theme.primaryArgb, 0x33), theme.primaryArgb);
		g.centeredText(this.font, "v3.5.1", badgeX + 17, py + 9, theme.primaryArgb);

		// Sag ust FPS | XYZ hapi
		String statusTxt;
		if (this.minecraft.player != null) {
			BlockPos bp = this.minecraft.player.blockPosition();
			statusTxt = String.format(Locale.ROOT, "§a%d FPS §8| §b%d %d %d", this.minecraft.getFps(), bp.getX(), bp.getY(), bp.getZ());
		} else {
			statusTxt = String.format(Locale.ROOT, "§a%d FPS", this.minecraft.getFps());
		}
		int pillW = this.font.width(statusTxt) + 12;
		int pillX = px + pw - 28 - pillW;
		CyberWidgets.drawOutlinedBox(g, pillX, py + 6, pillW, 14, 0xAA0B1322, theme.borderArgb);
		g.text(this.font, statusTxt, pillX + 6, py + 9, 0xFFE2E8F0, false);

		// Sol alt ozet karti
		int cardX = px + 5;
		int cardY = py + 199;
		int cardW = this.sidebarW - 10;
		int cardH = Math.max(46, ph - 204);
		CyberWidgets.drawOutlinedBox(g, cardX, cardY, cardW, cardH, 0xCC0A1220, theme.borderArgb);
		g.fill(cardX, cardY, cardX + cardW, cardY + 2, theme.primaryArgb);
		g.text(this.font, "§fAktif Güç: §a" + countActivePowers(), cardX + 6, cardY + 7, 0xFFFFFFFF, false);
		g.fill(cardX + 5, cardY + 17, cardX + cardW - 5, cardY + 18, theme.borderArgb);
		g.text(this.font, "§b[X]§7XR §b[K]§7Snd §b[O]§7Mdn", cardX + 5, cardY + 22, 0xFF94A3B8, false);
		g.text(this.font, "§b[N]§7Map §b[V]§7Cam §b[Y]§7Ely", cardX + 5, cardY + 32, 0xFF94A3B8, false);

		// Sag bolum basligi
		int tabIdx = Math.clamp(CarbonState.activeAdminTab, 0, SECTION_TITLES.length - 1);
		g.fill(this.contentX, py + 33, this.contentX + 3, py + 43, theme.primaryArgb);
		g.text(this.font, SECTION_TITLES[tabIdx], this.contentX + 7, py + 34, 0xFFFFFFFF, true);
		g.fill(this.contentX, py + 46, this.contentX + this.contentW, py + 47, theme.borderArgb);

		// Maden & Kesif -> Yapi & Biyom Bulucu sonuc kutusu
		if (tabIdx == TAB_EXPLORER && CarbonState.explorerSubTab == 1) {
			int rY = py + 73;
			int border = CarbonSharedConfig.finderHasResult
				? CyberWidgets.withAlpha(CarbonSharedConfig.finderColor, 0xAA)
				: theme.borderArgb;
			CyberWidgets.drawOutlinedBox(g, this.contentX, rY, this.contentW, 34, 0xCC0D1626, border);
			g.fill(this.contentX + 1, rY + 1, this.contentX + 4, rY + 33, CarbonSharedConfig.finderHasResult ? CarbonSharedConfig.finderColor : 0xFF334155);
			String titleLine = CarbonSharedConfig.finderHasResult
				? ("§f✦ " + CarbonSharedConfig.finderTitle + " " + CarbonState.formatDimensionBadge(CarbonSharedConfig.finderDimension))
				: "§f🧭 Yapı & Biyom Radarı";
			g.text(this.font, titleLine, this.contentX + 10, rY + 7, 0xFFFFFFFF, true);
			g.text(this.font, CarbonSharedConfig.finderStatusText, this.contentX + 10, rY + 19, 0xFFCBD5E1, false);
		}

		// Waypoint sekmesinde liste kartlari ve sayfa sayaci cizimi
		if (tabIdx == TAB_WAYPOINTS) {
			List<CarbonState.Waypoint> list = CarbonState.getCurrentWorldWaypoints(this.minecraft);
			int totalPages = Math.max(1, (list.size() + WAYPOINTS_PER_PAGE - 1) / WAYPOINTS_PER_PAGE);
			int page = Math.clamp(CarbonState.waypointPage, 0, totalPages - 1);
			int startIdx = page * WAYPOINTS_PER_PAGE;
			int wy = py + 51;

			if (list.isEmpty()) {
				CyberWidgets.drawOutlinedBox(g, this.contentX, wy + 28, this.contentW, 84, 0x88090F1A, theme.borderArgb);
				g.centeredText(this.font, "§7Henüz kayıtlı waypoint yok.", this.contentX + this.contentW / 2, wy + 56, 0xFF94A3B8);
				g.centeredText(this.font, "§8Yukarıya isim yazıp '+ Kaydet' butonuna basın.", this.contentX + this.contentW / 2, wy + 70, 0xFF64748B);
			} else {
				for (int i = 0; i < WAYPOINTS_PER_PAGE; i++) {
					int idx = startIdx + i;
					if (idx >= list.size()) break;
					CarbonState.Waypoint wp = list.get(idx);
					int rowY = wy + 28 + i * 30;
					CyberWidgets.drawOutlinedBox(g, this.contentX, rowY, this.contentW, 26, 0xCC0D1626, CyberWidgets.withAlpha(wp.color, 0x77));
					g.fill(this.contentX + 1, rowY + 1, this.contentX + 4, rowY + 25, wp.color);
					g.text(this.font, wp.name, this.contentX + 10, rowY + 5, 0xFFFFFFFF, true);
					String dimBadge = CarbonState.formatDimensionBadge(wp.dimension);
					g.text(this.font, String.format(Locale.ROOT, "§7%.0f, %.0f, %.0f ", wp.x, wp.y, wp.z) + dimBadge, this.contentX + 10, rowY + 15, 0xFF94A3B8, false);
				}
			}
			g.centeredText(this.font, "§fSayfa " + (page + 1) + " / " + totalPages + " §8(" + list.size() + ")", this.contentX + this.contentW / 2, wy + 124, 0xFFE2E8F0);
		}

		// Sag alt ipucu seridi
		int tipY = py + ph - 24;
		if (tipY > py + 205) {
			CyberWidgets.drawOutlinedBox(g, this.contentX, tipY, this.contentW, 18, 0x990A1220, theme.borderArgb);
			String hint = switch (tabIdx) {
				case TAB_VISUAL -> "§bİpucu: §73B Işınlar Waypoint ve Ölüm noktalarında göğe uzanır.";
				case TAB_EXPLORER -> CarbonState.explorerSubTab == 0
					? ("§bSeçili Maden: §f" + CarbonOreScanner.totalDetectedBlocks + " blok (" + CarbonOreScanner.totalDetectedVeins + " damar) §8• §7[X] X-Ray & [O] 3B ortak filtre")
					: "§6İpucu: §7Bulunan yapıya '⚡ Güvenli TP' ile sıkışmadan ışınlanın veya '◈ Waypoint' ekleyin.";
				case TAB_AUTOMATION -> "§aİpucu: §7Tek blok kırmak için Shift basılı tutun. [Y] = Elytra Takas.";
				case TAB_PHYSICS -> "§dİpucu: §7Seviye X Büyü için elinize eşya alıp tıklayın.";
				case TAB_WORLDEDIT -> "§9WE: §7" + CarbonSharedConfig.getSelectionSummary() + " • Dolgu: eldeki blok.";
				case TAB_WEAPONS -> "§cİpucu: §7Özel silahlarla sağ tık yaparak gücü ateşleyin.";
				case TAB_WAYPOINTS -> "§6İpucu: §7Tüm waypointler config/carbonadmin.json içine kaydedilir.";
				default -> "§bİpucu: §7Tüm ayarlar ve temalar oyun kapansa bile kalıcıdır.";
			};
			g.text(this.font, hint, this.contentX + 6, tipY + 5, 0xFF9EB0C7, false);
		}
	}
}
