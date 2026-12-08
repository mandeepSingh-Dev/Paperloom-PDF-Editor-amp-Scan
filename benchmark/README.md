# Paperloom performance benchmarks

P14.1 measures a release-like app on a physical mid-range phone. Android 13 or higher supports profile generation
without root. Use a dedicated test device with USB debugging and keep unrelated PDFs off the device.

## Prepare the fixture

1. Finish Android Studio Gradle sync. Install the app's `nonMinifiedRelease` variant to prepare profile generation.
   For the benchmark run, use `benchmarkRelease`. Verify the test variant opens without an overlaid system dialog.
2. Copy `core/testing/src/main/resources/corpus/large_300_pages.pdf` to the phone. Finish onboarding, import the
   fixture from Downloads, open page 1, and return to Home. Check that it is in Home's Recent section.
3. Use vertical scrolling and keep App lock off on the test install. Seed the fixture again if changing variants
   resets app data. Keep device refresh rate, app settings, and the AdMob configuration fixed between comparisons.

## Generate and measure

On Windows, from the project directory:

```powershell
.\gradlew.bat :app:generateReleaseBaselineProfile "-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.enabledRules=BaselineProfile"
.\gradlew.bat :benchmark:connectedBenchmarkReleaseAndroidTest "-Pandroid.testInstrumentationRunnerArguments.androidx.benchmark.enabledRules=Macrobenchmark"
```

Keep the generated `baseline-prof.txt` in the app source directory reported by the generation task. Rebuild the
release APK and check for `assets/dexopt/baseline.prof` in APK Analyzer.

- **Cold start under 1.5 seconds** uses the median `timeToInitialDisplayMs` from the startup benchmark.
- **First rendered page under 1 second** uses the median of the `PDF open latency (ms)` samples in the
  instrumentation output. The samples include input dispatch and accessibility detection. Start with the fixture
  at page 1 to measure that page. The timer ends when a rendered page is observable.
- **Viewer jank under 5%** uses the viewer scroll Perfetto traces. In the app's Frame Timeline, divide frames
  that missed their deadline by total app frames in the measured scroll interval. FrameTimingMetric percentiles
  help diagnose the result. The percentiles alone do not supply the exact percentage.

Record the phone model, OS, build and ads configuration with the results. Generation and metrics are pending owner
verification.
