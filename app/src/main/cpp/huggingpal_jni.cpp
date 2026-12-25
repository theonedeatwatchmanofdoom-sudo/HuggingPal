#include <jni.h>
#include <android/log.h>
#include <algorithm>
#include <string>
#include <vector>
#include <cstdint>
#include <mutex>
#include "llama.h"

#define HP_LOGE(...) __android_log_print(ANDROID_LOG_ERROR, "HuggingPal", __VA_ARGS__)

static llama_model *g_model = nullptr;
static llama_context *g_context = nullptr;
static const llama_vocab *g_vocab = nullptr;
static std::mutex g_backend_mutex;
static bool g_backend_initialized = false;

static void release_all() {
    if (g_context) { llama_free(g_context); g_context = nullptr; }
    if (g_model) { llama_model_free(g_model); g_model = nullptr; }
    g_vocab = nullptr;
}

// JNI NewStringUTF expects Modified UTF-8, which does not support standard
// four-byte UTF-8 sequences. Convert model output to UTF-16 explicitly.
static jstring to_java_string(JNIEnv *env, const std::string &input) {
    std::vector<jchar> utf16;
    utf16.reserve(input.size());
    size_t i = 0;
    while (i < input.size()) {
        const uint8_t lead = static_cast<uint8_t>(input[i]);
        uint32_t cp = 0xfffd;
        size_t length = 1;
        if (lead < 0x80) {
            cp = lead;
        } else if ((lead & 0xe0) == 0xc0) {
            cp = lead & 0x1f; length = 2;
        } else if ((lead & 0xf0) == 0xe0) {
            cp = lead & 0x0f; length = 3;
        } else if ((lead & 0xf8) == 0xf0) {
            cp = lead & 0x07; length = 4;
        }
        bool valid = length == 1 || i + length <= input.size();
        if (valid && length > 1) {
            for (size_t j = 1; j < length; ++j) {
                const uint8_t next = static_cast<uint8_t>(input[i + j]);
                if ((next & 0xc0) != 0x80) { valid = false; break; }
                cp = (cp << 6) | (next & 0x3f);
            }
            if (valid) {
                const uint32_t minimum = length == 2 ? 0x80 : (length == 3 ? 0x800 : 0x10000);
                if (cp < minimum || cp > 0x10ffff || (cp >= 0xd800 && cp <= 0xdfff)) valid = false;
            }
        }
        if (!valid) { cp = 0xfffd; length = 1; }
        i += length;
        if (cp <= 0xffff) {
            utf16.push_back(static_cast<jchar>(cp));
        } else {
            cp -= 0x10000;
            utf16.push_back(static_cast<jchar>(0xd800 + (cp >> 10)));
            utf16.push_back(static_cast<jchar>(0xdc00 + (cp & 0x3ff)));
        }
    }
    return env->NewString(utf16.data(), static_cast<jsize>(utf16.size()));
}

static bool fill_batch(llama_batch_ext *batch, const llama_token *tokens, int32_t count, llama_pos first_pos) {
    if (!batch || !tokens || count <= 0) return false;
    llama_batch_ext_clear(batch);
    for (int32_t i = 0; i < count; ++i) {
        const int32_t index = llama_batch_ext_add_token(batch, 0, tokens[i]);
        if (index < 0) return false;
        llama_pos position = first_pos + i;
        if (!llama_batch_ext_set_pos(batch, index, &position)) return false;
    }
    return llama_batch_ext_set_output_logits(batch, count - 1, true);
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_huggingpal_android_ai_LlamaNative_nativeLoadModel(
    JNIEnv *env, jobject, jstring jpath, jint context_size, jint threads) {
    std::lock_guard<std::mutex> guard(g_backend_mutex);
    release_all();
    if (!jpath) return JNI_FALSE;
    const char *path = env->GetStringUTFChars(jpath, nullptr);
    if (!g_backend_initialized) {
        llama_backend_init();
        g_backend_initialized = true;
    }
    llama_model_params model_params = llama_model_default_params();
    model_params.n_gpu_layers = 0; // portable CPU baseline; GPU/NPU backends are device-specific.
    g_model = llama_model_load_from_file(path, model_params);
    env->ReleaseStringUTFChars(jpath, path);
    if (!g_model) { HP_LOGE("Could not load GGUF model"); release_all(); return JNI_FALSE; }

    llama_context_params context_params = llama_context_default_params();
    context_params.n_ctx = static_cast<uint32_t>(std::clamp(context_size, 512, 32768));
    context_params.n_batch = std::min<uint32_t>(context_params.n_ctx, 512);
    context_params.n_threads = std::clamp(threads, 1, 8);
    context_params.n_threads_batch = context_params.n_threads;
    g_context = llama_init_from_model(g_model, context_params);
    if (!g_context) { HP_LOGE("Could not create llama context"); release_all(); return JNI_FALSE; }
    g_vocab = llama_model_get_vocab(g_model);
    return JNI_TRUE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_huggingpal_android_ai_LlamaNative_nativeGenerate(
    JNIEnv *env, jobject, jobjectArray jroles, jobjectArray jcontents,
    jint max_tokens, jfloat temperature, jfloat top_p, jint top_k) {
    std::lock_guard<std::mutex> guard(g_backend_mutex);
    if (!g_model || !g_context || !g_vocab) return env->NewStringUTF("[HuggingPal: load a compatible GGUF model first.]");
    const jsize count = std::min(env->GetArrayLength(jroles), env->GetArrayLength(jcontents));
    std::vector<std::string> role_storage;
    std::vector<std::string> content_storage;
    std::vector<llama_chat_message> messages;
    role_storage.reserve(count); content_storage.reserve(count); messages.reserve(count);
    for (jsize i = 0; i < count; ++i) {
        auto jr = static_cast<jstring>(env->GetObjectArrayElement(jroles, i));
        auto jc = static_cast<jstring>(env->GetObjectArrayElement(jcontents, i));
        const char *role = jr ? env->GetStringUTFChars(jr, nullptr) : nullptr;
        const char *content = jc ? env->GetStringUTFChars(jc, nullptr) : nullptr;
        role_storage.emplace_back(role ? role : "user");
        content_storage.emplace_back(content ? content : "");
        if (jr && role) env->ReleaseStringUTFChars(jr, role);
        if (jc && content) env->ReleaseStringUTFChars(jc, content);
        if (jr) env->DeleteLocalRef(jr);
        if (jc) env->DeleteLocalRef(jc);
    }
    for (size_t i = 0; i < role_storage.size(); ++i) {
        messages.push_back({role_storage[i].c_str(), content_storage[i].c_str()});
    }

    const char *chat_template = llama_model_chat_template(g_model, nullptr);
    std::vector<char> formatted(65536);
    int32_t prompt_size = -1;
    if (chat_template && !messages.empty()) {
        prompt_size = llama_chat_apply_template(chat_template, messages.data(), messages.size(), true,
                                                formatted.data(), static_cast<int32_t>(formatted.size()));
        if (prompt_size >= static_cast<int32_t>(formatted.size())) {
            formatted.resize(static_cast<size_t>(prompt_size) + 1);
            prompt_size = llama_chat_apply_template(chat_template, messages.data(), messages.size(), true,
                                                    formatted.data(), static_cast<int32_t>(formatted.size()));
        }
    }
    if (prompt_size <= 0) {
        std::string fallback;
        for (size_t i = 0; i < role_storage.size(); ++i) {
            fallback += role_storage[i] + ":\n" + content_storage[i] + "\n";
        }
        fallback += "assistant:\n";
        formatted.assign(fallback.begin(), fallback.end());
        formatted.push_back('\0');
        prompt_size = static_cast<int32_t>(fallback.size());
    }

    const int32_t needed = -llama_tokenize(g_vocab, formatted.data(), prompt_size, nullptr, 0, true, true);
    if (needed <= 0) return env->NewStringUTF("[HuggingPal: could not tokenize this prompt.]");
    std::vector<llama_token> tokens(static_cast<size_t>(needed));
    const int32_t token_count = llama_tokenize(g_vocab, formatted.data(), prompt_size, tokens.data(), needed, true, true);
    if (token_count <= 0) return env->NewStringUTF("[HuggingPal: prompt tokenization failed.]");
    tokens.resize(static_cast<size_t>(token_count));

    const int32_t output_limit = std::clamp(max_tokens, 1, 8192);
    const uint32_t context_limit = llama_n_ctx(g_context);
    if (static_cast<uint64_t>(tokens.size()) + static_cast<uint64_t>(output_limit) > context_limit) {
        return env->NewStringUTF("[HuggingPal: this conversation exceeds the model context. Shorten the chat or increase the context setting.]");
    }

    llama_memory_clear(llama_get_memory(g_context), true);
    llama_sampler *sampler = llama_sampler_chain_init(llama_sampler_chain_default_params());
    if (!sampler) return env->NewStringUTF("[HuggingPal: could not allocate a sampler.]");
    llama_sampler_chain_add(sampler, llama_sampler_init_top_k(std::clamp(top_k, 1, 200)));
    llama_sampler_chain_add(sampler, llama_sampler_init_top_p(std::clamp(top_p, 0.05f, 1.0f), 1));
    llama_sampler_chain_add(sampler, llama_sampler_init_temp(std::clamp(temperature, 0.0f, 2.0f)));
    llama_sampler_chain_add(sampler, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));
    llama_batch_ext *batch = llama_batch_ext_init(g_context);
    if (!batch) { llama_sampler_free(sampler); return env->NewStringUTF("[HuggingPal: could not allocate an inference batch.]"); }

    const int32_t batch_limit = static_cast<int32_t>(std::max<uint32_t>(1, llama_n_batch(g_context)));
    bool failed = false;
    for (int32_t offset = 0; offset < token_count; offset += batch_limit) {
        const int32_t chunk = std::min(batch_limit, token_count - offset);
        if (!fill_batch(batch, tokens.data() + offset, chunk, offset) ||
            llama_process(g_context, LLAMA_PROCESS_TYPE_DECODE, batch) != 0) {
            failed = true; break;
        }
    }

    std::string output;
    if (!failed) {
        for (int32_t i = 0; i < output_limit; ++i) {
            const llama_token token = llama_sampler_sample(sampler, g_context, -1);
            if (llama_vocab_is_eog(g_vocab, token)) break;
            char piece[1024];
            int32_t piece_size = llama_token_to_piece(g_vocab, token, piece, sizeof(piece), 0, true);
            if (piece_size < 0) {
                std::vector<char> expanded(static_cast<size_t>(-piece_size) + 1);
                piece_size = llama_token_to_piece(g_vocab, token, expanded.data(), static_cast<int32_t>(expanded.size()), 0, true);
                if (piece_size > 0) output.append(expanded.data(), static_cast<size_t>(piece_size));
            } else if (piece_size > 0) {
                output.append(piece, static_cast<size_t>(piece_size));
            }
            if (!fill_batch(batch, &token, 1, token_count + i) ||
                llama_process(g_context, LLAMA_PROCESS_TYPE_DECODE, batch) != 0) {
                failed = true;
                break;
            }
        }
    }

    llama_batch_ext_free(batch);
    llama_sampler_free(sampler);
    if (failed) return env->NewStringUTF("[HuggingPal: the prompt could not be processed. Reduce the context size or shorten this conversation.]");
    return to_java_string(env, output);
}

extern "C" JNIEXPORT void JNICALL
Java_com_huggingpal_android_ai_LlamaNative_nativeUnloadModel(JNIEnv *, jobject) {
    std::lock_guard<std::mutex> guard(g_backend_mutex);
    release_all();
}
