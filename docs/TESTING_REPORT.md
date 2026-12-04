# Testing report (version 3.0, 3 December 2026)

Everything below actually ran. Anything that did not run is listed as **not verified**.

## 0. Changes after version 3.0 (4 December 2026)

Eight files changed after the v3.0 build. These changes were checked with the unit tests and the balance
simulator in the cloud workspace, then built in Android Studio and played on the emulator (section 2, 4 December 2026).

| Change | Files | Why |
|---|---|---|
| QUIT from the pause menu now opens Game Over when the round has points, so the result is saved; RESTART keeps the best score | `GameActivity` | Quitting used to discard the score, so the menu's BEST stayed at 000000 |
| An enemy that slips past the bottom of the screen costs one hull point (shield and the 1.8 s invulnerability still block it; enemies leaving through the sides cost nothing) | `GameEngine` | Letting enemies through had no cost |
| From level 5 some drones carry one aimed shot (18% / 28% / 38% by difficulty, +4% per level, at most double); they glow red first and never fire when close to the player | `Enemy`, `WaveDirector`, `GameBalance` | Playtesting found almost no enemy fire after level 4 |
| From level 5 gunship waves are twice as likely and bring 3 gunships instead of 2 | `WaveDirector` | Same |
| A gunship's first shot comes 0.6 s after it stops (was 1.2 s) | `WaveDirector`, `GameBalance` | Gunships were usually destroyed before firing |
| How to Play texts for damage, drones and gunships | `strings.xml` | Explain the new rules |
| 4 new unit tests (19 in total) | `GameEngineTest` | Cover the new rules |
| Hunter icon on How to Play uses `app:tint` instead of `android:tint` | `fragment_help_enemies.xml` | The only Android Lint error |

## 1. Build verification on the team's Windows PC (Android Studio 2026.1.3)

| Check | Result |
|---|---|
| Gradle Sync (Gradle 9.5.0, AGP 9.3.3, compileSdk 37) | **Pass** |
| First `Run` build (`assembleDebug`) | **Pass**, 2 min 19 s, APK produced |
| Build › Clean and Assemble Project with Tests | **Pass**; 2 javac warnings found (Room "multiple constructors" on `ScoreRecord`, deprecated `vibrate(long)` in `GameActivity`) |
| Warnings fixed (`@Ignore` constructor, `getSystemService(Vibrator.class)`, `@SuppressWarnings` on the pre-Android-8 call), rebuilt | **Pass, 0 warnings** |
| Gradle `testDebugUnitTest` | **15 / 15 tests passed**, run twice (before and after balance tuning) |
| Final APK contains the tuned engine | Checked: `BOSS_FAN_SIZE` / `BULLET_REFERENCE_HEIGHT` present in `classes3.dex` |
| Android Lint (Code › Inspect Code, whole project, 4 December 2026) | First run: **1 error**, `app:tint` should be used on ImageView (`fragment_help_enemies.xml`, the red hunter icon). Fixed by using `app:tint` / `app:tintMode`. Second run: **0 errors**; Lint warnings: Correctness 5, Internationalization 2, Performance 16, plus others (none blocks the build). |

The APK delivered with the project is the debug build from this PC (`app-debug.apk`, 4.37 MB).

## 2. Runtime verification

### 2a. 4 December 2026: **passed** (manual test by the team)

The app with the changes in section 0 was built in Android Studio and run on the "Medium Phone (2)" emulator
(API 37.1), and on a physical Android phone. A team member went through all 11 steps of the checklist below and every step behaved as described,
including the new rules: armed drones from level 5, a hull point lost when an enemy escapes at the bottom, and
QUIT saving the score so BEST updates on the menu.

Rotation (step 2) was confirmed on the physical phone and on a teammate's emulator. On one other emulator the
screen did not rotate; the likely cause is that emulator's auto-rotate setting (Quick Settings → Auto-rotate), not the app.

**Still not verified:** a tablet emulator (Pixel Tablet).
Add screenshots of each screen to the written report.

### 2b. 3 December 2026: blocked (version 3.0)


`Run ▶` on the "Medium Phone" emulator (API 37.1, x86_64) ended with *"Emulator failed to connect within 5 minutes"*.
Android Studio then showed *"Disk space low: less than 50 MiB is left on the system partition (Windows C:)"*, and the
emulator process stayed stuck. Memory use was also 88%. The emulator cannot boot without free space on C:.

Steps tried: Run; Device Manager start; Cold Boot (refused: "already running as process 18812"); Task Manager
(could not be operated remotely). Nothing was deleted on the PC.

**Not verified until the emulator runs:** app launch, Logcat errors, real screenshots of every screen, phone/tablet/
landscape rendering, touch feel, audio playback, database persistence across restarts, the share chooser, lifecycle
pause/resume, and live play in Easy/Normal/Hard. No screenshot in the documentation is presented as a runtime capture.

### Checklist to run once C: has space

1. Launch → main menu fills the screen (no bars), title/ship/PLAY visible, best score shows `000000`.
2. Rotate → landscape menu. Tablet AVD (Pixel Tablet) → larger sizes.
3. PLAY → dialog; empty name → "PILOT"; long name stops at 12 characters; keyboard "Go" launches.
4. Level 1 banner; drag from anywhere moves the ship without jumping; cannot fly under the HUD or off screen.
5. Get hit → flash, shake, vibration, blink for 1.8 s, damage overlay on the ship.
6. Pause button, Back, Home → all pause. RESUME continues. SOUND toggle works.
7. Reach level 3 (gunship glow before each shot), level 4 (WARNING, mothership bar), level 5 (some drones glow red and fire once; more gunships).
   Let an enemy pass the bottom → one hull point lost. Pause → QUIT with points → Game Over screen, then BEST on the menu updates.
8. Game Over → stats, "Saved to leaderboard" Toast, rotate → no second record.
9. SHARE → chooser. LEADERBOARD → row, FILTER, long-press → delete → confirm.
10. Settings: each switch; restart app; values kept. Reduced effects → no shake/flash.
11. Logcat filter `GundamLifecycle` shows the callbacks; no `E/AndroidRuntime`.

## 3. Unit tests (JUnit, `app/src/test/.../GameEngineTest.java`)

v3.0: 15 / 15 passed on the team PC and in the cloud workspace. After the changes in section 0: **19 / 19 passed in the cloud workspace**; re-run `gradlew test` in Android Studio to confirm.

| Test | What it proves |
|---|---|
| scoreAloneNeverChangesTheLevel | 50 000 points still level 1: levels are not score-based |
| firstLevelLastsAtLeastHalfAMinuteEvenWhenEveryEnemyIsShotQuickly | Even instant kills cannot rush level 1 (> 30 s) |
| invulnerabilityPreventsRepeatedDamageFromOneCollision | One collision = one hull point |
| shieldBlocksDamage / healthNeverGoesAboveMaximum | Pickups behave |
| enemiesAlwaysSpawnAboveTheScreenOrOutsideTheSides | No enemy appears on top of the player (2 minutes on Hard) |
| sideAttacksStayAboveThePlayersArea | Flank lanes are above the player's zone |
| gameSpeedIsTheSameAt30And120FramesPerSecond | Same enemies, score and time at 30 fps and 120 fps |
| aLongFreezeDoesNotMakeTheGameJumpAhead | A 5 s hitch advances at most 0.1 s |
| playerCannotLeaveThePlayArea / playerMovesSmoothlyInsteadOfTeleporting | Touch bounds and no jumps |
| harderModesSpawnMoreOften | Easy > Normal > Hard intervals; Normal is 2.5–3.0 s |
| bossAppearsOnlyOnEveryFourthLevel, comboMultiplierAffectsScoreButNotLevel, gameEndsWhenHealthRunsOut | Rules |
| enemyThatSlipsPastTheBottomCostsOneHullPoint | An enemy escaping at the bottom costs one hull point (new) |
| enemyLeavingThroughTheSideCostsNothing | Flank runners leaving sideways cost nothing (new) |
| dronesOnlyCarryShotsFromLevelFive | No armed drones before level 5 on any difficulty (new) |
| anArmedDroneFiresExactlyOnce | An armed drone fires one shot only (new) |

## 4. Balance measured by simulation

Because the emulator was blocked, balance was measured by playing the **real engine code** with a simple
simulated player (`tools/BalanceSim.java`): it aims under the lowest enemy, re-decides every ~0.25 s, dodges bullets
and enemies only some of the time, and collects capsules. 40 runs per difficulty, 2 screen shapes.
It is a stand-in for an average player, not a human playtest.

Normal, 16:9 phone (world 480 × 800):

| Level | 1 | 2 | 3 | 4 (boss) | 5 | 6 | 7 | 8 (boss) |
|---|---|---|---|---|---|---|---|---|
| Average length (s) | 49 | 46 | 44 | 37 | 47 | 49 | 54 | 41 |
| Hits taken per run | 0.00 | 0.00 | 0.00 | 0.85 | 0.03 | 0.03 | 0.10 | 1.38 |
| Runs still alive after it (of 40) | 40 | 40 | 40 | 39 | 39 | 39 | 39 | 34 |

- Level 1 on Normal: a new enemy group every 3.1 s on average (including wave gaps); spawn interval setting 2.6 s.
- Easy: levels 36–50 s, no simulated player died in 12 levels.
- Hard: regular levels 44–52 s with very few hits; the motherships are the real test (about half of the simulated runs
  end at the first mothership on a 16:9 screen; 15% on a tall 20:9 screen).
- Tuning made from these runs: waves per level raised to 4/5/6 so Normal levels land in the 45–60 s target; enemy
  bullet speed scaled to screen height (on short screens the boss was much harder than on tall ones); boss fan
  reduced to 3/4/4 bullets, Hard boss fire every 2.3 s, boss health growth per boss lowered to +25%.

### After the changes in section 0

Same simulator, same 40 runs, Normal, 16:9 (world 480 × 800):

| Level | 1 | 2 | 3 | 4 (boss) | 5 | 6 | 7 | 8 (boss) | 12 (boss) |
|---|---|---|---|---|---|---|---|---|---|
| Hits taken per run, v3.0 | 0.00 | 0.00 | 0.05 | 0.78 | 0.03 | 0.03 | 0.05 | 1.00 | 1.72 |
| Hits taken per run, now | 0.00 | 0.03 | 0.05 | 0.70 | 0.30 | 0.28 | 0.51 | 0.89 | 1.94 |
| Runs still alive after it (of 40), now | 40 | 40 | 40 | 40 | 40 | 39 | 38 | 37 | 23 |

- Levels 1–4 are unchanged in practice; the new pressure starts at level 5, as intended. Level lengths stay at 36–54 s.
- Easy: still no simulated player died in 12 levels. Hard: 26 of 40 runs pass level 7 (25 before).
- Enemy shots per level, Normal, level 7 (12 runs, stationary player): about 5 before, about 10 now.

**Still to confirm by hand:** whether Normal *feels* fair to a human with a finger on a real phone.
