package com.example.features.update

import android.content.Context
import com.example.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

class AppUpdateRepository(
    private val manifestUrl: String = BuildConfig.UPDATE_MANIFEST_URL
) {
    private val manifestClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val downloadClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.MINUTES)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun checkForUpdate(
        currentVersionCode: Int = BuildConfig.VERSION_CODE
    ): Result<AppUpdateCheckResult> = withContext(Dispatchers.IO) {
        try {
            if (!AppUpdateManifestParser.isHttpsUrl(manifestUrl)) {
                return@withContext Result.failure(
                    IllegalStateException("Güncelleme adresi henüz yapılandırılmamış veya geçerli bir HTTPS adresi değil.")
                )
            }
            val cacheBustedUrl = if ('?' in manifestUrl) {
                "$manifestUrl&t=${System.currentTimeMillis()}"
            } else {
                "$manifestUrl?t=${System.currentTimeMillis()}"
            }
            val request = Request.Builder()
                .url(cacheBustedUrl)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Accept", "application/json")
                .get()
                .build()

            manifestClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IOException("Güncelleme sunucusu yanıt vermedi (HTTP ${response.code}).")
                    )
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext Result.failure(
                        IOException("Sürüm bilgisi boş döndü.")
                    )
                }
                val remote = AppUpdateManifestParser.parse(body)
                if (AppUpdateManifestParser.isUpdateAvailable(remote, currentVersionCode)) {
                    Result.success(AppUpdateCheckResult.UpdateAvailable(remote))
                } else {
                    Result.success(AppUpdateCheckResult.UpToDate(remote))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun downloadApkWithProgress(
        context: Context,
        update: AppUpdateInfo
    ): Flow<ApkDownloadProgress> = flow {
        if (!AppUpdateManifestParser.isHttpsUrl(update.apkUrl)) {
            throw SecurityException("APK bağlantısı yalnızca HTTPS olabilir.")
        }
        if (!AppUpdateManifestParser.isValidSha256(update.sha256)) {
            throw SecurityException("APK SHA-256 doğrulama bilgisi geçersiz.")
        }

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val finalFile = File(updatesDir, "imachat-v${update.versionCode}.apk")
        val partFile = File(updatesDir, "imachat-v${update.versionCode}.apk.part")

        if (finalFile.exists() && finalFile.length() > 0L) {
            val cachedHash = computeFileSha256(finalFile)
            if (cachedHash.equals(update.sha256, ignoreCase = true)) {
                val len = finalFile.length()
                emit(ApkDownloadProgress.Progress(100, len, len))
                emit(ApkDownloadProgress.Completed(finalFile))
                return@flow
            } else {
                finalFile.delete()
            }
        }

        if (partFile.exists()) {
            partFile.delete()
        }

        val request = Request.Builder()
            .url(update.apkUrl)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .get()
            .build()

        downloadClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("APK indirilemedi (HTTP ${response.code}).")
            }
            val body = response.body ?: throw IOException("APK indirme içeriği alınamadı.")
            val totalBytes = body.contentLength()
            val digest = MessageDigest.getInstance("SHA-256")
            var downloadedBytes = 0L
            var lastReportedPercent = -1
            var lastReportedBytes = 0L

            emit(
                ApkDownloadProgress.Progress(
                    progressPercent = if (totalBytes > 0L) 0 else null,
                    downloadedBytes = 0L,
                    totalBytes = totalBytes
                )
            )

            try {
                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloadedBytes += read

                            if (totalBytes > 0L) {
                                val pct = ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                if (pct != lastReportedPercent || downloadedBytes - lastReportedBytes >= 131_072L) {
                                    lastReportedPercent = pct
                                    lastReportedBytes = downloadedBytes
                                    emit(ApkDownloadProgress.Progress(pct, downloadedBytes, totalBytes))
                                }
                            } else if (downloadedBytes - lastReportedBytes >= 131_072L) {
                                lastReportedBytes = downloadedBytes
                                emit(ApkDownloadProgress.Progress(null, downloadedBytes, -1L))
                            }
                        }
                        output.flush()
                    }
                }
            } catch (e: Exception) {
                partFile.delete()
                throw e
            }

            val actualSha256 = digest.digest().joinToString("") { "%02x".format(it) }
            if (!actualSha256.equals(update.sha256, ignoreCase = true)) {
                partFile.delete()
                throw SecurityException(
                    "APK bütünlük doğrulaması (SHA-256) başarısız oldu. Güvenlik nedeniyle kurulum durduruldu."
                )
            }

            cleanupStaleUpdates(updatesDir, keepName = finalFile.name)
            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }

            emit(ApkDownloadProgress.Progress(100, downloadedBytes, downloadedBytes))
            emit(ApkDownloadProgress.Completed(finalFile))
        }
    }.flowOn(Dispatchers.IO)

    private fun cleanupStaleUpdates(updatesDir: File, keepName: String) {
        updatesDir.listFiles()?.forEach { file ->
            if (file.name != keepName && !file.name.endsWith(".part")) {
                file.delete()
            }
        }
    }

    companion object {
        fun computeFileSha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { input ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    digest.update(buffer, 0, read)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
