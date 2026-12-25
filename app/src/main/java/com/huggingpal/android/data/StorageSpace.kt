package com.huggingpal.android.data

import android.app.DownloadManager
import android.content.Context
import android.os.Environment
import android.os.StatFs
import java.io.File

/** Storage view for the same app-specific directory used by DownloadManager. */
data class StorageSnapshot(
    val totalBytes: Long,
    val availableBytes: Long
) {
    val usedBytes: Long get() = (totalBytes - availableBytes).coerceAtLeast(0L)
}

data class PendingDownloadSpace(
    val remainingBytes: Long,
    val unknownSizeCount: Int
)

private const val BYTES_IN_GIB = 1024L * 1024L * 1024L
const val LOW_STORAGE_WARNING_BYTES: Long = BYTES_IN_GIB

fun getModelStorageSnapshot(context: Context): StorageSnapshot {
    val directory: File = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
        ?: context.filesDir
    if (!directory.exists()) directory.mkdirs()
    val stats = StatFs(directory.absolutePath)
    return StorageSnapshot(
        totalBytes = stats.totalBytes.coerceAtLeast(0L),
        availableBytes = stats.availableBytes.coerceAtLeast(0L)
    )
}

/**
 * Calculates how many bytes are still expected to be written by active model transfers.
 * Bytes already received are not subtracted again because StatFs already reflects them.
 */
fun getPendingDownloadSpace(context: Context, models: List<ModelEntity>): PendingDownloadSpace {
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    var remaining = 0L
    var unknown = 0

    models.asSequence()
        .filter { !it.isDownloaded && it.downloadStatus == "Downloading" && it.downloadId != null }
        .forEach { model ->
            var downloadedBytes = 0L
            var totalBytes = model.sizeBytes
            val cursor = manager.query(DownloadManager.Query().setFilterById(model.downloadId!!))
            cursor?.use { c ->
                if (c.moveToFirst()) {
                    val downloadedIndex = c.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                    val totalIndex = c.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                    if (downloadedIndex >= 0) downloadedBytes = c.getLong(downloadedIndex).coerceAtLeast(0L)
                    if (totalIndex >= 0) c.getLong(totalIndex).takeIf { it > 0L }?.let { totalBytes = it }
                }
            }
            if (totalBytes > 0L) remaining += (totalBytes - downloadedBytes).coerceAtLeast(0L)
            else unknown++
        }

    return PendingDownloadSpace(remaining, unknown)
}

/** Formats byte counts where zero means no free capacity rather than unknown size. */
fun formatStorageBytes(bytes: Long): String = if (bytes <= 0L) "0 B" else formatBytes(bytes)
