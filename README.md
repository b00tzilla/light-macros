# Macros for Light Phone III

A calorie and macro tracker built as a [LightOS](https://www.thelightphone.com) tool. Log food on
your Light Phone, then hand the day's totals to Apple Health with one QR scan from an iPhone, so
apps that read Health (MacroFactor, Cronometer, Lose It and others) stay up to date.

Everything is stored on the phone. The only network call is the barcode lookup in
[Open Food Facts](https://world.openfoodfacts.org), which sends nothing but the barcode.

## What it does

- **Home**: today's calories against your target, protein, carbs and fat, and today's entries.
- **SCAN**: scan a product barcode (EAN/UPC) and get its nutrition per serving or per 100 g.
- **ADD**: re-log a recent food, or enter a new one by hand.
- **SYNC**: shows a QR code with every day not yet sent to Health. Scan it with the iPhone camera
  to run the "Light Macros" Shortcut, then tap DONE.
- **Targets** (settings icon): daily calories and macro goals.

## Apple Health sync

The Light Phone can't write to Apple Health, so an iPhone (or iPad) does it through a Shortcut.
The QR code holds a link like:

```
shortcuts://run-shortcut?name=Light%20Macros&input=text&text=LM1;2026-12-17,1640,120,180,55
```

Each sync only includes entries never synced before, so totals are never counted twice. Set up
the Shortcut with [docs/apple-health-shortcut.md](docs/apple-health-shortcut.md).

## Building

This repo is a copy of Light's [light-sdk](https://github.com/lightphone/light-sdk) scaffold; the
tool itself lives in [`tool/`](tool/). See [docs/SDK_README.md](docs/SDK_README.md) for the SDK's
own instructions.

1. Install Android Studio and open this folder.
2. Make an emulator: 1080 × 1240, 3.92", API 34, no Google Play Services.
3. Run the `tool` configuration, or `./gradlew :tool:installDebug`.
4. Unit tests: `./gradlew :tool:testDebugUnitTest -DlightSdk.toolOnly=true`.

The camera works in a plain emulator. Testing on a real LP3 needs developer mode and the Tool
Manager; see [docs/sideloading](docs/sideloading/README.md).

CI builds a debug APK on every push (Actions → Build → artifacts).

## Updating the SDK

Light's SDK changes quickly. To pull in their changes:

```
git remote add upstream https://github.com/lightphone/light-sdk.git
git fetch upstream
git merge upstream/main
```

## Code map (`tool/src/main/kotlin/io/github/b00tzilla/macros/`)

| File | What it holds |
|------|---------------|
| `Data.kt` | Room database, food entries, repository, daily targets |
| `HealthSync.kt` | Groups unsynced entries by day and builds the QR payload |
| `OpenFoodFacts.kt` | Barcode lookup |
| `HomeScreen.kt` | Today's totals and entries |
| `ScanScreen.kt`, `AddFoodScreen.kt`, `EntryFormScreen.kt` | Logging food |
| `SyncScreen.kt`, `QrCode.kt` | The sync QR code |
| `EntryScreen.kt`, `TargetsScreen.kt` | Entry details, daily targets |

## Ideas for later

- Weigh-ins and a smoothed weight trend
- An optional evening reminder via the SDK's `alerts` capability
- Per-meal entries in Health instead of daily totals

## License

MIT, like the Light SDK. See [LICENSE](LICENSE).
