# Gundam: Space Defense (CS526, version 3.0)

A 2D vertical space shooter for Android, written in Java with XML layouts.
You fly the team's original Kenney fighter, destroy waves of drones, gunships and a
mothership, collect hull repairs, shields and rapid fire, and save your score
to a local leaderboard.

## Build and run

1. Android Studio (tested with 2026.1.3 "Quail 3") → **File › Open** → choose this `Gundam` folder.
2. Let Gradle Sync finish. The project uses the same toolchain as the course lab projects:
   Gradle 9.5.0 (wrapper included), Android Gradle Plugin 9.3.3, compileSdk/targetSdk 37, minSdk 24, Java 11.
3. Pick an emulator or phone and press **Run ▶**.
4. Unit tests: open `app/src/test/java/.../GameEngineTest.java` and press the green run arrow,
   or run `gradlew test` in a terminal.

Do not copy `local.properties` between computers; Android Studio creates it with your own SDK path.

## What is where

| Folder | Contents |
|---|---|
| `app/src/main/java/com/example/gundam/` | Activities, the Canvas `GameView`, renderers, sound, settings |
| `app/src/main/java/com/example/gundam/game/` | The game rules in plain Java (no Android classes) |
| `app/src/main/java/com/example/gundam/data/` | Room database: entity, DAO, database |
| `app/src/main/res/` | XML layouts, drawables, the original sprites, sounds, font |
| `app/src/test/` | JUnit tests for the game rules |
| `docs/` | Team guide, architecture, lab mapping, testing report, report corrections, assets |
| `tools/` | Scripts used to trace sprites, generate the extra sounds and simulate balance |
| `apk/` | Debug APK built in Android Studio on the team PC |
| `original_assets/` | Untouched copy of the original desktop game's images, sounds, font and help text |

## Controls

Touch anywhere and drag: the ship moves by the same distance as your finger, so the finger never
covers the ship. Firing is automatic. Pause with the button at the top right, the Back
gesture, or **P / Esc** on an emulator keyboard (arrow keys or WASD also fly the ship).

## Documentation

- [docs/TEAM_GUIDE.md](docs/TEAM_GUIDE.md): what each of the five members owns, and how to defend it
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): class and navigation diagrams, the game loop, screen fitting
- [docs/LAB_MAPPING.md](docs/LAB_MAPPING.md): which CS526 lab concepts are used, and where
- [docs/TESTING_REPORT.md](docs/TESTING_REPORT.md): what was tested, how, and what is still open
- [docs/REPORT_ALIGNMENT.md](docs/REPORT_ALIGNMENT.md): what the written project report must say now
- [docs/AUDIT_AND_DESIGN.md](docs/AUDIT_AND_DESIGN.md): review of version 2.9, asset inventory, game research, design decisions
- [docs/ASSETS_AND_LICENSES.md](docs/ASSETS_AND_LICENSES.md): where every image, sound and font comes from
