# BCReborn

English | [日本語](README.ja.md)

An unofficial mod that reimplements the pipes, engines and Builders features of BuildCraft 1.7.10 for Minecraft 1.20.1 / Forge 47.x.

---

## Overview

BCReborn aims to bring back the following features of classic BuildCraft on a modern Forge environment.

- **Pipes** — transport of items, fluids and energy, with gates, wires and facades
- **Engines** — power (Forge Energy) from Redstone, Stirling and Combustion Engines
- **Building and mining** — Quarry, Filler, Builder, Architect Table
- **Factory** — Pump, Refinery, Tank, Auto Workbench and more
- **Silicon** — lasers, Assembly Table, Integration Table and more
- **Robots** — robots whose board decides their work, and their stations

---

## Requirements

| Item | Version |
|------|---------|
| Minecraft | 1.20.1 |
| Forge | 47.4.8 |
| Java | 17 |
| License | Minecraft Mod Public License (MMPL) 1.0.1 |

---

## Modules

| Mod ID | Name | Contents |
|--------|------|----------|
| `bcreborncore` | BCReborn-Core | Shared API, registries and utilities; gears, wrench, markers, List |
| `bcreborntransport` | BCReborn-Transport | Pipes, gates, wires, facades, plugs, lenses |
| `bcrebornenergy` | BCReborn-Energy | Engines, fuels, oil fields |
| `bcrebornbuilders` | BCReborn-Builders | Quarry, Filler, Builder, Architect Table, blueprints |
| `bcrebornfactory` | BCReborn-Factory | Mining Well, Pump, Flood Gate, Tank, Refinery, Auto Workbench, Chute |
| `bcrebornsilicon` | BCReborn-Silicon | Laser, the laser tables, Packager, chipsets |
| `bcrebornrobotics` | BCReborn-Robotics | Robots, boards, Requester, Zone Planner |

All seven modules ship in a single JAR.

---

## Implemented Features

### Pipes

- 16 **item pipes**, 11 **fluid pipes**, 9 **energy pipes** and the structure pipe
- **Gates** — triggers and actions that control machines and pipes, with expansions such as Timer and Pulsar
- **Pipe wires** — four colours, carrying signals between gates
- **Facades, plugs, lenses / filters, Power Adapter, robot stations**
- Stained glass in 16 colours to keep lines of pipes apart

### Engines

- **Redstone Engine** (wood) — low power without fuel
- **Stirling Engine** (stone) — furnace fuel
- **Combustion Engine** (iron) — liquid fuels and coolants; explodes when it overheats
- **Creative Engine** — output chosen with a wrench, for creative mode

### Building and mining

- **Land Mark** — marks an area
- **Quarry** — builds a frame and digs out the area
- **Filler** — fills or clears an area with nine patterns
- **Architect Table / Builder** — record a building as a blueprint and build it elsewhere
- **Mining Well, Pump, Flood Gate** — dig a shaft, pump fluids up, pour them out

### Silicon and robots

- **Assembly / Advanced Crafting / Integration / Charging / Programming / Stamping Table** — tables powered by lasers
- **Robots** — boards for mining, woodcutting, farming, carrying, delivery, fighting, building and more
- **Requester, Zone Planner** — request deliveries and set the work area of robots

---

## Building

### Prerequisites

- JDK 17 (Gradle itself must run on Java 17 or 21; Java 25 does not work)
- An internet connection (Gradle downloads the dependencies)

### Build

```powershell
# Windows PowerShell
./gradlew.bat build
```

The output is written to `build/libs/`.

### Development setup

```powershell
# Generate IntelliJ IDEA run configurations
./gradlew.bat genIntellijRuns
```

### Data generation

```powershell
./gradlew.bat runData
```

Generated resources are written to `src/generated/resources/`. Commit them with the change.

### Running GameTests

```powershell
./gradlew.bat runGameTestServer
```

---

## Package Layout

```
com.peco2282.bcreborn
├── api/            — public API (stable interfaces)
├── common/         — shared registries, base classes and utilities
├── core/           — bcreborncore
├── transport/      — bcreborntransport
│   └── test/       — GameTests of every module
├── energy/         — bcrebornenergy
├── builders/       — bcrebornbuilders
├── factory/        — bcrebornfactory
├── silicon/        — bcrebornsilicon
└── robotics/       — bcrebornrobotics
```

---

## Development Status

Every feature of the original BuildCraft 7.1.x is implemented, except the few that are deliberately left out. Behaviour is covered by about 500 GameTests; screens and rendering were checked in a real client.

- [ROADMAP.md](ROADMAP.md) (Japanese) — state of each feature, differences from the original, what is left to check
- [docs/client-verification.md](docs/client-verification.md) (Japanese) — steps and pass criteria for checks in the client
- [docs/client-verification-results.md](docs/client-verification-results.md) — results of those checks

---

## License

BC Reborn is a modernization and continuation of concepts and code
derived from BuildCraft.

Copyright (c) 2011-2017, SpaceToad and the BuildCraft Team
Copyright (c) 2025-2026 peco2282

Show details [LICENSE](LICENSE)
