# Gearhaven & Cogworks — Performance Benchmarks

All performance claims must be backed by actual measurements recorded here using **Spark** and `/cogworks bench`. Never fabricate FPS or TPS numbers.

## Test Environment Template
- **PaperMC Version**: `26.3` (Build `#278`, STABLE)
- **Java Version**: JDK 25
- **Hardware**: _To be recorded during live Spark profiling_

## Recorded Runs

| Date | Scenario | Active Kinetic Nodes | Spark Mean MSPT | Spark P95 MSPT | Notes |
| :--- | :--- | :---: | :---: | :---: | :--- |
| _Pending_ | Baseline empty flat world | 0 | — | — | Run `/spark profiler` on test server |
| _Pending_ | Synthetic spinning grid (`/cogworks bench spawn 100`) | 100 | — | — | Verify Phase 1 MVP acceptance criterion #8 |
| _Pending_ | Dense factory stress test (`/cogworks bench spawn 300`) | 300 | — | — | Check client FPS & display entity tracking overhead |
