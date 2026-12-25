# HuggingPal feature map

| Feature | Implementation | Current limit |
|---|---|---|
| Android navigation and theme | Jetpack Compose | Chat, Chats, Models, My Pals, Downloads, Settings |
| Saved chats | Room | Local persistence |
| No-save chat mode | Compose session state + DataStore | New messages are not inserted into Room while off |
| Hugging Face search | Hub API | Runtime search, up to 100 results per query |
| Sorting/filtering | Hub API + UI | Relevance, downloads, least downloads, updated, newest, smallest available GGUF, GGUF-only |
| Private/gated access | Encrypted read token | User must already have permission |
| Model downloads | DownloadManager | Single GGUF files |
| Local inference | llama.cpp JNI | Single-file GGUF, CPU baseline; device verification required |
| API-key mode | OpenAI-compatible HTTPS client | Chat-completions response shape |
| Model settings | Room | Prompt, context, max output, temperature, top-p and top-k |
| Pals | Room | Create/edit/delete and custom prompt |
| Internet tools | Search and bounded fetch | Opt-in; not a browser |
| Device action | App launch intent | User-triggered Minecraft launch only |
| Direct APK | GitHub Actions | Workflow must build successfully before APK is available |

## Required validation
1. Build JNI library for both configured ABIs.
2. Install and launch on a physical Android phone.
3. Test one small compatible single-file GGUF.
4. Test Hub search, public download and authorized gated access.
5. Test API, secrets, chat save/no-save, Pals and download recovery.
6. Test URL fetching and private-address blocking.