package com.digistudio.exammanta.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class ServerProbeResult(
    val reachable: Boolean,
    val latencyMs: Long? = null,
    val httpCode: Int? = null,
    val message: String = "",
)

class ExamSyncService {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .writeTimeout(6, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val moshi: Moshi = Moshi.Builder().build()
    private val bundleAdapter = moshi.adapter(RemoteExamConfigBundleDto::class.java).indent("  ")
    private val logBatchAdapter = moshi.adapter(CheatLogBatchPayloadDto::class.java).indent("  ")
    private val logListAdapter = moshi.adapter<List<CheatLogUploadDto>>(
        Types.newParameterizedType(List::class.java, CheatLogUploadDto::class.java)
    )

    fun serializeConfigBundle(bundle: RemoteExamConfigBundleDto): String {
        return bundleAdapter.toJson(bundle)
    }

    fun parseConfigBundle(json: String): RemoteExamConfigBundleDto? {
        return runCatching { bundleAdapter.fromJson(json) }.getOrNull()
    }

    fun serializeCheatLogBatch(batch: CheatLogBatchPayloadDto): String {
        return logBatchAdapter.toJson(batch)
    }

    fun parseCheatLogBatch(json: String): List<CheatLogUploadDto>? {
        val trimmed = json.trim().removePrefix("\uFEFF")
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("[")) {
            return runCatching { logListAdapter.fromJson(trimmed) }.getOrNull()
        }
        return runCatching { logBatchAdapter.fromJson(trimmed)?.logs }.getOrNull()
    }

    suspend fun fetchRemoteConfig(url: String): Result<RemoteExamConfigBundleDto> = withContext(Dispatchers.IO) {
        if (url.isBlank() || (!url.startsWith("http://") && !url.startsWith("https://"))) {
            return@withContext Result.failure(IllegalArgumentException("URL sinkronisasi tidak valid"))
        }
        runCatching {
            val request = Request.Builder()
                .url(url.trim())
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Server mengembalikan HTTP ${response.code}")
                }
                val body = response.body?.string() ?: error("Respon JSON kosong")
                bundleAdapter.fromJson(body) ?: error("Format JSON konfigurasi tidak sesuai")
            }
        }
    }

    suspend fun uploadCheatLogs(url: String, batch: CheatLogBatchPayloadDto): Result<Int> = withContext(Dispatchers.IO) {
        if (url.isBlank() || (!url.startsWith("http://") && !url.startsWith("https://"))) {
            return@withContext Result.failure(IllegalArgumentException("URL endpoint log tidak valid"))
        }
        runCatching {
            val json = logBatchAdapter.toJson(batch)
            val request = Request.Builder()
                .url(url.trim())
                .post(json.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Gagal kirim log: HTTP ${response.code}")
                }
                batch.logs.size
            }
        }
    }

    suspend fun fetchCheatLogsFromServer(url: String): Result<List<CheatLogUploadDto>> = withContext(Dispatchers.IO) {
        if (url.isBlank() || (!url.startsWith("http://") && !url.startsWith("https://"))) {
            return@withContext Result.failure(IllegalArgumentException("URL endpoint log tidak valid"))
        }
        runCatching {
            val request = Request.Builder()
                .url(url.trim())
                .header("Accept", "application/json")
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Server mengembalikan HTTP ${response.code}")
                }
                val body = response.body?.string() ?: error("Respon log dari server kosong")
                parseCheatLogBatch(body) ?: error("Format JSON log dari server tidak valid")
            }
        }
    }

    suspend fun probeServerReachability(url: String): ServerProbeResult = withContext(Dispatchers.IO) {
        if (url.isBlank() || (!url.startsWith("http://") && !url.startsWith("https://"))) {
            return@withContext ServerProbeResult(
                reachable = false,
                message = "URL server Moodle tidak valid"
            )
        }
        val start = System.currentTimeMillis()
        runCatching {
            val request = Request.Builder()
                .url(url.trim())
                .head()
                .build()
            client.newCall(request).execute().use { response ->
                val elapsed = System.currentTimeMillis() - start
                ServerProbeResult(
                    reachable = response.code in 200..499,
                    latencyMs = elapsed,
                    httpCode = response.code,
                    message = "Server merespons HTTP ${response.code} (${elapsed} ms)"
                )
            }
        }.getOrElse { err ->
            // Fallback GET in case server rejects HEAD
            runCatching {
                val getReq = Request.Builder().url(url.trim()).get().build()
                client.newCall(getReq).execute().use { response ->
                    val elapsed = System.currentTimeMillis() - start
                    ServerProbeResult(
                        reachable = response.code in 200..499,
                        latencyMs = elapsed,
                        httpCode = response.code,
                        message = "Server merespons HTTP ${response.code} (${elapsed} ms)"
                    )
                }
            }.getOrElse {
                ServerProbeResult(
                    reachable = false,
                    latencyMs = System.currentTimeMillis() - start,
                    message = "Server Moodle belum terjangkau"
                )
            }
        }
    }
}
