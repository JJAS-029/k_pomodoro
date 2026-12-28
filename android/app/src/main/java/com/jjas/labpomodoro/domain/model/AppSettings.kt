package com.jjas.labpomodoro.domain.model

import java.time.LocalDate

/** Qué hacer cuando las horas pedidas no son múltiplo exacto de la duración del pomodoro. */
enum class PlanRounding {
    /** Recorta el último pomodoro para no pasarse nunca de las horas pedidas (por defecto). */
    TRIM_LAST,

    /** Completa siempre pomodoros enteros, aunque se pase un poco del tiempo pedido. */
    WHOLE_POMODOROS,
}

/**
 * Configuración del plan de sesiones. Los valores por defecto y los rangos son los del prototipo web;
 * [normalized] los fuerza a esos rangos para que un valor corrupto en disco no rompa el timer.
 */
data class SessionConfig(
    val totalHours: Int = 2,
    val workMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val pomodorosUntilLong: Int = 4,
    val rounding: PlanRounding = PlanRounding.TRIM_LAST,
) {
    fun normalized() = copy(
        totalHours = totalHours.coerceIn(TOTAL_HOURS),
        workMinutes = workMinutes.coerceIn(WORK_MINUTES),
        shortBreakMinutes = shortBreakMinutes.coerceIn(SHORT_BREAK_MINUTES),
        longBreakMinutes = longBreakMinutes.coerceIn(LONG_BREAK_MINUTES),
        pomodorosUntilLong = pomodorosUntilLong.coerceIn(POMODOROS_UNTIL_LONG),
    )

    companion object {
        val TOTAL_HOURS = 1..24
        val WORK_MINUTES = 5..120
        val SHORT_BREAK_MINUTES = 1..60
        val LONG_BREAK_MINUTES = 5..120
        val POMODOROS_UNTIL_LONG = 2..10
    }
}

data class AppSettings(
    val session: SessionConfig = SessionConfig(),
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    /** Mantiene la pantalla encendida mientras corre el timer. */
    val keepScreenOn: Boolean = false,
    /** Cuenta regresiva: a qué y para cuándo (epochDay); null = sin cuenta regresiva. */
    val countdownName: String = "",
    val countdownDay: Long? = null,
    /** Preguntar "¿Qué lograste?" al completar un pomodoro (Pro). */
    val achievementNotes: Boolean = true,
    /** Avisos con sonidos de laboratorio: vidrio, burbujas y copas (Pro). */
    val labSounds: Boolean = false,
    /** No molestar automático durante el trabajo (Pro). */
    val focusDnd: Boolean = false,
    /** Pro: tras [ambientDelayMinutes] sin tocar la pantalla, solo queda el reloj atenuado. */
    val ambientMode: Boolean = false,
    val ambientDelayMinutes: Int = 3,
    /** Pro: colores de Material You tomados del fondo de pantalla (Android 12+). */
    val dynamicColor: Boolean = false,
    /** Tema oscuro en negro profundo también en tarjetas, hojas y diálogos (AMOLED). */
    val pureBlack: Boolean = false,
    /** Quieto lo que se mueve solo (líquido, confeti, nieve...). También se activa con las animaciones de Android quitadas. */
    val reduceMotion: Boolean = false,
    /** Última vista de la tabla periódica ("GRID", "ZOOM", "LIST"); null = la que convenga a la pantalla. */
    val labView: String? = null,
    /** Elemento que dio cada reto semanal cumplido (clave del reto → número atómico). */
    val challengePrizes: Map<String, Int> = emptyMap(),
    /** Pro comprado en Google Play (suscripción vigente o pago único). Lo actualiza la tienda. */
    val proPurchased: Boolean = false,
    /** Interruptor de pruebas: solo tiene efecto en compilaciones debug. */
    val proTesting: Boolean = false,
    /** Pro activado con el código para los revisores de Google Play. */
    val proReview: Boolean = false,
    /** La guía de uso se muestra sola la primera vez. */
    val guideSeen: Boolean = false,
    /** Ya se pidió una vez permitir las alarmas exactas (Android 14+ las niega al instalar). */
    val exactAlarmAsked: Boolean = false,
    /** Paleta de laboratorio para los colores de los recipientes (Pro). */
    val labPalette: LabPalette = LabPalette.CLASSIC,
    /** Meta diaria de pomodoros; 0 = sin meta. */
    val dailyGoal: Int = 0,
    /** Meta semanal de pomodoros (de lunes a domingo); 0 = sin meta. */
    val weeklyGoal: Int = 0,
    /** Día (epochDay) en que ya se celebró la meta, para no repetir el aviso. */
    val goalCelebratedDay: Long = -1,
    /** Plantillas de plan; null = aún no se tocan (se muestran las sugeridas). */
    val planTemplates: List<PlanTemplate>? = null,
    /** Temas de temporada (Día de Muertos, invierno): paleta y algo que cae al fondo. */
    val seasonalThemes: Boolean = true,
    /** Tinte del cristal (Pro). */
    val glassTint: GlassTint = GlassTint.CLEAR,
    /** Fondo de laboratorio (Pro). */
    val labBackground: LabBackground = LabBackground.NONE,
    /** Color de la llama del mechero (Pro). */
    val flameColor: FlameColor = FlameColor.BLUE,
    /** Cristalería comprada en la tienda: nombres de recipientes ([VesselShape]) y de mecheros. */
    val ownedGlassware: Set<String> = emptySet(),
    /** Mechero elegido; solo cuenta si se compró (el Bunsen viene de serie). */
    val burner: BurnerStyle = BurnerStyle.BUNSEN,
    /** Código de la sala de estudio con amigos en la que se está ("" = ninguna). */
    val studyRoom: String = "",
    /** Apodo con el que te ven en las salas. */
    val roomNickname: String = "",
    /**
     * Elemento que tiñe los recipientes de trabajo. 0 = automático: uno distinto de tu
     * colección en cada sesión.
     */
    val vesselElement: Int = 0,
    /** Sonido de fondo para concentrarse (Pro). */
    val focusSound: FocusSound = FocusSound.OFF,
    /** Volumen del sonido de fondo, 0..1. */
    val focusVolume: Float = 0.5f,
    /** Pro, opcional: guardar dónde se hace cada plan (ubicación aproximada, solo en el teléfono). */
    val placesEnabled: Boolean = false,
    /** Con sesión iniciada: subir el respaldo a la nube al terminar cada plan. */
    val autoBackup: Boolean = true,
    /** Etiqueta elegida para el próximo plan (null = sin etiqueta). */
    val selectedTagId: Long? = null,
    /** Ya se mostró la celebración por completar la tabla periódica. */
    val tableCelebrated: Boolean = false,
    /** Nivel de maestría de la tabla completa ya celebrado (ordinal de [Mastery]). */
    val masteryCelebrated: Int = 0,
    /** Medallas ya celebradas (nombres de [Medal]). */
    val medalsSeen: Set<String> = emptySet(),
    /** Recordatorio diario si ese día no hubo pomodoros. */
    val reminderEnabled: Boolean = false,
    /** Hora del recordatorio (0..23). */
    val reminderHour: Int = 20,
    /** Matraz o átomo en el temporizador (el átomo, si se compró Bohr o con Pro). */
    val timerDisplay: TimerDisplay = TimerDisplay.FLASK,
    /** Modelo del átomo; la nube solo cuenta con Pro. */
    val atomStyle: AtomStyle = AtomStyle.BOHR,
    /** Qué elemento muestra el átomo. */
    val atomSource: AtomSource = AtomSource.NEXT,
    /** Elemento elegido para [AtomSource.FIXED]; 0 = ninguno. */
    val atomElement: Int = 0,
) {
    /** El modo ambiente solo aplica si el usuario es Pro. */
    val isPro: Boolean get() = proPurchased || proTesting || proReview

    val ambientActive: Boolean get() = isPro && ambientMode

    val dynamicColorActive: Boolean get() = isPro && dynamicColor

    /** La paleta elegida solo cuenta con Pro; si no, la clásica. */
    val activePalette: LabPalette get() = if (isPro) labPalette else LabPalette.CLASSIC

    /** Temporada activa en [date], si los temas de temporada están encendidos. */
    fun seasonOn(date: LocalDate): Season? = if (seasonalThemes) Season.on(date) else null

    /** Paleta de los líquidos en [date]: la elegida (Pro) o, si es la clásica, la de temporada. */
    fun paletteOn(date: LocalDate): LabPalette =
        activePalette.takeIf { it != LabPalette.CLASSIC } ?: seasonOn(date)?.palette ?: LabPalette.CLASSIC

    /** Tinte y llama solo cuentan con Pro. */
    val activeGlassTint: GlassTint get() = if (isPro) glassTint else GlassTint.CLEAR
    val activeFlame: FlameColor get() = if (isPro) flameColor else FlameColor.BLUE
    val activeBackground: LabBackground get() = if (isPro) labBackground else LabBackground.NONE
    /** Se compró el modelo de Bohr. */
    val bohrOwned: Boolean get() = MatterClock.BOHR_KEY in ownedGlassware

    /** El reloj de materia se puede usar: con Bohr comprado o con Pro (la nube). */
    val atomUnlocked: Boolean get() = bohrOwned || isPro

    val activeTimerDisplay: TimerDisplay get() = if (timerDisplay == TimerDisplay.ATOM && atomUnlocked) TimerDisplay.ATOM else TimerDisplay.FLASK

    /** La nube si se eligió y hay Pro; si no, Bohr. Con Pro y sin Bohr, la nube. */
    val activeAtomStyle: AtomStyle get() = when {
        isPro && (atomStyle == AtomStyle.CLOUD || !bohrOwned) -> AtomStyle.CLOUD
        else -> AtomStyle.BOHR
    }

    val activeBurner: BurnerStyle get() = if (burner == BurnerStyle.BUNSEN || burner.name in ownedGlassware) burner else BurnerStyle.BUNSEN

    companion object {
        val AMBIENT_DELAYS = listOf(3, 5)

        /** Horas para el recordatorio de racha. */
        val REMINDER_HOURS = listOf(18, 20, 22)
    }
}
