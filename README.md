# Carbon Admin & Radar Mod v3.5.1

![Minecraft](https://img.shields.io/badge/Minecraft-26.4-22c55e?style=flat-square&logo=minecraft)
![Fabric Loader](https://img.shields.io/badge/Fabric%20Loader-0.20.1+-dbeafe?style=flat-square)
![Fabric API](https://img.shields.io/badge/Fabric%20API-0.169.4+26.4%20(Dahil)-0ea5e9?style=flat-square)
![Java](https://img.shields.io/badge/Java-25-f97316?style=flat-square&logo=openjdk)
![License](https://img.shields.io/badge/License-MIT-a855f7?style=flat-square)
![AI-Assisted](https://img.shields.io/badge/Development-AI--Assisted%20Engineering-00f5ff?style=flat-square)

## 📥 Tek Tıkla Doğrudan İndir (Hazır `.jar` Dosyaları)

> **Python kurmanıza veya herhangi bir `.py` dosyası çalıştırmanıza gerek yoktur!**  
> Aşağıdaki iki `.jar` dosyasını indirip doğrudan `%appdata%\.minecraft\mods` klasörüne atmanız yeterlidir *(aynı dosyalar bu reponun ana sayfasında da doğrudan yer alır)*:

[![Carbon Admin Mod İndir](https://img.shields.io/badge/⬇%20Carbon%20Admin%20Mod%20v3.5.1%20(.jar)-180%20KB-00b894?style=for-the-badge)](https://github.com/Tunaergun/carbon-admin-mod/releases/download/v3.5.1/carbon-admin-mod-3.5.1+26.4.jar)
[![Fabric API İndir](https://img.shields.io/badge/⬇%20Fabric%20API%200.169.4+26.4%20(.jar)-1.8%20MB-0984e3?style=for-the-badge)](https://github.com/Tunaergun/carbon-admin-mod/releases/download/v3.5.1/fabric-api-0.169.4+26.4.jar)

---

**Minecraft Java Edition 26.4 (Fabric)** için geliştirilmiş; **8 sekmeli siber tasarımlı Admin Dashboard (`M`)**, **kaynak paketsiz `Y=-64` tam derinlikli 3B Maden X-Ray (`O`)**, **`[X]` X-Ray & `[O]` 3B ortak canlı maden filtresi**, **3B Sandık & Spawner tel-kafes ESP (`K`)**, **kuzey-hizalı canlı Minimap (`N`)**, **yapı & biyom bulucu**, **komut izni gerektirmeyen doğrudan sunucu motoru**, **WorldEdit araçları** ve **boyutlar arası Waypoint** sistemini tek çatıda toplayan açık kaynaklı bir moddur.

> **Eşlik Eden Kaynak Paketi:** Gerçek blok şeffaflığı sağlayan X-Ray kaynak paketini ayrı repoda bulabilirsiniz:  
> **[Tunaergun/carbon-xray-ultimate](https://github.com/Tunaergun/carbon-xray-ultimate)**  
> Carbon Admin Mod içindeki **`[X]`** tuşu ve **`Maden & Keşif → X-Ray & 3B Maden Filtresi`** anahtarları, bu kaynak paketiyle doğrudan entegre çalışır; kapattığınız madenler gerçek X-Ray'de de anında gizlenir!

---

## Hızlı Kurulum (Tek Adımda)

Hem **Carbon Admin & Radar Mod (`v3.5.1`)** hem de gerekli olan **Fabric API (`0.169.4+26.4`)** doğrudan bu reponun **ana dizininde** ve [Releases](https://github.com/Tunaergun/carbon-admin-mod/releases/tag/v3.5.1) sayfasında hazır olarak yer almaktadır. *(Geliştirici betikleri `scripts/` klasöründedir; kurulum için gerekli değildir.)*

1. Açık olan Minecraft'ı kapatın.
2. Klavyeden **`Win + R`** tuşlarına basıp **`%appdata%\.minecraft\mods`** klasörünü açın.
3. Daha önce kurulu eski bir `carbon-admin-mod-*.jar` varsa silin.
4. Aşağıdaki **iki JAR dosyasını** `%appdata%\.minecraft\mods` klasörüne kopyalayın:
   - `carbon-admin-mod-3.5.1+26.4.jar` *(Carbon Admin & Radar Mod)*
   - `fabric-api-0.169.4+26.4.jar` *(Resmi Fabric API — Apache-2.0)*
5. Başlatıcınızdan (TLauncher / Modrinth / Prism / Resmi Launcher) **`Fabric 26.4`** profilini başlatın.

Tüm ayarlarınız, renk temanız, sürükle-bırak HUD/Minimap yerleşiminiz ve dünya bazlı Waypointleriniz otomatik olarak `.minecraft\config\carbonadmin.json` dosyasında saklanır.

---

## Kısayol Tuşları Özeti

Detaylı kullanım, sürüm geçmişi (`v3.1` → `v3.5.1`) ve ayar notları için **[KURULUM_VE_TUSLAR.md](./KURULUM_VE_TUSLAR.md)** dosyasına göz atın.

| Tuş | İşlev |
| :---: | :--- |
| **`M`** | 8 sekmeli Carbon Admin Dashboard'u aç / kapat *(`1–8` ile hızlı sekme geçişi)* |
| **`X`** | Tek tuş X-Ray aç / kapat *(Fullbright hafızalı & yeraltı sandıkları `smartCull` düzeltmeli)* |
| **`O`** | Kaynak paketsiz `Y=-64` 3B Maden X-Ray (Ore ESP) aç / kapat |
| **`K`** | 3B Sandık, Fıçı, Shulker, Vault, Spawner & Vagon Sandığı X-Ray (ESP) |
| **`B`** | Tek tuş Fullbright (Tam Aydınlık) aç / kapat |
| **`H`** | Sol üst canlı HUD & Radar panelini gizle / göster |
| **`N`** | Sağ üst canlı Minimap (`69×69` önbellekli) aç / kapat |
| **`V`** | Freecam (hayalet kamera — hasar alınca güvenlik için otomatik kapanır) |
| **`C`** *(Basılı)* | Yumuşak geçişli Dürbün Zoom *(fare tekerleği ile `1.5x–25x`)* |
| **`Y`** | Hızlı Göğüslük ↔ Elytra takas |

---

## 8 Sekmeli Siber Dashboard Özellikleri

| # | Sekme | Öne Çıkan Özellikler |
| :-: | :--- | :--- |
| **1** | **Görsel & 3B** | `[X]` X-Ray, `[B]` Fullbright, `[K]` 3B Sandık/Spawner tel-kafes ESP (çift sandıklarda tek etiket), Entity Glow (vagon/tekne sandıkları dahil), `[V]` Freecam, `[C]` Zoom, 3B Waypoint Işık Sütunları (Beacons) ve hedef odaklı 3B Can Barları / Hasar Sayıları. |
| **2** | **Maden & Keşif** | **Alt Mod 1 (`[O]` X-Ray & 3B Maden Filtresi):** `Y=-64` katman kayasına kadar tam derinlik taraması, 3B BFS bağlantılı damar birleştirme (`◆ Elmas ×N`), **8 ortak maden filtresi** (`[X]` ve `[O]` birlikte filtreler), `✓ Tümü` ve `↺ Varsayılan` butonları. **Alt Mod 2 (Yapı & Biyom Bulucu):** 12 yapı/nadir biyom tarama, `"Sonraki Yapıyı Bul"` (`#2`, `#3`...), `⚡ Güvenli TP` (`Undo` destekli güvenlik platformu + 10sn kalkan), `◈ Waypoint` ve Minimap hedef yıldızı. |
| **3** | **Maden & Oto** | Son 2 dayanıklılıkta alet kırılma korumalı **VeinMiner** (taş ↔ deepslate karışık damar destekli) & Ağaç Devirme, **3×3 Tünel Kazıcı**, Eşya Mıknatısı (`6–24m`), Akıllı Alet (Auto-Tool), Otomatik Meşale, Otomatik Totem, **Nether Wart destekli gerçek tohum tüketen Auto-Replant** ve `[Y]` Zırh ↔ Elytra takası. |
| **4** | **Fizik & Güç** | **Komut izni gerektirmeyen doğrudan sunucu motoru** (*"Komutlara İzin Ver: KAPALI"* tek oyunculu dünyalarda bile çalışır): Uçuş (`Fly`, `1.0x–5.0x`), No-Fall, Liquid Walk, Yaratıcı/Survival/İzleyici modları, **Eşyaya Özel Akıllı Seviye X Süper Büyücü & Tamir**, Can/Açlık doldur, Tanrı Gücü ve Efekt sıfırla. |
| **5** | **WorldEdit** | Dünyada **canlı 3B neon `Pos1–Pos2` seçim kutusu**, Alan Doldur / Boşalt / Duvar Ör, **8 adımlı Geri Al (`Undo`)**, yatay düzlem kilitli akıllı Köprü (`Scaffold`), tek tık yapılar: Cam Kubbe (`r=8`), Lv.30 Büyü Odası, 7×5×7 Hazır Üs ve `Y=-54` Işıklı Maden Merdiveni. |
| **6** | **Silah & Boss** | NBT (`custom_data`) etiketli **Yıldırım Asası**, sıkışmasız güvenli iniş + Portal FX'li **Işınlanma Kılıcı**, sahip koruma kalkanlı **Patlayıcı Yay**, Madenci + Elytra Paketi, 3 Koruma Demir Golemi, 5 Sadık Kurt, Warden/Wither Boss çağırma ve Düşman/Eşya temizleme. |
| **7** | **Waypoints** | Dünya bazlı sınırsız, JSON'a kalıcı kayıtlı ve **`[Dünya]` / `[Nether]` / `[End]` boyutlar arası ışınlanma** destekli Waypointler; `Enter` ile hızlı kayıt, renk seçici (`◈`), `☠ Son Ölüm TP`, `+15m İleri`, `▲ Yüzey`, `☀ Gündüz` ve `☾ Gece`. |
| **8** | **Ayar & Tema** | **5 renk teması** (*Siber Camgöbeği, Zümrüt Matrix, Kan Kırmızısı, Altın Lüks, Minimal Siyah*), **8px mıknatıslı canlı WYSIWYG sürükle-bırak HUD & Minimap Düzenleyici** (ok tuşlarıyla ince ayar), kaydırıcılarda fare tekerleği (`Scroll`) desteği ve **`↺ Tüm Ayarları Varsayılana Döndür`** (Waypointleri korur). |

---

## Yapay Zeka Destekli Geliştirme (AI-Assisted Engineering)

Bu proje, **açık ve şeffaf bir şekilde yapay zeka destekli yazılım mühendisliği (AI-assisted engineering)** süreciyle geliştirilmiştir. Fikir aşamasından `v1.0` → `v3.5.1` sürümlerine kadar mimari tasarım, Minecraft 26.4 kaynak kod/API uyarlaması, Mixin enjeksiyonları, 3B projeksiyon matematiği, hata ayıklama ve dokümantasyon adımları **insan yönlendirmesi + yapay zeka iş birliğiyle** iteratif olarak üretilmiş ve gerçek oyun içi testlerle doğrulanmıştır.

Öne çıkan teknik mühendislik çözümleri:

- **Karartılmamış (Unobfuscated) Minecraft 26.4 / Java 25 API Adaptasyonu:** Eski sürümlerden farklılaşan `Identifier`, `GuiGraphicsExtractor`, `mc.gui.screen()`, `mc.levelExtractor.allChanged()`, `EntityTypes` ve `Optional` tabanlı `CompoundTag` API'leri doğrudan Java 25 / Fabric Loom `1.20` ile uyumlu hale getirildi.
- **6 Özel Fabric Client Mixin Mimarisi:**
  - `LightmapFullbrightMixin` — Fullbright ve X-Ray ışık haritası yönetimi.
  - `EntityGlowMixin` — Yaratıklar ile sandıklı vagon/tekne (`ContainerEntity`) vurgulaması.
  - `CameraZoomFreecamMixin` — Dürbün zoom, Freecam kamera kontrolü ve X-Ray/Freecam açıkken **`smartCull = false`** yaparak kapalı yeraltı sandıklarının görünür kalmasını sağlayan occlusion düzeltmesi.
  - `MouseHandlerZoomFreecamMixin` & `KeyboardInputFreecamMixin` — Yakınlaştırmaya göre hassasiyet ölçekleme ve Freecam hareket izolasyonu.
  - `XrayOreFilterMixin` — `ModelBlockRenderer#tesselateBlock` kancasıyla **`[X]` kaynak paketindeki istenmeyen madenleri anında gizleyen canlı filtreleme motoru**.
- **3B Projeksiyon & Hızlı Tarama Motorları:**
  - `CarbonWorldOverlay3D` — 4B homojen near-plane kırpma (clipping), GPU döndürülmüş alt-piksel tel-kafes dörtgenleri, 0 ms kırılan blok kontrolü ve 2B üst üste binmeyen (anti-overlap) mesafe etiketleme.
  - `CarbonOreScanner` — `LevelChunkSection#maybeHas` palet ön kontrolüyle `Y=-64` katman kayasına kadar tam derinlikli hızlı tarama ve tam 3B BFS damar birleştirme.
  - `CarbonMinimapRenderer` — Kamera yönü değişirken **sıfır dünya okuması** yapan kuzey-hizalı `69×69` arazi önbelleği.
- **Doğrudan Sunucu Motoru:** Tek oyunculu dünyalarda *"Komutlara İzin Ver: KAPALI"* olsa bile oyun modu, ışınlanma, uçuş, temizlik ve dünya saati işlemlerini doğrudan entegre sunucu Java API'leri üzerinden çalıştırır.

---

## Proje Mimarisi

```text
carbon-admin-mod/
├── carbon-admin-mod-3.5.1+26.4.jar        # Derlenmiş mod (kuruluma hazır)
├── fabric-api-0.169.4+26.4.jar            # Gerekli resmi Fabric API (Apache-2.0)
├── mod-project/
│   ├── build.gradle
│   ├── gradle.properties                  # MC 26.4, Fabric Loader 0.20.1, Java 25
│   └── src/
│       ├── main/java/com/carbon/admin/
│       │   ├── CarbonAdminMod.java
│       │   ├── CarbonBuilder.java
│       │   ├── CarbonSandboxWeapons.java
│       │   ├── CarbonSharedConfig.java
│       │   └── CarbonStructureFinder.java
│       ├── main/resources/
│       │   ├── fabric.mod.json
│       │   └── assets/carbonadmin/icon.png
│       └── client/java/com/carbon/admin/client/
│           ├── CarbonAdminClient.java
│           ├── CarbonAdminScreen.java
│           ├── CarbonConfigManager.java
│           ├── CarbonHudEditorScreen.java
│           ├── CarbonHudOverlay.java
│           ├── CarbonMinimapRenderer.java
│           ├── CarbonOreScanner.java
│           ├── CarbonState.java
│           ├── CarbonTheme.java
│           ├── CarbonWorldOverlay3D.java
│           ├── CyberWidgets.java
│           └── mixin/
│               ├── CameraZoomFreecamMixin.java
│               ├── EntityGlowMixin.java
│               ├── KeyboardInputFreecamMixin.java
│               ├── LightmapFullbrightMixin.java
│               ├── MouseHandlerZoomFreecamMixin.java
│               └── XrayOreFilterMixin.java
├── scripts/                               # Yalnızca geliştiriciler için yardımcı betikler
│   ├── compile_mod.py                     # Yerel offline derleme ve JAR doğrulama betiği
│   ├── generate_mod_icon.py
│   └── generated_icon.png
├── KURULUM_VE_TUSLAR.md                   # Detaylı Türkçe kurulum, tuşlar ve sürüm notları
├── LICENSE                                # MIT (Fabric API için Apache-2.0 bildirimi dahil)
└── README.md
```

---

## Kaynaktan Derleme (Java 25)

Sisteminizde **JDK 25** kuruluysa standart Gradle ile derleyebilirsiniz:

```powershell
cd mod-project
./gradlew build
```

Çıktı JAR dosyası `mod-project/build/libs/` dizininde üretilir.

---

## Kullanım Notu & Lisans

- **Kullanım Notu:** Bu mod yalnızca **tek oyunculu (Singleplayer)** dünyalarınız veya kullanımına açıkça izin veren kendi sunucularınız için geliştirilmiştir.
- **Lisans:** Carbon Admin & Radar Mod kaynak kodları **[MIT Lisansı](./LICENSE)** ile açık kaynaklıdır. `fabric-api-0.169.4+26.4.jar` dosyası [FabricMC](https://github.com/FabricMC/fabric) tarafından **Apache License 2.0** altında yayınlanan değiştirilmemiş resmi Fabric API paketidir.
