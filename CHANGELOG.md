# Changelog

All notable changes to **Gearhaven — Cogworks** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), aligned with the milestone roadmap in [BLUEPRINT.md](BLUEPRINT.md).

---

## [Unreleased]

### Added
- Expanded documentation suite: [docs/QUICKSTART.md](docs/QUICKSTART.md), [docs/CATALOG.md](docs/CATALOG.md), [CONTRIBUTING.md](CONTRIBUTING.md), [SECURITY.md](SECURITY.md), and redesigned [README.md](README.md).

---

## [0.2.0] — Phase 1: Mechanical MVP & Full Core Create Catalog

### Added
- **112 Exact Create-Named Items & Blocks**: Expanded catalog across Materials & Ingredients (32), Tools & Equipment (13), Kinetic Generators (6), Transmission & Control (13), Processing Machines (12), Logistics & Storage (12), Fluids & Piping (7), Contraptions & Trains (12), and Structural Casings (5).
- **Create Mod Attribution**: Added `/cogworks credits` command, startup log attribution, and README/Blueprint credits to **simibubi & The Create Team**.
- **New Data-Driven Recipe Categories**: Added `CRUSHING` (`recipes/crushing.json`) and `MIXING` (`recipes/mixing.json`) alongside `MILLING` and `PRESSING`.
- **Interactive Create Tools & Gear**:
  - **3D Wearable Engineer's Goggles** (`minecraft:select` on `display_context: "head"`) aligned snugly to player eye level without Carved Pumpkin blur.
  - **Sand Paper / Red Sand Paper** offhand Rose Quartz polishing.
  - **Copper Backtank** passive underwater Water Breathing.
  - **Extendo Grip** (+3 block interaction reach attribute).
  - **Potato Cannon** launching Potato/Baked Potato projectiles.
  - **Builder's Tea** (Haste I buff) & **Nugget of Experience** (+5 XP).
- **New Kinetic & Machine Mechanics**:
  - **Water Wheel 3D Flow Torque** (`r × f` cross product + direct-channel 3×1 water fallback) and waterlogging preservation on block place/break.
  - **Windmill Bearing** (+ Windmill Sail scaling), **Steam Engine** (+ Fluid Tank & Blaze Burner), **Encased Chain Drive**, **Adjustable Chain Gearshift**, **Rotation Speed Controller**, **Speedometer**, **Stressometer**, **Crushing Wheel**, **Mechanical Mixer + Basin**, **Mechanical Saw**, **Encased Fan**, **Mechanical Belt**, and **Weighted Ejector**.

### Changed
- Renamed `Processed Iron` → **`Crushed Raw Iron`**, `Processed Copper` → **`Crushed Raw Copper`**, and `Gold Sheet` → **`Golden Sheet`** to match official Create Mod names (with legacy ID aliases preserved for existing SQLite data).

### Fixed
- Fixed Water Wheel not rotating when placed in the middle of a 3×1 water channel.
- Fixed Engineer's Goggles floating above the player's head and showing a Carved Pumpkin overlay.
- Fixed water source blocks disappearing when placing or breaking Cogworks blocks in water.

---

## [0.1.0] — Phase 0: Foundation & Architecture v2.0

### Added
- Complete architectural overhaul in [BLUEPRINT.md](BLUEPRINT.md) (v2.0) and [AGENTS.md](AGENTS.md).
- Monorepo setup locked to **PaperMC `26.3` STABLE** (Java 25), Gradle `9.9.4`, and Resource Pack Format `97` (`item_model`).
- Pure-Java `Rational` exact kinetic engine (`KineticNetworkSolver`) with incremental split/merge, Safe Speed Conflict shutdown, and unloaded chunk boundary detection.
- SQLite WAL persistence (`SqliteMachineRepository`), `OwnershipGuard`, `CentralizedScheduler`, HTTPS-first `ResourcePackService`, and GitHub Actions CI.
