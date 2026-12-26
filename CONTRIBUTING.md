# Contributing to Gearhaven & Cogworks

Thank you for your interest in contributing to **Cogworks**! Because Cogworks brings Create-style mechanical engineering to **100% Vanilla Minecraft Java Edition** clients on PaperMC, contributions must follow a few core engineering and legal principles.

---

## 1. Mandatory Project Principles

Before opening a pull request, please review [BLUEPRINT.md](BLUEPRINT.md) and ensure your changes uphold these rules:

1. **Zero Client Mods**: Every feature must work on an unmodified Vanilla Minecraft Java Edition client + the Cogworks Server Resource Pack.
2. **100% Original Assets Only**: Create Mod's source code is MIT, but its textures, models, and sounds are **All Rights Reserved**. Never copy or extract assets from Create Mod. All textures and 3D models in `resource-pack/` must be 100% original (or generated via `scripts/generate-assets.py`).
3. **Exact Rational Math**: All kinetic ratios, RPM propagation, and Stress Unit (SU) math must use immutable `Rational(long num, long den)`. Convert to `double`/`float` only at the visual/HUD layer.
4. **Safe Speed Conflict Policy**: Never auto-destroy player machines on speed conflicts. Always halt the conflicting network safely (`SPEED_CONFLICT`) and expose diagnostics via Engineer's Goggles.
5. **Pure-Java Domain Layer**: Keep `me.rekis.cogworks.kinetic`, `recipe`, and core domain logic free of Bukkit/Paper imports so they remain fast and unit-testable with JUnit 5.
6. **Centralized Tick Loop & Zero Chunk Force-Loading**: Never spawn per-machine `BukkitRunnable` tasks and never force-load chunks for kinetic propagation.
7. **Honest Performance Claims**: Never fabricate FPS or TPS numbers. Record real Spark MSPT measurements in [docs/BENCHMARKS.md](docs/BENCHMARKS.md).

---

## 2. Local Development Setup

### Requirements
- **JDK 25**
- **Git**
- **Python 3** (if editing `scripts/generate-assets.py`)

### Build & Test Commands

```powershell
# Regenerate 3D models, textures, and item_model definitions (if assets changed)
py scripts\generate-assets.py

# Build resource pack + compile plugin + run all JUnit 5 tests
.\gradlew.bat :resource-pack:buildPack :plugins:cogworks:check :plugins:cogworks:jar

# Launch local PaperMC 26.3 test server (git-ignored test-server/)
.\scripts\run-test-server.ps1
```

---

## 3. Git Hygiene & Commit Style

- **Never commit** `test-server/`, `world*/`, `logs/`, `*.db`, secrets, `.env`, certificates, or personal local paths.
- Use **Conventional Commits**:
  - `feat(kinetics): ...`
  - `fix(pack): ...`
  - `refactor(persistence): ...`
  - `docs: ...`
  - `test(solver): ...`
- Ensure `.\gradlew.bat check` passes before opening a PR.

---

## 4. Pull Request Checklist

- [ ] Code compiles cleanly against **PaperMC 26.3 STABLE** (Java 25).
- [ ] Unit tests added/updated for domain logic changes (`.\gradlew.bat test` passes).
- [ ] Any new item/block ID has a matching `items/*.json`, `models/*.json`, and 100% original `textures/*.png`.
- [ ] Zero runtime/world/test-server files staged.
- [ ] Relevant docs (`README.md`, `docs/CATALOG.md`, `CHANGELOG.md`) updated if user-facing behavior changed.
