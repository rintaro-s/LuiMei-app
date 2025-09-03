package com.nbks.lumimei.audio


import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack


object AudioOut {
    private val track: AudioTrack by lazy {
        val min = AudioTrack.getMinBufferSize(24000, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(24000).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(min * 4)
            .build().apply { play() }
    }
    fun enqueue(pcm: ByteArray) { track.write(pcm, 0, pcm.size) }
}