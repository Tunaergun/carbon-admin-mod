package com.carbon.admin.client;

public enum CarbonTheme {
	CYBER_CYAN(
		"Siber Camgöbeği",
		0xFF00F5FF,
		0xFFC066FF,
		0xF2080D16,
		0xC8050911,
		0xFF1D2D44,
		0x3300F5FF
	),
	EMERALD_MATRIX(
		"Zümrüt Matrix",
		0xFF00E676,
		0xFF00BFA5,
		0xF206120D,
		0xC8040D09,
		0xFF1A3A2C,
		0x3300E676
	),
	CRIMSON_BLOOD(
		"Kan Kırmızısı",
		0xFFFF3355,
		0xFFFF7744,
		0xF216080D,
		0xC80F0508,
		0xFF441D28,
		0x33FF3355
	),
	GOLD_LUXURY(
		"Altın Lüks",
		0xFFFFB800,
		0xFFFFE066,
		0xF2141008,
		0xC80E0B05,
		0xFF443618,
		0x33FFB800
	),
	MINIMAL_DARK(
		"Minimal Siyah",
		0xFFE2E8F0,
		0xFF64748B,
		0xF2090B0E,
		0xC8060709,
		0xFF282E38,
		0x22FFFFFF
	);

	public final String displayName;
	public final int primaryArgb;
	public final int secondaryArgb;
	public final int panelBgArgb;
	public final int sidebarBgArgb;
	public final int borderArgb;
	public final int haloArgb;

	CarbonTheme(
		String displayName,
		int primaryArgb,
		int secondaryArgb,
		int panelBgArgb,
		int sidebarBgArgb,
		int borderArgb,
		int haloArgb
	) {
		this.displayName = displayName;
		this.primaryArgb = primaryArgb;
		this.secondaryArgb = secondaryArgb;
		this.panelBgArgb = panelBgArgb;
		this.sidebarBgArgb = sidebarBgArgb;
		this.borderArgb = borderArgb;
		this.haloArgb = haloArgb;
	}

	public static CarbonTheme current() {
		CarbonTheme[] vals = values();
		int idx = Math.floorMod(CarbonState.themeIndex, vals.length);
		return vals[idx];
	}

	public static CarbonTheme cycle() {
		CarbonState.themeIndex = (CarbonState.themeIndex + 1) % values().length;
		return current();
	}
}
