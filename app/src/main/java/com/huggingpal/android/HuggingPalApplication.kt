package com.huggingpal.android

import android.app.Application
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.Cursor
import android.net.Uri
import android.os.Build
import com.huggingpal.android.data.AppDatabase
import com.huggingpal.android.data.AppPreferences
import com.huggingpal.android.data.HuggingFaceClient
import com.huggingpal.android.data.InternetTools
import com.huggingpal.android.data.OpenAiCompatibleClient
import com.huggingpal.android.security.SecretStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HuggingPalApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
                val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
                if (id < 0) return
                val manager = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
                val cursor: Cursor? = manager.query(DownloadManager.Query().setFilterById(id))
                cursor?.use { c ->
                    if (!c.moveToFirst()) return@use
                    val statusIndex = c.getColumnIndex(DownloadManager.COLUMN_STATUS)
                    val uriIndex = c.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                    val status = if (statusIndex >= 0) c.getInt(statusIndex) else -1
                    val localUri = if (uriIndex >= 0) c.getString(uriIndex) else null
                    appScope.launch {
                        val model = container.database.modelDao().findByDownloadId(id) ?: return@launch
                        if (status == DownloadManager.STATUS_SUCCESSFUL && !localUri.isNullOrBlank()) {
                            val path = Uri.parse(localUri).path
                            container.database.modelDao().updateDownload(
                                model.id, path.orEmpty(), true, "Complete", null
                            )
                        } else {
                            container.database.modelDao().updateDownload(
                                model.id, "", false, "Failed", null
                            )
                        }
                    }
                }
            }
        }
        val filter = IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
        if (Build.VERSION.SDK_INT >= 33) registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        else @Suppress("DEPRECATION") registerReceiver(receiver, filter)
    }
}

class AppContainer(context: Context) {
    val database: AppDatabase = AppDatabase.create(context)
    val preferences = AppPreferences(context)
    val secrets = SecretStore(context)
    val huggingFace = HuggingFaceClient()
    val internetTools = InternetTools()
    val remoteAi = OpenAiCompatibleClient()
}
