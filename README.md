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
- **Early Production Chain End-to-End**:
  `Iron Ore → Millstone → Processed Iron → Furnace → Iron Ingot → Depot + Mechanical Press → Iron Sheet`
- **Data-Driven JSON Recipe Engine**: `recipes/milling.json` & `recipes/pressing.json` dengan lookup `O(1)`.
- **Security & Ownership**: `OwnershipGuard`, proteksi Piston & Ledakan, serta audit log SQLite.
- **HTTPS-First Resource Pack Delivery**: Adventure `ResourcePackRequest` (plus opsi `dev-embedded-server` untuk localhost testing) dan aset 3D orisinal 100% legal.
- **Benchmarking Helper**: `/cogworks bench spawn <n> | clear` untuk profiling MSPT dengan Spark (dicatat di [docs/BENCHMARKS.md](docs/BENCHMARKS.md)).

## Cara Menjalankan Test Server Lokal (`test-server/`)

```powershell
.\scripts\run-test-server.ps1
```

Script otomatis mengunduh **PaperMC 26.3 STABLE**, **ViaVersion**, dan **ViaBackwards** ke `test-server/`, mem-build plugin & resource pack (`./gradlew deployTestServer`), lalu menyalakan server lokal di `localhost:25565`.

1. Join menggunakan **Minecraft Java Edition 26.3 (Vanilla)** — atau versi **26.4 / 26.4.1** maupun versi di bawahnya (didukung otomatis oleh **ViaVersion + ViaBackwards** di `test-server/`) ke `localhost`.
2. Terima prompt **Resource Pack** (catatan: format pack utama mengunci `26.3` / format `97`, sehingga client versi lain dapat melihat peringatan kompatibilitas pack standar Minecraft, namun tetap bisa diterapkan).
3. Jalankan `/cogworks kit` di chat untuk mendapatkan Starter Kit Mechanical MVP (Wrench, Engineer's Goggles, Water Wheel, Cogwheels, Gearbox, Millstone, Mechanical Press, Depot, Iron Ore, Iron Ingot).

## Menjalankan Unit & Integration Tests

```powershell
.\gradlew.bat test
```
