# Installation and configuration

## Requirements

| Item | Requirement |
|---|---|
| Android Studio | Recent stable version |
| Android SDK | **Platform 37** (the project uses `compileSdk = 37` and `targetSdk = 37`) — install it from *Tools → SDK Manager* |
| JDK | The JDK bundled with Android Studio (the project targets Java 11 compatibility) |
| Device | Android 8.0 (API 26) or higher, with a camera. A **real device is recommended**: the camera and the model are hard to test on most emulators |
| Internet | Needed only for the first Gradle sync (dependency download), not to run the app |

## Get the project

```bash
git clone https://github.com/boussandelchouaib/SmartVision-AI.git
```

Then in Android Studio: **File → Open** and select the cloned folder. Wait for the Gradle sync to finish.

## Check the model file

The YOLO model must be present at:

```
app/src/main/assets/yolo26n_w8a32.tflite
```

The Gradle configuration keeps the `.tflite` file uncompressed inside the APK, which is required to load it
from `assets`:

```kotlin
android {
    androidResources {
        noCompress += "tflite"
    }
}
```

## Run on a device

1. Enable **Developer options** and **USB debugging** on the phone.
2. Connect the phone with a USB cable and accept the debugging prompt.
3. Select the device in the Android Studio toolbar and click **Run ▶**.
4. On first launch, accept the camera permission when asked.

## Command-line build

```bash
./gradlew assembleDebug        # Windows: gradlew.bat assembleDebug
```

The debug APK is generated in `app/build/outputs/apk/debug/`.

## Dependencies

Declared in `app/build.gradle.kts`:

| Library | Version |
|---|---|
| CameraX (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`) | 1.6.2 |
| Google AI Edge LiteRT (`com.google.ai.edge.litert:litert`) | 2.3.2 |
| Jetpack Compose (via BOM), Material 3, Material Icons Extended | managed by the Compose BOM |
| `androidx.lifecycle:lifecycle-runtime-compose` | 2.9.0 |

## Troubleshooting

**Many red errors such as `Cannot access class ComposableFunction0`**
The IDE has an out-of-date classpath, usually after changing `build.gradle.kts`.
Click **Sync Now**, then **Build → Clean Project** and **Build → Rebuild Project**. If errors remain:
**File → Invalidate Caches… → Invalidate and Restart**.

**`Couldn't find meta-data for provider with authority ….fileprovider` when taking a photo**
The `<provider>` declaration in `AndroidManifest.xml` must contain the `<meta-data>` entry pointing to
`@xml/file_paths`, and `app/src/main/res/xml/file_paths.xml` must exist.

**"Erreur modèle" shown on the live screen**
The model could not be loaded. Check that `yolo26n_w8a32.tflite` is in `app/src/main/assets/` and that
`noCompress += "tflite"` is present in `build.gradle.kts`.

**The camera stays black or the permission screen is shown**
Grant the camera permission in *Settings → Apps → SmartVision AI → Permissions*.

**The Save button says it is unavailable**
Saving to the gallery requires Android 10 or above. Use **Share** on older versions.

**The launcher icon did not change after an update**
Uninstall the old version from the phone, then reinstall.

## Release builds

The `release` build type has code shrinking enabled. Test a release build on a real device
(`./gradlew assembleRelease`) before distributing it, and sign it with your own keystore.
Never commit the keystore or `keystore.properties`; both are excluded by `.gitignore`.
