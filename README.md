<div align="center">

# ⚙️ Gearhaven — Cogworks

**Create-Inspired Mechanical Engineering & Industrial Automation for 100% Vanilla Minecraft Java Edition**

[![PaperMC](https://img.shields.io/badge/PaperMC-26.3%20STABLE-blue?style=for-the-badge&logo=minecraft)](https://papermc.io/)
[![Java](https://img.shields.io/badge/Java-25-orange?style=for-the-badge&logo=openjdk)](https://adoptium.net/)
[![Resource Pack](https://img.shields.io/badge/Pack%20Format-97%20(item__model)-purple?style=for-the-badge)](#)
[![Catalog](https://img.shields.io/badge/Create%20Catalog-112%20Items%20%26%20Blocks-gold?style=for-the-badge)](docs/CATALOG.md)
[![CI](https://img.shields.io/github/actions/workflow/status/rekis-0103/cogworks/ci.yml?branch=main&style=for-the-badge&label=CI)](https://github.com/rekis-0103/cogworks/actions)

*Zero client mods. No Forge, Fabric, or NeoForge required — just join with Vanilla Minecraft Java Edition and accept the server resource pack.*

[Quick Start](docs/QUICKSTART.md) • [Item & Machine Catalog](docs/CATALOG.md) • [Architecture Blueprint](BLUEPRINT.md) • [Benchmarks](docs/BENCHMARKS.md) • [Changelog](CHANGELOG.md) • [Contributing](CONTRIBUTING.md)

</div>

---

## ✨ What is Cogworks?

**Cogworks** (`me.rekis.cogworks`) is the core PaperMC plugin and original 3D Vanilla Resource Pack powering **Gearhaven** — a multiplayer survival-industrial Minecraft server inspired by the **Create Mod**.

Instead of "magic box" inventory GUIs, Cogworks brings **3D rotational power (RPM & Stress Units)**, **meshing gears**, **water & steam turbines**, **animated hydraulic presses**, and **multi-stage production chains** directly to **100% Vanilla clients** using modern PaperMC APIs, non-persistent `ItemDisplay` quaternion interpolation, and Minecraft's `item_model` resource pack system.

---

## 🛠️ Core Highlights

| Pillar | Implementation in Cogworks |
| :--- | :--- |
| **Exact Rational Kinetic Engine** | Pure-Java `Rational(long num, long den)` math eliminates floating-point drift across chained gears, gearboxes, chain drives, and speed controllers. |
| **Safe Speed Conflict Policy** | Conflicting gear ratios or opposing motors **never** destroy player machines — networks halt safely (`SPEED_CONFLICT`, `0 RPM`) with red dust & **Engineer's Goggles** diagnostics. |
| **3-Layer Vanilla Architecture** | Strict separation between **Physical Collision** (`BARRIER` with waterlogging preservation), **Interaction** (raycast & `OwnershipGuard`), and **Visuals** (non-persistent `ItemDisplay`, zero packets when idle). |
| **112 Exact Create-Named Items & Blocks** | Covers Generators, Transmission, Processing, Logistics, Fluids, Contraptions, Trains, Casings, Materials, and Tools — all with **100% original** 3D JSON models & 16×16 textures. |
| **Data-Driven Recipe Engine** | `O(1)` JSON recipes for **Milling**, **Crushing**, **Pressing**, and **Mixing**, plus native Crafting & Furnace Smelting integration. |
| **Production-Ready Persistence** | SQLite in **WAL mode** via a clean `MachineRepository` DAO abstraction (ready for PostgreSQL), zero chunk force-loading, and atomic remove-before-grant inventory handling. |

---

## 🔄 Production Chain & Architecture Overview

```mermaid
flowchart LR
    subgraph Power["⚡ Rotational Power"]
        WW["Water Wheel / Windmill / Steam Engine"] --> TR["Shaft / Cogwheel / Gearbox / Speed Controller"]
    end

    subgraph Processing["🏭 Industrial Processing"]
        IO["Iron / Copper / Gold / Zinc Ore"] --> MILL["Millstone / Crushing Wheel"]
        MILL --> CR["Crushed Raw Ore"]
        CR --> FURN["Furnace"]
        FURN --> ING["Metal Ingots"]
        ING --> DEP["Depot + Mechanical Press"]
        DEP --> SH["Iron / Copper / Golden / Brass Sheet"]
        ING --> MIX["Basin + Mechanical Mixer"]
        MIX --> ALLOY["Brass Ingot / Dough / Alloys"]
    end

    TR --> MILL
    TR --> DEP
    TR --> MIX
```

---

## 🚀 Quick Start (Local Test Server)

### Prerequisites
- **Java 25** (JDK 25)
- **Minecraft Java Edition `26.3`** (Vanilla client)
- **Python 3** *(optional, only needed when regenerating procedural assets)*

### Run Locally in One Command (Windows PowerShell)

```powershell
.\scripts\run-test-server.ps1
```

This script automatically downloads **PaperMC 26.3 (STABLE)** into git-ignored `test-server/`, builds the plugin JAR and `cogworks-pack.zip` (with SHA-1), deploys them, and launches your local server on `localhost:25565`.

1. Join `localhost` using **Vanilla Minecraft Java Edition**.
2. Accept the **Server Resource Pack** prompt.
3. Run `/cogworks kit` in chat to receive the Mechanical MVP starter kit.
4. See [docs/QUICKSTART.md](docs/QUICKSTART.md) for a step-by-step factory build walkthrough!

---

## 🎮 In-Game Commands

| Command | Description |
| :--- | :--- |
| `/cogworks kit` | Gives the Phase 1 Mechanical MVP starter kit (Wrench, 3D Engineer's Goggles, Water Wheels, Cogwheels, Gearbox, Millstone, Mechanical Press, Depot, Ores & Ingots). |
| `/cogworks give <item\|all> [amount] [player]` | Grants any of the **112** registered Create-named items/blocks (with full tab-completion). |
| `/cogworks pack [reload]` | Re-sends the server resource pack to you, or reloads & broadcasts it (`cogworks.admin`). |
| `/cogworks debug` | Displays loaded kinetic machine counts, active/overstressed/conflict status, and resource pack state. |
| `/cogworks bench <spawn <n>\|clear>` | Spawns or clears a synthetic spinning grid for live **Spark** MSPT profiling (`cogworks.admin`). |
| `/cogworks credits` | Displays official **Create Mod** attribution and license notice in-game. |

> Aliases: `/cw` and `/create`.

---

## 🧪 Build & Verification

```powershell
# Run all unit & integration tests (Kinetic Solver, Rational Math, Water Flow Torque, Recipes, SQLite)
.\gradlew.bat test

# Build Resource Pack ZIP + SHA-1 and Plugin JAR
.\gradlew.bat :resource-pack:buildPack :plugins:cogworks:check :plugins:cogworks:jar
```

---

## 📚 Documentation Index

| Document | Purpose |
| :--- | :--- |
| [BLUEPRINT.md](BLUEPRINT.md) | **Single Source of Truth** — complete 17-section architectural, gameplay, economy, research tree, and roadmap specification. |
| [docs/QUICKSTART.md](docs/QUICKSTART.md) | Step-by-step guide to building your first Water Wheel, Millstone, Mechanical Press, Mixer, and Steam Engine. |
| [docs/CATALOG.md](docs/CATALOG.md) | Full reference catalog of all **112** exact Create-named items, tools, machines, and blocks in Cogworks. |
| [docs/BENCHMARKS.md](docs/BENCHMARKS.md) | Spark MSPT profiling protocol and recorded benchmark table (zero fabricated numbers). |
| [CHANGELOG.md](CHANGELOG.md) | Release history and milestone progress. |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Development workflow, coding standards, and PR guidelines. |
| [SECURITY.md](SECURITY.md) | Security boundaries, anti-dupe guarantees, and vulnerability reporting. |
| [AGENTS.md](AGENTS.md) | Mandatory engineering & Git hygiene rules for AI coding agents working on this repo. |

---

## 📁 Repository Structure

```text
cogworks/
├── plugins/cogworks/        # Core PaperMC plugin (Java 25, pure-Java kinetic engine + SQLite WAL)
├── resource-pack/           # 100% original 3D JSON models, 16x16 textures & Minecraft 26.3 item_model pack
├── scripts/                 # Procedural asset generator, test-server setup/runner & pack publisher
├── server-config/           # Clean production configuration templates (zero runtime/world files)
├── docs/                    # Quickstart guide, 112-item catalog & Spark benchmark logs
├── BLUEPRINT.md             # Master architecture & gameplay blueprint (v2.0)
└── .github/workflows/ci.yml # Automated Gradle build, pack & test CI pipeline
```

---

## 🙏 Credits & Attribution

- **Create Mod** by **simibubi & The Create Team** — [https://github.com/Creators-of-Create/Create](https://github.com/Creators-of-Create/Create)
  - **Cogworks** is an independent PaperMC (Vanilla-compatible) reimplementation inspired by the mechanical design, kinetic power system, and official item/block naming of **Create Mod**.
  - While Create Mod's source code is licensed under **MIT**, its visual/audio assets are **All Rights Reserved**. Every texture, 3D JSON model, and PaperMC implementation in this repository is **100% original**.
  - Run `/cogworks credits` in-game to view attribution details at any time.
