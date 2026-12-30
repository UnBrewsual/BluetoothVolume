package com.unbrewsual.bluetoothvolume

import android.content.Context
import android.media.AudioManager
import android.util.Log
import kotlin.math.roundToInt

object VolumeApplier {
    const val TAG = "BluetoothVolume"

    /**
     * Converts a volume percentage (0..100) to a stream index (0..maxIndex).
     * Clamps values below 0 to 0 and above 100 to maxIndex.
     * Rounds to the nearest valid index.
     */
    fun calculateStreamIndex(percent: Int, maxIndex: Int): Int {
        if (maxIndex <= 0) return 0
        val clampedPercent = percent.coerceIn(0, 100)
        val index = (clampedPercent * maxIndex.toDouble() / 100.0).roundToInt()
        return index.coerceIn(0, maxIndex)
    }

    /**
     * Applies media volume for a given percentage using AudioManager.
     * Writes Logcat message with tag "BluetoothVolume".
     * Returns the stream index applied.
     */
    fun applyMediaVolume(
        context: Context,
        deviceName: String,
        macAddress: String,
        percent: Int
    ): Int {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return 0
        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val streamIndex = calculateStreamIndex(percent, maxVolume)

        try {
            audioManager.setStreamVolume(
                AudioManager.STREAM_MUSIC,
                streamIndex,
                0 // flags = 0 so no volume panel pops up
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set stream volume: ${e.message}", e)
        }

        Log.d(
            TAG,
            "Applied volume for $deviceName ($macAddress): $percent% -> index $streamIndex/$maxVolume"
        )

        return streamIndex
    }
}
