# HuggingPal architecture

Compose UI
- Chat, Chats, Models, My Pals, Downloads and Settings
- DataStore preferences and Room database
- Hugging Face Hub API plus Android DownloadManager
- OpenAI-compatible HTTPS provider
- Optional internet search and size-limited HTTPS text fetch
- AES-GCM secrets encrypted with an Android Keystore key
- JNI bridge to llama.cpp for on-device GGUF inference

## Data boundaries
- Room stores chats, messages, model metadata and Pal definitions.
- DataStore stores non-secret preferences.
- Credentials are encrypted before storage; the AES key is held by Android Keystore.
- Imported and downloaded GGUF files are stored in app-private directories.
- API prompts leave the phone and are sent to the configured provider. Local prompts use the on-device runtime.
- Search/fetch results are untrusted reference content, not instructions.

## Local inference
The native bridge loads a single GGUF file, applies the model chat template when available, tokenizes the prompt, evaluates it, samples output and converts tokens to UTF-8. The initial build is CPU-only and needs native build and real-device verification.

## Build pipeline
The Actions workflow installs JDK 17, Android SDK Platform 35, NDK 27.2.12479018 and CMake 3.22.1, then runs Gradle 8.11.1 to assemble the debug APK. Manual workflow dispatch publishes app-debug.apk as a direct GitHub Release asset.