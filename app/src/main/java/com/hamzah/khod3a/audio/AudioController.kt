package com.hamzah.khod3a.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.hamzah.khod3a.R
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AudioController(private val scope: CoroutineScope) {

    var isRecording by mutableStateOf(false)
        private set

    var hasRecording by mutableStateOf(false)
        private set

    var isPlaying by mutableStateOf(false)
        private set

    var playingReverse by mutableStateOf(false)
        private set

    var recordedMillis by mutableLongStateOf(0L)
        private set

    var errorMessage by mutableStateOf<Int?>(null)
        private set

    @Volatile
    private var recorded: ShortArray? = null

    private var recordJob: Job? = null
    private var playJob: Job? = null

    @Volatile
    private var recordingRequested = false

    @Volatile
    private var playToken = 0

    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null

    fun consumeError() {
        errorMessage = null
    }

    @SuppressLint("MissingPermission")
    fun startRecording() {
        if (recordJob?.isActive == true) return
        stopPlayback()

        val minBuffer = AudioRecord.getMinBufferSize(SAMPLE_RATE, INPUT_CHANNEL, ENCODING)
        if (minBuffer <= 0) {
            errorMessage = R.string.recording_error
            return
        }

        val bufferSize = maxOf(minBuffer, SAMPLE_RATE / 5 * BYTES_PER_SAMPLE)
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                INPUT_CHANNEL,
                ENCODING,
                bufferSize,
            )
        } catch (t: Throwable) {
            Log.e(TAG, "Could not create AudioRecord", t)
            null
        }

        if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder?.release()
            errorMessage = R.string.recording_error
            return
        }

        audioRecord = recorder
        recordingRequested = true
        isRecording = true

        recordJob = scope.launch(Dispatchers.IO) {
            val output = ByteArrayOutputStream(1 shl 20)
            val buffer = ByteArray(bufferSize)

            try {
                recorder.startRecording()
                while (recordingRequested && isActive) {
                    val read = recorder.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        output.write(buffer, 0, read)
                    } else if (read < 0) {
                        break
                    }
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Recording failed", t)
                errorMessage = R.string.recording_error
            } finally {
                recordingRequested = false
                runCatching { recorder.stop() }
                recorder.release()
                if (audioRecord === recorder) audioRecord = null

                val pcm = bytesToShorts(output.toByteArray())
                withContext(NonCancellable + Dispatchers.Main) {
                    if (pcm.isNotEmpty()) {
                        recorded = pcm
                        hasRecording = true
                        recordedMillis = pcm.size * 1000L / SAMPLE_RATE
                    }
                    isRecording = false
                }
            }
        }
    }

    fun stopRecording() {
        if (!isRecording) return
        recordingRequested = false
        isRecording = false
        runCatching { audioRecord?.stop() }
    }

    fun play(reverse: Boolean) {
        if (isRecording) return

        val data = recorded
        if (data == null || data.isEmpty()) {
            errorMessage = R.string.record_first
            return
        }

        stopPlayback()

        val samples = if (reverse) data.reversedArray() else data
        val token = ++playToken
        isPlaying = true
        playingReverse = reverse

        playJob = scope.launch(Dispatchers.IO) {
            var track: AudioTrack? = null

            try {
                track = createTrack()
                if (track == null) {
                    errorMessage = R.string.playback_error
                    return@launch
                }

                audioTrack = track
                track.play()

                var offset = 0
                while (token == playToken && offset < samples.size) {
                    val count = minOf(PLAY_CHUNK, samples.size - offset)
                    val written = track.write(samples, offset, count)
                    if (written <= 0) break
                    offset += written
                }

                if (token == playToken) {
                    runCatching { track.stop() }
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Playback failed", t)
                errorMessage = R.string.playback_error
            } finally {
                runCatching { track?.release() }
                if (audioTrack === track) audioTrack = null

                withContext(NonCancellable + Dispatchers.Main) {
                    if (token == playToken) {
                        isPlaying = false
                        playingReverse = false
                    }
                }
            }
        }
    }

    fun stopPlayback() {
        playToken++
        isPlaying = false
        playingReverse = false

        val track = audioTrack
        runCatching {
            track?.pause()
            track?.flush()
            track?.stop()
        }

        playJob?.cancel()
        playJob = null
    }

    fun stopAll() {
        if (isRecording) stopRecording()
        stopPlayback()
    }

    fun release() {
        recordingRequested = false
        runCatching { audioRecord?.stop() }
        recordJob?.cancel()
        stopPlayback()
    }

    private fun createTrack(): AudioTrack? {
        val minBuffer = AudioTrack.getMinBufferSize(SAMPLE_RATE, OUTPUT_CHANNEL, ENCODING)
        if (minBuffer <= 0) return null

        return try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(ENCODING)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(OUTPUT_CHANNEL)
                        .build(),
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(maxOf(minBuffer, SAMPLE_RATE / 5 * BYTES_PER_SAMPLE))
                .build()
        } catch (t: Throwable) {
            Log.e(TAG, "Could not create AudioTrack", t)
            null
        }
    }

    private fun bytesToShorts(bytes: ByteArray): ShortArray {
        val count = bytes.size / BYTES_PER_SAMPLE
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val low = bytes[2 * i].toInt() and 0xFF
            val high = bytes[2 * i + 1].toInt() shl 8
            samples[i] = (low or high).toShort()
        }
        return samples
    }

    private companion object {
        const val TAG = "AudioController"
        const val SAMPLE_RATE = 44_100
        const val ENCODING = AudioFormat.ENCODING_PCM_16BIT
        const val INPUT_CHANNEL = AudioFormat.CHANNEL_IN_MONO
        const val OUTPUT_CHANNEL = AudioFormat.CHANNEL_OUT_MONO
        const val BYTES_PER_SAMPLE = 2
        const val PLAY_CHUNK = 4_096
    }
}
