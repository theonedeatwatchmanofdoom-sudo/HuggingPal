# HuggingPal quick-start guide

## Install
1. Open the repository's Actions tab.
2. Run **Build HuggingPal APK** manually on the default branch.
3. Open the generated GitHub Release and download app-debug.apk from Assets.
4. Copy the APK to Android and open it to install. Approve Android's install-from-this-source prompt if shown.

This is a debug/test build, not a Play Store release.

## Add a local model
1. Open Models and choose Import GGUF from device or Browse Hugging Face.
2. Search for a model and choose a GGUF file.
3. Download it and check Downloads for completion.
4. Return to Models, select Use model, then choose Automatic or Use local model in Chat.

Start with a small single-file GGUF and modest context. A model may be discoverable but incompatible with the runtime or too large for phone memory.

## Private or gated Hugging Face models
Request access on Hugging Face and wait for approval if required. Create a read-scoped token for an account that already has access. Save it under Settings → Hugging Face. Tokens do not bypass repository permissions.

## API mode
Enter an HTTPS OpenAI-compatible base URL, model ID and API key in Settings → API provider. Save, then choose Use API provider in Chat. The provider receives prompts sent in API mode.

## Pals and model settings
Create a Pal in My Pals with a name, description and custom system prompt. In Models, edit a model's prompt, context, max output, temperature, top-p and top-k.

## Internet tools
Enable Allow internet tools in Settings, then use /search query, /web query or /fetch https://example.com in Chat. This is limited retrieval, not a general browser. Only public HTTPS text pages are fetched; content is supplied as untrusted reference material.

## Chat privacy
With Save chat history on, chats are stored locally. With it off, new turns stay temporary and are not written to Room. Existing saved chats remain until explicitly cleared. API providers still receive prompts sent in API mode.

## Device actions
Enable Device actions, then tap Open Minecraft. This only launches the app; it does not inspect the screen, tap controls or play automatically.