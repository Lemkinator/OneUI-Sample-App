<div align="center">

<img src="img/OneUI_Sample_App_squircle.png" width="120" alt="">

# OneUI Sample App

Try the [One UI design library](https://github.com/tribalfs/oneui-design) on your phone, and see in the code how each part is made.

**[Download the APK](https://github.com/Lemkinator/OneUI-Sample-App/releases/latest/download/app-release.apk)**

[![Release](https://img.shields.io/github/v/release/Lemkinator/OneUI-Sample-App?label=release)](https://github.com/Lemkinator/OneUI-Sample-App/releases) [![CI](https://img.shields.io/github/actions/workflow/status/Lemkinator/OneUI-Sample-App/ci.yml?branch=main&label=CI)](https://github.com/Lemkinator/OneUI-Sample-App/actions/workflows/ci.yml) [![Coverage](https://img.shields.io/codecov/c/github/Lemkinator/OneUI-Sample-App?label=coverage)](https://codecov.io/gh/Lemkinator/OneUI-Sample-App) [![CodeFactor](https://www.codefactor.io/repository/github/lemkinator/oneui-sample-app/badge)](https://www.codefactor.io/repository/github/lemkinator/oneui-sample-app)

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="app/src/test/screenshots/oobe_dark.png">
  <img src="app/src/test/screenshots/oobe_light.png" width="150" alt="First start">
</picture>
<picture>
  <source media="(prefers-color-scheme: dark)" srcset="app/src/test/screenshots/main_design_dark.png">
  <img src="app/src/test/screenshots/main_design_light.png" width="150" alt="Widgets">
</picture>
<picture>
  <source media="(prefers-color-scheme: dark)" srcset="app/src/test/screenshots/main_picker_dark.png">
  <img src="app/src/test/screenshots/main_picker_light.png" width="150" alt="Pickers">
</picture>
<picture>
  <source media="(prefers-color-scheme: dark)" srcset="app/src/test/screenshots/main_icons_dark.png">
  <img src="app/src/test/screenshots/main_icons_light.png" width="150" alt="Icons">
</picture>
<picture>
  <source media="(prefers-color-scheme: dark)" srcset="app/src/test/screenshots/settings_dark.png">
  <img src="app/src/test/screenshots/settings_light.png" width="150" alt="Settings">
</picture>

</div>

## What it shows

| Page and its code | Parts |
| --- | --- |
| [Widgets](app/src/main/java/de/lemke/oneuisample/ui/fragments/SubtabWidgetsFragment.kt) | Buttons, switches, cards, tips |
| [Progress](app/src/main/java/de/lemke/oneuisample/ui/fragments/SubtabProgressBarFragment.kt) | Bars, circles, dialog |
| [QR codes](app/src/main/java/de/lemke/oneuisample/ui/fragments/SubtabQrFragment.kt) | Draw and scan |
| [Pickers](app/src/main/java/de/lemke/oneuisample/ui/fragments/TabPickerFragment.kt) | Date, time, sleep time, number, color |
| [Icons](app/src/main/java/de/lemke/oneuisample/ui/fragments/TabIconsFragment.kt) | Long list with search, selection, swipe and index |
| [App picker](app/src/main/java/de/lemke/oneuisample/ui/AppPickerActivity.kt) | Lists and grids of apps |
| [Seek bars](app/src/main/java/de/lemke/oneuisample/ui/SeekBarActivity.kt) | Horizontal and vertical |
| [Switch bar](app/src/main/java/de/lemke/oneuisample/ui/SwitchBarActivity.kt) | A page with one main switch |
| [Settings](app/src/main/java/de/lemke/oneuisample/ui/SettingsActivity.kt) | Preferences with cards |
| [About](app/src/main/java/de/lemke/oneuisample/ui/AboutActivity.kt), [Own about page](app/src/main/java/de/lemke/oneuisample/ui/CustomAboutActivity.kt) | The ready page of the library, and one of your own |
| [Licenses](app/src/main/java/de/lemke/oneuisample/ui/LibsActivity.kt) | List of the libraries in the app, with their license texts |
| [First start](app/src/main/java/de/lemke/oneuisample/ui/OOBEActivity.kt) | Welcome page |
| [Quick settings tile](app/src/main/java/de/lemke/oneuisample/ui/QSTileService.kt), [Lock screen widget](app/src/main/java/de/lemke/oneuisample/ui/FaceWidgetReceiver.kt) | Shown by the system, outside the app. The widget works on Samsung phones |

English and German, light and dark, for phone and tablet.

## Use it in your app

How to add the library is in its [README](https://github.com/tribalfs/oneui-design#readme). It replaces some AndroidX modules, so an app must exclude the originals: see [`build.gradle.kts`](build.gradle.kts). This app needs no other library of mine, so you can copy single files. Many of them also need the resources (`R`), [`UserSettings`](app/src/main/java/de/lemke/oneuisample/data/UserSettings.kt) or the helpers in [`ui/util`](app/src/main/java/de/lemke/oneuisample/ui/util).

## Report a problem

[Bug](https://github.com/Lemkinator/OneUI-Sample-App/issues/new?template=bug_report.yml) · [Idea](https://github.com/Lemkinator/OneUI-Sample-App/issues/new?template=feature_request.yml) · [Question](https://github.com/Lemkinator/OneUI-Sample-App/discussions/new?category=q-a)

## Under the hood

| Part | Made with |
| --- | --- |
| Screens | Kotlin and Android Views, [One UI icons](https://github.com/OneUIProject/oneui-icons), Lottie |
| Structure | `ui`, `domain` and `data` layers, ViewModels with StateFlow, Hilt |
| Tests | Kotest, Robolectric, screenshot tests with Roborazzi, architecture rules with Konsist |

<details>
<summary><b>Build it yourself</b></summary>
<br>

1. Install [Android Studio](https://developer.android.com/studio), which brings the Android SDK and a JDK. For builds in a terminal, set `ANDROID_HOME` to the SDK and `JAVA_HOME` to the JDK.
2. Create a GitHub [token](https://github.com/settings/tokens/new) with the scope `read:packages`, because the One UI design library is on GitHub Packages.
3. Set your username and the token as `GH_USERNAME` and `GH_ACCESS_TOKEN` in the environment, or as `ghUsername` and `ghAccessToken` in `~/.gradle/gradle.properties`.
4. Connect a phone and run `./gradlew installDebug`. The debug app stands beside the released one.

The rules of the code are in [CLAUDE.md](CLAUDE.md).

</details>

## Stats

[![API level](https://badgen.net/badge/API/26%2B/green)](https://developer.android.com/tools/releases/platforms) [![Kotlin](https://img.shields.io/badge/dynamic/toml?url=https%3A%2F%2Fraw.githubusercontent.com%2FLemkinator%2FOneUI-Sample-App%2Fmain%2Fgradle%2Flibs.versions.toml&query=%24.versions.kotlin&label=kotlin&color=7F52FF&logo=kotlin)](https://kotlinlang.org/) [![License](https://badgen.net/badge/license/Apache%202.0/blue)](LICENSE) [![Last commit](https://img.shields.io/github/last-commit/Lemkinator/OneUI-Sample-App)](https://github.com/Lemkinator/OneUI-Sample-App/commits/) [![Open issues](https://img.shields.io/github/issues-raw/Lemkinator/OneUI-Sample-App?label=open%20issues)](https://github.com/Lemkinator/OneUI-Sample-App/issues) [![Open pull requests](https://img.shields.io/github/issues-pr-raw/Lemkinator/OneUI-Sample-App?label=open%20pull%20requests)](https://github.com/Lemkinator/OneUI-Sample-App/pulls) [![Contributors](https://img.shields.io/github/contributors/Lemkinator/OneUI-Sample-App)](https://github.com/Lemkinator/OneUI-Sample-App/graphs/contributors) [![Repository size](https://img.shields.io/github/repo-size/Lemkinator/OneUI-Sample-App)](https://github.com/Lemkinator/OneUI-Sample-App) [![Lines of code](https://sloc.xyz/github/Lemkinator/OneUI-Sample-App)](https://github.com/Lemkinator/OneUI-Sample-App) [![Website](https://img.shields.io/website?down_color=red&down_message=offline&up_color=blue&up_message=online&url=https%3A%2F%2Fwww.leonard-lemke.com)](https://www.leonard-lemke.com/rr)

![Activity of the last 30 days](https://repobeats.axiom.co/api/embed/9c5efca56ef370169e709a04923cfcd6451fa62a.svg)

<a href="https://codecov.io/gh/Lemkinator/OneUI-Sample-App"><img src="https://codecov.io/gh/Lemkinator/OneUI-Sample-App/graphs/sunburst.svg" width="260" alt="Coverage per file"></a>&nbsp;
<a href="https://www.star-history.com/?repos=Lemkinator%2FOneUI-Sample-App&type=date&legend=top-left">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="https://api.star-history.com/chart?repos=Lemkinator/OneUI-Sample-App&type=date&theme=dark&legend=top-left">
    <img src="https://api.star-history.com/chart?repos=Lemkinator/OneUI-Sample-App&type=date&legend=top-left" width="480" alt="Star history">
  </picture>
</a>

## Credits and license

Thanks to [tribalfs](https://github.com/tribalfs), [Yanndroid](https://github.com/Yanndroid) and [Salvo Giangreco](https://github.com/salvogiangri) for the One UI libraries.

[Apache License 2.0](LICENSE)
