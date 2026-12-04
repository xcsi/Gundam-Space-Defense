# Architecture

The app has two halves:

- **Android side** (`com.example.gundam`): six Activities with XML layouts, one Fragment,
  the Canvas `GameView`, two renderers, sound and settings helpers.
- **Game rules** (`com.example.gundam.game`): plain Java. No Activity, View, Canvas or Context
  is imported, so the rules can be unit-tested on a laptop.
- **Data** (`com.example.gundam.data`): Room entity, DAO and database for the leaderboard.

## Navigation

```
MainActivity ──PLAY──► [pilot dialog] ──explicit Intent (player, difficulty)──► GameActivity
   │                                                                             │
   ├──► LeaderboardActivity ◄──────────────┐                    round over:      │
   ├──► SettingsActivity                   │       explicit Intent (score, level,│
   └──► HelpActivity ─► HelpTopicFragment  │       kills, combo, seconds)        ▼
                         (4 tabs)          └──────────────────────────── GameOverActivity
                                                                          │  ├─ PLAY AGAIN ► GameActivity
                                                                          │  ├─ SHARE ► ACTION_SEND chooser
                                                                          │  └─ MAIN MENU ► back to MainActivity
```

GameActivity calls `finish()` when it opens Game Over, so Back from Game Over returns to the menu,
not to a dead game.

## Class diagram (simplified)

```
                 GameObject  (x, y, radius, alive, overlaps())
                /     |      \         \
           Player   Bullet   Enemy    PowerUp
                               |
                              Boss

GameEngine ──owns──► Player, ArrayList<Enemy>, ArrayList<Bullet> ×2, ArrayList<PowerUp>, ArrayList<Effect>
     │ uses ──────► WaveDirector   (what spawns, when; levels = waves)
     │ uses ──────► CollisionManager (who hit whom)
     │ reads ─────► GameBalance     (every tuning number)
     └ calls ─────► GameListener    (interface, implemented by GameActivity: sounds, vibration)

GameActivity ──► GameView ──► GameRenderer (world)   ──► Sprites (bitmaps)
                     │   └──► HudRenderer  (HUD, banners)
                     └ calls engine.update(dt), engine.movePlayerBy(dx, dy)

GameOverActivity / LeaderboardActivity ──► ScoreDatabase ──► ScoreDao ──► ScoreRecord (table game_results)
LeaderboardActivity ──► ScoreAdapter (RecyclerView)
Every Activity ──► GameSettings (SharedPreferences), ScreenUtils (full screen)
```

## The game loop

1. `GameView.onDraw()` measures the real time since the last frame (`System.nanoTime()`).
2. It calls `engine.update(dt)`. The engine adds `dt` to an accumulator and runs as many fixed
   **1/120 s** steps as fit. A 60 Hz phone runs 2 steps per frame, a 120 Hz phone 1 step,
   so speed is the same on every screen. One frame can count for at most 0.1 s, so a freeze
   never makes the game jump ahead.
3. One step: move the player toward its target → auto-fire → `WaveDirector.update` (spawns)
   → move everything → `CollisionManager.checkAll` → remove dead/off-screen objects →
   check "level finished".
4. `GameView` draws the frame, then asks Android for the next one with `postInvalidateOnAnimation()`.
   When paused, it simply stops asking.

## Levels are waves, not points

`WaveDirector` gives every level a fixed list of waves (Easy 4, Normal 5, Hard 6; boss levels
2 waves plus the mothership). A wave spawns a few groups, one group every *spawn interval*
(Normal: 2.6 s on level 1, getting shorter by 5% per level down to 1.5 s). When the wave's
enemies are all gone there is a calm gap (Normal 2.6 s), then the next wave. After the last wave:
"SECTOR CLEAR", a bonus, a guaranteed supply capsule and a 3.5 s break. Score and combos can
never change the level.

New behaviour is introduced gradually: level 1 has single drones and weavers only, level 2 adds
diagonal divers and rows, level 3 adds V formations and gunships (first enemy fire), level 4 is
the first mothership, level 5 adds hunters, armed drones (some drones fire one aimed shot) and
more gunships (3 per wave, twice as likely), level 6 adds flank attacks (Hard: hunters at 3,
flank attacks at 4).

## Damage

`GameEngine.hitPlayer` is the only place the hull goes down. It is called for an enemy bullet, an
enemy that rams the ship, and an enemy that slips past the bottom of the screen
(`GameEngine.removeDeadObjects`). The shield and the 1.8 s invulnerability after a hit block all three.
Enemies leaving through the left or right side cost nothing.

## Fitting every screen without stretching

`GameView.layoutWorld()`:

```
scale       = min(viewWidth / 480, viewHeight / 800)   // one scale for x AND y
worldWidth  = viewWidth  / scale                       // at least 480 units
worldHeight = viewHeight / scale                       // at least 800 units
playWidth   = min(worldWidth, 720)                     // centred column on very wide screens
```

Because x and y use the same scale, nothing is ever stretched, and because the world grows to the
screen's shape there are no black bars: a tall 20:9 phone simply shows more space above the ship.
On a tablet in landscape the action stays in a centred column (outlined by thin blue edges) while
the background fills the whole display.

Ships are vector drawables traced from the original sprites; `Sprites.prepareShips(scale)` draws
them into bitmaps of exactly the on-screen size, so they stay sharp on tablets. Every sprite is drawn
with its original width/height ratio (`Sprites.heightFor`).

The camera cut-out is handled with window insets: `GameActivity.handleCutout()` moves the pause button
and tells `GameView` how far to push the HUD down. Other screens use `ScreenUtils.padForCutout()`.

## Touch control

Relative dragging (as in Sky Force Reloaded): the first touch records the finger position; each move
adds the finger's movement (÷ scale × sensitivity) to the ship's target. The ship moves toward the target
at up to 1300 units/s, so it can never teleport. The target is clamped to the play area: never under the
HUD, never off the bottom or sides. Lifting one of two fingers hands control to the other without a jump.

## Threads

- Game loop: the UI thread, driven by Android's frame callbacks (no extra thread to synchronise).
- Database: one background thread per screen (`Executors.newSingleThreadExecutor()`); results are posted
  back with a main-thread `Handler`. This replaces the deprecated `AsyncTask` from Lab 11.
