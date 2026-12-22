package com.jjas.labpomodoro.service

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.jjas.labpomodoro.R
import com.jjas.labpomodoro.core.di.ApplicationScope
import com.jjas.labpomodoro.data.remote.AnalyticsTracker
import com.jjas.labpomodoro.data.repository.SettingsRepository
import com.jjas.labpomodoro.domain.model.SessionType
import com.jjas.labpomodoro.timer.TimerEngine
import com.jjas.labpomodoro.timer.TimerEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reacciona a los eventos del motor: sonido, vibración y analytics. Se arranca en
 * `LabPomodoroApp.onCreate` para no perder el evento de inicio aunque el servicio aún no exista.
 */
@Singleton
class TimerEffects @Inject constructor(
    @ApplicationContext private val context: Context,
    private val engine: TimerEngine,
    private val settings: SettingsRepository,
    private val analytics: AnalyticsTracker,
    @ApplicationScope private val scope: CoroutineScope,
) {
    private val soundPool = SoundPool.Builder()
        .setMaxStreams(1)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()
        .apply { setOnLoadCompleteListener { _, id, status -> loaded.getOrPut(id) { CompletableDeferred() }.complete(status == 0) } }

    /** Cada sonido avisa cuando terminó de cargar: SoundPool no suena lo que aún está cargando. */
    private val loaded = ConcurrentHashMap<Int, CompletableDeferred<Boolean>>()

    // Los mismos sonidos del prototipo: in.mp3, des.mp3 y larg.mp3
    private val startSound = soundPool.load(context, R.raw.sound_start, 1)
    private val shortBreakSound = soundPool.load(context, R.raw.sound_short_break, 1)
    private val longBreakSound = soundPool.load(context, R.raw.sound_long_break, 1)

    // Sonidos de laboratorio (Pro): se sintetizan una vez, se guardan en la caché y se cargan aparte
    private val labSounds by lazy {
        fun load(name: String, samples: () -> ShortArray): Int {
            val file = File(context.cacheDir, "lab_${name}_v$LAB_SOUNDS_VERSION.wav")
            if (!file.exists()) file.writeBytes(LabSoundSynth.wav(samples()))
            return soundPool.load(file.path, 1)
        }
        LabSoundIds(
            start = load("clink", LabSoundSynth::clink),
            shortBreak = load("bubbles", LabSoundSynth::bubbles),
            longBreak = load("chime", LabSoundSynth::chime),
        )
    }

    private class LabSoundIds(val start: Int, val shortBreak: Int, val longBreak: Int)

    private val vibrator: Vibrator by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }
    }

    fun start() {
        // Suscrito en el acto (sin esperar al hilo): si la alarma despertó a la app cerrada, el
        // motor emite el fin de sesión enseguida y no debe perderse
        scope.launch(start = CoroutineStart.UNDISPATCHED) { engine.events.collect(::handle) }
        // El SoundPool carga en segundo plano: se cargan en cuanto se activan, para que el primero suene
        scope.launch { settings.settings.collect { if (it.isPro && it.labSounds) labSounds } }
    }

    private suspend fun handle(event: TimerEvent) {
        val prefs = settings.settings.first()
        val lab = if (prefs.isPro && prefs.labSounds) labSounds else null
        val startSound = lab?.start ?: startSound
        val shortBreakSound = lab?.shortBreak ?: shortBreakSound
        val longBreakSound = lab?.longBreak ?: longBreakSound
        when (event) {
            TimerEvent.PlanStarted -> if (prefs.soundEnabled) play(startSound)

            is TimerEvent.SessionEnded -> {
                // Terminó con la app cerrada: se registra sin sonar a destiempo
                if (event.late) return
                if (event.completed) {
                    // El sonido anuncia lo que sigue; al acabar el plan suena el de descanso largo
                    if (prefs.soundEnabled) {
                        play(
                            when (event.next?.type) {
                                SessionType.WORK -> startSound
                                SessionType.SHORT_BREAK -> shortBreakSound
                                SessionType.LONG_BREAK, null -> longBreakSound
                            }
                        )
                    }
                    if (prefs.vibrationEnabled) vibrate()
                    analytics.logSessionCompleted(
                        type = event.session.type.name.lowercase(),
                        hourOfDay = event.startedAt.atZone(ZoneId.systemDefault()).hour,
                        durationMin = event.session.durationSeconds / 60,
                    )
                } else if (prefs.soundEnabled && event.next?.type == SessionType.WORK) {
                    play(startSound)
                }
            }
        }
    }

    private suspend fun play(soundId: Int) {
        // Al arrancar en frío (la alarma despertó a la app) el sonido puede estar cargando aún
        withTimeoutOrNull(LOAD_TIMEOUT_MILLIS) { loaded.getOrPut(soundId) { CompletableDeferred() }.await() }
        soundPool.play(soundId, 1f, 1f, 1, 0, 1f)
    }

    private fun vibrate() {
        if (!vibrator.hasVibrator()) return
        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 500, 200, 500, 200, 500), -1))
    }
}

/** Súbelo si cambian los sonidos sintetizados: los de la caché se vuelven a generar. */
private const val LAB_SOUNDS_VERSION = 2

/** Lo más que se espera a que cargue un sonido antes de intentar sonarlo. */
private const val LOAD_TIMEOUT_MILLIS = 2_000L
