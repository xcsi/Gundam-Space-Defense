# Assets and licences

## From the original game (Kenney, CC0)

The original desktop game credits **Kenney (www.kenney.nl)** for its graphics and font
(see `original_assets/help.txt`). These files match Kenney's *Space Shooter Redux* pack, which Kenney
publishes under **Creative Commons Zero (CC0)**: free to use, modify and share, including commercially.
Credit is not required, but we keep it.

| In the app | Original file |
|---|---|
| `res/drawable/vec_player_ship.xml` | playerShip.png, traced to a vector by `tools/vectorize.py` |
| `res/drawable/vec_drone.xml` | enemy.png, traced |
| `res/drawable/vec_ufo.xml` | ufo.png, traced |
| `res/drawable-nodpi/sprite_player_bullet.png` | playerBullet.png |
| `res/drawable-nodpi/sprite_enemy_bullet.png` | ufoBullet.png |
| `res/drawable-nodpi/sprite_life.png` | playerLife.png |
| `res/drawable-nodpi/sprite_shield.png` | shield3.png |
| `res/drawable-nodpi/sprite_damage_light.png` / `_heavy.png` | playerShip_damage2.png / _damage3.png |
| `res/drawable-nodpi/space_tile.png` | background.png |
| `res/font/kenvector_future.ttf` | kenvector_future.ttf |
| `res/raw/sfx_laser1.ogg`, `sfx_laser2.ogg`, `sfx_lose.ogg` | same names; these match the "Bonus" sounds of the same Space Shooter Redux pack (CC0). help.txt credits Kenney only for graphics and fonts, so the team should confirm where the sounds came from. |

The `GameEngine` class name and idea of an engine come from the course instructor's desktop template credited in
`help.txt`; the Android engine here is new code.

## Made for this project (CC0, released with the game)

| File | How it was made |
|---|---|
| `sfx_explosion`, `sfx_explosion_big`, `sfx_enemy_hit`, `sfx_damage`, `sfx_pickup`, `sfx_shield`, `sfx_level_clear`, `sfx_warning`, `sfx_click` (`.ogg`) | Generated from simple waveforms (noise bursts, tones, arpeggios) by `tools/make_sfx.py`, encoded with Ogg Vorbis |
| Launcher icon (`mipmap-*/ic_launcher.png`, adaptive icon) | The traced player ship on a navy tile |
| All XML drawables (buttons, panels, icons) | Written by hand |

No third-party music, fonts or images were downloaded.
