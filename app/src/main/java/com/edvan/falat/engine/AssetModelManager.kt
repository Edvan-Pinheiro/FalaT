package com.edvan.falat.engine

import android.content.Context
import android.content.res.AssetFileDescriptor
import com.edvan.falat.data.CrashLogger
import java.io.File
import java.io.FileOutputStream

/** Resolves APK GGUF models using zero-copy 16 KB aligned AssetFD mmap or atomic fallback copy. */
class AssetModelManager(
    private val context: Context,
    private val logger: CrashLogger
) {
    /** Load a model from `assets/models/[assetName]`, preferring zero-copy aligned mmap. */
    fun loadModel(
        assetName: String,
        loadViaFd: (fd: Int, offset: Long, length: Long) -> Long,
        loadViaFile: (path: String) -> Long
    ): Long {
        val assetPath = "models/$assetName"
        val afd: AssetFileDescriptor? = runCatching { context.assets.openFd(assetPath) }.getOrNull()
        var assetLength = -1L

        if (afd != null) {
            afd.use { descriptor ->
                val offset = descriptor.startOffset
                val length = descriptor.length
                assetLength = length
                if (length > 0 && offset >= 0 && (offset % PAGE_ALIGNMENT_16K) == 0L) {
                    val handle = loadViaFd(descriptor.parcelFileDescriptor.fd, offset, length)
                    if (handle != 0L) {
                        logger.recordInfo("ModelManager", "Zero-copy mmap OK: $assetName (offset=$offset)")
                        return handle
                    }
                    logger.recordInfo("ModelManager", "FD mmap fallback triggered for $assetName")
                } else {
                    logger.recordInfo(
                        "ModelManager",
                        "Asset unaligned for direct mmap (offset=$offset, mod16K=${offset % PAGE_ALIGNMENT_16K}); extracting once"
                    )
                }
            }
        }

        val extracted = ensureExtractedFallback(assetPath, assetName, assetLength)
        return loadViaFile(extracted.absolutePath)
    }

    private fun ensureExtractedFallback(assetPath: String, fileName: String, expectedLength: Long): File {
        val dir = File(context.noBackupFilesDir, "models").apply { mkdirs() }
        val dst = File(dir, fileName)
        if (dst.exists() && dst.length() > 0L && (expectedLength <= 0L || dst.length() == expectedLength)) {
            return dst
        }

        val tmp = File(dir, "$fileName.tmp")
        if (tmp.exists()) tmp.delete()
        context.assets.open(assetPath).use { input ->
            FileOutputStream(tmp).use { output ->
                val buf = ByteArray(1024 * 1024)
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    output.write(buf, 0, read)
                }
                output.fd.sync()
            }
        }
        if (dst.exists()) dst.delete()
        if (!tmp.renameTo(dst)) {
            tmp.copyTo(dst, overwrite = true)
            tmp.delete()
        }
        logger.recordInfo("ModelManager", "Extracted fallback model: ${dst.absolutePath} (${dst.length()} bytes)")
        return dst
    }

    companion object {
        const val COHERE_MODEL_ASSET = "cohere-transcribe-2.0-nano-Q8_0.gguf"
        const val SILERO_VAD_ASSET = "silero-vad-v6.2-F32.gguf"
        const val PAGE_ALIGNMENT_16K = 16384L
    }
}
