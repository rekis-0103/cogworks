# AGENTS.md — Gearhaven & Cogworks Project Rules

This file defines mandatory rules for AI coding agents working on this repository (**Gearhaven** server & **Cogworks** plugin, package `me.rekis.cogworks`).

---

## 1. Project Identity & Single Source of Truth

- **Server Brand**: Gearhaven (Minecraft Java Edition Vanilla-compatible PaperMC server).
- **Core Plugin**: Cogworks (`me.rekis.cogworks`).
- **Single Source of Truth**: Always read and follow `BLUEPRINT.md` (and `docs/BLUEPRINT.md`) before making architectural, gameplay, or schema decisions.
- **Target Stack (Verified STABLE Lock)**:
  - **PaperMC**: `26.3` (STABLE channel, Java 25).
  - **Resource Pack Format**: `pack_format: 97`, `min_format: [97, 0]`, `max_format: [97, 1]` using modern `item_model` components (`assets/cogworks/items/*.json`).
  - **Rule**: Never mix Paper APIs or resource pack formats across different Minecraft versions in the same build.

---

## 2. Mandatory Architecture & Engineering Rules

1. **Zero Client Mods**: Every feature must work on 100% Vanilla Minecraft Java Edition clients + Server Resource Pack.
2. **Original Assets Only**: Create Mod's source code is MIT, but its textures/models/sounds are **All Rights Reserved**. Never copy or rip Create Mod assets; all textures, 3D JSON models, and sounds in `resource-pack/` must be 100% original.
3. **Exact Kinetic Math**: Use immutable `Rational(long num, long den)` arithmetic for all gear ratios, RPM propagation, and Stress Unit (SU) calculations to avoid floating-point drift. Convert to `double`/`float` only at the rendering/HUD layer.
4. **Safe Speed Conflict Policy**: NEVER auto-destroy machines on Speed Conflict. Always shut down the conflicting kinetic subgraph safely (`SPEED_CONFLICT`, `RPM = 0`), mark the conflict origin, and surface diagnostics via Engineer's Goggles HUD.
5. **Strict Layer Separation**:
   - Domain/Simulation (`kinetic`, `recipe`, `progression`, `economy`) must stay pure Java and unit-testable without Bukkit/Paper.
   - Physical Collision (`BARRIER` / physical blocks), Interaction (`Interaction` entities & event routing), and Visuals (`ItemDisplay`/`BlockDisplay`, always `setPersistent(false)`) must remain strictly separated. Display and Interaction entities have NO physical collision.
6. **Centralized Tick Scheduler**: Never spawn per-machine `BukkitRunnable` tasks. Register all active machines under `CentralizedScheduler` using staggered buckets, and skip idle (`RPM == 0`) machines for visual updates.
7. **Zero Chunk Force-Loading**: Never force-load chunks for machines or kinetic networks. Respect `ChunkLoadEvent` / `ChunkUnloadEvent`, clean up non-persistent displays on unload, and mark cross-chunk edges as `hasUnloadedBoundary`.
8. **Database Persistence & Anti-Dupe**:
   - Store machines, inventories, ownership, economy, and audit logs in SQLite (WAL mode) via the `Repository` DAO abstraction (ready for PostgreSQL).
   - Every item transfer and economic operation must follow atomic remove-before-grant semantics and pass through `OwnershipGuard`.
9. **HTTPS-First Resource Pack**: Primary delivery uses Adventure's `ResourcePackInfo` + `ResourcePackRequest` pointing to an HTTPS URL + SHA-1 built by Gradle. Embedded HTTP server is strictly optional for local development (`dev-embedded-server.enabled: false` in production templates).
10. **Honest Engineering**: Never fabricate FPS, TPS, or similarity percentages. Record real profiling numbers in `docs/BENCHMARKS.md` using Spark.

---

## 3. Privacy & Git Hygiene Rules

- **NEVER commit or push**:
  - `test-server/` (including `paper.jar`, `world/`, `world_nether/`, `world_the_end/`, `playerdata/`, `logs/`, runtime `*.db`).
  - Secrets, `.env`, API keys, tokens, certificates (`*.key`, `*.pem`, `*.jks`), or personal local paths (`C:\Users\...`).
  - Build outputs (`build/`, `.gradle/`).
- Keep clean configuration templates in `server-config/` and keep runtime data strictly inside git-ignored `test-server/`.
- **Local Test Server Tweaks Only**: When the user asks for changes that are strictly for the local `test-server/` (e.g., adding third-party test plugins like ViaVersion/ViaBackwards, tweaking `test-server/server.properties`, or adjusting local test server settings), apply them **directly inside `test-server/`** ONLY. Do **NOT** create extra download/setup scripts, modify Git-tracked scripts, or push test-server-only plugin setup to GitHub.

---

## 4. Mandatory Git Workflow (Auto-Commit & Auto-Push on Every Prompt)

**CRITICAL USER RULE — ALWAYS FOLLOW AFTER COMPLETING ANY CODE/DOCS CHANGE FROM A USER PROMPT:**

1. Run validation & tests (`.\gradlew.bat test` or `.\gradlew.bat check`) and ensure all tests pass before committing.
2. Verify `git status` and confirm zero private/runtime files (`test-server/`, `*.db`, secrets, local user paths) are staged.
3. Combine all changes from the prompt into **1 single clean commit** using Conventional Commits (`feat(...)`, `fix(...)`, `refactor(...)`, `docs(...)`, `chore(...)`, `test(...)`) directly on branch **`main`**.
4. Immediately push to GitHub with **`git push origin main`** and report the pushed commit hash to the user.
