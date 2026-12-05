# Nivi Mark, Splash and Rename Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Give the Android app the Nivi knot mark, disc icon and a smooth tie-then-light splash, then rename RupiBook to Nivi everywhere in code, one layer at a time.

**Architecture:** One Python generator (kept in the repo) turns the knot geometry into Kotlin path constants and the launcher icon vector. Pure Kotlin functions hold the motion math (tie progress, light span, splash timing) so they are unit tested on the JVM; one Canvas composable draws the mark and reads animated values only in the draw phase. The rename runs as four layers, each built and tested on its own.

**Tech Stack:** Kotlin 2.3.20, Jetpack Compose (BOM 2026.01.01), Room, WorkManager, JUnit 4, Python 3 (generator only), adb on the avanti_test emulator.

**Spec:** docs/superpowers/specs/2026-12-04-neevi-rename-design.md

## Global Constraints

- Kotlin 2.3.20, Compose BOM 2026.01.01, minSdk 26, targetSdk 36.
- Text sizes only through the type style object. CI fails on any `fontSize` outside `ui/theme`.
- No commit or push by the assistant. Each part ends staged, with a commit message for the owner. The next part starts only after the owner commits.
- Never stage `docs/android-review.md`, `data_backup/`, `expense_backup.csv`, or any bank logo PNG.
- Comments say why, in plain words, and never name tools. No em dashes in any file.
- Non-goals stay untouched: `supabase/`, the `rupibook-autopay` job, bucket and table names, repo and folder names, dated files in `docs/superpowers/plans` and `docs/superpowers/specs`, `docs/android-review.md`, `docs/design/rupibook-marks.html`.
- Mark geometry: 9 pieces on a 256 grid, line width 12, butt ends, round joins, under-crossing gap of half-width plus 4.5 (10.5 each side). Icon disc uses knot fit 76 and line width 10.
- Tie motion: tip = easeInOutCubic(p) times total length; turn from -28 degrees to 0 and grow from 0.90 to 1.00, both on easeOutCubic(p).
- Splash: signed out ties in 1100 ms, light runs until 2000 ms total, one lap 1600 ms. Signed in ties in 600 ms, ends at 1000 ms, no light. Reduced motion: still mark, no tiles, no light, ends at 600 ms.

## Review Focus

- Rotation or dark mode switch during the splash: the splash must not replay, and the mark must not jump back to untied. (Task 4, step 6 emulator check.)
- Light theme: the white splash mark glides into a black sign-in mark. It must cross-fade, not flash. (Task 4, emulator check in light and dark.)
- Small sizes: the 32 dp mark on the story card must still show the under-crossing gaps. (Task 2, screenshot step at 32 dp.)
- Reduced motion ("Remove animations" on): no tie, no light, no spinning symbols; the app still opens. (Task 4, `SplashTimingTest.reducedMotionIsStill` plus emulator check.)
- Old and new app side by side after the app ID change: both icons show, each with its own data, and Google sign-in returns to Nivi only after owner step 1. (Task 8, emulator check.)

---

## Part A: logo, icon and splash (stop after Task 5)

### Task 1: Baseline splash frame times

No code. This must run before any splash change, so the "after" number in Task 4 has something to beat.

- [ ] **Step 1: Build and install the current app**

Run: `cd android-native && ./gradlew installDebug`
Expected: `Installed on 1 device.`

- [ ] **Step 2: Measure the signed-out splash 3 times**

Run each time (clears only the emulator's test copy of the app):
```bash
adb shell pm clear com.rupibook.native
adb shell dumpsys gfxinfo com.rupibook.native reset
adb shell am start -W -n com.rupibook.native/com.rupibook.app.MainActivity
sleep 4
adb shell dumpsys gfxinfo com.rupibook.native | grep -E "Total frames|Janky frames|50th|90th|99th"
```
Expected: numbers printed. Save all 3 runs to the plan workspace as `baseline-gfx.txt`.

- [ ] **Step 3: Find the stutter cause**

Record a system trace or use `adb shell dumpsys gfxinfo com.rupibook.native framestats` around the moment the symbols leave. Write the cause found (or "not proven") into the ledger. First suspect: `drift` in `Intro.kt` is read during composition through `by`, so the whole splash recomposes every frame.

### Task 2: Knot geometry, path constants and NiviMark

**Files:**
- Create: `android-native/tools/knot_paths.py` (geometry from the design scratch `knot4.py`, plus an emitter)
- Create (generated): `android-native/app/src/main/java/com/rupibook/app/ui/shell/KnotPaths.kt`
- Create: `android-native/app/src/main/java/com/rupibook/app/ui/shell/NiviMark.kt`
- Modify: `android-native/app/src/main/java/com/rupibook/app/ui/shell/Intro.kt:70-80` (remove `RupiMark`)
- Modify: `AccountScreens.kt:67,128`, `Story.kt:303`, `Intro.kt:167` (call `NiviMark`)
- Test: `android-native/app/src/test/java/com/rupibook/app/KnotTest.kt`

**Interfaces:**
- Produces:
  - `internal class KnotPiece(val start: Float, val length: Float, val path: String)`: `start` is the arc from the draw origin, `path` is SVG path data on the 256 grid.
  - `internal object KnotPaths { const val GRID = 256f; const val STROKE = 12f; const val TOTAL: Float; val PIECES: List<KnotPiece> }`, pieces sorted by `start`.
  - `internal object KnotMotion { fun shown(piece: KnotPiece, tie: Float): Float; fun turn(tie: Float): Float; fun grow(tie: Float): Float; fun lightSpan(piece: KnotPiece, head: Float, swell: Float): ClosedFloatingPointRange<Float>? }`. `lightSpan` returns the part of the piece (in piece-local arc) covered by a swell of length `swell` centred on `head`, wrapping round the closed loop, or null.
  - `@Composable fun NiviMark(size: Dp, color: Color, modifier: Modifier = Modifier, tie: () -> Float = { 1f }, light: () -> Float = { -1f })`. `light` below 0 means no light; 0 to 1 is the head position as a fraction of `TOTAL`. Lambdas, not plain floats, so animation values are read in the draw phase only.

- [ ] **Step 1: Write the generator**

`knot_paths.py` holds the `Knot` class and `pieces(g)` exactly as in the design scratch `knot4.py` (same defaults: rot 45, sp 30, L 46, k 24, K 46). Its `__main__` keeps the self-test (9 crossings, 9 pieces, lengths add up) and writes `KnotPaths.kt` from `Knot(fit=100).pieces(12 / 2 + 4.5)`, every third point plus the last. The file header says it is made by `tools/knot_paths.py` and must not be edited by hand.

Run: `python3 -I android-native/tools/knot_paths.py`
Expected: `9 crossings, 9 pieces, length 1177` and the Kotlin file written.

- [ ] **Step 2: Write the failing tests**

```kotlin
class KnotTest {
  @Test fun nineWholePieces() = assertEquals(9, KnotPaths.PIECES.size)
  @Test fun piecesPlusGapsMakeTheLoop() =
    assertEquals(KnotPaths.TOTAL, KnotPaths.PIECES.sumOf { it.length.toDouble() }.toFloat() + 9 * 21f, 0.5f)
  @Test fun drawingStartsAtTheOrigin() = assertEquals(0f, KnotPaths.PIECES.first().start, 0.01f)
  @Test fun untiedShowsNothing() = KnotPaths.PIECES.forEach { assertEquals(0f, KnotMotion.shown(it, 0f), 0.001f) }
  @Test fun tiedShowsEverything() = KnotPaths.PIECES.forEach { assertEquals(it.length, KnotMotion.shown(it, 1f), 0.001f) }
  @Test fun halfwayShowsFirstNotLast() {
    assertEquals(KnotPaths.PIECES.first().length, KnotMotion.shown(KnotPaths.PIECES.first(), 0.5f), 0.001f)
    assertEquals(0f, KnotMotion.shown(KnotPaths.PIECES.last(), 0.5f), 0.001f)
  }
  @Test fun turnsIntoPlace() { assertEquals(-28f, KnotMotion.turn(0f), 0.001f); assertEquals(0f, KnotMotion.turn(1f), 0.001f) }
  @Test fun growsToFullSize() { assertEquals(0.9f, KnotMotion.grow(0f), 0.001f); assertEquals(1f, KnotMotion.grow(1f), 0.001f) }
  @Test fun lightAtTheOriginWrapsOntoTheLastPiece() {
    val first = KnotPaths.PIECES.first(); val last = KnotPaths.PIECES.last()
    val start = KnotMotion.lightSpan(first, 0f, 40f)!!
    assertEquals(0f, start.start, 0.01f); assertEquals(20f, start.endInclusive, 0.01f)
    val end = KnotMotion.lightSpan(last, 0f, 80f)!!   // 80 reaches back past the 10.5 gap
    assertEquals(last.length, end.endInclusive, 0.01f)
  }
  @Test fun lightInsideAGapLightsNothing() {
    val a = KnotPaths.PIECES[0]; val gapMiddle = a.start + a.length + 10.5f
    assertNull(KnotMotion.lightSpan(a, gapMiddle, 4f)); assertNull(KnotMotion.lightSpan(KnotPaths.PIECES[1], gapMiddle, 4f))
  }
}
```

- [ ] **Step 3: Run the tests and watch them fail**

Run: `cd android-native && ./gradlew testDebugUnitTest --tests com.rupibook.app.KnotTest`
Expected: compile failure, `Unresolved reference: KnotMotion`.

- [ ] **Step 4: Implement `KnotMotion` in `NiviMark.kt`**

`shown` = clamp(easeInOutCubic(tie) * TOTAL - start, 0, length). `turn` = -28 * (1 - easeOutCubic(tie)). `grow` = 0.9 + 0.1 * easeOutCubic(tie). `lightSpan` works on the closed loop: shift `head` so the swell is measured relative to the piece start modulo `TOTAL`, clamp to `0..length`, and return null when empty.

- [ ] **Step 5: Run the tests and watch them pass**

Run: `cd android-native && ./gradlew testDebugUnitTest --tests com.rupibook.app.KnotTest`
Expected: `BUILD SUCCESSFUL`, 10 tests passed.

- [ ] **Step 6: Implement `NiviMark`**

Canvas with `semantics { contentDescription = "Nivi" }`. Parse each piece once with `PathParser().parsePathString(path).toPath()` inside `remember`. In the draw block: scale the 256 grid to the size, rotate by `turn(tie())` and scale by `grow(tie())` around the centre, then draw each piece with `Stroke(12f, cap = StrokeCap.Butt, join = StrokeJoin.Round)`. When `tie() < 1`, draw only the `shown` part with `PathMeasure.getSegment`. When `light() >= 0`, for each piece with a `lightSpan` (swell 70 on the grid), draw that segment twice: a glow at width 30 and alpha 0.18, then the line at width 18. Swap the three call sites to `NiviMark` and delete `RupiMark`.

- [ ] **Step 7: Check it on the emulator at 104, 52 and 32 dp**

Run: `cd android-native && ./gradlew installDebug`, open the app, screenshot the sign-in screen and a story page with the card.
Expected: the bare knot, solid line, gaps visible at all 9 under crossings at 32 dp.

### Task 3: Adaptive disc app icon

**Files:**
- Modify: `android-native/tools/knot_paths.py` (also emit the icon vector)
- Create (generated): `android-native/app/src/main/res/drawable/ic_launcher_foreground.xml`
- Create: `android-native/app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`, `ic_launcher_round.xml`
- Delete: `android-native/app/src/main/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/` (10 files)

- [ ] **Step 1: Emit the foreground vector**

The generator also writes a 108 by 108 dp vector from `Knot(fit=76).pieces(10 / 2 + 4.5)`: white strokes, width 10, butt caps, round joins, inside a `<group>` with scale 36/118 and translate so the 256 grid centre (128) lands on 54. Re-run the generator.
Expected: knot extent about 25 dp from the centre, inside the 33 dp safe zone.

- [ ] **Step 2: Write both adaptive icon files**

Each is `<adaptive-icon>` with `<background android:drawable="@android:color/black"/>`, `<foreground android:drawable="@drawable/ic_launcher_foreground"/>` and `<monochrome android:drawable="@drawable/ic_launcher_foreground"/>`. Delete the 10 old vectors with `git rm`.

- [ ] **Step 3: Build, lint and look**

Run: `cd android-native && ./gradlew lint installDebug`, then screenshot the launcher.
Expected: lint passes; the launcher shows a black disc with the white knot.

### Task 4: Splash: tie, light, smooth exit and glide

**Files:**
- Modify: `android-native/app/src/main/java/com/rupibook/app/ui/shell/Intro.kt`
- Test: `android-native/app/src/test/java/com/rupibook/app/SplashTimingTest.kt`

**Interfaces:**
- Consumes: `NiviMark(size, color, modifier, tie, light)` from Task 2.
- Produces: `internal data class SplashTiming(val tieMs: Int, val totalMs: Int, val light: Boolean)` and `internal fun splashTiming(signedIn: Boolean, reduced: Boolean): SplashTiming` in `Intro.kt`. Shared key becomes `"nivi-mark"`.

- [ ] **Step 1: Write the failing tests**

```kotlin
class SplashTimingTest {
  @Test fun firstOpenTiesThenRunsTheLight() = assertEquals(SplashTiming(1100, 2000, true), splashTiming(signedIn = false, reduced = false))
  @Test fun signedInIsShortWithNoLight() = assertEquals(SplashTiming(600, 1000, false), splashTiming(signedIn = true, reduced = false))
  @Test fun reducedMotionIsStill() = assertEquals(SplashTiming(0, 600, false), splashTiming(signedIn = false, reduced = true))
}
```

- [ ] **Step 2: Run them and watch them fail**

Run: `cd android-native && ./gradlew testDebugUnitTest --tests com.rupibook.app.SplashTimingTest`
Expected: compile failure, `Unresolved reference: splashTiming`.

- [ ] **Step 3: Implement `splashTiming`, then rebuild the splash on it**

- `Intro` no longer skips the splash under reduced motion; it passes `reduced` to `splashTiming`. `playing` stays `rememberSaveable`.
- One `Animatable` for tie runs over `tieMs` with linear easing (the ease lives in `KnotMotion`). When `light` is true, a second value runs 0 to 1 every 1600 ms, linear, until `totalMs`. Both are passed to `NiviMark` as lambdas.
- Tiles: read `drift` and each tile's pop value inside `graphicsLayer` only (`translationY`, scale, alpha), never in composition. Under reduced motion the tiles are not drawn.
- Exit: keep the tiles' fade and scale away; drop `slideOut` if Task 1 found it is the cost.
- Glide: `boundsTransform` starts at `spring(dampingRatio = 1f, stiffness = 170f)` (no wobble, softer); tune on the emulator.
- `play(Feel.TICK)` and `onDone()` at `totalMs`.

- [ ] **Step 4: Run the tests and watch them pass**

Run: `cd android-native && ./gradlew testDebugUnitTest --tests com.rupibook.app.SplashTimingTest`
Expected: 3 tests passed.

- [ ] **Step 5: Measure after, same way as Task 1**

Run the Task 1 step 2 commands 3 times.
Expected: fewer janky frames and a lower 90th percentile than `baseline-gfx.txt`. Record both in the ledger.

- [ ] **Step 6: Emulator checks**

Check in dark and light mode: knot ties, light runs, symbols leave without a hitch, knot glides into the sign-in mark, buttons slide in. Rotate during the splash: no replay. Set `adb shell settings put global animator_duration_scale 0`: still mark, app opens. Set it back to 1. Signed in (demo): short splash, no light.

### Task 5: Stop for Part A

- [ ] **Step 1: Full gate**

Run: `cd android-native && ./gradlew test lint` and the CI font check: `grep -rn "fontSize" android-native/app/src/main/java --include=*.kt | grep -v "/ui/theme/"`
Expected: `BUILD SUCCESSFUL`; the grep prints nothing.

- [ ] **Step 2: Stage and hand over**

Stage only the files named in Tasks 2 to 4. Give the owner: `feat(android): Nivi knot mark, disc app icon and tie-then-light splash`. Wait for the owner's commit.

---

## Part B: the rename, one layer at a time

### Task 6: Layer 1, delete the old web app

**Files:**
- Delete: `app/` (131 tracked files, includes `app/scripts/import-sheet-csv.mjs` and the Capacitor wrapper)
- Modify: `PRD_PLAN.md` (folder map), `docs/SUPABASE_SETUP.md` (CSV import section), `docs/HANDOFF.md`, `docs/UI_REVAMP.md` where they point into `app/`

- [ ] **Step 1:** `git rm -r app` and check for leftovers: `ls app` must fail.
- [ ] **Step 2:** In each doc above, replace web app instructions with one line saying the web app was retired on 2026-12-04 and the Android app is the only app.
- [ ] **Step 3: Gate.** Run: `git grep -nE "(^|[^-])app/(src|scripts|android|capacitor|package)" -- . ':!supabase' ':!docs/superpowers' ':!docs/android-review.md' ':!android-native'` Expected: no output. Run `cd android-native && ./gradlew test` Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 4: Stop.** Stage. Message: `chore: remove the retired web app`. Wait.

### Task 7: Layer 2, visible names

**Files:** `res/values/strings.xml:2`, `AccountScreens.kt:129`, `InvestScreens.kt:600`, `AppShell.kt:127`

- [ ] **Step 1:** Change `app_name`, the sign-in title, the funds hint sentence and the greeting fallback from RupiBook to Nivi.
- [ ] **Step 2: Gate.** Run: `git grep -n '"[^"]*RupiBook' -- android-native/app/src/main` Expected: no output. Run `./gradlew test installDebug`; the launcher label and the sign-in title read Nivi.
- [ ] **Step 3: Stop.** Stage. Message: `feat(android): show the Nivi name`. Wait.

### Task 8: Layer 3, package, app ID and code names

**Files:** every file under `android-native/app/src/{main,test,androidTest}/java/com/rupibook/app/`, `AndroidManifest.xml`, `app/build.gradle.kts:10,14`, `app/schemas/`, `res/values*/themes.xml`, `.github/workflows/android.yml:72,77`, `tools/knot_paths.py` (output path)

- [ ] **Step 1: Move folders.** `git mv` each `java/com/rupibook/app` to `java/com/nivi/app` in main, test and androidTest. `git mv app/schemas/com.rupibook.app.data.local.AppDatabase app/schemas/com.nivi.app.data.local.AppDatabase`. `git mv` `RupiBookApplication.kt` to `NiviApplication.kt`.
- [ ] **Step 2: Rewrite names, in this order,** with `perl -pi -e` over `android-native` and the workflow (macOS sed has no `\b`):
  1. `com\.rupibook\.native` to `com.nivi.app` (applicationId)
  2. `com\.rupibook\.app` to `com.nivi.app` (package, namespace, imports, deep link in manifest and `Supabase.kt`)
  3. `com/rupibook/app` to `com/nivi/app` (generator output path)
  4. `RupiBookApplication` to `NiviApplication`
  5. `Theme\.RupiBook` to `Theme.Nivi`
  6. `\bRupi(Type|Colors|Theme)\b` to `Nivi$1`, `\bLocalRupi\b` to `LocalNivi`, `\brupi\b` to `nivi`
- [ ] **Step 3: Gate.** Run: `git grep -nE "Rupi|com\.rupibook" -- android-native .github` Expected: only stored names left for Task 9 (`rupibook.db`, `rupibook_*` work names, backup, demo email, signing, `RupiBookNative`). Run `./gradlew test lint` Expected: `BUILD SUCCESSFUL`. Run `./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.nivi.app.MigrationTest` Expected: all pass (proves Room finds the moved schemas).
- [ ] **Step 4: Emulator.** Install. Both RupiBook and Nivi icons show; Nivi opens to sign-in with its own empty data; demo sign-in works.
- [ ] **Step 5: Stop.** Stage. Message: `refactor(android): move to com.nivi.app and Nivi code names`. Tell the owner: Google sign-in needs owner step 1 (Supabase redirect `com.nivi.app://auth/callback`) before it works. Wait.

### Task 9: Layer 4, stored names, signing, scripts and docs

**Files:** `AppDatabase.kt:61`, `NiviApplication.kt:40,44,48`, `Backup.kt:25,34,54`, `FinanceRepository.kt:545`, `settings.gradle.kts:17`, `app/build.gradle.kts:26-32`, `.github/workflows/android.yml:125-142`, `backups/backup_db.sh:42,45`, `PRD_PLAN.md`, `docs/HANDOFF.md`, `docs/SUPABASE_SETUP.md`, `docs/UI_REVAMP.md`, memory notes `emulator-testing.md` and `brand-mark-and-rename.md`

- [ ] **Step 1: Check tests that read these names first.** Run: `git grep -nE "rupibook|RupiBook" -- android-native/app/src/test android-native/app/src/androidTest` and update any assertion (for example the backup `"app"` field) to the new value before the code, then watch it fail.
- [ ] **Step 2: Rename:** `nivi.db`; `nivi_reminders`, `nivi_backup`, `nivi_sync`; backup folder `Nivi`, file `nivi-backup-<time>.json`, `"app": "Nivi"`; `demo@nivi.local`; `rootProject.name = "Nivi"`; `NIVI_KEYSTORE_FILE`, `NIVI_KEYSTORE_PASSWORD`, `NIVI_KEY_ALIAS`, `NIVI_KEY_PASSWORD` with no fallback; workflow secrets `secrets.NIVI_*`, temp file `nivi-release.keystore`, `KEYSTORE_BASE64` unchanged; backup script banner `Nivi` and file `nivi_backup_<time>.sql`.
- [ ] **Step 3: Living docs.** Nivi name, `com/nivi/app` paths, adb commands with `com.nivi.app`. Update both memory notes (app ID `com.nivi.app`; name Nivi, logo A bare, icon C disc).
- [ ] **Step 4: Final gate.** Run: `git grep -il rupi -- . ':!supabase' ':!docs/superpowers' ':!docs/android-review.md' ':!docs/design'` Expected: no output. Run `cd android-native && ./gradlew test lint` and the font check. Expected: green. Run `connectedDebugAndroidTest` for `BackupTest` and `SyncTest`. Expected: pass.
- [ ] **Step 5: Stop.** Stage. Message: `chore: Nivi stored names, signing and docs`. Give the owner the 6 owner steps from the spec. Wait.
