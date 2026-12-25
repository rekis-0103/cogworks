# Cogworks — Create Mod untuk Minecraft Vanilla (PaperMC Plugin + Resource Pack)

**Cogworks** mereplikasi mekanik kinetik **Create Mod** sebagai plugin server **PaperMC 26.4.1** + **Vanilla Resource Pack**, sehingga pemain **tidak perlu memasang mod apa pun** di sisi client.

## Fitur Phase 0 & Phase 1 (Tersedia Sekarang)
- **Zero Client Mod & Auto Resource Pack**: Embedded HTTP server bawaan (`port 8089`) secara otomatis mengirimkan `cogworks-pack.zip` (model 3D & tekstur pixel-art orisinal, format pack `104`) saat pemain join server.
- **Kinetic Network Engine**:
  - Propagasi **RPM** & arah putar melalui **Shaft**, **Cogwheel**, **Large Cogwheel** (rasio 2:1 & ganti sumbu 90°), **Gearbox**, dan **Vertical Gearbox**.
  - Kontrol Redstone: **Clutch** (memutus rotasi saat diberi sinyal Redstone) & **Gearshift** (membalik arah rotasi saat diberi sinyal Redstone).
  - Generator: **Hand Crank** (putar manual 32 RPM / 256 SU), **Water Wheel** (8 RPM / 256 SU saat tersentuh air), **Large Water Wheel** (4 RPM / 512 SU), dan **Creative Motor** (RPM bisa diatur dengan Wrench).
  - Mesin Konsumen: **Millstone** (beban `4 SU/RPM`, klik kanan dengan Wheat, Cobblestone, Gravel, Bone, Blaze Rod, Sugar Cane, atau Wool saat berputar!).
  - **Overstress & Speed Conflict**: Jaringan otomatis berhenti + partikel asap jika Stress Used > Stress Capacity atau jika ada konflik arah gir dalam loop.
- **Visual Halus**: Animasi putar real-time menggunakan Vanilla `ItemDisplay` quaternion interpolation.
- **Tools & HUD**:
  - **Wrench**: Klik kanan untuk memutar sumbu blok (atau ganti RPM Creative Motor); `Shift + Klik kanan` untuk bongkar instan ke inventori.
  - **Engineer's Goggles**: Pakai di slot helm (atau pegang Wrench) dan tatap blok Cogworks untuk melihat **RPM, arah putar, dan Stress (SU)** secara real-time di ActionBar.

## Cara Menjalankan Test Server Lokal (`test-server/`)

1. Pastikan **Java 25** terinstall (`java -version`).
2. Jalankan perintah berikut dari folder `c:\proj\cogworks`:
   ```powershell
   .\scripts\run-test-server.ps1
   ```
   Script ini otomatis:
   - Mengunduh **PaperMC 26.4.1** ke `test-server/paper.jar` (jika belum ada)
   - Mem-build plugin & resource pack (`./gradlew deployTestServer`)
   - Menyalakan server lokal di `localhost:25565`
3. Buka **Minecraft Java Edition 26.4.1** (Vanilla), masuk ke **Multiplayer → Direct Connection → `localhost`**.
4. Terima prompt **Resource Pack** saat masuk server.
5. Jalankan perintah di chat:
   ```text
   /cogworks kit
   ```

## Daftar Perintah
- `/cogworks kit` — Ambil Starter Kit Kinetik lengkap (Wrench, Goggles, Water Wheel, Cogwheels, Gearbox, Clutch, Gearshift, Millstone, dll.)
- `/cogworks give <item|all> [jumlah] [player]` — Berikan item Cogworks tertentu
- `/cogworks pack [reload]` — Kirim ulang atau reload Resource Pack
- `/cogworks debug` — Cek statistik jaringan kinetik dan status HTTP Resource Pack server

## Menjalankan Unit Test
```powershell
.\gradlew.bat test
```
