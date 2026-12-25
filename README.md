# HuggingPal for Android

HuggingPal is a local-first Android AI workspace. The full updated Android Studio project is currently provided as a source archive from the project conversation; the GitHub repository sync is not yet complete.

## Included in the source archive

- Kotlin + Jetpack Compose Android app.
- Hugging Face live model discovery, public repositories, and authorized private/gated repository access using a locally encrypted read token.
- GGUF model import and local inference through a JNI bridge to llama.cpp (single-file GGUF runner; device/architecture compatibility varies).
- API mode for OpenAI-compatible HTTPS endpoints with an encrypted API key.
- Custom Pals, model prompts and sampling settings, saved chats, and a no-save mode.
- Opt-in internet lookup/fetch tools with public-address restrictions.
- Model downloads with concurrent queueing, per-transfer progress bars, percentages, byte counters, cancellation and retry.
- Storage preflight: current free/total capacity, active-download reservations, estimated free space after the batch, hard blocking when known-size downloads exceed available space, and confirmation warnings below 1 GiB or when size metadata is missing.
- GitHub Actions workflow intended to build a directly installable debug APK and publish it as a Release asset.

## Current verification status

The source archive ZIP was integrity-checked. This environment does not have the Android SDK, Android NDK, Gradle, or a physical Android device, so no successful APK build or phone installation test has been verified yet. Do not treat an unbuilt source archive as an APK.

The repository upload is incomplete: this README is present, but the complete project source and workflow have not been synced to this repository yet. The standalone source archive is the authoritative current snapshot.

## Build requirements

The source project expects JDK 17, Android SDK Platform 35, Build Tools 35.0.0, NDK 27.2.12479018, CMake 3.22.1, and Gradle 8.11.1. After source sync, GitHub Actions can run unit tests and assemble `app/build/outputs/apk/debug/app-debug.apk`.

The debug APK is for testing, not Play Store publication. Never commit Hugging Face tokens, API keys, or signing keys.
