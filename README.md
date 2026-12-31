# Patta Doctor: crop leaf disease checker for Android (offline)

[![android](https://github.com/SUBHAM09713/patta-doctor-android/actions/workflows/android.yml/badge.svg)](https://github.com/SUBHAM09713/patta-doctor-android/actions/workflows/android.yml)

Take a photo of a leaf and the app says which of 38 crop conditions it looks like (14 crops, healthy or diseased), with short care advice in **English or Hindi**. The model runs on the phone, so it works in a field with no internet.

**[Download the APK](https://github.com/SUBHAM09713/patta-doctor-android/releases/tag/latest)** (Android 8 or newer, 44 MB). It's built and tested automatically on every change.

<img src="docs/screenshot.png" width="300" alt="The app on an Android emulator, showing a tomato leaf identified as late blight with 91% confidence">

*Real screenshot, taken automatically by the CI test on an Android 11 emulator.*

## How it works

| Part | What |
|---|---|
| Model | MobileNetV3-Small distilled from EfficientNet-B0 ([model-compression project](https://github.com/SUBHAM09713/model-compression-plant-disease)): **99.05% accuracy** on 10,709 held-out PlantVillage photos, 6.2 MB |
| On the phone | ONNX Runtime for Android, CPU, float32 |
| Preprocessing | Written in plain Kotlin: a port of PIL's antialiased resize + torchvision's crop and normalisation, so the phone feeds the model exactly what it saw in training |
| App | Kotlin, Jetpack Compose, camera or gallery photo, English + Hindi (follows the phone's language) |
| Safety | Below 60% confidence it says **"Not sure"** and asks for a better photo instead of naming a disease. Advice is general (remove infected leaves, avoid wetting leaves, ask an expert before spraying) and gives the free Kisan Call Centre number. It never recommends a pesticide or a dose. |

## Testing: checking that the phone gives the same answer as Python

A phone app can quietly disagree with the notebook it came from. Common causes are a different resize, RGB vs BGR, or a missing normalisation. Three layers of tests catch this, all run by GitHub Actions on every push:

1. **JVM unit tests:** the real model with the app's Kotlin preprocessing, on four leaf photos. The answer and the confidence must match the Python/PIL pipeline within 3 points. My Python port of the same resize matches PIL to within 1 grey level per pixel.
2. **On-device tests on an Android 11 emulator:** Android's own JPEG decoder plus ONNX Runtime for Android must give the right disease. The app must also start and show its buttons.
3. **Screenshot test:** opens a photo in the real app and saves what the screen shows (the image above).

The APK is published only if all of these pass.

## Problems I hit and fixed

- **`javax.imageio` doesn't exist in Android unit tests**, so the test photos are stored as decoded RGB.
- **The JVM tests need the desktop ONNX Runtime, not the Android one.** Both define the same classes, so the Android artifact is excluded from the unit-test classpath.
- **The first APK was 86 MB** because ONNX Runtime ships native code for four CPU types. The release build now keeps only phone CPUs (ARM), which brings it to 44 MB. Debug builds keep x86 for the emulator.
- **Phone photos are 12+ megapixels.** The app decodes at about 512 px first (cheap), then runs the PIL-style resize. A plain bilinear shrink from full size would alias and could change the answer.

## Limitations

- **PlantVillage photos are taken in a lab:** one leaf, plain background. On real field photos, accuracy is known to drop a lot (published studies report large falls). The app says so on screen, but I have not measured it on field photos myself.
- **It knows 14 crops only.** A leaf from any other plant still gets one of the 38 labels. The confidence cut-off helps but isn't a real "unknown plant" detector.
- **Not tested on a physical phone yet**, only on the emulator. Speed on real phones is not measured.
- **Advice is general**, not a treatment plan. Always check with an agriculture expert.

## Build it yourself

```bash
./gradlew testDebugUnitTest        # unit tests (no phone needed)
./gradlew assembleRelease          # APK in app/build/outputs/apk/release/
./gradlew connectedDebugAndroidTest  # with a phone or emulator connected
```
