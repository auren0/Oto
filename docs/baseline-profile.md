# Android Baseline Profile

A Baseline Profile lists the classes and methods ART compiles ahead of time when the app is installed, so cold start and the first screens do not wait for the JIT. Release builds package every profile under `androidApp/src/main`:

- `baseline-prof.txt`, inherited from upstream and recorded on a phone.
- `baselineProfiles/`, recorded with the `:baselineprofile` module.

## Record it again

Connect one device or emulator with Android 13 or later and network access, with the screen unlocked and the language set to English. Then run:

```bash
./gradlew :baselineprofile:connectedBenchmarkAndroidTest -PcollectBaselineProfile
```

`-PcollectBaselineProfile` turns R8 off for the `benchmark` build type, because profile rules must name classes and methods as they appear in the sources. The run installs `io.github.auren0.oto.benchmark` beside the release app, answers first-run setup without opting in to anything, and walks through Home, Search and Library.

Copy the `*-baseline-prof.txt` file from `baselineprofile/build/outputs/connected_android_test_additional_output/` over `androidApp/src/main/baselineProfiles/oto.txt`.
