# CS526 lab concepts used in Gundam

Based on the supplied *CS526 Student Procedural Manual (Session Plan)*. Only concepts that serve the
game are used; nothing was added just to tick a box.

| Lab | Concept in the manual | Where it is in Gundam | How to show it |
|---|---|---|---|
| 1 | Project structure, Button, `findViewById`, click listeners | `MainActivity.onCreate` (four menu buttons), every Activity | Tap any menu button |
| 2 | XML layouts, TextView, ImageView, Toast | All `res/layout/*.xml`; ship `ImageView` on menu, help sprites; Toasts in `GameOverActivity.saveResult`, `LeaderboardActivity.deleteRecord`, `GameActivity.noisyReceiver` | Finish a game ("Saved to leaderboard") |
| 3 | Several Activities, explicit Intents, extras | `MainActivity.launch` → `GameActivity` (player, difficulty); `GameActivity.onRoundFinished` → `GameOverActivity` (score, level, kills, combo, seconds); Play Again | Play a round; the Game Over screen shows the passed values |
| 4 | Implicit Intent, share chooser | `GameOverActivity.shareScore`, `LeaderboardActivity.shareRecord` (`ACTION_SEND` + `createChooser`) | SHARE on Game Over |
| 5 | Lifecycle callbacks, Logcat, saving state | `GameActivity` logs onCreate…onDestroy (tag `GundamLifecycle`); pauses in `onPause`; `onSaveInstanceState` / `restoreRound`; `GameOverActivity` uses `savedInstanceState` to avoid saving twice; `SoundManager.release` in `onDestroy` | Logcat filter `GundamLifecycle`, press Home during a game, come back: paused |
| 6 | AlertDialog, menus, context menu | Pilot dialog (`MainActivity.showPilotDialog`); delete confirmation; PopupMenu filter (`menu_filter.xml`); long-press context menu in `ScoreAdapter.RowHolder` / `LeaderboardActivity.onContextItemSelected` | Leaderboard: FILTER, then long-press a row |
| 7 | Fragments, arguments, dynamic replace | `HelpTopicFragment.newInstance(topic)` + `HelpActivity.showTopic` (`replace` per tab) | How to Play tabs |
| 8 | SharedPreferences | `GameSettings` (difficulty, sound, volume, vibration, reduced effects, sensitivity, last name, best score) | Change a setting, close the app, reopen |
| 9 | Room (Entity, DAO, Database) and RecyclerView | `data/ScoreRecord`, `ScoreDao`, `ScoreDatabase`; `LeaderboardActivity` + `ScoreAdapter` | Leaderboard after a few games |
| 10 | BroadcastReceiver (register/unregister in code, system broadcast) | `GameActivity.noisyReceiver` for `ACTION_AUDIO_BECOMING_NOISY`, registered in `onResume`, unregistered in `onPause` | Emulator: Extended controls is not needed; on a phone unplug headphones mid-game |
| 11 | Background work (`AsyncTask`, `AsyncTaskLoader`) | Replaced by `ExecutorService` + main-thread `Handler` in `GameOverActivity` and `LeaderboardActivity` | Explain why below |
| 12 | Location services | Not used | No feature needs location, so no permission is requested |

**Lab 11 note.** The manual teaches `AsyncTask` and `AsyncTaskLoader`; both are deprecated since Android 11.
The same idea (do slow work off the UI thread, then update the UI on the UI thread) is done with
`Executors.newSingleThreadExecutor()` for the work and `new Handler(Looper.getMainLooper()).post(...)` for the
result. Room refuses database queries on the main thread, which is a practical reason this matters.

**Services.** There is no `Service`: nothing needs to keep running when the game is not on screen.

**Correction to the v2.9 documentation:** it said the manual has no Lab 11 section. The supplied manual does
contain Lab 11 (AsyncTask / AsyncTaskLoader, "SimpleAsyncTask" and "Who Wrote It?" apps).

## Other Android topics the code demonstrates

- Custom `View` + `Canvas` drawing and a frame-driven game loop (`GameView`).
- Window insets, immersive full screen and display cut-outs (`ScreenUtils`, `GameActivity.handleCutout`).
- Resource qualifiers: `layout-land`, `values-sw600dp`, `values-land`, `values-v27`, `drawable-nodpi`.
- `SoundPool`, `Vibrator`, `OnBackPressedDispatcher`, `ObjectAnimator`.
- JUnit tests on plain Java code.
