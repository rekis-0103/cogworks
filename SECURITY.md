# Security Policy

## Architectural Security & Anti-Exploit Guarantees

Because **Cogworks** powers a multiplayer survival-industrial server (**Gearhaven**), security and anti-duplication are first-class engineering requirements:

1. **Atomic Remove-Before-Grant Semantics**: All Depot, Basin, Millstone, Crushing Wheel, Mechanical Press, and tool item transfers remove the source item *before* granting or dropping the output to prevent duplication on crashes or chunk unloads.
2. **Ownership & Anti-Grief Protection**:
   - All machine break, rotate, and operate actions pass through `OwnershipGuard`.
   - Vanilla Pistons (`BlockPistonExtendEvent` / `BlockPistonRetractEvent`) and Explosions (`EntityExplodeEvent` / `BlockExplodeEvent`) cannot move or destroy protected Cogworks machines.
3. **Safe Failure Modes**:
   - Speed conflicts halt the affected kinetic subgraph (`SPEED_CONFLICT`, `0 RPM`) instead of breaking blocks — preventing griefing via deliberate conflict injection.
   - Redstone toggles on Clutch / Gearshift / Adjustable Chain Gearshift are debounced (`redstone-debounce-ticks`) against 20 Hz lag machines.
   - Chunk boundaries never trigger chunk force-loading (`hasUnloadedBoundary` guard).
4. **Resource Pack Integrity**:
   - Primary delivery uses **HTTPS** + deterministic **SHA-1** verification built by Gradle (`:resource-pack:buildPack`).
   - The embedded HTTP server is strictly for local development (`dev-embedded-server.enabled: false` in production templates).
5. **Database Safety**:
   - SQLite runs in **WAL mode** with parameterized prepared statements and foreign-key cascades (`machines`, `machine_inventories`, `audit_logs`).

---

## Reporting a Vulnerability or Dupe Exploit

If you discover a security vulnerability, item duplication bug, ownership bypass, or server crash vector:

1. **Do not** open a public issue with exploit reproduction steps.
2. Open a private **GitHub Security Advisory** on this repository (or contact the maintainer directly) with:
   - Affected plugin version and PaperMC build.
   - Minimal reproduction steps.
   - Expected vs. actual behavior.

We aim to acknowledge reports promptly and ship a regression-tested fix as soon as possible.
