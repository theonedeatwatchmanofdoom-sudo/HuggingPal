package com.huggingpal.android.ai

/** JNI bridge to llama.cpp. GGUF models stay in app-private storage. */
object LlamaNative {
    val available: Boolean = runCatching { System.loadLibrary("huggingpal_jni") }.isSuccess

    @Volatile private var loadedPath: String? = null
    @Volatile private var loadedContext: Int = 0
    @Volatile private var loadedThreads: Int = 0
    private val modelLock = Any()

    external fun nativeLoadModel(path: String, contextSize: Int, threads: Int): Boolean
    external fun nativeGenerate(
        roles: Array<String>,
        contents: Array<String>,
        maxTokens: Int,
        temperature: Float,
        topP: Float,
        topK: Int
    ): String
    external fun nativeUnloadModel()

    fun ensureLoaded(path: String, contextSize: Int, threads: Int): Boolean = synchronized(modelLock) {
        if (!available || path.isBlank()) return@synchronized false
        val safeContext = contextSize.coerceIn(512, 32768)
        val safeThreads = threads.coerceIn(1, 8)
        if (loadedPath == path && loadedContext == safeContext && loadedThreads == safeThreads) return@synchronized true
        loadedPath = null
        nativeUnloadModel()
        val loaded = nativeLoadModel(path, safeContext, safeThreads)
        if (loaded) {
            loadedPath = path
            loadedContext = safeContext
            loadedThreads = safeThreads
        }
        loaded
    }

    fun generate(
        path: String,
        contextSize: Int,
        threads: Int,
        roles: Array<String>,
        contents: Array<String>,
        maxTokens: Int,
        temperature: Float,
        topP: Float,
        topK: Int
    ): String = synchronized(modelLock) {
        if (!ensureLoaded(path, contextSize, threads)) {
            throw IllegalStateException("The local model could not be loaded.")
        }
        nativeGenerate(roles, contents, maxTokens, temperature, topP, topK)
    }

    fun unload() = synchronized(modelLock) {
        if (available) nativeUnloadModel()
        loadedPath = null
        loadedContext = 0
        loadedThreads = 0
    }
}
