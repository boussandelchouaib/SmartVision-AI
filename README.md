<div align="center">

# SmartVision AI

**Real-time object detection on Android, fully on-device, powered by YOLO26n and Google AI Edge LiteRT.**

![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)
![Camera](https://img.shields.io/badge/CameraX-1.6.2-4285F4?logo=google&logoColor=white)
![Inference](https://img.shields.io/badge/LiteRT-2.3.2-FF6F00?logo=tensorflow&logoColor=white)
![Model](https://img.shields.io/badge/Model-YOLO26n-00E5A0)
<!-- Add the license badge once the LICENSE file is chosen, e.g.:
![License](https://img.shields.io/badge/License-AGPL--3.0-blue) -->

</div>

---

## Overview

**SmartVision AI** is an Android application that detects everyday objects (the 80 COCO classes) and draws
bounding boxes with class names and confidence scores.

All computation happens **on the phone**: no server, no cloud API, and the app does not even request the
`INTERNET` permission. The detector is a quantized **YOLO26n** model exported to TFLite and executed with the
**Google AI Edge LiteRT** `CompiledModel` API.

The app was built as a practical study in **embedded AI**: running a deep-learning model efficiently on a
resource-constrained mobile device while keeping the interface responsive.

## Download

A ready-to-install Android APK is available on the
[**Releases page**](https://github.com/boussandelchouaib/SmartVision-AI/releases/latest).

1. Download `SmartVisionAI-v1.0.0.apk` on your phone (Android 8.0 or higher).
2. Open the file. If Android asks, allow your browser or file manager to **install unknown apps**.
3. Install, launch **SmartVisionAI1**, and grant the camera permission when asked.

> The APK is not distributed through the Play Store, so Android may display a security warning
> during installation. You can verify the download with the SHA-256 checksum published in the release notes.

## Main features

When the app starts, the user chooses between three modes:

| Mode | Description |
|---|---|
| **Import an image** | Pick a photo from the phone gallery (Android Photo Picker, no storage permission needed) |
| **Take a photo** | Open the phone camera, then analyze the captured picture |
| **Live camera** | Continuous real-time detection on the camera stream |

Additional features:

- Bounding boxes with class name and confidence percentage, one color per class
- Object counter and per-class summary chips (e.g. `person ×2`)
- Live view: FPS and inference time displayed on screen
- Live controls: flashlight, pause/resume detection, show/hide labels
- Adjustable confidence threshold (20 % to 90 %); in image modes the boxes update instantly without re-running the model
- Save the annotated image to the gallery (`Pictures/SmartVisionAI`, Android 10+) and share it
- EXIF-aware image loading, so rotated photos are analyzed correctly
- Dark Material 3 interface built with Jetpack Compose, custom adaptive launcher icon

## Technologies and tools

| Area | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Camera | CameraX 1.6.2 (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`) |
| Inference | Google AI Edge LiteRT 2.3.2 (`CompiledModel`, CPU accelerator) |
| Model | Ultralytics YOLO26n, TFLite, 8-bit weights / float32 activations |
| Build | Gradle (Kotlin DSL), Android Studio |
| Min / Target SDK | 26 / 37 |

## System architecture

```mermaid
flowchart LR
    A[Live camera<br/>CameraX ImageAnalysis] --> D
    B[Gallery image<br/>Photo Picker] --> D
    C[Camera photo<br/>TakePicture] --> D
    D[Pre-processing<br/>rotate, resize 640x640,<br/>RGB, /255, NCHW] --> E[YOLO26n<br/>LiteRT CompiledModel]
    E --> F[Post-processing<br/>threshold + NMS]
    F --> G[Compose overlay<br/>boxes, labels, counters]
    G --> H[Save / Share]
```

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for the full technical description.

## YOLO model information

| Property | Value |
|---|---|
| Model | YOLO26n (Ultralytics) |
| File | `app/src/main/assets/yolo26n_w8a32.tflite` (about 2.7 MB) |
| Input | `[1, 3, 640, 640]`, float32, RGB, normalized to 0–1, channels first |
| Output | `[1, 84, 8400]`, float32 (4 box values + 80 class scores for 8400 candidates) |
| Classes | 80 COCO classes |
| Quantization | 8-bit weights, float32 activations |

Because the exported model outputs raw candidates, the app performs the confidence filtering and
non-maximum suppression itself (IoU threshold 0.45, per class). Details in [docs/MODEL.md](docs/MODEL.md).

## Getting started

### Prerequisites

- A recent stable version of **Android Studio** with the **Android SDK Platform 37** installed
- An Android device running **Android 8.0 (API 26) or higher** with a camera (a real device is recommended)

### Build and run

```bash
git clone https://github.com/boussandelchouaib/SmartVision-AI.git
cd SmartVision-AI
```

1. Open the folder in Android Studio and wait for the Gradle sync to finish.
2. Connect your phone (USB debugging enabled) or start an emulator.
3. Click **Run ▶**, or build from the command line:

```bash
./gradlew assembleDebug        # Windows: gradlew.bat assembleDebug
```

Full instructions and troubleshooting: [docs/INSTALLATION.md](docs/INSTALLATION.md).

## Usage

1. Launch the app and pick a mode on the home screen.
2. **Live camera**: grant the camera permission, then point the phone at objects. Use the side buttons for the flashlight, pause, labels, and the confidence slider.
3. **Import an image / Take a photo**: wait for the analysis, adjust the confidence slider if needed, then use **Save** or **Share**.
4. Tap the **ⓘ** icon on the home screen for information about the author.

## Screenshots

<table>
  <tr>
    <td align="center"><b>Home screen</b><br><img src="docs/screenshots/home.jpg" width="230" alt="Home screen"></td>
    <td align="center"><b>About dialog</b><br><img src="docs/screenshots/about.jpg" width="230" alt="About dialog"></td>
  </tr>
</table>

### The three modes

<table>
  <tr>
    <td align="center"><b>1. Import an image</b><br><img src="docs/screenshots/mode1-gallery.jpg" width="230" alt="Mode 1: image from the gallery"></td>
    <td align="center"><b>2. Take a photo</b><br><img src="docs/screenshots/mode2-photo.jpg" width="230" alt="Mode 2: photo taken with the camera"></td>
    <td align="center"><b>3. Live camera</b><br><img src="docs/screenshots/mode3-live.jpg" width="230" alt="Mode 3: live camera detection"></td>
  </tr>
</table>

## Performance

Inference runs on the **CPU** through LiteRT. The app displays the measured values on screen.

Readings observed on a **Xiaomi Redmi 9T** (single readings taken from the app screens, not averaged benchmarks):

| Mode | Input | Time shown by the app | FPS |
|---|---|---|---|
| Live camera | camera stream | 593 ms | about 1 |
| Image analysis | 1672 x 941 px image | 632 ms | - |
| Image analysis | 920 x 2000 px image | 661 ms | - |

What the time covers:

- **Live camera**: from receiving the frame to having the final detections (bitmap conversion,
  pre-processing, inference, post-processing).
- **Image analysis**: pre-processing, inference and post-processing of one image (model loading and image decoding excluded).

> Results depend on the device, its temperature and background load. On this mid-range phone, the live mode is
> best suited to slow-moving scenes. Hardware acceleration is listed in the future improvements.

## Project structure

```
SmartVision-AI/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── assets/
│       │   └── yolo26n_w8a32.tflite        # YOLO26n model
│       ├── java/com/smartvisionai1/app/
│       │   ├── MainActivity.kt             # Navigation, screens, camera pipeline, overlay
│       │   ├── YoloDetector.kt             # Pre-processing + LiteRT inference
│       │   ├── YoloPostProcessor.kt        # Threshold + NMS + class labels
│       │   └── ImageExport.kt              # Annotated image rendering, save, share
│       └── res/
│           ├── drawable/                   # Launcher icon (vector)
│           ├── mipmap-anydpi/              # Adaptive icon definitions
│           └── xml/                        # FileProvider paths, backup rules
├── docs/
│   ├── ARCHITECTURE.md
│   ├── INSTALLATION.md
│   ├── MODEL.md
│   └── screenshots/
├── gradle/
├── CHANGELOG.md
├── CONTRIBUTING.md
└── README.md
```

## Known limitations

- Inference uses the CPU only; no GPU/NPU delegate is configured yet. On the test device (Xiaomi Redmi 9T), live detection runs at about 1 FPS.
- Images are stretched to 640 × 640 (no letterboxing), which can slightly affect accuracy on non-square images.
- In the image modes, the model is reloaded for every analyzed image.
- Saving to the gallery is available on Android 10 and above; on older versions use **Share**.
- The interface is currently in French only.
- There are no automated tests yet.

## Future improvements

- Hardware acceleration (GPU / NPU) through LiteRT
- Letterbox pre-processing and reuse of the loaded model across analyses
- Externalized strings with English / French / Arabic localization
- Unit tests for the post-processing (NMS, coordinate handling)
- Video file analysis and custom model loading

## Author

**Boussandel Chouaib**
University of Jijel — Faculty of Science and Technology
Electronics · Embedded Systems

<!-- Optional: add your GitHub / LinkedIn / e-mail links here. -->

## License

See the [`LICENSE`](LICENSE) file.

### Third-party components

| Component | License |
|---|---|
| Ultralytics YOLO26 (model weights) | AGPL-3.0, or Ultralytics Enterprise License |
| Google AI Edge LiteRT | Apache License 2.0 |
| AndroidX (CameraX, Compose, Activity, Lifecycle) | Apache License 2.0 |

The YOLO26 model is distributed under the **AGPL-3.0** license by default, which affects how this
project can be licensed and distributed. See [docs/MODEL.md](docs/MODEL.md).
