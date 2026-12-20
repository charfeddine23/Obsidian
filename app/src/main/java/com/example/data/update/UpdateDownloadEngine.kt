package com.example.data.update

import android.util.Log
import com.example.data.update.AppUpdateManager.DownloadOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.Dns
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.ResponseBody
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.net.Inet4Address
import java.net.InetAddress
import java.nio.ByteBuffer
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.coroutineContext

internal object UpdateDownloadEngine {

    private const val MAX_METADATA_BYTES = 5L * 1024L * 1024L
    private const val MAX_APK_DOWNLOAD_BYTES = 250L * 1024L * 1024L
    private const val DOWNLOAD_BUFFER_BYTES = 128 * 1024
    private const val FILE_WRITE_BUFFER_BYTES = 256 * 1024
    private const val PROGRESS_EMIT_INTERVAL_MS = 200L
    private const val MIN_PARALLEL_DOWNLOAD_BYTES = 1536L * 1024L
    private const val PARALLEL_SEGMENTS = 4
    private val CONTENT_RANGE_TOTAL_REGEX = Regex("""bytes\s+\d+-\d+/(\d+)""", RegexOption.IGNORE_CASE)

    /**
     * Prefers IPv4 addresses first so broken/stalled mobile IPv6 routes never delay
     * TLS handshakes to GitHub or its CDN, while retaining IPv6 fallback for IPv6-only networks.
     */
    private val ipv4FirstDns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val all = Dns.SYSTEM.lookup(hostname)
            if (all.size <= 1) return all
            val v4 = ArrayList<InetAddress>(all.size)
            val others = ArrayList<InetAddress>(all.size)
            for (addr in all) {
                if (addr is Inet4Address) v4.add(addr) else others.add(addr)
            }
            return if (v4.isEmpty()) all else v4 + others
        }
    }

    private val metadataClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(ipv4FirstDns)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val downloadClient: OkHttpClient by lazy {
        val dispatcher = Dispatcher().apply {
            maxRequests = 16
            maxRequestsPerHost = 8
        }
        OkHttpClient.Builder()
            .dns(ipv4FirstDns)
            .dispatcher(dispatcher)
            .connectionPool(ConnectionPool(8, 2, TimeUnit.MINUTES))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .callTimeout(0, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private class DownloadProgressTracker(
        private val release: GitHubReleaseInfo,
        initialTotalBytes: Long,
        private val onEmit: (AppUpdateState.Downloading) -> Unit
    ) {
        private val downloadedBytes = AtomicLong(0L)
        private val emitLock = Any()
        @Volatile
        private var totalBytes: Long = initialTotalBytes
        private var lastEmitTimeMs: Long = 0L
        private var lastSampleTimeMs: Long = System.currentTimeMillis()
        private var lastSampleBytes: Long = 0L
        private var smoothedBps: Double = 0.0

        fun updateTotalBytes(total: Long) {
            if (total > 0L) totalBytes = total
        }

        fun emitInitial() {
            synchronized(emitLock) {
                val now = System.currentTimeMillis()
                lastEmitTimeMs = now
                lastSampleTimeMs = now
                val total = totalBytes
                onEmit(
                    AppUpdateState.Downloading(
                        release = release,
                        progress = if (total > 0L) 0f else -1f,
                        bytesDownloaded = 0L,
                        totalBytes = total,
                        bytesPerSecond = 0L
                    )
                )
            }
        }

        fun addBytesAndMaybeEmit(delta: Long, force: Boolean = false): Long {
            val totalDownloaded = if (delta > 0L) downloadedBytes.addAndGet(delta) else downloadedBytes.get()
            if (totalDownloaded > MAX_APK_DOWNLOAD_BYTES) {
                throw SecurityException("Downloaded APK exceeds maximum permitted size")
            }
            val now = System.currentTimeMillis()
            val total = totalBytes
            val isComplete = total > 0L && totalDownloaded >= total
            if (!force && !isComplete && now - lastEmitTimeMs < PROGRESS_EMIT_INTERVAL_MS) {
                return totalDownloaded
            }
            synchronized(emitLock) {
                val checkNow = System.currentTimeMillis()
                val latestTotal = totalBytes
                val completed = latestTotal > 0L && totalDownloaded >= latestTotal
                if (!force && !completed && checkNow - lastEmitTimeMs < PROGRESS_EMIT_INTERVAL_MS) {
                    return totalDownloaded
                }
                val dtMs = (checkNow - lastSampleTimeMs).coerceAtLeast(1L)
                if (dtMs >= 150L) {
                    val dBytes = (totalDownloaded - lastSampleBytes).coerceAtLeast(0L)
                    val instantBps = (dBytes * 1000.0) / dtMs.toDouble()
                    smoothedBps = if (smoothedBps <= 0.0) {
                        instantBps
                    } else {
                        smoothedBps * 0.55 + instantBps * 0.45
                    }
                    lastSampleTimeMs = checkNow
                    lastSampleBytes = totalDownloaded
                }
                lastEmitTimeMs = checkNow
                val progress = if (latestTotal > 0L) {
                    (totalDownloaded.toFloat() / latestTotal.toFloat()).coerceIn(0f, 1f)
                } else {
                    -1f
                }
                onEmit(
                    AppUpdateState.Downloading(
                        release = release,
                        progress = progress,
                        bytesDownloaded = totalDownloaded,
                        totalBytes = latestTotal,
                        bytesPerSecond = smoothedBps.toLong().coerceAtLeast(0L)
                    )
                )
            }
            return totalDownloaded
        }

        fun resetForFallback(newTotalBytes: Long) {
            synchronized(emitLock) {
                downloadedBytes.set(0L)
                totalBytes = newTotalBytes
                val now = System.currentTimeMillis()
                lastEmitTimeMs = now
                lastSampleTimeMs = now
                lastSampleBytes = 0L
                smoothedBps = 0.0
            }
        }
    }

    suspend fun downloadVerifiedUrlToFile(
        downloadUrl: String,
        partFile: File,
        release: GitHubReleaseInfo,
        urlValidator: (String) -> Boolean = UpdateReleaseParser::isTrustedGitHubUrl,
        onProgress: (AppUpdateState.Downloading) -> Unit
    ): DownloadOutcome {
        val tracker = DownloadProgressTracker(
            release = release,
            initialTotalBytes = release.apkSizeBytes,
            onEmit = onProgress
        )

        // Probe with 1-byte Range request so we simultaneously resolve CDN redirects,
        // verify Accept-Ranges / exact Content-Length, and avoid an extra round-trip
        // if the server answers 200 OK directly.
        val probeRequest = Request.Builder()
            .url(downloadUrl)
            .header("Range", "bytes=0-0")
            .header("Accept", "application/octet-stream")
            .header("Accept-Encoding", "identity")
            .header("User-Agent", "Obsidian-Android/1.0")
            .build()

        downloadClient.newCall(probeRequest).execute().use { response ->
            val resolvedUrl = response.request.url.toString()
            if (!urlValidator(resolvedUrl)) {
                return DownloadOutcome.HttpError(403)
            }

            if (response.code == 416) {
                // Range unsupported or empty range; close probe and perform single full GET below.
            } else if (!response.isSuccessful) {
                return DownloadOutcome.HttpError(response.code)
            } else if (response.code == 200) {
                val body = response.body ?: return DownloadOutcome.EmptyBody
                val totalBytes = body.contentLength().let { len ->
                    if (len > 0L) len else release.apkSizeBytes
                }
                if (totalBytes > MAX_APK_DOWNLOAD_BYTES) return DownloadOutcome.ExceedsMaxSize
                tracker.updateTotalBytes(totalBytes)
                tracker.emitInitial()
                streamResponseBodyToFile(body, partFile, tracker)
                return DownloadOutcome.Success
            } else if (response.code == 206) {
                val body = response.body ?: return DownloadOutcome.EmptyBody
                val contentRange = response.header("Content-Range").orEmpty()
                val totalFromRange = CONTENT_RANGE_TOTAL_REGEX.find(contentRange)
                    ?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
                val totalBytes = if (totalFromRange > 0L) totalFromRange else release.apkSizeBytes
                if (totalBytes > MAX_APK_DOWNLOAD_BYTES) return DownloadOutcome.ExceedsMaxSize

                val probeBytes = body.bytes()
                if (probeBytes.size.toLong() > MAX_APK_DOWNLOAD_BYTES) {
                    return DownloadOutcome.ExceedsMaxSize
                }

                if (totalBytes >= MIN_PARALLEL_DOWNLOAD_BYTES && probeBytes.size == 1) {
                    tracker.updateTotalBytes(totalBytes)
                    tracker.emitInitial()
                    val parallelSucceeded = try {
                        downloadParallelSegments(
                            resolvedUrl = resolvedUrl,
                            partFile = partFile,
                            firstByte = probeBytes[0],
                            totalBytes = totalBytes,
                            urlValidator = urlValidator,
                            tracker = tracker
                        )
                        true
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (e: Exception) {
                        Log.w("AppUpdateManager", "Parallel range download fallback (${e.javaClass.simpleName})")
                        partFile.delete()
                        tracker.resetForFallback(totalBytes)
                        false
                    }
                    if (parallelSucceeded) {
                        return DownloadOutcome.Success
                    }
                } else if (totalBytes > 0L && probeBytes.size.toLong() == totalBytes) {
                    tracker.updateTotalBytes(totalBytes)
                    tracker.emitInitial()
                    FileOutputStream(partFile).use { out -> out.write(probeBytes) }
                    tracker.addBytesAndMaybeEmit(probeBytes.size.toLong(), force = true)
                    return DownloadOutcome.Success
                }
            }
        }

        // Single-stream buffered fallback (for 416 or if parallel range fallback triggered)
        return downloadSingleStream(
            downloadUrl = downloadUrl,
            partFile = partFile,
            release = release,
            urlValidator = urlValidator,
            tracker = tracker
        )
    }

    private suspend fun downloadParallelSegments(
        resolvedUrl: String,
        partFile: File,
        firstByte: Byte,
        totalBytes: Long,
        urlValidator: (String) -> Boolean,
        tracker: DownloadProgressTracker
    ) {
        RandomAccessFile(partFile, "rw").use { raf ->
            raf.setLength(totalBytes)
            raf.seek(0L)
            raf.write(byteArrayOf(firstByte))
        }
        tracker.addBytesAndMaybeEmit(1L, force = false)

        val remainingStart = 1L
        val remainingBytes = totalBytes - remainingStart
        val segmentSize = (remainingBytes + PARALLEL_SEGMENTS - 1L) / PARALLEL_SEGMENTS
        val ranges = ArrayList<Pair<Long, Long>>(PARALLEL_SEGMENTS)
        var cursor = remainingStart
        while (cursor < totalBytes) {
            val end = (cursor + segmentSize - 1L).coerceAtMost(totalBytes - 1L)
            ranges.add(cursor to end)
            cursor = end + 1L
        }

        coroutineScope {
            ranges.map { (segStart, segEnd) ->
                async(Dispatchers.IO) {
                    downloadSingleRangeWithRetry(
                        resolvedUrl = resolvedUrl,
                        partFile = partFile,
                        start = segStart,
                        end = segEnd,
                        urlValidator = urlValidator,
                        tracker = tracker
                    )
                }
            }.awaitAll()
        }
        tracker.addBytesAndMaybeEmit(0L, force = true)
    }

    private suspend fun downloadSingleRangeWithRetry(
        resolvedUrl: String,
        partFile: File,
        start: Long,
        end: Long,
        urlValidator: (String) -> Boolean,
        tracker: DownloadProgressTracker
    ) {
        var attemptStart = start
        var lastError: Exception? = null
        for (attempt in 0..2) {
            coroutineContext.ensureActive()
            if (attemptStart > end) return
            try {
                val request = Request.Builder()
                    .url(resolvedUrl)
                    .header("Range", "bytes=$attemptStart-$end")
                    .header("Accept", "application/octet-stream")
                    .header("Accept-Encoding", "identity")
                    .header("User-Agent", "Obsidian-Android/1.0")
                    .build()

                downloadClient.newCall(request).execute().use { response ->
                    val targetUrl = response.request.url.toString()
                    if (!urlValidator(targetUrl)) {
                        throw SecurityException("Untrusted redirect URL during segment download")
                    }
                    if (response.code != 206) {
                        throw IllegalStateException("Expected 206 Partial Content but got ${response.code}")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty range body")
                    val buffer = ByteArray(DOWNLOAD_BUFFER_BYTES)
                    var writeOffset = attemptStart
                    val expectedEndExclusive = end + 1L

                    body.byteStream().use { input ->
                        RandomAccessFile(partFile, "rw").use { raf ->
                            val channel = raf.channel
                            while (writeOffset < expectedEndExclusive) {
                                coroutineContext.ensureActive()
                                val maxToRead = (expectedEndExclusive - writeOffset)
                                    .coerceAtMost(buffer.size.toLong()).toInt()
                                val read = input.read(buffer, 0, maxToRead)
                                if (read == -1) break
                                val byteBuf = ByteBuffer.wrap(buffer, 0, read)
                                var writtenTotal = 0
                                while (byteBuf.hasRemaining()) {
                                    val w = channel.write(byteBuf, writeOffset + writtenTotal)
                                    writtenTotal += w
                                }
                                writeOffset += read
                                attemptStart = writeOffset
                                tracker.addBytesAndMaybeEmit(read.toLong(), force = false)
                            }
                        }
                    }

                    if (writeOffset < expectedEndExclusive) {
                        throw IllegalStateException("Truncated range segment ($writeOffset < $expectedEndExclusive)")
                    }
                }
                return
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Failed range segment $start-$end")
    }

    private suspend fun downloadSingleStream(
        downloadUrl: String,
        partFile: File,
        release: GitHubReleaseInfo,
        urlValidator: (String) -> Boolean,
        tracker: DownloadProgressTracker
    ): DownloadOutcome {
        val request = Request.Builder()
            .url(downloadUrl)
            .header("Accept", "application/octet-stream")
            .header("Accept-Encoding", "identity")
            .header("User-Agent", "Obsidian-Android/1.0")
            .build()

        downloadClient.newCall(request).execute().use { response ->
            val resolvedUrl = response.request.url.toString()
            if (!response.isSuccessful || !urlValidator(resolvedUrl)) {
                return DownloadOutcome.HttpError(if (!response.isSuccessful) response.code else 403)
            }
            val body = response.body ?: return DownloadOutcome.EmptyBody
            val totalBytes = body.contentLength().let { len ->
                if (len > 0L) len else release.apkSizeBytes
            }
            if (totalBytes > MAX_APK_DOWNLOAD_BYTES) {
                return DownloadOutcome.ExceedsMaxSize
            }
            tracker.updateTotalBytes(totalBytes)
            tracker.emitInitial()
            streamResponseBodyToFile(body, partFile, tracker)
        }
        return DownloadOutcome.Success
    }

    private suspend fun streamResponseBodyToFile(
        body: ResponseBody,
        partFile: File,
        tracker: DownloadProgressTracker
    ) {
        val buffer = ByteArray(DOWNLOAD_BUFFER_BYTES)
        body.byteStream().use { input ->
            BufferedOutputStream(FileOutputStream(partFile), FILE_WRITE_BUFFER_BYTES).use { output ->
                while (true) {
                    coroutineContext.ensureActive()
                    val read = input.read(buffer)
                    if (read == -1) break
                    output.write(buffer, 0, read)
                    tracker.addBytesAndMaybeEmit(read.toLong(), force = false)
                }
                output.flush()
            }
        }
        tracker.addBytesAndMaybeEmit(0L, force = true)
    }

    fun fetchUrlResult(
        url: String,
        accept: String = "application/vnd.github+json"
    ): FetchResult? {
        if (!UpdateReleaseParser.isTrustedGitHubUrl(url)) return null
        return try {
            val request = Request.Builder()
                .url(url)
                .header("Accept", accept)
                .header("User-Agent", "Obsidian-Android/1.0")
                .build()
            metadataClient.newCall(request).execute().use { response ->
                val resolvedUrl = response.request.url.toString()
                if (!UpdateReleaseParser.isTrustedGitHubUrl(resolvedUrl)) return null
                val bodyString = if (response.isSuccessful) {
                    val body = response.body
                    val contentLen = body?.contentLength() ?: -1L
                    if (contentLen > MAX_METADATA_BYTES) return null
                    body?.byteStream()?.use { stream ->
                        val limited = ByteArray(8192)
                        val out = ByteArrayOutputStream()
                        var total = 0L
                        while (true) {
                            val n = stream.read(limited)
                            if (n == -1) break
                            total += n
                            if (total > MAX_METADATA_BYTES) return null
                            out.write(limited, 0, n)
                        }
                        out.toString(Charsets.UTF_8.name())
                    }
                } else {
                    null
                }
                FetchResult(
                    code = response.code,
                    body = bodyString,
                    finalUrl = resolvedUrl
                )
            }
        } catch (e: Exception) {
            Log.w("AppUpdateManager", "Network fetch failed (${e.javaClass.simpleName})")
            null
        }
    }
}
