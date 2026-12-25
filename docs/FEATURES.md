# HuggingPal feature map

| Feature | Implementation | Current status / limit |
|---|---|---|
| Android navigation and theme | `ui/HuggingPalRoot.kt`, `ui/theme/Theme.kt` | Compose drawer; Chat, Chats, Models, My Pals, Downloads, Settings; light/dark |
| Chat engine selector | `ui/HuggingPalRoot.kt` | Auto (local if selected), explicit local, explicit API |
| Saved chats | `data/Entities.kt`, `data/Daos.kt` | Room persistence and delete controls |
| No-save chat mode | Compose session state + DataStore | New messages remain temporary and are not inserted into Room while off |
| Live Hugging Face search | `data/HuggingFaceClient.kt` | Hub API query at runtime; first 100 results per query |
| Sort/filter | Hub API and UI | Relevance/default, downloads, least downloads, updated, newest, smallest available GGUF, GGUF-only |
| Model dates and size | Hub sibling/blob metadata | Relative last-update age; actual GGUF file size if the API provides it, otherwise repo-storage estimate |
| Private/gated access | `security/SecretStore.kt`, `HuggingFaceClient.kt` | Encrypted read token; user must already have repository permission |
| Model downloads | Android DownloadManager | Queue multiple single-file GGUF variants; per-item progress bar, percentage, downloaded/total bytes, cancellation and retry; authenticated Hugging Face redirect is resolved without forwarding bearer token to CDN |
| Storage preflight | `data/StorageSpace.kt`, Models + Downloads UI | Free/total space on the actual download volume; current queued-transfer reservations; projected free space after downloads; hard stop when known-size batch exceeds space; warning/confirmation below 1 GiB and when size metadata is missing |
| Local GGUF import | Storage Access Framework | Copies selected `.gguf` into app-private storage |
| Local AI inference | `ai/LlamaNative.kt`, `src/main/cpp` | `llama.cpp` JNI bridge; CPU baseline; single-file GGUF; serialized model lifecycle; Android NDK/device verification required |
| API-key mode | `OpenAiCompatibleClient.kt`, `SecretStore.kt` | OpenAI-compatible HTTPS chat-completions endpoint |
| Model prompt/settings | Model editor + Room | System prompt, context, max output, temperature, top-p and top-k |
| Pals | Room + Pal editor | Create/edit/delete, description, prompt, optional preferred installed model |
| Internet tools | `InternetSearchClient.kt`, `InternetTools.kt` | Opt-in `/search`, `/web`, `/fetch`; capped public content only; not a browser |
| Device action | `device/DeviceActions.kt` | User-triggered Minecraft launch only; no Accessibility Service or autonomous game control |
| Direct APK release | `.github/workflows/android-apk.yml` | Successful pushes to the default branch publish an `app-debug.apk` GitHub Release asset; pull requests upload CI artifacts only |

## Required validation before calling it stable

1. Build the JNI library against `llama.cpp` tag `b13708` for both configured ABIs.
2. Install and launch on a physical Android phone.
3. Test one small known-compatible single-file GGUF for load and generation.
4. Test Hub search, a public file download, and an authorized gated repository.
5. Test concurrent model downloads, byte/percentage progress, storage preflight warnings, cancellation/retry, and Downloads recovery.
6. Test API requests, secret persistence, save/no-save behavior, and Pals.
6. Exercise network-tool redirect and private-address blocking on a controlled test server.
