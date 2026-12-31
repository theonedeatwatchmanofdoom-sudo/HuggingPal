# HuggingPal for Android

HuggingPal is a local-first Android AI workspace built with Kotlin and Jetpack Compose.

## Install the Android app

Open the latest [GitHub Release](https://github.com/theonedeatwatchmanofdoom-sudo/HuggingPal/releases/latest) and download **HuggingPal.apk**. It is an Android APK, not a source archive. Android may ask you to allow installation from the app or browser that opened the file.

The APK is a debug-signed testing build. It is intended for direct installation and testing, not Google Play distribution.

## Working features

- Native Android app with Chat, Chats, Models, My Pals, Downloads and Settings screens.
- Live Hugging Face Hub model search, sort/filter choices, model dates, GGUF metadata, and authorized private/gated repository access.
- GGUF import and on-device llama.cpp inference through JNI; the current runner supports single-file GGUF models.
- Storage checks before download, projected free-space estimates, download progress, cancel/retry, and low-storage warnings.
- OpenAI-compatible HTTPS API mode with API keys encrypted using Android Keystore-backed storage.
- Saved or temporary chats, custom Pals, per-model system prompts and inference settings.
- Chat-level model selection, response length controls (Very short through Unlimited), response-effort guidance, and optional concise reasoning summaries.
- Optional /search and /fetch reference tools. Retrieved page content is treated as untrusted data.
- App launching only after a user presses the launch button.

## Important boundaries

- HuggingPal does not bypass Hugging Face private/gated access controls. A private repository requires a token belonging to an account already granted access.
- Model files and prompt inference for local GGUF mode remain on the phone. API mode sends prompt content to the provider configured in Settings.
- The response-length dropdown applies a generation token budget capped by the model setting and estimated remaining context. Unlimited means the available configured context/output budget, not infinite generation.
- Show reasoning summaries asks for concise explanations; it does not expose private internal reasoning traces.
- This version does not implement hosted cloud inference, phone-wide autonomous Accessibility control, autonomous Minecraft gameplay, a full Android emulator, automatic model training/fine-tuning, or an online extension marketplace. Those require additional services, permissions, and isolated infrastructure and are not represented as working features.

## GitHub APK builds

Pushing to the default branch or manually starting Build HuggingPal APK from the Actions tab runs unit tests, assembles an installable debug APK, verifies the APK signature, uploads the APK artifact, and publishes **HuggingPal.apk** on GitHub Releases.

## Build requirements

- JDK 17
- Android SDK Platform 35 and Build Tools 35.0.0
- Android NDK 27.2.12479018
- CMake 3.22.1
- Gradle 8.11.1

Never commit Hugging Face tokens, API keys, or signing keys. Credentials are encrypted on-device using Android Keystore-backed storage.

A successful CI build confirms the automated tests and APK packaging completed; it does not replace tests on a physical Android device with the target model and Android version.
