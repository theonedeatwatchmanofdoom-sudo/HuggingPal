# HuggingPal quick-start guide

## 1. Install the Android app

1. Open the HuggingPal GitHub repository and select **Actions**.
2. Run **Build HuggingPal APK** manually on the default branch.
3. Open the run's published GitHub Release and download `HuggingPal.apk` from the Release **Assets** list.
4. Copy that APK to the Android phone and open it to install. Approve Android's install-from-this-source prompt when asked.

The APK is a test/debug build. The first install may display Android's normal warning for an app installed outside the Play Store.

## 2. Add a local model

1. Open the navigation drawer and choose **Models**.
2. Tap the **+** button.
3. Choose **Import GGUF from device** to copy a GGUF file already on your phone, or **Browse Hugging Face** to search the live Hub catalogue.
4. In Hugging Face results, search by model/repository name. Choose a sort mode and leave **GGUF only** enabled for models that expose GGUF files.
5. Open a result and select one or more separate `.gguf` files. Multi-part shard files are disabled because this first runner loads single-file GGUF models.
6. Review the storage estimate: HuggingPal shows free space now, space reserved by current downloads, and estimated free space after your selection. If known file sizes exceed available space, the batch is blocked. If the batch would leave less than 1 GiB free, or file sizes are missing, you get a warning and must confirm before continuing.
7. Tap **Download** or **Download N files** to queue the selection. Multiple selected files are submitted as separate Android downloads, each with its own progress bar, percentage, and downloaded/total byte count.
8. Open **Downloads** to monitor, cancel, or retry transfers. Once a download completes, return to **Models** and select the installed model with **Use model**.
9. Start a chat and choose **Automatic** or **Use local model** in the engine selector. The Chat toolbar also lets you choose among downloaded local models directly.

Use **Length** to select Very short, Short, Long, Very long, or Unlimited. The generated token budget remains capped by the model output setting and remaining estimated context. Use **Effort** to choose Low, Medium (default), or High response guidance. In Settings, **Show reasoning summaries** optionally asks for a short rationale; it does not reveal private internal reasoning.

Start with a small single-file GGUF and a modest context size. The storage estimate covers device storage, not the RAM needed to run a model. A model that downloads successfully may still be incompatible with the native runtime or too large for the phone's available RAM. The app recommends keeping at least 1 GiB of free storage for Android and other apps.

## 3. Access a private or gated Hugging Face model

1. Open the model's Hugging Face page from its result detail dialog.
2. Sign in to Hugging Face in the browser and request access if the repository is gated.
3. Wait until the repository owner grants access, if approval is required.
4. Create a read-scoped user access token in Hugging Face settings.
5. In HuggingPal **Settings → Hugging Face**, enter the token and tap **Save token**.
6. Search again and download the GGUF file.

HuggingPal does not bypass private or gated repository controls. The account associated with the token must already be authorized.

## 4. Use an online API model

1. Open **Settings → API provider**.
2. Enter the provider's HTTPS base URL, model identifier, and API key.
3. Tap **Save API settings**.
4. In Chat, open the engine selector and choose **Use API provider**.

This first version expects an OpenAI-compatible chat-completions endpoint. The selected provider receives the conversation messages sent to it. Use local mode for on-device inference.

## 5. Create a Pal

1. Open **My Pals** and tap **+**.
2. Give the Pal a name and short description.
3. Write its custom system prompt.
4. Optionally choose a preferred installed model.
5. Save it, then select the Pal from the selector at the top of Chat.

You can edit or delete Pals later from the My Pals screen.

## 6. Tune a model

In **Models → installed model → Edit**, set its system prompt, context length, maximum output tokens, temperature, top-p, and top-k. These are sampling and context controls; valid limits depend on the model and device memory.

The Settings screen also provides global defaults for API mode and a default system prompt.

## 7. Enable internet tools

Open **Settings → Allow internet tools**. Then type one of these commands in Chat:

- `/search your question` — retrieves DuckDuckGo instant-answer information.
- `/web your question` — alias for `/search`.
- `/fetch https://example.com` — reads a small public HTTPS HTML/text page.

This is limited retrieval, not a general-purpose browser. The app restricts fetched hosts to public network addresses, validates the DNS addresses used for a connection, blocks automatic redirects, and limits page size. Web results are passed to the model as untrusted source material.

## 8. Chat privacy

- With **Save chat history** on, messages are stored in the local Room database and are available from **Chats** after restarting the app.
- With it off, new conversation messages stay in temporary UI state and are not saved to the messages database.
- Previously saved messages remain until you choose **Clear all saved chats**.
- API mode still sends prompts to the API provider even when local chat saving is off.

## 9. Device actions

In **Settings → Device actions**, enable user-triggered app launching, then tap **Open Minecraft**. The action only launches the app. It does not watch the screen, tap controls, or play a game automatically.
