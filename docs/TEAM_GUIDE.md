# Five-member responsibility and defence guide

This is a proposed split of the **final code** for learning and the viva. It does not claim who wrote
which part in earlier versions. Each member should still be able to run the whole app and trace one
button press end to end. Line counts are approximate, to show the load is balanced.

| Member | Area | Java (lines) | Main XML |
|---|---|---|---|
| 1 | Menu, navigation, Intents | MainActivity (155), GameSettings (102), ScreenUtils (50), StarfieldView (85) | activity_main (+ land), dialog_player_name, themes, styles, buttons |
| 2 | Game rules | GameEngine (492), WaveDirector (324), GameBalance (102), CollisionManager (71) + GameEngineTest (199) | — |
| 3 | Rendering, screen fitting, input | GameView (263), GameRenderer (295), HudRenderer (176), Sprites (103) | activity_game, vec_* drawables |
| 4 | Game objects, settings, help, audio | Player (85), Enemy (141), Boss (54), Bullet, PowerUp, Effect, GameObject, SettingsActivity (129), HelpActivity (57), HelpTopicFragment (44), SoundManager (91) | activity_settings, activity_help, fragment_help_* |
| 5 | Results, database, sharing, lifecycle | GameActivity (363), GameOverActivity (156), LeaderboardActivity (175), ScoreAdapter (88), ScoreRecord, ScoreDao, ScoreDatabase | activity_game_over, item_stat, activity_leaderboard, item_score, menu_filter |

Member 2 and Member 3 share the boundary `engine.update(dt)`; Member 4 and Member 2 share the game
objects (Member 4 explains *what* each object does, Member 2 *when* it is created and how it collides);
Member 5 owns the GameActivity lifecycle and the engine-to-Android events.

---

## Member 1: Main menu and Android navigation

**Files:** `MainActivity.java`, `GameSettings.java`, `ScreenUtils.java`, `StarfieldView.java`;
`res/layout/activity_main.xml`, `res/layout-land/activity_main.xml`, `dialog_player_name.xml`,
`values/themes.xml`, `values/styles.xml`, `values*/dimens.xml`, `drawable/btn_*.xml`.

**How it works**
- `onCreate` calls `setContentView`, finds each button with `findViewById` and attaches a click
  listener (lambda). LEADERBOARD, SETTINGS and HOW TO PLAY call `open(...)` → `startActivity(new Intent(this, X.class))`.
- PLAY → `showPilotDialog()`: inflates `dialog_player_name.xml` into an `AlertDialog`, pre-fills the
  last name and difficulty from `GameSettings`, and on LAUNCH calls `launch(...)`, which saves both and starts
  `GameActivity` with two **extras**: `EXTRA_PLAYER` and `EXTRA_DIFFICULTY`.
- `showBestScore()` runs in `onResume`, so the best score is fresh after returning from a game.
- `startShipAnimation()` uses two `ObjectAnimator`s (ship floats, engine glow flickers); they are cancelled in `onDestroy`.
- Responsive layout: one portrait layout, one `layout-land` layout, and bigger `dimens` in `values-sw600dp`
  for tablets. All sizes are `dp`, text is `sp`, and the content scrolls if it does not fit.
- `ScreenUtils.enterImmersive` hides the status and navigation bars; `padForCutout` keeps content clear of a notch.
- Buttons use XML `selector` + `layer-list` drawables: a coloured face over a darker base; when pressed the
  face moves down 3 dp; when focused (keyboard/D-pad) it gets a white outline.

**Likely questions**
- *Explicit vs implicit Intent?* Explicit names the target class (`GameActivity.class`); implicit names an
  action (`ACTION_SEND`) and Android finds apps that can do it.
- *Why ask for the name only after PLAY?* The main screen stays a game menu; a returning player just taps LAUNCH.
- *What happens with an empty name?* `launch()` uses "PILOT".
- *Why is there no ActionBar?* The theme's parent is `Theme.AppCompat.NoActionBar`; each screen draws its own header.
- *What is `MODE_PRIVATE`?* The preferences file can only be read by this app.

**Demo:** launch → show the animated menu → rotate to landscape → PLAY → type a name, pick HARD → LAUNCH.

---

## Member 2: Core game rules

**Files:** `game/GameEngine.java`, `game/WaveDirector.java`, `game/GameBalance.java`,
`game/CollisionManager.java`, `game/GameListener.java`, `test/.../GameEngineTest.java`.

**How it works**
- `GameEngine.update(frameSeconds)` adds the frame time to an accumulator and runs fixed 1/120 s steps,
  so speed does not depend on the screen's refresh rate.
- `step(dt)`: move player → `autoFire()` → `director.update(dt)` → move everything → `CollisionManager.checkAll`
  → remove dead objects → level finished? → `finishLevel()` (bonus + supply drop + break) → `startNextLevel()`.
- `WaveDirector` turns a level number into a plan of waves (`buildPlan`), chooses only patterns allowed at that
  level (`allowedPatterns`), spawns a group every spawn interval, waits until the screen is clear, pauses, and
  repeats. Side attacks and the boss show a warning first.
- `GameBalance` holds every number in arrays indexed by difficulty `[EASY, NORMAL, HARD]`.
- Collision is circle against circle: `dx² + dy² < (r1 + r2)²` (`GameObject.overlaps`).
- `hitPlayer` ignores hits during invulnerability (1.8 s), lets the shield absorb hits, resets the combo, and ends
  the game at 0 hull.
- Score: enemy points × combo multiplier (×2 from 3 quick kills, ×3 from 6). Combos never change the level.

**Likely questions**
- *Why did you stop using score thresholds for levels?* Combos and big enemies made score grow faster and faster,
  so levels went by too quickly. Waves give every level a predictable length (about 50 s on Normal).
- *What is `dt` and why fixed steps?* Seconds since the last frame. Fixed steps make collisions and timers behave
  the same at 30, 60 or 120 fps (tested in `gameSpeedIsTheSameAt30And120FramesPerSecond`).
- *How do you stop unfair spawns?* Enemies always start above the top edge or outside the sides; flank attacks use
  lanes above the player's flying area and are announced 1.5 s earlier; enemy bullets are capped per difficulty.
- *Why doesn't the engine import Android?* So JUnit can test it without an emulator, and so drawing and rules
  can be changed separately.

**Demo:** run `GameEngineTest` (19 tests) in Android Studio; then show `GameBalance` and change one number live.

---

## Member 3: Rendering, screen fitting and touch

**Files:** `GameView.java`, `GameRenderer.java`, `HudRenderer.java`, `Sprites.java`;
`layout/activity_game.xml`, `drawable/vec_player_ship.xml`, `vec_drone.xml`, `vec_ufo.xml`, `drawable-nodpi/*`.

**How it works**
- `GameView` is a custom `View`. `onDraw` → `engine.update(dt)` → `drawFrame` → `postInvalidateOnAnimation()`.
- `layoutWorld()` picks **one** scale for x and y (`min(width/480, height/800)`), so the world is never stretched,
  and grows the world to the screen's shape, so there are no black bars. Wide screens get a centred column ≤ 720 units.
- `drawFrame` scales the Canvas once; everything after that is drawn in world units.
- `GameRenderer` draws the scrolling space texture, stars, enemies (with a red glow before a gunship fires),
  bullets, pickups, the ship (blinking while invulnerable, damage overlays from the original sprite sheet),
  the shield bubble, explosions and "+30" labels.
- `HudRenderer` draws score, level, wave x/y, hull icons, shield/rapid-fire timers, combo, boss bar and banners.
- `Sprites` renders the vector ships into bitmaps at the exact on-screen size, keeping their aspect ratio.
- Touch: relative drag, tracking one pointer id (`onTouchEvent`, `startTracking`, `trackMove`).
- Feedback: `showDamage()` → short screen shake and red flash (turned off by "Reduced visual effects").

**Likely questions**
- *Why a custom View instead of XML for the game?* The picture changes every frame; XML is for static screens.
- *How do touch coordinates become game coordinates?* Divide the pixel movement by `scale` (then × sensitivity).
- *Why relative movement?* The finger never covers the ship and the ship never jumps to where you touch.
- *How is the notch handled?* Window insets: `setTopInset` pushes the HUD down by the cut-out height.

**Demo:** run on a phone and a tablet emulator, rotate during a game (it pauses and re-fits), show the HUD.

---

## Member 4: Game objects, settings, help and audio

**Files:** `game/GameObject.java`, `Player.java`, `Enemy.java`, `Boss.java`, `Bullet.java`, `PowerUp.java`, `Effect.java`;
`SettingsActivity.java`, `HelpActivity.java`, `HelpTopicFragment.java`, `SoundManager.java`;
`layout/activity_settings.xml`, `activity_help.xml`, `fragment_help_*.xml`, `view_screen_header.xml`, `res/raw/*`.

**How it works**
- Inheritance: `GameObject` (position, radius, `overlaps`) → `Player`, `Enemy` (→ `Boss`), `Bullet`, `PowerUp`.
- `Enemy` has a `Type` (looks/toughness) and a `Movement` (path). Each path is one formula:
  straight `y += vy·dt`; weave `x = startX + sin(age·2.2)·70`; diagonal bounces off the sides; hunter steers toward the player
  only while above it; gunship descends, strafes, fires a few shots, then leaves.
  From level 5 some drones are armed (`armSingleShot`): one aimed shot, with the same red glow first.
- An enemy that slips past the bottom calls `hitPlayer` (one hull point); see `GameEngine.removeDeadObjects`.
- `Boss.update` enters, sweeps with `sin`, fires a fan of 3 or 5 bullets, and adds an aimed shot below half health.
- `PowerUp.chooseType` only offers health when the player is damaged.
- Settings: difficulty, sound on/off, volume, vibration, reduced effects, touch sensitivity. Each listener saves at once
  through `GameSettings` (SharedPreferences). Every setting is read by the game.
- Help: four tabs (a `RadioGroup`). Each tab replaces `HelpTopicFragment.newInstance(topic)` in a container; the topic
  is passed in the fragment's arguments `Bundle`.
- `SoundManager`: one `SoundPool` with 12 effects, a minimum gap per sound (rapid fire cannot pile up), volume from
  Settings, `autoPause` in `onPause`, `release()` in `onDestroy`.

**Likely questions**
- *Why SoundPool and not MediaPlayer?* SoundPool is for many short effects with low delay; MediaPlayer is for long
  music. There is no music track, so there is no music setting.
- *What does the fragment argument give you?* After rotation Android recreates the fragment and the topic survives.
- *What happens if sound is off?* `play()` returns immediately.

**Demo:** change the volume (a sample plays), turn on reduced effects, then play and get hit (no shake);
open How to Play and switch tabs.

---

## Member 5: Results, database, sharing and lifecycle

**Files:** `GameActivity.java`, `GameOverActivity.java`, `LeaderboardActivity.java`, `ScoreAdapter.java`,
`data/ScoreRecord.java`, `data/ScoreDao.java`, `data/ScoreDatabase.java`;
`layout/activity_game_over.xml`, `item_stat.xml`, `activity_leaderboard.xml`, `item_score.xml`, `menu/menu_filter.xml`.

**How it works**
- `GameActivity` logs every lifecycle callback (tag `GundamLifecycle`). `onPause` pauses the game and shows the pause menu;
  `onResume` keeps it paused until the player taps RESUME. `onSaveInstanceState` saves level, score, hull, kills, best combo
  and time; after recreation the level restarts from its first wave with that progress.
- A `BroadcastReceiver` for `ACTION_AUDIO_BECOMING_NOISY` is registered in `onResume` and unregistered in `onPause`:
  unplugging headphones pauses the game.
- `GameActivity` implements `GameListener`: engine events become sounds and vibration.
- At game over, an explicit Intent carries score, level, kills, combo and seconds to `GameOverActivity`.
- `GameOverActivity` saves the result **only when `savedInstanceState == null`**, so rotating the screen can never insert
  the same score twice. The insert runs on a background executor; a Toast confirms on the UI thread.
- Room: `ScoreRecord` is the table `game_results` (id, player_name, score, level_reached, difficulty, played_at);
  `ScoreDao` has insert, top-100 (all or by difficulty), best score, delete. The database keeps version 2 and the
  file name from v2.9, so saved scores survive the update.
- `LeaderboardActivity`: RecyclerView + `ScoreAdapter`, empty-state message, PopupMenu filter, long-press context menu
  (share / delete) and a confirmation `AlertDialog` before deleting.
- Share: `Intent.ACTION_SEND` + `Intent.createChooser` (implicit Intent).

**Likely questions**
- *Why Room instead of SQLiteOpenHelper?* It is what Lab 9 teaches; queries are checked at compile time and rows map to objects.
- *Why not run the query on the main thread?* Room forbids it; disk access could freeze the screen.
- *Why does RecyclerView need an Adapter?* The adapter creates row views and fills them; RecyclerView reuses rows while scrolling.
- *What happens when you rotate on the Game Over screen?* The result is shown again from the Intent, but not saved again.

**Demo:** finish a game → Game Over → SHARE → LEADERBOARD → filter NORMAL → long-press → delete → confirm.
Close the app completely and reopen: the scores are still there.

---

## Questions the instructor may ask anyone

- **Activity lifecycle order when opening Settings from the menu?** Menu `onPause` → Settings `onCreate/onStart/onResume` → Menu `onStop`.
- **What is the game loop?** `onDraw` → `update(dt)` → draw → request the next frame.
- **How is difficulty different?** Only numbers in `GameBalance`: spawn interval, speed, bullet cap, hull, timers, waves per level.
- **How do you keep Normal fair?** Single drones first, enemy fire only from level 3 (drones from level 5), warnings before flank attacks and every enemy shot, 1.8 s invulnerability after a hit,
  a supply capsule after every level, bullet caps; checked with a simulated player (see TESTING_REPORT.md).
- **Why no Service?** Nothing in the game must run when the app is not visible; sounds stop when you leave.
- **Why no location?** A space shooter has no use for it, so no permission is requested.
