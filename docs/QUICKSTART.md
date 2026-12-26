# Cogworks — Quickstart Guide

Welcome to **Gearhaven — Cogworks**! This guide walks you through running the server, loading the resource pack, and building your first working Create-style factory in **100% Vanilla Minecraft Java Edition**.

---

## 1. Joining & Getting Started

1. Start the local test server (or connect to your Gearhaven server):
   ```powershell
   .\scripts\run-test-server.ps1
   ```
2. Join with **Minecraft Java Edition `26.3` (Vanilla)** and click **Accept** on the Resource Pack prompt.
   - If textures didn't load, run `/cogworks pack` in chat.
3. Run `/cogworks kit` to receive the starter kit, or `/cogworks credits` to view Create Mod attribution.

---

## 2. Essential Tools

- **Wrench** (`wrench`):
  - **Right-click** a machine to rotate its axis (or cycle RPM on a `Creative Motor` / ratio on a `Rotation Speed Controller`).
  - **Shift + Right-click** to dismantle a Cogworks block cleanly into your inventory.
- **Engineer's Goggles** (`engineers_goggles`):
  - Equip in your **Helmet** slot (renders as 3D brass goggles on your eyes!).
  - Look at any Cogworks machine to view live **RPM**, **Direction (CW/CCW)**, **Stress Usage / Capacity (SU)**, and **Speed Conflict** diagnostics.

---

## 3. Build Your First Factory: Ore → Sheet

Follow this classic Create production chain to test kinetics, milling, smelting, and hydraulic pressing:

### Step A — Power Source (Water Wheel)
1. Dig a `3×1` trench and pour **1 Water Bucket** on one end (or let water flow underneath/beside the wheel).
2. Place a **Water Wheel** (`water_wheel`) in the middle of the flowing channel.
3. Look at it with **Engineer's Goggles**: you should see **`8 RPM | 0 / 256 SU`**.

### Step B — Speed Up with Gear Ratios (2:1 Step-Up)
1. Attach a **Large Cogwheel** (`large_cogwheel`) to the Water Wheel shaft (`8 RPM`).
2. Place a small **Cogwheel** (`cogwheel`) diagonally adjacent to the Large Cogwheel → it spins at **`-16 RPM`** (2× speed, reversed direction!).
3. Chain another `Large Cogwheel → Cogwheel` step to reach **`32 RPM`**.

### Step C — Grind Ore in a Millstone
1. Place a **Millstone** (`millstone`) adjacent to a spinning small Cogwheel (or on top of a vertical Shaft).
2. **Right-click** the spinning Millstone with **Iron Ore** (or **Raw Iron**).
3. It grinds into **2× Crushed Raw Iron** (`crushed_raw_iron`).
4. Smelt **Crushed Raw Iron** in a vanilla **Furnace** → **Iron Ingot**!

### Step D — Stamp Sheets with Mechanical Press + Depot
1. Place a **Depot** (`depot`) on the floor.
2. Place a **Mechanical Press** (`mechanical_press`) **1 or 2 blocks directly above** the Depot and connect its side shaft to your kinetic line.
3. **Right-click** the Depot with **Iron Ingots** (or Copper/Gold/Brass Ingots).
4. Watch the press head slam down automatically and stamp them into **Iron Sheets** (`iron_sheet`)!

---

## 4. Leveling Up: Brass, Mixers, Windmills & Steam

- **Mechanical Mixer + Basin**: Place a `Mechanical Mixer` 1–2 blocks above a `Basin` and power it at **`≥ 32 RPM`** to mix `Wheat Flour → Dough` or `Copper + Zinc → Brass Ingot`.
- **Sand Paper + Rose Quartz**: Hold `Rose Quartz` in your **offhand** and **right-click** with `Sand Paper` to polish it into `Polished Rose Quartz` (used for `Electron Tube`).
- **Windmill Bearing**: Place a `Windmill Bearing` and surround it with `Windmill Sail` blocks for `512+ SU` clean wind power.
- **Steam Engine**: Place a `Blaze Burner` (right-click with Coal or `Blaze Cake`), stack a `Fluid Tank` on top, and attach a `Steam Engine` for **`64 RPM | 2048 SU`** high-tier power!
- **Rotation Speed Controller**: Place a `Large Cogwheel` directly on top of a `Rotation Speed Controller`, then right-click the controller with a **Wrench** to change its exact gear multiplier (`1x`, `2x`, `4x`, `8x`, `-1x`, `-2x`, `-4x`, `1/2x`).
