# Cogworks — Official Create-Named Item & Block Catalog

Cogworks currently registers **112 items and blocks** (45 items + 67 placeable blocks) aligned with official **Create Mod** names (by **simibubi & The Create Team**). Every single entry has a **100% original** 16×16 texture, 2D/3D JSON model, and Minecraft `26.3` `item_model` definition.

Use `/cogworks give <id> [amount]` in-game to obtain any item below.

---

## 1. Materials & Ingredients (32 Items)

| Display Name | ID | Description / Source |
| :--- | :--- | :--- |
| **Andesite Alloy** | `andesite_alloy` | Base Tier 1 kinetic alloy (`Andesite + Iron Nugget`) |
| **Raw Zinc** | `raw_zinc` | Raw zinc ore (crushed from Deepslate or crafted; smelts to Zinc Ingot) |
| **Zinc Ingot** | `zinc_ingot` | Smelted from Raw Zinc or Crushed Raw Zinc |
| **Zinc Nugget** | `zinc_nugget` | 1/9 Zinc Ingot |
| **Brass Ingot** | `brass_ingot` | Copper + Zinc alloy for Brass Tier automation |
| **Brass Nugget** | `brass_nugget` | 1/9 Brass Ingot |
| **Copper Nugget** | `copper_nugget` | 1/9 Copper Ingot |
| **Crushed Raw Iron** | `crushed_raw_iron` | Milled/Crushed from Iron Ore or Raw Iron → smelts to Iron Ingot |
| **Crushed Raw Copper** | `crushed_raw_copper` | Milled/Crushed from Copper Ore or Raw Copper → smelts to Copper Ingot |
| **Crushed Raw Gold** | `crushed_raw_gold` | Milled/Crushed from Gold Ore or Raw Gold → smelts to Gold Ingot |
| **Crushed Raw Zinc** | `crushed_raw_zinc` | Milled/Crushed from Raw Zinc → smelts to Zinc Ingot |
| **Iron Sheet** | `iron_sheet` | Pressed from Iron Ingot |
| **Copper Sheet** | `copper_sheet` | Pressed from Copper Ingot |
| **Golden Sheet** | `golden_sheet` | Pressed from Gold Ingot |
| **Brass Sheet** | `brass_sheet` | Pressed from Brass Ingot |
| **Sturdy Sheet** | `sturdy_sheet` | Pressed from Powdered Obsidian |
| **Wheat Flour** | `wheat_flour` | Milled from Wheat (smelts to Bread or mixes into Dough) |
| **Dough** | `dough` | Mixed from Wheat Flour (smelts to Bread) |
| **Cinder Flour** | `cinder_flour` | Crushed from Netherrack (ingredient for Blaze Cake) |
| **Powdered Obsidian** | `powdered_obsidian` | Crushed from Obsidian (pressed into Sturdy Sheet) |
| **Rose Quartz** | `rose_quartz` | Crafted from Quartz + 8 Redstone |
| **Polished Rose Quartz** | `polished_rose_quartz` | Polished with Sand Paper (ingredient for Electron Tube) |
| **Electron Tube** | `electron_tube` | Crafted from Polished Rose Quartz + Iron Sheet |
| **Precision Mechanism** | `precision_mechanism` | High-precision Brass Tier core component |
| **Propeller** | `propeller` | Crafted from Iron Sheets + Andesite Alloy (for Encased Fan) |
| **Whisk** | `whisk` | Crafted from Iron Sheets + Andesite Alloy (for Mechanical Mixer) |
| **Brass Hand** | `brass_hand` | Crafted from Brass Sheets + Andesite Alloy (for Deployer / Extendo Grip) |
| **Blaze Cake** | `blaze_cake` | Superheats Blaze Burner |
| **Nugget of Experience** | `experience_nugget` | Right-click to absorb `+5 XP` |
| **Pulp** | `pulp` | Milled from Paper (pressed into Cardboard) |
| **Cardboard** | `cardboard` | Pressed from Pulp (logistics packaging material) |
| **Builder's Tea** | `builders_tea` | Right-click to drink for **Haste I (60s)** |

---

## 2. Tools & Utility Equipment (13 Items)

| Display Name | ID | Function |
| :--- | :--- | :--- |
| **Wrench** | `wrench` | Rotate axis / adjust RPM / Shift+Right-click instant dismantle |
| **Engineer's Goggles** | `engineers_goggles` | 3D wearable goggles displaying live RPM, SU, & conflict HUD |
| **Sand Paper** | `sand_paper` | Right-click with Rose Quartz in offhand to polish |
| **Red Sand Paper** | `red_sand_paper` | Red Sand variant of Sand Paper |
| **Super Glue** | `super_glue` | Contraption binding tool |
| **Copper Diving Helmet** | `copper_diving_helmet` | Wearable diving helmet (`HEAD` slot) |
| **Copper Backtank** | `copper_backtank` | Wearable chest tank (`CHEST` slot) granting Water Breathing underwater |
| **Copper Diving Boots** | `copper_diving_boots` | Wearable diving boots (`FEET` slot) |
| **Extendo Grip** | `extendo_grip` | Adds `+3` block interaction reach while held |
| **Potato Cannon** | `potato_cannon` | Fires Potato / Baked Potato projectiles from inventory |
| **Schematic and Quill** | `schematic_and_quill` | Factory blueprint planning tool |
| **Empty Schematic** | `empty_schematic` | Blank blueprint paper |
| **Train Schedule** | `schedule` | Train routing schedule |

---

## 3. Kinetic Generators (6 Blocks)

| Display Name | ID | Base RPM | Capacity | Notes |
| :--- | :--- | :---: | :---: | :--- |
| **Hand Crank** | `hand_crank` | `32` | `256 SU` | Manual crank (Shift+Right-click reverses) |
| **Water Wheel** | `water_wheel` | `8` | `256 SU` | 3D water flow torque + 3×1 channel support |
| **Large Water Wheel** | `large_water_wheel` | `4` | `512 SU` | High-torque large water turbine |
| **Windmill Bearing** | `windmill_bearing` | `8–16` | `512–1024 SU` | Powered by surrounding `Windmill Sail` blocks |
| **Steam Engine** | `steam_engine` | `32–64` | `1024–2048 SU` | Powered by `Fluid Tank` + `Blaze Burner` |
| **Creative Motor** | `creative_motor` | Configurable | Very High | Cycle RPM with Wrench |

---

## 4. Kinetic Transmission & Control (13 Blocks)

| Display Name | ID | Function |
| :--- | :--- | :--- |
| **Shaft** | `shaft` | Straight-line rotational transmission |
| **Cogwheel** | `cogwheel` | Small gear (reverses side-by-side; 2:1 ratio with Large Cogwheel) |
| **Large Cogwheel** | `large_cogwheel` | Large gear (2:1 ratio with Cogwheel; 90° transfer with Large Cogwheel) |
| **Gearbox** | `gearbox` | 4-way horizontal 90° direction split |
| **Vertical Gearbox** | `vertical_gearbox` | Vertical 90° direction split |
| **Clutch** | `clutch` | Disconnects shaft on Redstone signal (debounced) |
| **Gearshift** | `gearshift` | Reverses rotation on Redstone signal (debounced) |
| **Encased Chain Drive** | `encased_chain_drive` | Relays equal RPM laterally to adjacent Chain Drives |
| **Adjustable Chain Gearshift** | `adjustable_chain_gearshift` | Chain Drive with 2× speed shift under Redstone |
| **Rotation Speed Controller** | `rotation_speed_controller` | Drives `Large Cogwheel` above with Wrench-configurable ratio |
| **Speedometer** | `speedometer` | Live RPM gauge (Goggles HUD & right-click readout) |
| **Stressometer** | `stressometer` | Live Stress Unit load gauge (Goggles HUD & right-click readout) |
| **Turntable** | `turntable` | Rotating platform (`1 SU/RPM`) |

---

## 5. Processing & Automation Machines (12 Blocks)

`Millstone` (`millstone`), `Crushing Wheel` (`crushing_wheel`), `Mechanical Press` (`mechanical_press`), `Mechanical Mixer` (`mechanical_mixer`), `Basin` (`basin`), `Blaze Burner` (`blaze_burner`), `Encased Fan` (`encased_fan`), `Mechanical Drill` (`mechanical_drill`), `Mechanical Saw` (`mechanical_saw`), `Deployer` (`deployer`), `Mechanical Crafter` (`mechanical_crafter`), `Mechanical Arm` (`mechanical_arm`).

---

## 6. Logistics, Fluids, Contraptions, Trains & Casings (36 Blocks)

- **Logistics & Storage (12)**: `Mechanical Belt` (`belt`), `Depot` (`depot`), `Chute` (`chute`), `Smart Chute` (`smart_chute`), `Andesite Funnel` (`andesite_funnel`), `Brass Funnel` (`brass_funnel`), `Andesite Tunnel` (`andesite_tunnel`), `Brass Tunnel` (`brass_tunnel`), `Item Vault` (`item_vault`), `Weighted Ejector` (`weighted_ejector`), `Stock Link` (`stock_link`), `Package Frogport` (`package_frogport`).
- **Fluids & Piping (7)**: `Fluid Pipe` (`fluid_pipe`), `Mechanical Pump` (`mechanical_pump`), `Fluid Valve` (`fluid_valve`), `Fluid Tank` (`fluid_tank`), `Spout` (`spout`), `Item Drain` (`item_drain`), `Hose Pulley` (`hose_pulley`).
- **Contraptions, Sails & Trains (12)**: `Windmill Sail` (`white_sail`), `Mechanical Bearing` (`mechanical_bearing`), `Mechanical Piston` (`mechanical_piston`), `Rope Pulley` (`rope_pulley`), `Elevator Pulley` (`elevator_pulley`), `Gantry Carriage` (`gantry_carriage`), `Linear Chassis` (`linear_chassis`), `Radial Chassis` (`radial_chassis`), `Cart Assembler` (`cart_assembler`), `Train Track` (`track`), `Train Station` (`track_station`), `Train Controls` (`controls`).
- **Structural Casings (5)**: `Andesite Casing` (`andesite_casing`), `Copper Casing` (`copper_casing`), `Brass Casing` (`brass_casing`), `Railway Casing` (`railway_casing`), `Industrial Iron Block` (`industrial_iron_block`).
