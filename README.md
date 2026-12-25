# HuggingPal for Android

HuggingPal is a local-first Android AI workspace built with Kotlin and Jetpack Compose.

## Features

- Hugging Face model discovery, public repositories, and authorized private/gated repository access using a locally encrypted read token.
- GGUF model import and on-device inference through a JNI bridge to llama.cpp. Current runner supports single-file GGUF models; multi-shard models are not yet supported.
- OpenAI-compatible HTTPS API mode with encrypted API-key storage.
- Custom Pals/personas, prompts and sampling settings, saved chats, and a no-save mode.
- Opt-in internet lookup/fetch tools with private-address protections.
- Concurrent model downloads with individual progress bars, percentages, byte counters, cancellation, and retry.
- Storage preflight showing current free/total space and projected remaining space; it blocks batches that exceed known available space and warns when space may become low or model size is unknown.
- Explicit, user-triggered device actions only. HuggingPal does not autonomously control games or apps.

## GitHub APK builds

Pushing to `main` or manually starting **Build HuggingPal APK** from the Actions tab runs unit tests and assembles a debug APK. A successful build uploads an Actions artifact and publishes a prerelease containing `app-debug.apk` on GitHub Releases.

You can check builds on the repository's **Actions** tab. Releases appear at: <https://github.com/theonedeatwatchmanofdoom-sudo/HuggingPal/releases>.

The APK is a testing build, not a Play Store release. Hardware support and local-inference speed depend on the Android device and the model selected.

## Build requirements

- JDK 17
- Android SDK Platform 35 and Build Tools 35.0.0
- Android NDK 27.2.12479018
- CMake 3.22.1
- Gradle 8.11.1

The GitHub Actions workflow installs the Android packages and runs `:app:testDebugUnitTest` and `:app:assembleDebug`.

## Security notes

Never commit Hugging Face tokens, API keys, or signing keys. Tokens and API keys are stored using Android Keystore-backed encryption. Internet lookup tools are opt-in.

## Verification status

A GitHub Release is created only after the unit tests and APK assembly step succeed. CI results and device compatibility should be checked for each build; a successful compile does not replace testing on a physical Android device.
