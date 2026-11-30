# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project follows [Semantic Versioning](https://semver.org/).

## [Unreleased]

## [1.0.0] - YYYY-MM-DD

> Replace the date when you create the `v1.0.0` tag.

### Added
- Home screen offering three modes: import an image from the gallery, take a photo, or use the live camera.
- Real-time object detection with a YOLO26n model (`yolo26n_w8a32.tflite`) running on-device with Google AI Edge LiteRT (CPU).
- Live camera mode (CameraX) with bounding boxes, class names, confidence scores, object counter, FPS and inference time.
- Live controls: flashlight, pause/resume detection, show/hide labels, adjustable confidence threshold.
- Image analysis mode (gallery and camera photo) with EXIF orientation handling and instant threshold adjustment.
- Export of the annotated image to the gallery (`Pictures/SmartVisionAI`, Android 10+) and sharing through the Android share sheet.
- Custom adaptive launcher icon.
- "About" dialog with author information.
- Dark user interface built with Jetpack Compose and Material 3.
