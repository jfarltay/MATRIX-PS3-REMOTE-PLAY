package com.matrix.ps3remoteplay

import android.media.MediaCodec
import android.media.MediaFormat
import android.view.Surface
import java.nio.ByteBuffer

/**
 * Android-side AVC/H.264 renderer for a future PREMO transport adapter.
 *
 * This class accepts already-authenticated/decrypted H.264 access units.
 * It deliberately does not guess PREMO packet framing, encryption, SPS/PPS,
 * dimensions, timestamps, or registration details.
 */
class AvcSurfaceDecoder(
    private val surface: Surface,
    private val width: Int,
    private val height: Int,
    private val csd0: ByteArray,
    private val csd1: ByteArray? = null
) : AutoCloseable {

    private var codec: MediaCodec? = null
    private var started = false

    @Synchronized
    fun start() {
        check(!started) { "Decoder already started" }
        require(surface.isValid) { "Output surface is not valid" }
        require(width > 0 && height > 0) { "Invalid video dimensions" }
        require(csd0.isNotEmpty()) { "AVC codec-specific data (SPS/PPS) is required" }

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height)
        format.setByteBuffer("csd-0", ByteBuffer.wrap(csd0))
        csd1?.takeIf { it.isNotEmpty() }?.let {
            format.setByteBuffer("csd-1", ByteBuffer.wrap(it))
        }

        val instance = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        try {
            instance.configure(format, surface, null, 0)
            instance.start()
            codec = instance
            started = true
        } catch (error: Throwable) {
            runCatching { instance.stop() }
            runCatching { instance.release() }
            throw error
        }
    }

    /**
     * Queue one complete H.264 access unit. Bytes must already be decrypted
     * and split on verified frame boundaries by the PREMO transport layer.
     * Returns false when the decoder has no input slot at this instant.
     */
    @Synchronized
    fun queueAccessUnit(data: ByteArray, presentationTimeUs: Long): Boolean {
        val instance = codec ?: return false
        if (!started || data.isEmpty()) return false

        val inputIndex = instance.dequeueInputBuffer(0)
        if (inputIndex < 0) return false

        val input = instance.getInputBuffer(inputIndex) ?: run {
            instance.queueInputBuffer(inputIndex, 0, 0, presentationTimeUs, 0)
            return false
        }
        input.clear()
        if (data.size > input.remaining()) {
            instance.queueInputBuffer(inputIndex, 0, 0, presentationTimeUs, 0)
            return false
        }
        input.put(data)
        instance.queueInputBuffer(inputIndex, 0, data.size, presentationTimeUs, 0)
        drainOutput(instance)
        return true
    }

    @Synchronized
    fun drain() {
        codec?.let { if (started) drainOutput(it) }
    }

    private fun drainOutput(instance: MediaCodec) {
        val info = MediaCodec.BufferInfo()
        while (true) {
            when (val outputIndex = instance.dequeueOutputBuffer(info, 0)) {
                MediaCodec.INFO_TRY_AGAIN_LATER -> return
                MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> continue
                MediaCodec.INFO_OUTPUT_BUFFERS_CHANGED -> continue
                else -> {
                    if (outputIndex >= 0) {
                        instance.releaseOutputBuffer(outputIndex, info.size > 0)
                    } else {
                        return
                    }
                }
            }
        }
    }

    @Synchronized
    override fun close() {
        val instance = codec
        codec = null
        started = false
        if (instance != null) {
            runCatching { instance.stop() }
            runCatching { instance.release() }
        }
    }
}
