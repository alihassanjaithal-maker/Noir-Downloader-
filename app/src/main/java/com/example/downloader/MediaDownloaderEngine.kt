package com.example.downloader

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.util.Log
import com.example.data.DownloadDao
import com.example.data.DownloadEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.concurrent.TimeUnit

class MediaDownloaderEngine(
    private val context: Context,
    private val downloadDao: DownloadDao
) {
    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Option A: Native background download using system DownloadManager.
     * Perfect for persistent long downloads that continue deep in the background.
     */
    suspend fun downloadViaSystemManager(
        url: String,
        title: String,
        format: String,
        quality: String
    ): Long = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        val extension = when (format.uppercase()) {
            "MP3", "MP3 (AUDIO)", "MP3 (AUDIO ONLY)" -> "mp3"
            "WEBM" -> "webm"
            "AAC" -> "aac"
            else -> "mp4"
        }
        val fileName = "${title.replace(Regex("[^a-zA-Z0-9.\\-]"), "_")}_$quality.$extension"

        val request = DownloadManager.Request(Uri.parse(cleanUrl))
            .setTitle(title)
            .setDescription("Downloading $format ($quality)")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)

        val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val systemDownloadId = downloadManager.enqueue(request)

        val destinationFile = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName)

        // Save entry into local Room database
        val entity = DownloadEntity(
            url = cleanUrl,
            title = title,
            format = format,
            quality = quality,
            status = "DOWNLOADING",
            progress = 0.1f, // Standard bootstrap progress indicator
            filePath = destinationFile.absolutePath,
            timestamp = System.currentTimeMillis(),
            fileSize = 0L
        )
        val localId = downloadDao.insertDownload(entity)
        Log.d("DownloaderEngine", "Queued system download. LocalId: $localId, SystemID: $systemDownloadId")
        return@withContext localId
    }

    /**
     * Option B: Live-Progress High-Speed Download using OkHttp.
     * Stream buffers are piped and monitored to feed real-time percentage updates directly into the UI!
     */
    suspend fun downloadWithLiveProgress(
        url: String,
        title: String,
        format: String,
        quality: String,
        onProgressUpdate: suspend (Float, Long) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        val extension = if (format.lowercase().contains("mp3") || format.lowercase().contains("audio")) "mp3" else "mp4"
        val fileName = "${title.replace(Regex("[^a-zA-Z0-9.\\-]"), "_")}_$quality.$extension"
        val destinationFile = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName)

        val request = Request.Builder()
            .url(cleanUrl)
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw Exception("Server returned code: ${response.code}")

            val body = response.body ?: throw Exception("Empty response body from media source")
            val totalBytes = body.contentLength()
            var bytesRead = 0L

            val buffer = ByteArray(8192)
            var read: Int
            val inputStream: InputStream = body.byteStream()
            val outputStream = FileOutputStream(destinationFile)

            outputStream.use { out ->
                inputStream.use { src ->
                    while (src.read(buffer).also { read = it } != -1) {
                        out.write(buffer, 0, read)
                        bytesRead += read
                        val pct = if (totalBytes > 0) bytesRead.toFloat() / totalBytes else 0.5f
                        onProgressUpdate(pct, totalBytes)
                    }
                }
            }
            return@withContext destinationFile
        }
    }
}
