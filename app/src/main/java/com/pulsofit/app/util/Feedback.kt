package com.pulsofit.app.util

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Vibración y sonido del temporizador (Vibrator / ToneGenerator). Todo local, sin permisos extra. */
class Feedback(context: Context) {
    private val vibrador: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    private var tono: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 80)
    } catch (_: Exception) {
        null
    }

    fun vibrar(ms: Long, activo: Boolean) {
        if (!activo) return
        val v = vibrador ?: return
        if (!v.hasVibrator()) return
        v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    /** Pitido corto (cuenta atrás). */
    fun pitido(activo: Boolean) {
        if (activo) tono?.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
    }

    /** Pitido largo (fin de serie / descanso). */
    fun pitidoLargo(activo: Boolean) {
        if (activo) tono?.startTone(ToneGenerator.TONE_PROP_ACK, 400)
    }

    fun liberar() {
        tono?.release()
        tono = null
    }
}
