package com.edvan.falat.engine

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Offline decoder supporting RIFF/WAV natively plus .opus/.ogg/.m4a/.mp3 via MediaExtractor + MediaCodec. */
object OfflineAudioDecoder {

    private const val MAX_DECODED_BYTES = 16000 * 2 * 1800 // Up to 30 minutes mono per imported file
    private const val MAX_WAV_FILE_BYTES = 96 * 1024 * 1024
    private const val CODEC_TIMEOUT_US = 15_000L

    suspend fun decodeUriTo16kMono(context: Context, uri: Uri): Result<FloatArray> = withContext(Dispatchers.IO) {
        try {
            // Fast path: handle RIFF/WAVE directly so PCM WAV works across all Android builds even without MediaExtractor support
            val wavHeader = readHeaderBytes(context, uri, 12)
            if (isRiffWaveHeader(wavHeader)) {
                val allBytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                    readBoundedBytes(stream, MAX_WAV_FILE_BYTES)
                } ?: return@withContext Result.failure(IllegalStateException("Não foi possível abrir o arquivo de áudio."))
                return@withContext decodeWavBytesTo16kMono(allBytes)
            }

            decodeWithMediaCodec(context, uri)
        } catch (_: SecurityException) {
            Result.failure(IllegalStateException("Sem permissão para ler este arquivo de áudio."))
        } catch (_: Throwable) {
            Result.failure(IllegalStateException("Formato de áudio não suportado neste aparelho."))
        }
    }

    internal fun isRiffWaveHeader(bytes: ByteArray): Boolean =
        bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'A'.code.toByte() &&
            bytes[10] == 'V'.code.toByte() &&
            bytes[11] == 'E'.code.toByte()

    internal fun decodeWavBytesTo16kMono(wav: ByteArray): Result<FloatArray> {
        if (!isRiffWaveHeader(wav)) {
            return Result.failure(IllegalArgumentException("Arquivo WAV inválido."))
        }
        var pos = 12
        var audioFormat = 0
        var channels = 1
        var sampleRate = AudioResampler.TARGET_SAMPLE_RATE
        var bitsPerSample = 16
        var dataOffset = -1
        var dataSize = 0

        while (pos + 8 <= wav.size) {
            val id = String(wav, pos, 4, Charsets.US_ASCII)
            val chunkSize = readLeInt(wav, pos + 4)
            val chunkStart = pos + 8
            if (chunkSize < 0 || chunkStart > wav.size) break
            val available = (wav.size - chunkStart).coerceAtMost(chunkSize)

            when (id) {
                "fmt " -> if (available >= 16) {
                    audioFormat = readLeShort(wav, chunkStart)
                    channels = readLeShort(wav, chunkStart + 2)
                    sampleRate = readLeInt(wav, chunkStart + 4)
                    bitsPerSample = readLeShort(wav, chunkStart + 14)
                }
                "data" -> {
                    dataOffset = chunkStart
                    dataSize = available
                    break
                }
            }
            pos = chunkStart + available + (available and 1)
        }

        if (audioFormat != 1 || bitsPerSample != 16 || channels <= 0 || sampleRate <= 0 || dataOffset < 0 || dataSize < 2) {
            return Result.failure(IllegalArgumentException("Apenas WAV PCM 16-bit padrão é suportado."))
        }

        val shortCount = (dataSize / 2).coerceAtMost(MAX_DECODED_BYTES / 2 * channels)
        val shortBuf = ByteBuffer.wrap(wav, dataOffset, shortCount * 2).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val shorts = ShortArray(shortBuf.remaining())
        shortBuf.get(shorts)

        val mono = AudioResampler.pcm16InterleavedToMonoFloat(shorts, shorts.size, channels)
        return Result.success(AudioResampler.resampleTo16k(mono, sampleRate))
    }

    private fun decodeWithMediaCodec(context: Context, uri: Uri): Result<FloatArray> {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        val pfd = runCatching { context.contentResolver.openFileDescriptor(uri, "r") }.getOrNull()
        try {
            if (pfd != null) {
                val statSize = pfd.statSize
                if (statSize > 0L) {
                    extractor.setDataSource(pfd.fileDescriptor, 0L, statSize)
                } else {
                    extractor.setDataSource(pfd.fileDescriptor)
                }
            } else {
                extractor.setDataSource(context, uri, null)
            }

            val audioTrack = selectAudioTrack(extractor)
                ?: return Result.failure(IllegalArgumentException("Nenhuma faixa de áudio encontrada neste arquivo."))

            extractor.selectTrack(audioTrack)
            val format = extractor.getTrackFormat(audioTrack)
            val mime = format.getString(MediaFormat.KEY_MIME)
                ?: return Result.failure(IllegalArgumentException("Formato de áudio não identificado."))

            var sampleRate = format.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, AudioResampler.TARGET_SAMPLE_RATE)
            var channels = format.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 1)

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(format, null, null, 0)
                start()
            }

            val pcmOut = ByteArrayOutputStream()
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(CODEC_TIMEOUT_US)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx) ?: continue
                        val read = extractor.readSampleData(buf, 0)
                        if (read < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, read, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, CODEC_TIMEOUT_US)
                when {
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0 && pcmOut.size() < MAX_DECODED_BYTES * channels.coerceAtLeast(1)) {
                            outBuf.position(info.offset)
                            outBuf.limit(info.offset + info.size)
                            val chunk = ByteArray(info.size)
                            outBuf.get(chunk)
                            pcmOut.write(chunk)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        sampleRate = outFmt.getIntegerOrDefault(MediaFormat.KEY_SAMPLE_RATE, sampleRate)
                        channels = outFmt.getIntegerOrDefault(MediaFormat.KEY_CHANNEL_COUNT, channels)
                        val enc = outFmt.getIntegerOrDefault(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
                        if (enc != AudioFormat.ENCODING_PCM_16BIT) {
                            return Result.failure(IllegalStateException("Codificação de áudio não suportada."))
                        }
                    }
                }
            }

            val rawBytes = pcmOut.toByteArray()
            if (rawBytes.size < 2) {
                return Result.failure(IllegalStateException("Arquivo de áudio vazio."))
            }

            val shortBuf = ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            val shorts = ShortArray(shortBuf.remaining())
            shortBuf.get(shorts)

            val mono = AudioResampler.pcm16InterleavedToMonoFloat(shorts, shorts.size, channels)
            return Result.success(AudioResampler.resampleTo16k(mono, sampleRate))
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
            runCatching { pfd?.close() }
        }
    }

    private fun readHeaderBytes(context: Context, uri: Uri, count: Int): ByteArray =
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val buf = ByteArray(count)
                var total = 0
                while (total < count) {
                    val r = stream.read(buf, total, count - total)
                    if (r <= 0) break
                    total += r
                }
                buf.copyOf(total)
            } ?: ByteArray(0)
        }.getOrDefault(ByteArray(0))

    private fun readBoundedBytes(stream: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(64 * 1024)
        while (out.size() < maxBytes) {
            val read = stream.read(buf)
            if (read <= 0) break
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    private fun readLeShort(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or ((data[offset + 1].toInt() and 0xFF) shl 8)

    private fun readLeInt(data: ByteArray, offset: Int): Int =
        (data[offset].toInt() and 0xFF) or
            ((data[offset + 1].toInt() and 0xFF) shl 8) or
            ((data[offset + 2].toInt() and 0xFF) shl 16) or
            ((data[offset + 3].toInt() and 0xFF) shl 24)

    private fun selectAudioTrack(extractor: MediaExtractor): Int? {
        for (i in 0 until extractor.trackCount) {
            val fmt = extractor.getTrackFormat(i)
            val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith("audio/")) return i
        }
        return null
    }

    private fun MediaFormat.getIntegerOrDefault(key: String, defaultVal: Int): Int =
        if (containsKey(key)) getInteger(key) else defaultVal
}
