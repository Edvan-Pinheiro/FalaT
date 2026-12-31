package com.edvan.falat.engine

import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import kotlin.math.sqrt

/** Segments long 16 kHz audio at quiet pause points so unlimited speech never hits memory limits. */
object AudioChunker {

    const val SAMPLE_RATE = AudioResampler.TARGET_SAMPLE_RATE
    const val DEFAULT_MAX_CHUNK_SAMPLES = 30 * SAMPLE_RATE // 30s per Cohere Transcribe 2.0 Nano window
    const val DEFAULT_TAIL_SEARCH_SAMPLES = 5 * SAMPLE_RATE // Search quietest pause within the last 5s
    const val DEFAULT_ENERGY_WINDOW_SAMPLES = 1600 // 100 ms energy window at 16 kHz

    /** Splits an in-memory 16 kHz FloatArray into pause-aligned ranges no longer than [maxChunkSamples]. */
    fun splitFloatRanges(
        pcm: FloatArray,
        maxChunkSamples: Int = DEFAULT_MAX_CHUNK_SAMPLES,
        tailSearchSamples: Int = DEFAULT_TAIL_SEARCH_SAMPLES,
        energyWindowSamples: Int = DEFAULT_ENERGY_WINDOW_SAMPLES
    ): List<IntRange> {
        if (pcm.isEmpty()) return emptyList()
        if (pcm.size <= maxChunkSamples) return listOf(0 until pcm.size)

        val out = ArrayList<IntRange>()
        var start = 0
        while (start < pcm.size) {
            val remaining = pcm.size - start
            if (remaining <= maxChunkSamples) {
                out.add(start until pcm.size)
                break
            }
            val searchEnd = start + maxChunkSamples
            val searchStart = (searchEnd - tailSearchSamples).coerceAtLeast(start + maxChunkSamples / 2)
            val splitAt = findQuietestSplitOffset(
                samples = pcm,
                searchStart = searchStart,
                searchEnd = searchEnd,
                windowSamples = energyWindowSamples
            ).coerceIn(start + 1, searchEnd)
            out.add(start until splitAt)
            start = splitAt
        }
        return out
    }

    /** Streams a temporary PCM16 little-endian file in bounded [maxChunkSamples] pause-split chunks. */
    suspend fun streamPcm16FileChunks(
        file: File,
        maxChunkSamples: Int = DEFAULT_MAX_CHUNK_SAMPLES,
        tailSearchSamples: Int = DEFAULT_TAIL_SEARCH_SAMPLES,
        energyWindowSamples: Int = DEFAULT_ENERGY_WINDOW_SAMPLES,
        onChunk: suspend (pcm16k: FloatArray, chunkIndex: Int) -> Unit
    ) {
        if (!file.exists() || file.length() < 2L) return

        val rolling = FloatArray(maxChunkSamples)
        var filled = 0
        var chunkIndex = 0
        val byteBuf = ByteArray(16_384)

        BufferedInputStream(FileInputStream(file), 65_536).use { input ->
            var carryValid = false
            var carryByte: Byte = 0
            while (true) {
                val read = input.read(byteBuf)
                if (read <= 0) break

                var i = 0
                if (carryValid) {
                    val sample = ((byteBuf[0].toInt() shl 8) or (carryByte.toInt() and 0xFF)).toShort()
                    rolling[filled++] = (sample / 32768.0f).coerceIn(-1.0f, 1.0f)
                    i = 1
                    carryValid = false
                }

                while (i + 1 < read) {
                    val lo = byteBuf[i].toInt() and 0xFF
                    val hi = byteBuf[i + 1].toInt()
                    val sample = ((hi shl 8) or lo).toShort()
                    rolling[filled++] = (sample / 32768.0f).coerceIn(-1.0f, 1.0f)
                    i += 2

                    if (filled == maxChunkSamples) {
                        val searchStart = (maxChunkSamples - tailSearchSamples)
                            .coerceAtLeast(maxChunkSamples / 2)
                        val splitAt = findQuietestSplitOffset(
                            samples = rolling,
                            searchStart = searchStart,
                            searchEnd = maxChunkSamples,
                            windowSamples = energyWindowSamples
                        ).coerceIn(1, maxChunkSamples)

                        onChunk(rolling.copyOf(splitAt), chunkIndex++)

                        val leftover = filled - splitAt
                        if (leftover > 0) {
                            rolling.copyInto(rolling, destinationOffset = 0, startIndex = splitAt, endIndex = filled)
                        }
                        filled = leftover
                    }
                }

                if (i < read) {
                    carryByte = byteBuf[i]
                    carryValid = true
                }
            }
        }

        if (filled >= NativeTranscribeEngine.MIN_AUDIO_SAMPLES) {
            onChunk(rolling.copyOf(filled), chunkIndex)
        }
    }

    /** Finds the lowest RMS energy split point inside [[searchStart], [searchEnd]) for natural pause cuts. */
    internal fun findQuietestSplitOffset(
        samples: FloatArray,
        searchStart: Int,
        searchEnd: Int,
        windowSamples: Int = DEFAULT_ENERGY_WINDOW_SAMPLES
    ): Int {
        val safeStart = searchStart.coerceIn(0, samples.size)
        val safeEnd = searchEnd.coerceIn(safeStart, samples.size)
        val span = safeEnd - safeStart
        if (span <= windowSamples) return (safeStart + safeEnd) / 2

        var minRms = Double.POSITIVE_INFINITY
        var bestPos = safeStart
        var pos = safeStart
        while (pos + windowSamples <= safeEnd) {
            var acc = 0.0
            for (k in 0 until windowSamples) {
                val v = samples[pos + k].toDouble()
                acc += v * v
            }
            val rms = sqrt(acc / windowSamples)
            if (rms < minRms) {
                minRms = rms
                bestPos = pos + (windowSamples / 2)
            }
            pos += windowSamples
        }
        return bestPos
    }

    /** Concatenates chunk transcripts cleanly without duplicate spaces. */
    fun joinTranscriptSegments(segments: List<String>): String {
        val builder = StringBuilder()
        for (raw in segments) {
            val clean = raw.trim()
            if (clean.isEmpty()) continue
            if (builder.isNotEmpty()) {
                val last = builder[builder.length - 1]
                if (!last.isWhitespace()) {
                    builder.append(' ')
                }
            }
            builder.append(clean)
        }
        return builder.toString()
    }
}
