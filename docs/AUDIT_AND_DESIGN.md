# Review of version 2.9, asset inventory, research and design decisions

## 1. What was supplied

- `src.zip`: the original desktop Java (Swing) game "Ultimate Space Shooter" (ICS 201), with Kenney art, font and three sounds.
- `Gundam_CS526_v2.9_Arcade_Redesign.zip`: the previous Android version, its docs and two checks.
- The CS526 Student Procedural Manual (.docx).
- **Not supplied:** the original academic project report, earlier screenshots or videos, and versions other than 2.9.
  The report alignment (REPORT_ALIGNMENT.md) is therefore a checklist of what the report must say, not a line-by-line comparison.

A full copy of the original assets is kept in `original_assets/`, and the v2.9 zip remains the backup of the previous Android version.

## 2. Checking the previous developer's handoff

| Claim in the handoff | What was actually found |
|---|---|
| Full-screen arcade menu with original ship, starfield and font | Partly true. The XML existed, but the menu ship was the 69 × 53 px sprite stretched to a large ImageView (blurry), and the layout used hard-coded `marginTop` values for star decorations. |
| PLAY first, name dialog after PLAY | True. |
| Settings, How to Fly, Records, Pause and Game Over share a dark theme | Pause and Game Over were drawn on the Canvas with hand-placed hit boxes (`y>420&&y<484`), not real buttons; there was no Game Over screen, the app jumped to the records list. |
| Gameplay draws sprites without distorting them | Mostly true for individual sprites, but the world was fixed at 800 units tall and the width was recomputed **inside `onDraw` every frame**, while touch zones (pause at `y>732`) assumed 800. Power-ups and enemy bullets were plain circles with letters instead of the existing sprites. |
| Normal 0.70 speed, 2.8 s spawns, 1.65 s minimum, 900 points per level | True, and this was the core balance problem: levels were still **score-based**; combos multiplied score by up to ×5, so levels came faster the better you played. |
| XML/resource checks passed | XML parsed, but the source was written in very long one-line statements (GameEngine.update was one 60-line block), which students could not reasonably defend. |
| Room migration 1→2 | The migration was empty; it would work only if the old table matched exactly. Kept, now with `CREATE TABLE/INDEX IF NOT EXISTS`. |
| "No Lab 11 section in the manual" | **Incorrect.** The supplied manual has Lab 11 (AsyncTask / AsyncTaskLoader). |
| README "Android 5.0+" | Incorrect: `minSdk` was 23 (Android 6). It is now 24 (Android 7), matching the course lab projects. |
| No APK built | True; and v2.9 included no Gradle wrapper. |

Other problems found in v2.9: `setLayerType(LAYER_TYPE_SOFTWARE)` forced slow software drawing; touch movement
placed the target relative to the finger with a fixed −32 px offset (the ship could jump); a "broadcast demo" button
and a "read summary file" button in Settings existed only for checklist purposes; the game asked for a tutorial flag it never showed;
`best_score` was kept only in preferences.

## 3. Asset inventory

| Original file | Size | Used in v2.9? | Used now | Where |
|---|---|---|---|---|
| playerShip.png | 69×53 | yes | yes (traced to `vec_player_ship.xml`) | ship, menu, dialog, icon |
| enemy.png | 57×59 | yes | yes (traced to `vec_drone.xml`) | drones, red-tinted hunters |
| ufo.png | 64×64 | boss only | yes (traced to `vec_ufo.xml`) | gunships and mothership |
| playerBullet.png | 9×38 | yes | yes | shots, rapid-fire pickup |
| ufoBullet.png | 26×25 | **no** (circles drawn) | yes | enemy bullets (spinning) |
| shield3.png | 101×96 | partly | yes | shield bubble, shield pickup |
| playerLife.png | 33×26 | **no** | yes | hull icons in HUD, health pickup |
| playerShip_damage2.png | 69×53 | **no** | yes | damage overlay after first hit |
| playerShip_damage3.png | 70×53 | **no** | yes | damage overlay at 1 hull |
| background.png | 256×256 | yes | yes | tiled (not stretched) on every screen and in game |
| kenvector_future.ttf | — | yes | yes | titles, buttons, HUD |
| buttonBlue/Green/Red.png | 222×39 | no | no | replaced by XML button drawables (required); kept in `original_assets/` |
| cursor.png | 30×33 | no | no | a mouse cursor, no use on touch screens |
| sfx_laser1.ogg | 1.2 s | yes | yes | player shot |
| sfx_laser2.ogg | 1.2 s | as "hit" | yes | rapid-fire shot |
| sfx_lose.ogg | 0.65 s | yes | yes | game over |

v2.9 also stored the same images twice (`assets/` and `res/drawable-nodpi/`); now each lives once in `res/`.
Only three sounds existed, so nine short effects were generated for this project (see ASSETS_AND_LICENSES.md).
There is no music file, so there is no music setting.

## 4. Research on comparable games, and what was taken from it

Sources: store pages and reviews for Sky Force Reloaded, Galaxy Attack: Alien Shooter, Galaga strategy guides,
and mobile shoot-'em-up control discussions (shmups.system11.org, TouchArcade, itch.io devlogs).

| Observation | Applied in Gundam |
|---|---|
| Galaga: enemies enter in recognisable groups, and an attack is signalled (a brief flicker) before it commits. | Wave patterns (singles, rows, V formations, weavers, divers); gunships glow red 0.6 s before firing; flank attacks get 1.5 s of red arrows. |
| Galaxy Attack: a level is a few waves, enemies drop items, and some stages end with a boss with its own health bar. | Levels are 4–6 waves; drops; every 4th level ends with a mothership with a HUD health bar. |
| Sky Force Reloaded is praised for precise relative-drag controls; many mobile shooters are criticised when the ship sits under the finger. | Relative drag with adjustable sensitivity; the ship never goes under the finger or the HUD. |
| Players of mobile shooters complain when the thumb covers the ship or the controls. | HUD only at the top, pause button top-right, play area kept clear. |
| Sky Force reviews call the default difficulty hectic; newcomers prefer gentler starts. | Level 1 has only single drones and weavers; enemy fire starts at level 3; Normal was tuned with a simulated player (TESTING_REPORT.md). |
| Arcade menus put one large primary action over the game's art. | Main menu: tiled space, moving stars, large ship, one amber PLAY button, secondary actions below, best score in a panel. |

No artwork, logos or layouts from these games were copied; only general design principles were used.

## 5. Visual identity

- Palette taken from the sprites: deep navy space, ship blue `#36BBF5`, ship-stripe amber `#FFC23D` for the primary action
  and important numbers, enemy red `#EF5A47` for danger, hull green for repairs.
- Kenney "Future" font only for short uppercase labels; the system sans-serif for sentences, for readability.
- Chunky arcade buttons drawn in XML: a coloured face over a dark base that sinks when pressed.
- The same tiled original background, vignette and panel style on every screen.
- Deliberately avoided: neon glows, random gradients, emoji, badges and default Android widgets.

## 6. Biggest design decisions

1. **Rewrite rather than patch.** v2.9's logic was correct in places but unreadable. The new code is split into small classes and short methods.
2. **Wave-based levels.** Fixes the "levels fly by" problem at its root; combos only affect score.
3. **Fixed 1/120 s simulation steps.** Same speed at any refresh rate; tested.
4. **Uniform scale + growing world.** No black bars and no stretching on any screen; wide screens get a centred column.
   Landscape is supported (Android 16+ ignores orientation locks on tablets anyway).
5. **Vector ships.** Traced from the original sprites so they stay sharp on tablets.
6. **Settings that all do something.** Removed the demo-only buttons.
