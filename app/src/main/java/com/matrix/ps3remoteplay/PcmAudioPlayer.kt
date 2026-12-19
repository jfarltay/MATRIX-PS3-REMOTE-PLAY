package com.matrix.ps3remoteplay

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.io.Closeable

/**
 * PCM playback sink for audio decoded by a future, verified PREMO audio decoder.
 *
 * This class deliberately does not assume the PS3 audio codec or packet format.
 * Call writePcm16() only with signed 16-bit little-endian PCM after decoding.
 */
class PcmAudioPlayer : Closeable {
    private var track: AudioTrack? = null
    private var activeSampleRate = 0
    private var activeChannels = 0

    @Synchronized
    fun start(sampleRateHz: Int, channelCount: Int) {
        require(sampleRateHz in 8_000..192_000) { "Unsupported PCM sample rate" }
        require(channelCount == 1 || channelCount == 2) { "Only mono or stereo PCM is supported" }

        stop()

        val channelMask = if (channelCount == 1) {
            AudioFormat.CHANNEL_OUT_MONO
        } else {
            AudioFormat.CHANNEL_OUT_STEREO
        }
        val minBytes = AudioTrack.getMinBufferSize(
            sampleRateHz,
            channelMask,
            AudioFormat.ENCODING_PCM_16BIT
        )
        check(minBytes > 0) { "Android rejected the requested PCM audio format ($minBytes)" }

        val bufferBytes = (minBytes * 2).coerceAtLeast(sampleRateHz * channelCount * 2 / 5)
        val newTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRateHz)
                    .setChannelMask(channelMask)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(bufferBytes)
            .build()

        check(newTrack.state == AudioTrack.STATE_INITIALIZED) {
            newTrack.release()
            "Android could not initialize the PCM output"
        }
        newTrack.play()
        track = newTrack
        activeSampleRate = sampleRateHz
        activeChannels = channelCount
    }

    /**
     * Writes decoded signed 16-bit little-endian PCM.
     * The byte count must contain complete interleaved sample frames.
     */
    @Synchronized
    fun writePcm16(pcm: ByteArray, offset: Int = 0, length: Int = pcm.size - offset): Int {
        val output = checkNotNull(track) { "Audio player has not been started" }
        require(offset >= 0 && length >= 0 && offset + length <= pcm.size) {
            "Invalid PCM buffer range"
        }
        val bytesPerFrame = activeChannels * 2
        require(length % bytesPerFrame == 0) {
            "PCM data must contain complete audio frames"
        }

        var written = 0
        while (written < length) {
            val count = output.write(pcm, offset + written, length - written, AudioTrack.WRITE_BLOCKING)
            if (count < 0) error("AudioTrack write failed: $count")
            if (count == 0) break
            written += count
        }
        return written
    }

    @Synchronized
    fun pause() {
        track?.pause()
        track?.flush()
    }

    @Synchronized
    fun stop() {
        track?.let { current ->
            if (current.playState == AudioTrack.PLAYSTATE_PLAYING) current.pause()
            current.flush()
            current.stop()
            current.release()
        }
        track = null
        activeSampleRate = 0
        activeChannels = 0
    }

    @Synchronized
    override fun close() {
        stop()
    }
}
