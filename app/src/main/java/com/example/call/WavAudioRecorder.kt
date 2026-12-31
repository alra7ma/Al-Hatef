package com.example.call

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * Genuine 16-bit PCM WAV recorder using Android [AudioRecord].
 * Writes a proper RIFF/WAVE header finalized on stop, supports pause/resume,
 * and exposes normalized real-time RMS amplitude (0f..1f) for live UI metering.
 */
internal class WavAudioRecorder(
    private val outputFile: File,
    private val audioSource: Int,
    private val sampleRateHz: Int,
    private val channels: Int,
) {
    @Volatile private var audioRecord: AudioRecord? = null
    @Volatile private var workerThread: Thread? = null
    @Volatile private var isRunning = false
    @Volatile private var isPaused = false
    @Volatile private var latestAmplitude = 0f
    @Volatile private var totalAudioBytes = 0L

    val currentAmplitude: Float get() = if (isPaused) 0f else latestAmplitude
    val paused: Boolean get() = isPaused

    @SuppressLint("MissingPermission")
    fun start(): String? {
        val channelConfig = if (channels == 2) AudioFormat.CHANNEL_IN_STEREO else AudioFormat.CHANNEL_IN_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minBuf = AudioRecord.getMinBufferSize(sampleRateHz, channelConfig, encoding)
        if (minBuf <= 0) {
            return "IllegalStateException: Sample rate $sampleRateHz not supported for WAV"
        }
        val bufferSize = (minBuf * 2).coerceAtLeast(4096)
        var rec: AudioRecord? = null
        return runCatching {
            val instance = AudioRecord(audioSource, sampleRateHz, channelConfig, encoding, bufferSize)
            rec = instance
            if (instance.state != AudioRecord.STATE_INITIALIZED) {
                runCatching { instance.release() }
                return "IllegalStateException: AudioRecord failed to initialize"
            }
            outputFile.parentFile?.let { if (!it.exists()) it.mkdirs() }
            val raf = RandomAccessFile(outputFile, "rw")
            raf.setLength(0L)
            raf.write(ByteArray(44)) // Placeholder for RIFF/WAVE header

            instance.startRecording()
            if (instance.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                runCatching { raf.close() }
                runCatching { instance.release() }
                return "IllegalStateException: AudioRecord did not enter recording state"
            }

            audioRecord = instance
            isRunning = true
            isPaused = false
            totalAudioBytes = 0L

            workerThread = Thread({
                val buf = ByteArray(bufferSize)
                try {
                    while (isRunning) {
                        if (isPaused) {
                            latestAmplitude = 0f
                            try { Thread.sleep(40L) } catch (_: InterruptedException) { break }
                            continue
                        }
                        val read = instance.read(buf, 0, buf.size)
                        if (read > 0) {
                            raf.write(buf, 0, read)
                            totalAudioBytes += read
                            latestAmplitude = computeNormalizedRms(buf, read)
                        } else if (read < 0) {
                            Thread.sleep(20L)
                        }
                    }
                } catch (_: Throwable) {
                    // Stop cleanly and still finalize whatever PCM was written
                } finally {
                    latestAmplitude = 0f
                    runCatching {
                        writeWavHeader(
                            raf = raf,
                            audioDataLength = totalAudioBytes,
                            sampleRate = sampleRateHz,
                            channels = channels.coerceIn(1, 2),
                            bitsPerSample = 16,
                        )
                    }
                    runCatching { raf.close() }
                }
            }, "alhatef-wav-rec").apply {
                priority = Thread.MAX_PRIORITY - 1
                start()
            }
            null
        }.getOrElse { ex ->
            runCatching { rec?.release() }
            ex.javaClass.simpleName + ": " + ex.message.orEmpty()
        }
    }

    fun setPaused(paused: Boolean): Boolean {
        if (!isRunning) return false
        isPaused = paused
        if (paused) latestAmplitude = 0f
        return true
    }

    fun stop(): Boolean {
        if (!isRunning && audioRecord == null) return false
        isRunning = false
        val rec = audioRecord
        audioRecord = null
        runCatching { rec?.stop() }
        val t = workerThread
        workerThread = null
        runCatching { t?.join(1500L) }
        runCatching { rec?.release() }
        latestAmplitude = 0f
        return outputFile.exists() && totalAudioBytes >= 1600L
    }

    private fun computeNormalizedRms(pcmBytes: ByteArray, length: Int): Float {
        val sampleCount = length / 2
        if (sampleCount <= 0) return 0f
        var sumSq = 0.0
        var i = 0
        while (i + 1 < length) {
            val lo = pcmBytes[i].toInt() and 0xFF
            val hi = pcmBytes[i + 1].toInt()
            val sample = (hi shl 8) or lo
            val norm = sample / 32768.0
            sumSq += norm * norm
            i += 2
        }
        val rms = sqrt(sumSq / sampleCount)
        return (rms * 3.2).toFloat().coerceIn(0f, 1f)
    }

    private fun writeWavHeader(
        raf: RandomAccessFile,
        audioDataLength: Long,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int,
    ) {
        val byteRate = sampleRate.toLong() * channels * bitsPerSample / 8
        val blockAlign = (channels * bitsPerSample / 8).toShort()
        val totalDataLen = audioDataLength + 36L
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalDataLen.toInt())
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1.toShort()) // PCM format = 1
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate.toInt())
            putShort(blockAlign)
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(audioDataLength.toInt())
        }.array()
        raf.seek(0L)
        raf.write(header)
    }
}
