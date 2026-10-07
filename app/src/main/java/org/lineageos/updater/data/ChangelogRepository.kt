/*
 * SPDX-FileCopyrightText: 2026 PixelOS
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.updater.data

import android.content.Context
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.lineageos.updater.R
import org.lineageos.updater.deviceinfo.DeviceInfoUtils

sealed interface ChangelogState {
    data object Idle : ChangelogState

    data object Loading : ChangelogState

    data class Loaded(val text: String) : ChangelogState

    data object Error : ChangelogState
}

/** Fetches the plain text changelog the OTA server publishes for the device. */
class ChangelogRepository(private val context: Context) {
    private val client =
        OkHttpClient.Builder().callTimeout(10, TimeUnit.SECONDS).followRedirects(false).build()

    @Volatile private var cachedKey: String? = null

    @Volatile private var cachedText: String? = null

    suspend fun fetchChangelog(update: Update): String =
        withContext(Dispatchers.IO) {
            val device = DeviceInfoUtils.device
            require(device.isNotBlank()) { "Missing ro.crdroid.device" }

            val key = "$device/${update.downloadId}"
            if (cachedKey == key) {
                cachedText?.let {
                    return@withContext it
                }
            }

            // The changelog sits next to the OTA json: {device}.json -> {device}_changelog.txt
            val serverUrl = context.getString(R.string.updater_server_url)
            require(serverUrl.endsWith(".json")) { "Unexpected update server URL: $serverUrl" }
            val url = serverUrl.removeSuffix(".json").plus("_changelog.txt")
                .replace("{device}", device)
            val lines = fetch(url).trimEnd().lines().map { it.trimEnd() }
            val text = buildString {
                append(lines.take(MAX_LINES).joinToString("\n"))
                if (lines.size > MAX_LINES) {
                    append("\n…")
                }
            }.trim()
            cachedKey = key
            cachedText = text
            text
        }

    private fun fetch(url: String): String {
        require(url.startsWith("https://")) { "Changelog URL must use HTTPS" }

        return client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Unexpected changelog HTTP status: ${response.code}")
            }
            val body = response.body ?: throw IOException("Empty changelog response")
            val contentLength = body.contentLength()
            if (contentLength > MAX_RESPONSE_BYTES) {
                throw IOException("Changelog response is too large: $contentLength bytes")
            }
            val source = body.source()
            source.request(MAX_RESPONSE_BYTES + 1)
            if (source.buffer.size > MAX_RESPONSE_BYTES) {
                throw IOException("Changelog response exceeds $MAX_RESPONSE_BYTES bytes")
            }
            source.buffer.readUtf8()
        }
    }

    private companion object {
        const val MAX_LINES = 200
        const val MAX_RESPONSE_BYTES = 256L * 1024L
    }
}
