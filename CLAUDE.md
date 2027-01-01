# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Commands

```powershell
./gradlew assembleDebug      # build debug APK
./gradlew assembleRelease    # build release APK (signed with `app/debug.keystore`)
./gradlew build              # full build (used in CI)
```

Test suite: unit tests (Kotest), Robolectric integration tests, Roborazzi screenshot tests, Kover coverage. Run with
`./gradlew testDebugUnitTest`. Tests use real objects, fakes and Robolectric fakes (`RoboMenuItem`, `RoboMenu`). MockK stays only
for the `androidx.reflect.DeviceInfo` static in `PopOverOrStartActivityUtilsTest` and `MainActivityTest` (the One UI check, which the tests flip per case).

CI runs the instrumented tests via Gradle Managed Device (locally: see "After any change"):

```powershell
./gradlew pixel9Api35DebugAndroidTest
```

The GMD device (`pixel9Api35`: Pixel 9 / API 35 / aosp / x86_64) is declared once in root
`build.gradle.kts` and shared by `:app` instrumented tests and `:benchmarks` baseline profile generation.

### Baseline Profile & Benchmarks

The baseline profile is generated automatically as part of every `assembleRelease`
(`app/build.gradle.kts`'s `baselineProfile { variants { create("release") { ... } } }`); PR CI passes
`-Pandroidx.baselineprofile.skipgeneration` so a PR's assemble never boots the GMD. `buildAndPublishRelease.yml`
only runs `assembleRelease` on a versionCode-bumping push to `main` (GitHub-release-only, no Play Store
step), so a weekly smoke test (`baseline-profile.yml`) runs it unconditionally in between, always generating
fresh and verifying packaging. `./gradlew :app:generateBaselineProfile`
still works standalone as a local diagnostic — run it in the background, not a foreground shell with a
short timeout; it takes ~9-10 minutes:

```powershell
./gradlew :app:generateBaselineProfile `
  -Pandroid.testoptions.manageddevices.emulator.gpu=swangle
```

Run macrobenchmarks manually on a **connected physical device**, never the GMD (the library flags an
emulator as an `EMULATOR` error condition) — never in CI, only after touching the startup path or a
benchmarked journey. Read the delta between compilation modes rather than absolute ms; don't gate or
store history. Set `ANDROID_SERIAL` to a test phone: the run uses the application ID of the installed release app.

## README

If a change makes a statement in `README.md` wrong or adds a main feature, update the README in the same branch.

## Private Dependencies (Required for Build)

`oneui-design` is hosted on a private GitHub Maven repo. The access token needs the `read:packages` scope. Create it at
https://github.com/settings/tokens/new.

Provide `ghUsername` + `ghAccessToken` via **one** of these (checked in order):

1. `~/.gradle/gradle.properties`: `ghUsername=...` / `ghAccessToken=...`
2. Env vars: `GH_USERNAME` / `GH_ACCESS_TOKEN`

Every build type signs with `app/debug.keystore`, a public debug key committed on purpose (passwords `android`), so that
builds from any machine update each other.

## Architecture

Single-module (`:app`) Android app demonstrating OneUI-Design components. Layered architecture (data/domain/ui):

- **`data/`** - `UserSettings`: SharedPreferences-backed store for user settings. Exposes per-field property delegates and a
  `StateFlow<UserSettingsSnapshot>`. All writes assign directly, single- or multi-field: `userSettings.search = "query"`. No batch write
  API — `SharedPreferences` already skips no-op writes for unchanged keys, and no consumer needs atomic multi-field emission.
- **`domain/`** - Use cases with `operator fun invoke()`. Suspend use cases (e.g. `CompleteOnboardingUseCase`) switch to
  `Dispatchers.Default`; flow-based use cases (e.g. `ObserveIconListUseCase`) return a `Flow` directly. `CheckAppStartUseCase`
  classifies a launch as first run, upgrade or normal start for `onboardIfNeeded`.
- **`ui/`** - Activities for settings/about/OOBE/pickers; Fragments for main tabs (`TabDesign`, `TabIcons`, `TabPicker`) with nested subtabs
  via ViewPager2. Screens with non-trivial async state use ViewModels (`AboutViewModel`, `SettingsViewModel`, `OOBEViewModel`,
  `SwitchBarViewModel`, `AppPickerViewModel`); simpler screens inject use cases or `UserSettings` directly.
- **`App.kt`** - `@HiltAndroidApp` entry point; `PersistenceModule.kt` - Hilt singleton providing `SharedPreferences` and
  `UserSettings` (with an `@ApplicationScope` `CoroutineScope` for the `StateFlow`); `DispatchersModule.kt` - the
  `@DefaultDispatcher`; `TosVersionModule.kt` - the `@TosVersion` from `R.integer.tos_version`, the single source of the TOS version.

ViewBinding uses the `autoCleared` delegate (`ui/util/AutoClearedUtils.kt`) to prevent leaks.

## Robolectric + JUnit 5

Unit tests are Kotest specs on the JUnit Platform, except the plain JUnit 4 `SettingsKeysTest`; Robolectric tests are
JUnit 4 classes with `@RunWith(AndroidJUnit4::class)`. `junit-vintage-engine` runs the JUnit 4 classes next to the specs.

**Hung unit tests in CI**: the `local-tests` step "Run local tests" has a 12-minute step timeout. Robolectric
downloads the Android framework jars it needs into `~/.m2` on the first run on a machine, and on every CI run because CI has no
`~/.m2` cache. If a download stalls, the step fails at 12 minutes and a rerun retries it. The failure uploads still run; a job-level cancel skips them.

**Kover + inline functions**: JUnit 4 + Robolectric (`@RunWith(AndroidJUnit4::class)`) enables JaCoCo SMAP attribution —
inlined call-site coverage is mapped back to the original `inline fun` definition. Simple delegating `inline fun`
therefore don't need `@NoCoverage` here (tests calling them cover
the definition via SMAP). The exception is `crossinline` default-value lambdas: the default compiles to a definition-site private static
method that is never invoked, so it always needs `@NoCoverage` regardless of test runner. That is why the `@NoCoverage` footprint here is
smaller than in a JUnit 5 + `RobolectricExtension` setup, where SMAP attribution doesn't fire.

## Settings in Tests

Tests never mock settings — every test uses the real `UserSettings` over an isolated, empty store:

- **Hilt tests** (Robolectric `src/test` and instrumented `src/androidTest`) share a single `TestSettingsModule` in
  `app/src/testFixtures`, provided to both via the module's own testFixtures artifact — provides
  `UserSettings(freshTestPreferences(context), CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher()))`, replacing
  `PersistenceModule`. A Hilt test declares `HiltTestRule(this)` (`app/src/testFixtures`) instead of a bare `HiltAndroidRule`; the module
  registers its scope with `HiltTestRule.closeAfterTest`, so the rule cancels it when the test ends. `TestFixturesModuleInstallationTest` (`app/src/test/java/de/lemke/oneuisample`) is a permanent regression guard: it
  asserts an injected settings write never lands in production `SharedPreferences`, so if Hilt's KSP aggregation ever silently drops this
  module for the Robolectric side, this test turns red instead of failing silently.
- **Pure-JVM specs** (the ViewModelTests, no Context available) use `fakeUserSettings(scope)` (`app/src/testFixtures`) — a real
  `UserSettings(FakeSharedPreferences(), scope)` — `FakeSharedPreferences` fires `OnSharedPreferenceChangeListener` correctly, so `.flow`
  behaves like the real thing. The spec owns the scope: it creates `CoroutineScope(UnconfinedTestDispatcher())` before each test and
  cancels it after. The dispatcher must be unconfined so `SharingStarted.Eagerly` propagates synchronously (avoids the
  `StandardTestDispatcher`-queues-without-running flake `.state.value` reads are otherwise exposed to).
- **`freshTestPreferences()`** (`app/src/testFixtures`) returns a UUID-named `SharedPreferences` file, fresh by construction — never a
  fixed name or `.edit().clear()`.
- **Widgets persist into the injected store.** `SettingsFragment.onCreatePreferences` sets
  `preferenceManager.preferenceDataStore = userSettings.preferenceDataStore()` before inflating `preferences.xml`, so a
  `userSettings.darkMode = true` preset before launch is what the `darkMode` radio shows, and a widget change is what
  `userSettings.darkMode` reads back. Never bind a test to `PreferenceManager.getDefaultSharedPreferences()`.
- **`PreferenceXmlParityTest`** pins `preferences.xml` to `UserSettings` via `PreferenceXmlParity.kt`; `UserSettingsTest.delegated
  keys are pinned` pins every stored key via `SettingsKeys.kt` (both `app/src/testFixtures`).
- **`UserSettings.bypassOobe()`** (`app/src/testFixtures`) sets `lastVersionCode`/`acceptedTosVersion` to `Int.MAX_VALUE` so
  `onboardIfNeeded()` never redirects to OOBE in a test.

`app/src/testFixtures` is enabled on `:app` itself (`android.testFixtures.enable = true`) — this app has no shared library to draw test
helpers from, so its own `testFixtures` source set is the only way to share code between `src/test` and `src/androidTest`.

## Static Analysis

Four tools run as part of `./gradlew build`:

- **Spotless** - enforces formatting via ktlint (sole ktlint driver; Detekt has no ktlint wrapper). Fix violations with
  `./gradlew spotlessApply`.
- **Detekt** - static analysis; config at `config/detekt/detekt.yml`. `autoCorrect = false` - fixes are manual. Run
  `./gradlew detektMain detektTest`: together they analyze every source set once with type resolution. `detekt { ignoredBuildTypes }`
  drops the variants that only repeat `release`, and the `release` tasks skip the source sets `debug` already analyzes.
  The plugin adds each component's compiled classes to the task's `libraries`, so generated view binding, `BuildConfig` and Hilt
  classes resolve. `check` depends on, and CI runs, `detektMain` and `detektTest`, not the plain `detekt` task, which has no type
  resolution, so rules that need it stay silent. The pre-commit hook runs plain `detekt` only, so type-aware rules run in `check`/CI.
  The hook does not replace `./gradlew detektMain detektTest`; run it before you push.
- **Kover** - coverage; verify threshold with `./gradlew koverVerifyDebug`. CI strips zero-instruction `<line>` entries from the
  Kover XML (`.github/scripts/strip-zero-instruction-lines.py`) before the Codecov upload.
- **Konsist** - architecture rules in `app/src/test/java/de/lemke/oneuisample/ArchitectureTest.kt`. Enforces `data/domain/ui` layering. Runs
  as part of `./gradlew test`. `CodingConventionsTest.kt` in the same folder also runs `assertStorageCalls()` (a new storage call
  fails until it is listed, after a decision about the backup).
- **Lint** - `app/lint.xml` lists the approved Overdraw files, one `<ignore path>` per layout. Never use `tools:ignore="Overdraw"`.

**Dependency analysis** - `./gradlew buildHealth` runs in the `check-formatting` CI job. It fails on unused
dependencies, incorrect configurations and unused annotation processors; other advice warns, except "used transitive
dependencies" (ignored: a version-less declaration of a transitive artifact protects nothing). The `dependencyAnalysis {}`
block in the root `build.gradle.kts` holds one bundle, `leakcanary`: it names the primary and the two transitive
internals the report lists, and it silences the "debugRuntimeOnly" advice for the `debugImplementation` leakcanary line.
Report: `build/reports/dependency-analysis/build-health-report.txt`.

**Pre-commit hook** - blocks commits with formatting violations. Opt in once per clone:

```powershell
git config core.autocrlf input           # Windows: prevents CRLF violations
git config core.hooksPath .githooks
```

The hook runs `spotlessCheck detekt` (plain detekt, no type resolution, for a fast commit) and exits 1 with a `./gradlew spotlessApply` reminder on failure. With `PRECOMMIT_GRADLE` set to the build-queue wrapper, exit 75 (wait limit ran out) or 76 (queue error)
means the check did not run and the hook exits with that same code: 75 prints a retry message, 76 prints that the queue
reported an error and that the `[build-queue]` line above names the cause. It also fails fast with a
targeted message if `core.autocrlf=true` is detected.

**After any change** run the full local CI suite before declaring work done:

```powershell
./gradlew spotlessCheck detektMain detektTest buildHealth lintDebug testDebugUnitTest koverVerifyDebug verifyRoborazziDebug assembleRelease "-Pandroidx.baselineprofile.skipgeneration" -x :benchmarks:pixel9Api35Setup
```

If instrumented code changes, also run `./gradlew connectedDebugAndroidTest` with `ANDROID_SERIAL` set to a test phone. Without it,
Gradle runs on every connected device. It uninstalls the debug app afterwards, data included. The managed-device tests
(`pixel9Api35DebugAndroidTest`) run in CI only.

If `spotlessCheck` fails, fix with `./gradlew spotlessApply` then re-run. Screenshot test failures (`verifyRoborazziDebug`) mean the code
change broke a visual. Do not analyze screenshots, ask the user to verify the changes.

**ktlint rule overrides**: three overrides — two rules disabled in `.editorconfig` to match community practice (NowInAndroid, Pokedex both
use the inline form), plus one source-level suppress:

- `ktlint_standard_annotation = disabled` - ktlint 1.7+ moves `@Inject` before `constructor` onto its own continuation line,
  doubly-indenting the class body (8 sp instead of 4 sp).
- `ktlint_standard_class-signature = disabled` - in ktlint 1.7+, both rules together enforce the split form; disabling only `annotation` is
  insufficient.
- `@Suppress("IncorrectFormatting")` on `IconAdapter` - ktlint indents its multi-line super-constructor arguments at 8 sp, the IDE's
  default formatter expects 4 sp.

## Key Patterns

**Navigation** - Navigation Component (`main_navigation.xml`) handles the pages Design, Picker and Icons; every other menu item is an entry
that `MainActivity.onNavigationItemSelected` opens. A phone has a `BottomTabLayout` with the entries behind More and no drawer; a tablet
(`setupAdaptiveNavigation`) has pages and entries in the drawer and no tab bar. An entry belongs in `bottom_tabs.xml` and `menu_navigation.xml`.
More answers only a touch in the library, so `openMore` turns a TalkBack or keyboard click into one. The entries About, CustomAbout and
Settings and the header About button launch via `popOverOrStartActivity` (`ui/util/PopOverOrStartActivityUtils.kt`; pop-over on a One UI
tablet layout, plain launch otherwise); every other activity launch, including CustomAbout from Settings, uses
`startActivity(Intent(...))`. `singleClick` debounces rapid taps on an entry.

**Floating bars** - A screen with a scrolling view extends `AbsFloatingScrollActivity` or `AbsFloatingScrollFragment`: the library binds the
list from `getScrollingView()` to the blurred bars and adds the covered height to its bottom padding. If the scrolling view of a screen
changes, call `rebindFloatingScrollView()`. A host whose pages bring their own lists returns `null`. The preference list uses
`FloatingPreferenceFragment`. The subtabs of the Design tab live in `activity_main.xml` (`designSubTabs`), and `TabDesignFragment` shows and
hides them.

**Color palette** - `res/xml/meta_sample_app.xml` exists once per build type, because it names the package it targets. Change the `main`
and the `debug` file together (`PaletteMetadataTest`).
