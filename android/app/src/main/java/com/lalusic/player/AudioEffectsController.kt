package com.lalusic.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.os.Build

object AudioEffectsController {

    data class Band(val level: Int)

    val presets: Map<String, IntArray> = mapOf(
        "Normal" to intArrayOf(0, 0, 0, 0, 0),
        "Rock" to intArrayOf(500, 300, -300, -400, 600),
        "Pop" to intArrayOf(-200, 400, 500, 300, -100),
        "Classical" to intArrayOf(400, 300, 0, -300, -400),
        "Jazz" to intArrayOf(300, 200, 0, 200, 400),
        "Custom" to intArrayOf(0, 0, 0, 0, 0)
    )

    val presetNames: List<String> = listOf("Normal", "Rock", "Pop", "Classical", "Jazz", "Custom")

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null

    var isSupported: Boolean = false
        private set

    var currentPreset: String = "Normal"
    var bassBoostEnabled: Boolean = false
    var virtualizerEnabled: Boolean = false
    var customBands: IntArray = intArrayOf(0, 0, 0, 0, 0)

    fun attach(audioSessionId: Int) {
        release()
        if (audioSessionId <= 0) return
        try {
            val eq = Equalizer(0, audioSessionId)
            eq.enabled = true
            equalizer = eq
            isSupported = true

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2) {
                bassBoost = BassBoost(0, audioSessionId).apply { enabled = bassBoostEnabled }
                virtualizer = Virtualizer(0, audioSessionId).apply { enabled = virtualizerEnabled }
            }
            applyCurrentState()
        } catch (_: Exception) {
            isSupported = false
            equalizer = null
            bassBoost = null
            virtualizer = null
        }
    }

    fun applyCurrentState() {
        val eq = equalizer ?: return
        try {
            val bandCount = eq.numberOfBands.toInt().coerceAtMost(5)
            val levels = if (currentPreset == "Custom") customBands
            else presets[currentPreset] ?: presets.getValue("Normal")
            for (i in 0 until bandCount) {
                val value = levels.getOrElse(i) { 0 }
                eq.setBandLevel(i.toShort(), value.toShort())
            }
        } catch (_: Exception) {
            // Device does not support the requested band configuration.
        }
        bassBoost?.enabled = bassBoostEnabled
        virtualizer?.enabled = virtualizerEnabled
    }

    fun setPreset(name: String) {
        currentPreset = name
        applyCurrentState()
    }

    fun setCustomBand(index: Int, level: Int) {
        val bands = customBands.copyOf()
        if (index in bands.indices) bands[index] = level
        customBands = bands
        currentPreset = "Custom"
        applyCurrentState()
    }

    fun setBassBoost(enabled: Boolean) {
        bassBoostEnabled = enabled
        bassBoost?.enabled = enabled
    }

    fun setVirtualizer(enabled: Boolean) {
        virtualizerEnabled = enabled
        virtualizer?.enabled = enabled
    }

    fun release() {
        equalizer?.release(); equalizer = null
        bassBoost?.release(); bassBoost = null
        virtualizer?.release(); virtualizer = null
    }
}
