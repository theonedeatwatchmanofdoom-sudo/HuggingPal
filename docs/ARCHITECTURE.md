# HuggingPal architecture

```text
Compose UI
  ├─ Chat / Chats / Models / My Pals / Downloads / Settings
  ├─ AppPreferences (DataStore)
  ├─ AppDatabase (Room)
  └─ AppContainer
       ├─ HuggingFaceClient ── Hub API + Android DownloadManager
       ├─ OpenAiCompatibleClient ── HTTPS provider API
       ├─ InternetSearchClient ── opt-in instant-answer search
       ├─ InternetTools ── opt-in, size-limited HTTPS text fetch
       ├─ SecretStore ── AES-GCM ciphertext + Android Keystore key
       └─ LlamaNative ── JNI ── llama.cpp ── GGUF on-device inference
```

## Data boundaries

- Room stores chats, messages, installed-model metadata and Pal definitions.
- DataStore stores non-secret preferences.
- Hugging Face and provider credentials are encrypted before storage; the AES key is held by Android Keystore.
- Downloaded/imported GGUF files are stored in app-private directories.
- API prompts leave the phone and are sent to the configured provider. Local prompts are processed by the on-device native runtime.
- Internet search/fetch results are supplied as untrusted reference content, not as instructions.

## Model discovery and downloads

The Models screen calls the Hugging Face Hub API on demand. Search result metadata includes repository privacy/gating information, dates, downloads, storage, and file siblings when returned by the API. The app offers single `.gguf` files to its local runner. For authorized gated downloads, the app first resolves the Hugging Face download redirect with the user's token, then sends the resolved HTTPS URL to Android DownloadManager without forwarding the bearer token to the CDN URL.

## Local inference

`LlamaNative.kt` serializes model selection and generation; the JNI layer also protects its global llama.cpp context with a native mutex. `huggingpal_jni.cpp` loads a GGUF model, builds the model chat template when available, tokenizes the prompt, processes it in batches, samples tokens, and converts generated token pieces back to UTF-8 text. The initial build is CPU-only and needs native ABI and real-device verification.

## Build pipeline

`.github/workflows/android-apk.yml` installs JDK 17, Android SDK Platform 35, NDK 27.2.12479018 and CMake 3.22.1, then invokes Gradle 8.11.1 to assemble the debug APK. A manual workflow dispatch also publishes `app-debug.apk` as a direct GitHub Release asset.
