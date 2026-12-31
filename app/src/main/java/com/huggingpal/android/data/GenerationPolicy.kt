package com.huggingpal.android.data

/** User-controlled output limits and response guidance. */
enum class ResponseLength(val label: String, val instruction: String, val tokenLimit: Int?) {
    VERY_SHORT("Very short", "Answer in a few words or one concise sentence.", 96),
    SHORT("Short", "Keep the answer brief and focused.", 256),
    LONG("Long", "Give a thorough answer with useful detail.", 1024),
    VERY_LONG("Very long", "Give a detailed answer and cover important edge cases.", 2048),
    UNLIMITED("Unlimited", "Use as much of the available output budget as the task reasonably needs.", null)
}

enum class ReasoningEffort(val label: String, val instruction: String) {
    LOW("Low", "Prioritize a direct answer and avoid unnecessary elaboration."),
    MEDIUM("Medium", "Balance careful checking with a clear, efficient answer."),
    HIGH("High", "Take extra care to check assumptions, steps, and relevant edge cases before answering.")
}

/** Approximate context-aware output cap; the model setting and context window remain hard limits. */
fun responseTokenBudget(length: ResponseLength, contextSize: Int, configuredMaxTokens: Int, promptCharacters: Int): Int {
    val safeContext = contextSize.coerceIn(512, 32768)
    val estimatedPromptTokens = ((promptCharacters.coerceAtLeast(0).toLong() + 3L) / 4L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    val remainingContext = (safeContext - estimatedPromptTokens - 16).coerceAtLeast(16)
    val modelOutputCap = configuredMaxTokens.coerceIn(16, 8192)
    val requested = length.tokenLimit ?: remainingContext
    return minOf(requested, modelOutputCap, remainingContext).coerceAtLeast(16)
}
