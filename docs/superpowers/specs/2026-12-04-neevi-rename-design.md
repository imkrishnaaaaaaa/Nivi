# Rename RupiBook to Nivi, with the new logo and app icon

Date: 2026-12-04. Branch: feat/native-android.

## Intent

The app is no longer called RupiBook. Its new name is Nivi. The owner first picked Neevi (Telugu for "it's yours"), then changed it to the shorter Nivi on 2026-12-04. The owner wants the name and the new mark everywhere in the code: what users see, and the hidden names in code, build files and scripts. The owner treats this as the first release: nothing old is kept for compatibility, and the retired web app is removed. Database, Supabase project and repo renames come later, as a separate step.

The new mark is the Shrivatsa endless knot drawn as one solid line with true over and under crossings. Design source: docs/design/rupibook-marks.html, page 5.

- Logo inside the app: final round A, the bare knot.
- App icon (launcher): final round C, a solid disc with the knot drawn in the background colour.
- Motion: the knot ties itself piece by piece while turning into place (round 4, 01 Rope). The look stays solid line (round 4, 08 Tie).

## Goals

- No user can see "RupiBook" or the old two-ring mark anywhere in the Android app.
- The old web app (app/: the React site and its Capacitor phone wrapper) is deleted from this branch. Owner decision, 2026-12-04. The native Android app is the only Nivi app.
- No code, build file, script or living doc says RupiBook, except the items under Non-goals.
- The Android app gets a new identity: application ID com.nivi.app. Owner decision, 2026-12-04.
- The build stays green after each layer: unit tests, lint, the CI font check.

## Non-goals (later, with the new Supabase project)

- supabase/ schema and migrations. Migrations that already ran are never edited.
- The pg_cron job named rupibook-autopay. Storage bucket names, table names.
- The GitHub repo name and the local folder name.
- Dated history docs in docs/superpowers/plans and docs/superpowers/specs (they record the past).
- docs/android-review.md (another session owns it).
- docs/design/rupibook-marks.html keeps its file name and title: it is the record of the logo rounds.

## Anti-goals

- Losing user data, or breaking sign-in or the release build without telling the owner the one step that fixes it.

## Constraints

- Kotlin 2.3.20, Compose BOM 2026.01.01, minSdk 26, targetSdk 36.
- Text sizes only through the type style object (CI fails on any fontSize outside ui/theme).
- No commit or push by the assistant. Each layer is left staged for the owner to commit.
- Comments say why, in plain words, and never name tools.

## Approaches considered

1. In layers (picked by the owner): remove the old web app, then visible names and logos, then hidden code names, then stored names and build plumbing. Build and run tests after each layer. Costs about 20 more minutes, but a break points to one layer.
2. One big scripted pass, one build. Fastest, but a failure could come from any of about 1,200 changes.
3. Visible names only now. Smallest, but skips the hidden names the owner asked for.

## Decisions

### Old web app: deleted
- The whole app/ folder is removed: the React site, its scripts (including scripts/import-sheet-csv.mjs) and the Capacitor wrapper in app/android. Git history keeps it.
- Docs that describe the web app or point into app/ say it was retired (PRD_PLAN.md folder map, docs/SUPABASE_SETUP.md CSV import section).

### App identity
- applicationId com.rupibook.native becomes com.nivi.app. The phone treats it as a new app.
- Because the app ID is new, the new app starts with an empty private folder. Nothing on the phone carries over, so no move-over code is needed for the database file, preferences or background jobs. Data comes back from Supabase on sign in. The owner lets the old app finish syncing before uninstalling it.
- Kotlin package and namespace com.rupibook.app become com.nivi.app, in main, test and androidTest.
- The Room schema folder android-native/app/schemas/com.rupibook.app.data.local.AppDatabase moves to the new class name. Room finds old schemas by the database class's full name, and the AutoMigrations need them. Database version and migrations stay as they are.
- Sign-in deep link com.rupibook.app://auth/callback becomes com.nivi.app://auth/callback, in the manifest and in Supabase.kt.

### Visible names
- app_name string, the sign-in screen title, the intro mark's screen reader label, and every user-facing sentence that says RupiBook.

### Hidden names
- Application class RupiBookApplication becomes NiviApplication.
- Theme style Theme.RupiBook becomes Theme.Nivi.
- Design token names: every identifier that starts with Rupi or rupi (for example RupiType, RupiColors, RupiTheme, the rupi colour accessor) gets the Nivi or nivi prefix. The CI font check message changes to match.
- Stored names: database file rupibook.db becomes nivi.db. Work names rupibook_reminders, rupibook_backup, rupibook_sync become nivi_reminders, nivi_backup, nivi_sync. Safe because of the new app ID.
- Backup: folder Nivi, file name nivi-backup-<time>.json, JSON field "app": "Nivi". There is no restore code today, so old backup files need no reader change.
- Demo login email demo@rupibook.local becomes demo@nivi.local.
- settings.gradle.kts rootProject.name becomes Nivi.
- Shared element key "rupi-mark" becomes "nivi-mark".

### Signing
- build.gradle.kts reads NIVI_KEYSTORE_FILE, NIVI_KEYSTORE_PASSWORD, NIVI_KEY_ALIAS, NIVI_KEY_PASSWORD. No fallback to the old names (first release).
- The release workflow passes secrets.NIVI_KEYSTORE_PASSWORD, secrets.NIVI_KEY_ALIAS, secrets.NIVI_KEY_PASSWORD. The keystore secret KEYSTORE_BASE64 keeps its name. The keystore temp file becomes nivi-release.keystore.
- A release build fails until the owner adds those 3 secrets (owner step 3).

### Logo in the Android app
- One composable, NiviMark(size, color, modifier, tie: Float = 1f), replaces RupiMark in all three places it appears today: the intro splash, the sign-in screen, the story screens.
- It draws the knot from fixed path data produced by the same geometry as the design file (knot4.py): 9 pieces on a 256 grid, stroke width 12 on that grid, butt ends, round joins. The path data lives in Kotlin as constants.
- tie runs from 0 to 1. At tie = t, each piece shows the part of its length the moving tip has reached (the tip moves with an ease in and out), and the whole mark turns from -28 degrees and grows from 90 percent to full, easing out. tie = 1 is the still mark.
### Opening splash (owner request, 2026-12-04, modelled on the Whatnot splash)
- Signed out (first open, the sign-in screen comes next): the line ties itself into the knot in about 1100 ms. Then a light runs along the knot's line, round and round (owner's pick: it shows "no start, no end"), until about 2 s in total. Then the splash leaves.
- The light is a short swell of the line with a soft glow, moving along the same path the tie used, with gaps at the under crossings so it passes under correctly. One lap takes about 1.6 s. Exact look is the builder's call, checked on the emulator.
- Signed in (Home comes next): a short splash of about 1 s. The tie runs fast (about 600 ms), no light loop. ASSUMPTION, not confirmed by the owner: people open the app many times a day.
- As the splash leaves, the floating finance symbols fade and scale away, and the knot glides from the centre into its place on the next screen (the existing shared mark move). The owner likes this glide: keep it, make it smoother. Sign-in buttons slide and fade in after it.
- The splash stutters today while the symbols leave. Find the real cause on the emulator before changing anything (first suspect: the symbols' drift value is read during composition, so the whole splash rebuilds every frame). Fix the cause, then check frame times again.
- With reduced motion on: still knot, no light, a plain fade to the next screen.

### App icon
- Adaptive icon in mipmap-anydpi-v26: background is solid black, foreground is the white knot sized to sit inside the 66 dp safe zone, plus a monochrome layer (the same knot) for Android 13 themed icons. The launcher's mask makes the black background the disc on round-icon phones.
- The old vector icons in the mipmap density folders are removed (minSdk 26 means every device uses the adaptive icon). Round icon points to the same adaptive icon.

### Other files
- backups/backup_db.sh: header, banner and dump file name.
- Living docs: PRD_PLAN.md, docs/HANDOFF.md, docs/SUPABASE_SETUP.md, docs/UI_REVAMP.md, including paths and the adb commands with the old app ID.

## Owner steps after the code change (cannot be done in code)

1. Supabase dashboard, Auth, URL configuration: add com.nivi.app://auth/callback to the redirect URLs. Remove com.rupibook.app://auth/callback once RupiBook is uninstalled.
2. Google Cloud console: rename the OAuth consent screen app name to Nivi, so the Google sign-in page says Nivi.
3. GitHub secrets: add NIVI_KEYSTORE_PASSWORD, NIVI_KEY_ALIAS, NIVI_KEY_PASSWORD (same values as the RUPIBOOK_ ones), then delete the RUPIBOOK_ ones. Needed before the next release build.
4. Cloudflare: delete or pause the rupibook worker, since the web app is gone.
5. On the phone: open RupiBook, let it sync, install Nivi, sign in, check the data, then uninstall RupiBook.
6. If you sign release builds on your laptop: rename your RUPIBOOK_ environment variables to NIVI_.

## Left to the builder

- Exact splash timings and easing values, within the rules above.
- How the knot path constants are generated and formatted, as long as they come from the design geometry. knot4.py moves into the repo under tools/ so the path data can be made again.
- Order of files inside each layer.

## Working order

- Before layer 1, the owner commits the motion-timing work that is already staged, so the rename starts from a clean index.
- The work stops after each layer with a ready commit message. The owner commits (or says "commit") before the next layer starts.
- After the last layer, the project memory note about emulator testing is updated to the new app ID.

## How we know it is done

- git grep -i rupi finds only the Non-goals items.
- app/ no longer exists, and no file outside the Non-goals points into it.
- Unit tests and lint pass, the CI font check passes.
- On the emulator: the launcher shows the disc icon with the knot, the app label reads Nivi, the intro ties the knot, the light runs until about 2 s, the knot glides into the sign-in screen, and the sign-in screen shows the bare knot and the word Nivi.
- Splash frame times measured before and after the stutter fix (adb shell dumpsys gfxinfo), with fewer slow frames after.
