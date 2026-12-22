# Carbon Admin & Radar Mod v3.5.1 (`Minecraft 26.4` - Fabric)

**Minecraft Java Edition 26.4** için **`[X]` X-Ray & `[O]` 3B Ortak Maden Filtresi**, **tek tık `↺ Varsayılana Döndür` & `✓ Tümü` butonları**, **`Y=-64` katman kayasına kadar tam derinlik taraması** ve tüm v3.4 doğrudan sunucu motoru iyileştirmelerini içeren **v3.5.1** sürümü!

---

## Kurulum ve Güncelleme

> **Çok Önemli:** `.minecraft\mods` klasöründe eski `carbon-admin-mod-1.0.0` .. `3.5.0` varsa **silin**; sadece **`carbon-admin-mod-3.5.1+26.4.jar`** ve **`fabric-api-0.169.4+26.4.jar`** bulunsun.

1. Açık olan Minecraft'ı kapatın.
2. `%appdata%\.minecraft\mods` klasöründeki eski `carbon-admin-mod-*.jar` dosyasını silin.
3. Bu repodaki ana dizinde (veya [Releases](https://github.com/Tunaergun/carbon-admin-mod/releases/tag/v3.5.1) sayfasında) yer alan **`carbon-admin-mod-3.5.1+26.4.jar`** ve **`fabric-api-0.169.4+26.4.jar`** dosyalarını `%appdata%\.minecraft\mods` klasörüne kopyalayın. *(Python kurmanıza gerek yoktur.)*
4. **TLauncher** üzerinden **`Fabric 26.4`** ile oyunu başlatın.

Ayarlarınız, temanız, panel konumlarınız ve dünya bazlı sınırsız waypointleriniz otomatik olarak `.minecraft\config\carbonadmin.json` dosyasına kaydedilir.

---

## Oyun İçi Kısayol Tuşları

*(Tüm tuşlar **Ayarlar -> Kontroller -> Tuş Atamaları -> Carbon Admin & Radar** altından değiştirilebilir.)*

| Tuş | İşlev |
| :---: | :--- |
| **`M`** | **8 Sekmeli Carbon Admin v3.5.1 Dashboard'u Aç / Kapat** *(`1–8` tuşlarıyla hızlı sekme geçişi)* |
| **`X`** | **Tek Tuş X-Ray Aç / Kapat** *(Fullbright destekli & yeraltı sandıkları görünür)* |
| **`O`** | **Kaynak Paketsiz 3B Maden X-Ray (Ore ESP) Aç / Kapat** *(Filtreli neon küpler)* |
| **`K`** | **3B Sandık & Spawner X-Ray (ESP) Aç / Kapat** *(Duvar arkası neon kutular)* |
| **`B`** | **Tek Tuş Fullbright (Tam Aydınlık) Aç / Kapat** |
| **`H`** | **Sol Üst Canlı HUD & Radar Panelini Gizle / Göster** |
| **`N`** | **Sağ Üst Canlı Minimap (Harita) Aç / Kapat** |
| **`V`** | **Freecam (Hayalet Kamera) Aç / Kapat** *(`WASD` + `Space`/`Shift`, tekerlek hız)* |
| **`C`** *(Basılı Tut)* | **Dürbün Zoom** *(Fare tekerleği `1.5x` – `25x`)* |
| **`Y`** | **Hızlı Göğüslük ↔ Elytra Takas** |

---

## v3.5.1 Yeniliği (`↺ Varsayılana Döndür` Butonları)

- **Maden Filtresi Sıfırlama & Tümü:** `Maden & Keşif → X-Ray & 3B Maden Filtresi` sağ üst başlığında **`✓ Tümü`** (tüm madenleri açar) ve **`↺ Varsayılan`** (yalnızca *Elmas, Antik Kalıntı, Zümrüt, Kristal & Portal* + `32m` menzil ayarına döndürür) butonları eklendi.
- **Genel Ayarları Sıfırlama:** `Ayar & Tema` sekmesinde tam genişlik **`↺ Tüm Ayarları Varsayılana Döndür`** butonu ve diğer sekmelerin sağ üstünde hızlı **`↺ Varsayılan`** butonu eklendi. *(Kayıtlı Waypointleriniz ve son ölüm noktanız korunur.)*

---

## v3.5 Düzeltmesi (Birleşik X-Ray & Tam Derinlik Maden Filtresi)

- **Gerçek `[X]` X-Ray Maden Filtreleme:** `Maden & Keşif → X-Ray & 3B Maden Filtresi` altındaki 8 anahtar artık **hem `[X]` X-Ray kaynak paketindeki blokları** (kapatılan madenler gerçek X-Ray'de de gizlenir ve anında yenilenir!) **hem de `[O]` 3B neon kutularını** ortak filtreler.
- **`Y=-64` Tam Derinlik Taraması:** Yüzeyde (`Y=64..80`) dururken bile yatay `16m–64m` yarıçap içindeki tüm derinlik (`Y=-64` katman kayasına kadar) taranır; yerin dibindeki Elmas damarları artık kaçmaz.

---

## v3.4 Yenilikleri (5 Kalite, Hız & Cila Paketi)

- **1) Komut İzni Gerektirmeyen Sunucu Motoru:** Waypoint/Ölüm TP, Uçuş (`Fly`), Yaratıcı/Survival/İzleyici, Can/Açlık, Tanrı Gücü, Efekt Sıfırla, Madenci+Elytra Paketi, Düşman/Eşya Sil, Yüzey TP ve Gündüz/Gece artık doğrudan sunucu Java kodunda çalışır (*"Komutlara İzin Ver: KAPALI"* olan dünyalarda bile %100 aktif!).
- **2) 0 ms 3B Çizimler & WorldEdit Kutusu:** Kırılan maden/sandık aynı karede silinir; **tam BFS damar birleştirme** ile L/çapraz damarlar tek etikette toplanır; etiketler üst üste binmeden hizalanır ve uzaktakiler yumuşakça saydamlaşır; **`Pos1–Pos2` seçimi dünyada 3B neon kutu** olarak çizilir.
- **3) Yapı Bulucu & Minimap İşaretçisi:** Aynı hedefe tekrar tıklayınca **bir sonraki farklı yapıyı (`#2`, `#3`...)** bulur; kademeli hızlı tarama yapar; `⚡ Güvenli TP` platformları **WorldEdit `Undo`** ile geri alınabilir; bulunan yapı Minimap'te **beyaz merkezli yıldız** olarak görünür.
- **4) Akıllı HUD, Canlı Düzenleyici & Eşyaya Özel Büyü:** 4'ten fazla aktif rozet otomatik 2. satıra sarılır. HUD Düzenleyici **canlı gerçek panelleri**, **8px mıknatıslı kenar/merkez hizalamasını** ve **ok tuşlarıyla ince ayarı** destekler. **Akıllı Seviye X Büyücü** eşyayı tamir edip türüne göre (*Kazma, Kılıç, Balta, Yay, Arbalet, Üçlü Mızrak, Gürz, Zırh, Olta*) en doğru büyüleri basar.
- **5) Menü Kontrolleri:** Yazı yazmıyorken **`M`** menüyü kapatır, **`1–8`** sekmeleri değiştirir ve kaydırıcılar üzerinde **fare tekerleğiyle (`Scroll`)** ince ayar yapılır.

---

## v3.3 Yenilikleri (`Maden & Keşif` Sekmesi)

- **1) Kaynak Paketsiz 3B Maden X-Ray (`[O]`) & Filtre:**
  - Normal dünya görüntüsünü hiç bozmadan duvar arkasındaki **Elmas, Antik Kalıntı (Netherite), Zümrüt, Ametist/End Portal, Altın, Demir, Lapis/Kızıltaş ve Bakır/Kömür** bloklarını **3B neon küp + damar sayacı (`×N`)** olarak çizer.
  - Bölüm palet ön kontrolü (`maybeHas`) sayesinde yüksek FPS; `16m–48m` canlı menzil kaydırıcısı ve 8 ayrı filtre anahtarı (`carbonadmin.json` kalıcı).
- **2) Yapı & Biyom Bulucu + Güvenli TP & Waypoint:**
  - Tek tıkla **Köy, Antik Şehir, Deneme Odaları, End Kalesi, Gömülü Hazine, Orman Konağı, Nether Kalesi, Bastion Kalıntısı, End Şehri, Kiraz Korusu, Mantar Adası ve Gür Mağara** konumlarını boyutlar arası tarar.
  - **`⚡ Güvenli TP`:** Sıkışma/boşluğa düşme önleyici güvenli iniş + 10sn hasar/ateş kalkanıyla ışınlar.
  - **`◈ Waypoint`:** Bulunan noktayı otomatik 3B Işık Sütunu & Minimap Waypoint'i olarak kaydeder.

---

## v3.2 Yenilikleri (3B Sandık X-Ray & Occlusion Fix)

- **3B Sandık & Spawner X-Ray (`[K]`):** Sandık, Tuzaklı Sandık, Fıçı, Ender Sandık, Shulker, Hazine Kasası, Spawner, Trial Spawner ve Sandıklı Vagon/Tekne'ler duvar arkasından **3B neon tel-kafes kutu + mesafe etiketi** olarak ekranda çizilir (çift sandıklarda tek temiz etiket!).
- **Yeraltı Gizleme (SmartCull) Düzeltmesi:** `X-Ray` (`[X]`) veya `Freecam` (`[V]`) açıkken Minecraft'ın kapalı yeraltı odalarını gizleyen `smartCull` optimizasyonu otomatik devre dışı bırakılır; böylece gerçek sandık ve spawner modelleri de duvar arkasından kaybolmaz.
- **Vagon & Tekne Sandıkları:** Madenlerdeki sandıklı vagon ve tekneler de `Entity Glow`, HUD Ganimet Radarı ve Minimap'e eklendi.

---

## v3.1 Yenilikleri & İyileştirmeleri

- **Performans:** Minimap artık kuzey-hizalı `69×69` dünya önbelleğini yalnızca hareket/ölçek değişince tarar (fare çevirirken **0 dünya erişimi**); X-Ray paket durumu önbelleğe alınır.
- **Maden & Otomasyon Güvenliği:** VeinMiner ve 3×3 Tünel **son 2 dayanıklılıkta alet kırılma koruması** içerir; `taş ↔ deepslate` karışık maden damarlarını tek seferde kazar; Oto Ekme **Nether Wart** dahil 1 gerçek tohum tüketerek ekim yapar; Oto Köprü (Scaffold) yatay düzlem kilidi ve sağlam blok önceliği kullanır.
- **Boyutlar Arası TP & Silah Güvenliği:** Waypoint ve Son Ölüm noktası (`[Dünya]`, `[Nether]`, `[End]`) **boyutlar arası ışınlanmayı** destekler ve `carbonadmin.json` içine kalıcı kaydedilir. Özel silahlar NBT (`custom_data`) etiketlidir, Işınlanma Kılıcı **sıkışmasız güvenli iniş + Portal sesi/efekti** yapar, Yıldırım/Patlayıcı Yay yakın mesafede sahibine kısa süreli koruma kalkanı verir.
- **Kamera, Zoom & 3B Görünüm:** Dürbün Zoom (`C`) yumuşak geçişlidir ve yüksek yakınlaştırmada fare hassasiyetini otomatik düşürür. Freecam hasar alınca güvenlik için otomatik kapanır. X-Ray kapatılınca önceki Fullbright durumu korunur. 3B Can Barları nişan alınan hedefi öne çıkarır.
- **Dashboard UX:** Menü açıkken `Undo`, `Pos1/Pos2`, `X-Ray` ve ölüm durumu canlı güncellenir; butonlarda açıklayıcı Türkçe ipuçları (tooltip) vardır; Waypoint sekmesinde **`Enter` ile hızlı kayıt**, **renk seçici (`◈`)** ve **boyut etiketi** bulunur.

---

## Dashboard Sekmeleri

1. **`Görsel & 3B` Sekmesi:** X-Ray, Fullbright, Canlı HUD, Canlı Minimap, Entity Glow (ESP), Freecam, **3B Waypoint Işık Sütunları (Beacons)** ve **3B Canavar Can Barları & Hasar Sayıları**.
2. **`Maden & Oto` Sekmesi:** VeinMiner & Ağaç (`16–128` blok ayarlanabilir), 3x3 Tünel Kazıcı, **Eşya Mıknatısı (`6–24m`)**, **Akıllı Alet (Auto-Tool)**, **Otomatik Meşale**, **Otomatik Totem**, **Otomatik Yeniden Ekme (Auto-Replant)** ve **Zırh ↔ Elytra Takas (`Y`)**.
3. **`Fizik & Güç` Sekmesi:** No-Fall, Liquid Walk, Fly (hızı ayarlanabilir), Yaratıcı/Survival/İzleyici modları, **Seviye X Süper Büyücü**, Can & Açlık Doldur, Tanrı Gücü ve Efekt Sıfırla.
4. **`WorldEdit` Sekmesi:** `Pos1` / `Pos2` seçimi, **Alan Doldur / Boşalt / Duvar Ör**, **Geri Al (`Undo` — 8 adıma kadar)**, **Otomatik Köprü (`Scaffold`)**, **Cam Kubbe (`r=8`)**, **Lv.30 Büyü Odası (15 kitaplık)**, **7x5x7 Hazır Üs** ve **Y=-54 Işıklı Maden Merdiveni**.
5. **`Silah & Boss` Sekmesi:**
   - **⚡ Yıldırım Asası:** Sağ tıkla 80m uzaklığa şimşek çaktırır.
   - **🌀 Işınlanma Kılıcı:** Sağ tıkla baktığınız yöne `+32m` ışınlar.
   - **💥 Patlayıcı Yay:** Sağ tıkla çarptığı yerde patlayan bomba ok fırlatır.
   - **Madenci + Elytra Paketi**, **3 Koruma Demir Golemi**, **5 Sadık Kurt**, **Warden / Wither Boss Çağır**, Düşman Sil & Eşya Sil.
6. **`Waypoints` Sekmesi:** Dünya bazlı **sınırsız özel isimli waypoint** (`EditBox` + sayfalı liste + `TP` / `✕`), `☠ Son Ölüm TP`, `+15m İleri`, `▲ Yüzey`, `☀ Gündüz` ve `☾ Gece`.
7. **`Ayar & Tema` Sekmesi:** **5 Renk Teması** (*Siber Camgöbeği, Zümrüt Matrix, Kan Kırmızısı, Altın Lüks, Minimal Siyah*), **Sürükle-Bırak HUD & Minimap Düzenleyici**, Sandık/Canavar Radarı anahtarları ve **4 Canlı Kaydırıcı** (*Uçuş Hızı `1.0x–5.0x`, VeinMiner Limiti `16–128`, Mıknatıs Menzili `6–24m`, Minimap Ölçeği `1x–3x`*).
