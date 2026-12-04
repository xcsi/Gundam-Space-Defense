# GUNDAM — Space Defense

**Take control. Fight the invasion. Survive the next wave.**

Gundam is a 2D arcade space shooter for Android, inspired by classic space combat games. Dodge incoming attacks, destroy enemy formations, collect power-ups, and fight your way through increasingly challenging levels.

Every battle is a chance to beat your high score.

## Game Features

- **Space Combat:** Battle enemy spaceships and powerful bosses.
- **Free Movement:** Navigate the battlefield in multiple directions.
- **Automatic Shooting:** Focus on movement and survival.
- **Progressive Difficulty:** Face increasingly challenging enemy waves.
- **Power-ups:** Collect shields, health, and rapid-fire upgrades.
- **Difficulty Modes:** Easy, Normal, and Hard.
- **Local Leaderboard:** Save scores and challenge your personal best.
- **Offline Gameplay:** No internet connection or account required.
- **Custom Settings:** Personalize your gameplay experience.
- **Responsive Interface:** Designed for Android phones and tablets.

## Controls

| Action            | Control              |
| ----------------- | -------------------- |
| Movement          | Touch and drag       |
| Shooting          | Automatic            |
| Pause             | In-game pause button |
| Keyboard movement | WASD or arrow keys   |
| Keyboard pause    | P or Esc             |

## Getting Started

### Requirements

- Android Studio
- Android SDK 37
- Android 7.0 or later
- Android device or emulator

### Installation

Clone the repository:

```bash
git clone https://github.com/xcsi/Gundam-Space-Defense.git
```

1. Open the project in Android Studio.
2. Wait for Gradle synchronization.
3. Connect an Android device or launch an emulator.
4. Build and run the application.
5. Start your first mission.

## Built With

| Technology        | Purpose                        |
| ----------------- | ------------------------------ |
| Java              | Application and gameplay logic |
| XML               | User interface design          |
| Android Canvas    | Real-time 2D rendering         |
| Room / SQLite     | Local database                 |
| RecyclerView      | Leaderboard                    |
| SharedPreferences | Game settings                  |
| Android Intents   | Screen navigation              |
| Gradle            | Build management               |
| JUnit             | Unit testing                   |

## Behind the Game

Gundam is built using native Android technologies without relying on external game engines.

The game engine manages movement, enemies, collisions, projectiles, scoring, and level progression. Rendering, audio, interfaces, and database operations are organized into separate components.

## Project Structure

```text
Gundam-Space-Defense/
├── app/
│   └── src/
│       ├── main/
│       │   ├── java/
│       │   ├── res/
│       │   └── AndroidManifest.xml
│       └── test/
├── gradle/
├── original_assets/
├── tools/
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## Game Inspiration

Inspired by classic and modern arcade shooters:

- Galaga
- Space Invaders
- Sky Force Reloaded
- Galaxy Attack: Alien Shooter
- 1945 Air Force

## Asset Credits

Space-shooter graphics and fonts are based on Kenney's Space Shooter Redux asset collection.

- **Creator:** Kenney
- **Website:** https://www.kenney.nl/
- **License:** Creative Commons Zero (CC0)

## Feedback

Suggestions, bug reports, and gameplay feedback are welcome through GitHub Issues.

---

**The next wave is waiting. How long can you survive?**
