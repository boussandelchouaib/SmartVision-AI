# Contributing to SmartVision AI

Thank you for your interest in this project! Contributions of all sizes are welcome:
bug reports, documentation fixes, and code improvements.

## Reporting a bug

Open an issue and include:

- Device model and Android version
- Which mode was used (gallery, photo, or live camera)
- Steps to reproduce the problem
- Expected behavior and actual behavior
- A screenshot or the Logcat output if available

## Suggesting an improvement

Open an issue describing the use case first, so the idea can be discussed before any code is written.

## Development setup

See [docs/INSTALLATION.md](docs/INSTALLATION.md) to build and run the project.

## Workflow

1. Fork the repository and create a branch from `main`:
   `git checkout -b feature/short-description` (or `fix/short-description`).
2. Make your changes in small, focused commits.
3. Build and test on a real device (the camera and the model cannot be fully tested on most emulators).
4. Open a pull request describing **what** changed and **why**.

## Code guidelines

- Follow the [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html).
- Keep detection logic (`YoloDetector`, `YoloPostProcessor`) independent from the UI code.
- Never run inference on the main thread.
- Close native resources (model, buffers, camera) when they are no longer needed.
- Do not hard-code secrets, local paths, or personal data.
- Avoid adding a dependency unless it is clearly justified.

## Pull request checklist

- [ ] The project builds without errors (`./gradlew assembleDebug`)
- [ ] The three modes still work on a device
- [ ] No unrelated files were changed
- [ ] Documentation and `CHANGELOG.md` were updated if behavior changed

## License of contributions

By submitting a contribution, you agree that it is released under the same license as the project (see the `LICENSE` file).
