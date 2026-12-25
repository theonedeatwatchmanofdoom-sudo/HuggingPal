package com.huggingpal.android.device

import android.content.Context
import android.content.Intent
import android.net.Uri

/** Explicit, user-triggered app launch only. HuggingPal does not secretly control other apps. */
class DeviceActions(private val context: Context) {
    fun openMinecraft(): Result<Unit> = runCatching {
        val launch = context.packageManager.getLaunchIntentForPackage("com.mojang.minecraftpe")
            ?: throw IllegalStateException("Minecraft is not installed, or Android did not expose its launcher entry.")
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
    }

    fun openUrl(url: String): Result<Unit> = runCatching {
        require(url.startsWith("https://")) { "Only secure HTTPS links can be opened." }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
