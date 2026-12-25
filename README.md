# HuggingPal for Android

This repository is the GitHub mirror for the HuggingPal Android project.

## Current repository status

The GitHub connection now has write access, and an initial set of project configuration, Android manifest, persistence models, secure credential storage, API client, theme, device-launch helper, documentation, and an APK workflow have been committed.

**This repository is not yet a complete or buildable app snapshot.** The main Compose screen, Hugging Face client, internet retrieval clients, and native llama.cpp JNI implementation have not yet been mirrored here. Therefore the Actions workflow is expected to fail until those source files are added. No APK has been built or released from this repository yet.

The complete source project archive is available separately in the ChatGPT conversation as `HuggingPal-source.zip`. It contains the fuller source tree and documentation, but has not been imported in full into this GitHub repository.

## Planned build

The included workflow is intended to build an Android debug APK using JDK 17, Android SDK 35, NDK 27.2.12479018, CMake 3.22.1 and Gradle 8.11.1. Once the repository source is complete and the workflow succeeds, a manual workflow run will publish `app-debug.apk` as a GitHub Release asset.

## Security and limitations

- Private or gated Hugging Face repositories require an account that already has permission.
- API keys and Hugging Face tokens should never be committed to Git.
- Device interaction is limited to explicit app-launch actions; no hidden or autonomous AccessibilityService control is included.
- A successful debug build will still need physical-device testing before it can be considered stable.

See `docs/` for the current architecture, feature map and quick-start notes.
