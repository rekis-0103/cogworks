# Gearhaven — Cogworks (Create-Inspired PaperMC Plugin + Vanilla Resource Pack)

**Cogworks** (`me.rekis.cogworks`) adalah plugin inti untuk server **Gearhaven** yang menghadirkan pengalaman *mechanical engineering* dan *industrial automation* terinspirasi Create Mod bagi pemain **Minecraft Java Edition Vanilla** (tanpa mod client).

Lihat dokumen arsitektur lengkap (*Single Source of Truth*) di [BLUEPRINT.md](BLUEPRINT.md) dan aturan kontribusi/agent di [AGENTS.md](AGENTS.md).

## Target Stack Terverifikasi (STABLE Lock)
- **PaperMC**: `26.3` (Build `#278`, channel `STABLE`)
- **Java**: JDK 25
- **Resource Pack**: Format `97` (`min_format: [97, 0]`, `max_format: [97, 1]`, `item_model` modern)
- **Persistence**: SQLite (WAL mode) via DAO `MachineRepository` (siap naik ke PostgreSQL)

## Fitur Phase 0 & Phase 1 (Mechanical MVP)
- **Exact Rational Kinetic Engine** (`Rational(num, den)`): nol *floating-point drift* pada rantai rasio gir panjang, *incremental split/merge*, deteksi batas *unloaded chunk* tanpa *force-loading*, serta **Safe Speed Conflict Shutdown** (jaringan berhenti aman dengan diagnosis Goggles — tidak menghancurkan mesin pemain!).
- **Core Kinetics**: Hand Crank, Water Wheel, Large Water Wheel, Creative Motor, Shaft, Cogwheel, Large Cogwheel (rasio 2:1 & ganti sumbu 90°), Gearbox, Vertical Gearbox, Clutch & Gearshift (dengan Redstone debounce).
- **Early-to-Brass Production Chain End-to-End (100% Exact Create Mod Names)**:
  - `Iron Ore → Millstone / Crushing Wheel → Crushed Raw Iron → Furnace → Iron Ingot → Depot + Mechanical Press → Iron Sheet`
  - `Gold Ingot → Mechanical Press → Golden Sheet → Precision Mechanism`
  - `Copper Ingot + Zinc Ingot → Mechanical Mixer + Basin → Brass Ingot → Brass Sheet`
  - `Obsidian → Crushing Wheel → Powdered Obsidian → Mechanical Press → Sturdy Sheet`
- **Data-Driven JSON Recipe Engine**: `recipes/milling.json`, `recipes/crushing.json`, `recipes/pressing.json`, & `recipes/mixing.json` dengan lookup `O(1)`.
- **Full Core Create Catalog (100+ Exact Create-Named Items & Blocks)**: Mencakup Generators (`Water Wheel`, `Windmill Bearing`, `Steam Engine`), Transmission (`Shaft`, `Cogwheel`, `Encased Chain Drive`, `Rotation Speed Controller`, `Speedometer`, `Stressometer`), Processing (`Millstone`, `Crushing Wheel`, `Mechanical Press`, `Mechanical Mixer`, `Basin`, `Blaze Burner`, `Encased Fan`, `Mechanical Drill`, `Mechanical Saw`, `Deployer`), Logistics (`Mechanical Belt`, `Depot`, `Chute`, `Funnels`, `Item Vault`, `Weighted Ejector`, `Stock Link`, `Package Frogport`), Fluids (`Fluid Pipe`, `Fluid Tank`, `Mechanical Pump`, `Spout`), Contraptions & Trains, serta Tools (`Wrench`, 3D `Engineer's Goggles`, `Sand Paper`, `Copper Backtank`, `Extendo Grip`, `Potato Cannon`).
- **Security & Ownership**: `OwnershipGuard`, proteksi Piston & Ledakan, serta audit log SQLite.
- **HTTPS-First Resource Pack Delivery**: Adventure `ResourcePackRequest` (plus opsi `dev-embedded-server` untuk localhost testing) dan aset 3D orisinal 100% legal.
- **Benchmarking Helper**: `/cogworks bench spawn <n> | clear` untuk profiling MSPT dengan Spark (dicatat di [docs/BENCHMARKS.md](docs/BENCHMARKS.md)).

## Cara Menjalankan Test Server Lokal (`test-server/`)

```powershell
.\scripts\run-test-server.ps1
```

Script otomatis mengunduh **PaperMC 26.3 STABLE** ke `test-server/`, mem-build plugin & resource pack (`./gradlew deployTestServer`), lalu menyalakan server lokal di `localhost:25565`.

1. Join menggunakan **Minecraft Java Edition 26.3 (Vanilla)** ke `localhost`.
2. Terima prompt **Resource Pack**.
3. Jalankan `/cogworks kit` di chat untuk mendapatkan Starter Kit Mechanical MVP (Wrench, Engineer's Goggles, Water Wheel, Cogwheels, Gearbox, Millstone, Mechanical Press, Depot, Iron Ore, Iron Ingot).

## Menjalankan Unit & Integration Tests

```powershell
.\gradlew.bat test
```

## Credits & Attribution

- **Create Mod** oleh **simibubi & The Create Team** — [https://github.com/Creators-of-Create/Create](https://github.com/Creators-of-Create/Create)
  - Cogworks adalah reimplementasi independen untuk PaperMC (100% Vanilla Client) yang terinspirasi oleh desain mekanik, sistem kinetik, dan katalog item/blok dari **Create Mod** menggunakan nama item resmi Create.
  - Source code Create Mod berlisensi **MIT**; seluruh tekstur, model 3D JSON, dan implementasi kode PaperMC dalam repositori ini dibuat **100% orisinal** (tidak menyalin aset visual/audio *All Rights Reserved* dari Create Mod).
  - Di dalam game, jalankan `/cogworks credits` untuk melihat informasi atribusi resmi.
