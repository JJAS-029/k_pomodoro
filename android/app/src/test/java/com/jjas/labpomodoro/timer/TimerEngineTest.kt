package com.jjas.labpomodoro.timer

import com.jjas.labpomodoro.data.local.dao.SessionDao
import com.jjas.labpomodoro.data.local.entity.HourTotal
import com.jjas.labpomodoro.data.local.entity.SessionEntity
import com.jjas.labpomodoro.data.repository.SessionRepository
import com.jjas.labpomodoro.domain.model.SessionConfig
import com.jjas.labpomodoro.domain.model.SessionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class TimerEngineTest {

    private class FakeSessionDao : SessionDao {
        val inserted = mutableListOf<SessionEntity>()
        override suspend fun insert(session: SessionEntity): Long {
            inserted += session
            return inserted.size.toLong()
        }
        override fun observeRecent(limit: Int): Flow<List<SessionEntity>> = emptyFlow()
        override fun observeActiveDays(): Flow<List<Long>> = emptyFlow()
        override fun observeProductiveHours(): Flow<List<HourTotal>> = emptyFlow()
        override fun observeTotalWorkSeconds(): Flow<Long> = emptyFlow()
        override suspend fun totalWorkSeconds(): Long = 0
        override suspend fun all(): List<SessionEntity> = inserted.toList()
        override fun observeAll(): Flow<List<SessionEntity>> = emptyFlow()
        override suspend fun insertAll(sessions: List<SessionEntity>) { inserted += sessions }
        override suspend fun deleteAll() = inserted.clear()
        override fun observeWorkSecondsSince(sinceMillis: Long): Flow<Long> = emptyFlow()
        override suspend fun setNote(startedAtMillis: Long, note: String) = Unit
        override fun observeNotes(limit: Int): Flow<List<SessionEntity>> = emptyFlow()
    }

    private class FakeScheduler : DeadlineScheduler {
        var scheduledAt: Long? = null
        override fun schedule(atElapsedRealtime: Long) { scheduledAt = atElapsedRealtime }
        override fun cancel() { scheduledAt = null }
    }

    private val minute = 60_000L
    // 1 h con pomodoros de 25 min: 25 · 5 · 25 · 5 · 10 (recortado)
    private val config = SessionConfig(totalHours = 1, workMinutes = 25, shortBreakMinutes = 5)

    /** Guarda en memoria; se comparte entre dos Fixture para simular que Android cerró el proceso. */
    private class FakeStore : TimerStore {
        var saved: TimerSnapshot? = null
        override suspend fun save(snapshot: TimerSnapshot?) { saved = snapshot }
        override suspend fun load(): TimerSnapshot? = saved
    }

    /**
     * Un proceso de la app. [bootAt] simula un reinicio del teléfono: elapsedRealtime vuelve a
     * contar desde ese momento de la prueba.
     */
    private class Fixture(
        scope: TestScope,
        val store: FakeStore = FakeStore(),
        val dao: FakeSessionDao = FakeSessionDao(),
        bootAt: Long = 0,
        /** Cambio de la hora de pared (el usuario o la red movieron el reloj), sin reiniciar. */
        wallShift: Long = 0,
        /** Número de arranque del teléfono; cambia al reiniciar. */
        boot: Int = if (bootAt == 0L) 1 else 2,
        /** Android no deja arrancar el servicio en primer plano (desde segundo plano). */
        launcherFails: Boolean = false,
    ) {
        val scheduler = FakeScheduler()
        var serviceStarts = 0
        private val start = Instant.parse("2026-10-04T15:00:00Z")
        val time = object : TimeSource {
            override fun elapsedRealtime() = scope.testScheduler.currentTime - bootAt
            override fun now(): Instant = start.plusMillis(scope.testScheduler.currentTime + wallShift)
            override fun bootCount(): Int = boot
        }
        // Scope propio para poder "matar" el proceso sin que su delay siga corriendo
        private val processScope = CoroutineScope(scope.backgroundScope.coroutineContext + Job())
        val engine = TimerEngine(
            time = time,
            sessions = SessionRepository(dao, Clock.fixed(start, ZoneOffset.UTC)),
            scheduler = scheduler,
            serviceLauncher = {
                if (launcherFails) throw IllegalStateException("startForegroundService not allowed")
                serviceStarts++
            },
            store = store,
            scope = processScope,
        )
        val active get() = engine.state.value as TimerState.Active

        fun kill() = processScope.cancel()
    }

    @Test
    fun `al iniciar arranca el primer pomodoro, el servicio y la alarma`() = runTest {
        val f = Fixture(this)
        f.engine.start(config)

        assertEquals(0, f.active.index)
        assertEquals(SessionType.WORK, f.active.current.type)
        assertEquals(25 * minute, f.active.remainingMillis(f.time.elapsedRealtime()))
        assertEquals(1, f.serviceStarts)
        assertEquals(25 * minute, f.scheduler.scheduledAt)
    }

    @Test
    fun `al acabar el tiempo guarda la sesion completada y pasa al descanso`() = runTest {
        val f = Fixture(this)
        f.engine.start(config)

        advanceTimeBy(25 * minute + 1)
        runCurrent()

        assertEquals(1, f.active.index)
        assertEquals(SessionType.SHORT_BREAK, f.active.current.type)
        val saved = f.dao.inserted.single()
        assertTrue(saved.completed)
        assertEquals(SessionType.WORK, saved.type)
        assertEquals(25 * 60, saved.actualSeconds)
        assertEquals(1, f.active.completedWorkSessions)
    }

    @Test
    fun `la pausa congela el tiempo y continuar lo retoma`() = runTest {
        val f = Fixture(this)
        f.engine.start(config)
        advanceTimeBy(10 * minute)

        f.engine.pause()
        assertEquals(null, f.scheduler.scheduledAt)
        advanceTimeBy(60 * minute)
        runCurrent()
        assertEquals(0, f.active.index) // La sesión no terminó durante la pausa
        assertEquals(15 * minute, f.active.remainingMillis(f.time.elapsedRealtime()))

        f.engine.resume()
        assertEquals(f.time.elapsedRealtime() + 15 * minute, f.scheduler.scheduledAt)
        advanceTimeBy(15 * minute + 1)
        runCurrent()
        assertEquals(1, f.active.index)
    }

    @Test
    fun `saltar guarda la sesion como no completada con el tiempo real corrido`() = runTest {
        val f = Fixture(this)
        f.engine.start(config)
        advanceTimeBy(10 * minute)

        f.engine.skip()

        val saved = f.dao.inserted.single()
        assertFalse(saved.completed)
        assertEquals(10 * 60, saved.actualSeconds)
        assertEquals(0, f.active.completedWorkSessions)
        assertEquals(1, f.active.index)
    }

    @Test
    fun `una alarma adelantada no termina la sesion`() = runTest {
        val f = Fixture(this)
        f.engine.start(config)
        advanceTimeBy(5 * minute)

        f.engine.onDeadline()

        assertEquals(0, f.active.index)
        assertTrue(f.dao.inserted.isEmpty())
    }

    @Test
    fun `al terminar el plan queda el resumen y se cancela la alarma`() = runTest {
        val f = Fixture(this)
        f.engine.start(config)

        advanceTimeBy(70 * minute + 1)
        runCurrent()

        val finished = f.engine.state.value as TimerState.Finished
        assertEquals(3, finished.completedWorkSessions)
        assertEquals(60 * 60L, finished.completedWorkSeconds)
        assertEquals(5, f.dao.inserted.size)
        assertEquals(null, f.scheduler.scheduledAt)

        f.engine.dismissFinished()
        assertEquals(TimerState.Idle, f.engine.state.value)
    }

    @Test
    fun `detener vuelve a idle sin guardar nada`() = runTest {
        val f = Fixture(this)
        f.engine.start(config)
        advanceTimeBy(3 * minute)

        f.engine.reset()

        assertEquals(TimerState.Idle, f.engine.state.value)
        assertTrue(f.dao.inserted.isEmpty())
        assertEquals(null, f.scheduler.scheduledAt)
    }

    @Test
    fun `si Android cierra la app el plan sigue donde iba`() = runTest {
        val first = Fixture(this)
        first.engine.start(config)
        advanceTimeBy(10 * minute)
        first.kill()

        advanceTimeBy(5 * minute)
        val second = Fixture(this, first.store, first.dao)
        second.engine.ensureRestored()

        assertEquals(0, second.active.index)
        assertEquals(10 * minute, second.active.remainingMillis(second.time.elapsedRealtime()))
        assertEquals(second.active.endsAtElapsed, second.scheduler.scheduledAt)
        assertEquals(1, second.serviceStarts)
        assertTrue(second.dao.inserted.isEmpty())
    }

    @Test
    fun `lo que termino con la app cerrada se registra a su hora`() = runTest {
        val first = Fixture(this)
        first.engine.start(config)
        first.kill()

        // 25 de trabajo + 5 de descanso ya pasaron; van 2 min del segundo pomodoro
        advanceTimeBy(32 * minute)
        val second = Fixture(this, first.store, first.dao)
        val events = mutableListOf<TimerEvent>()
        backgroundScope.launch { second.engine.events.collect { events += it } }
        runCurrent()
        second.engine.ensureRestored()
        runCurrent()

        assertEquals(2, second.active.index)
        assertEquals(23 * minute, second.active.remainingMillis(second.time.elapsedRealtime()))
        assertEquals(1, second.active.completedWorkSessions)
        val (work, rest) = second.dao.inserted
        assertTrue(work.completed && rest.completed)
        assertEquals(25 * minute, work.endedAtMillis - work.startedAtMillis)
        assertEquals(work.endedAtMillis, rest.startedAtMillis)
        // Sin sonido para lo que ya pasó
        assertTrue(events.filterIsInstance<TimerEvent.SessionEnded>().all { it.late })
    }

    @Test
    fun `tras reiniciar el telefono se traduce el tiempo con la hora de pared`() = runTest {
        val first = Fixture(this)
        advanceTimeBy(3 * 60 * minute) // El teléfono llevaba 3 h encendido
        first.engine.start(config)
        advanceTimeBy(10 * minute)
        first.kill()

        advanceTimeBy(2 * minute)
        // Reinicio: elapsedRealtime vuelve a empezar desde aquí
        val second = Fixture(this, first.store, first.dao, bootAt = testScheduler.currentTime)
        second.engine.ensureRestored()

        assertEquals(0, second.active.index)
        assertEquals(13 * minute, second.active.remainingMillis(second.time.elapsedRealtime()))
    }

    @Test
    fun `si la alarma despierta a la app cerrada justo al terminar, avisa con sonido`() = runTest {
        val first = Fixture(this)
        first.engine.start(config)
        first.kill()

        // Android cerró la app; la alarma llega al terminar el pomodoro y crea un proceso nuevo
        advanceTimeBy(25 * minute + 200)
        val second = Fixture(this, first.store, first.dao)
        val events = mutableListOf<TimerEvent>()
        backgroundScope.launch { second.engine.events.collect { events += it } }
        runCurrent()
        second.engine.onDeadline()
        runCurrent()

        assertEquals(1, second.active.index)
        val ended = events.filterIsInstance<TimerEvent.SessionEnded>().single()
        assertFalse(ended.late)
        assertEquals(second.active.endsAtElapsed, second.scheduler.scheduledAt)
    }

    @Test
    fun `adelantar la hora sin reiniciar no mueve el fin de la sesion`() = runTest {
        val first = Fixture(this)
        first.engine.start(config)
        advanceTimeBy(10 * minute)
        first.kill()

        advanceTimeBy(minute)
        // La hora del teléfono se adelantó una hora (a mano o por la red); el teléfono no se reinició
        val second = Fixture(this, first.store, first.dao, wallShift = 60 * minute)
        second.engine.ensureRestored()

        assertEquals(0, second.active.index)
        assertEquals(14 * minute, second.active.remainingMillis(second.time.elapsedRealtime()))
        assertTrue(second.dao.inserted.isEmpty())
    }

    @Test
    fun `atrasar la hora sin reiniciar no descarta el plan`() = runTest {
        val first = Fixture(this)
        first.engine.start(config)
        advanceTimeBy(10 * minute)
        first.kill()

        advanceTimeBy(minute)
        val second = Fixture(this, first.store, first.dao, wallShift = -60 * minute)
        second.engine.ensureRestored()

        assertEquals(0, second.active.index)
        assertEquals(14 * minute, second.active.remainingMillis(second.time.elapsedRealtime()))
    }

    @Test
    fun `si Android no deja arrancar el servicio el plan empieza igual`() = runTest {
        val f = Fixture(this, launcherFails = true)
        val events = mutableListOf<TimerEvent>()
        backgroundScope.launch { f.engine.events.collect { events += it } }
        runCurrent()

        val started = f.engine.start(config)
        runCurrent()

        assertFalse(started)
        assertEquals(0, f.active.index)
        assertEquals(f.active.endsAtElapsed, f.scheduler.scheduledAt)
        assertTrue(TimerEvent.PlanStarted in events)
    }

    @Test
    fun `tras reiniciar con la hora atrasada el plan se recupera`() = runTest {
        val first = Fixture(this)
        advanceTimeBy(3 * 60 * minute)
        first.engine.start(config)
        advanceTimeBy(10 * minute)
        first.kill()

        advanceTimeBy(minute)
        // Reinicio y la hora llega 2 min atrasada (antes de sincronizarse con la red)
        val second = Fixture(this, first.store, first.dao, bootAt = testScheduler.currentTime, wallShift = -2 * minute)
        second.engine.ensureRestored()

        assertEquals(0, second.active.index)
        assertTrue(second.dao.inserted.isEmpty())
    }

    @Test
    fun `atrasar la hora durante la sesion no deja el fin antes del inicio`() = runTest {
        val f = Fixture(this)
        f.engine.start(config)
        advanceTimeBy(25 * minute)
        runCurrent()
        assertEquals(1, f.active.index)

        // Mismo proceso; la sesión de 5 min termina con la hora atrasada una hora
        val later = Fixture(this, f.store, f.dao, wallShift = -60 * minute)
        f.kill()
        advanceTimeBy(5 * minute)
        later.engine.onDeadline()

        val rest = f.dao.inserted.last()
        assertTrue(rest.endedAtMillis >= rest.startedAtMillis)
        assertEquals(5 * minute, rest.endedAtMillis - rest.startedAtMillis)
    }

    @Test
    fun `si la sala ya va en la sesion siguiente, la de aqui se registra`() = runTest {
        val f = Fixture(this)
        f.engine.follow(config, planSeed = 9, elapsedMillis = 0, paused = false)
        advanceTimeBy(20 * minute)
        // Relojes desfasados: la sala ya pasó al descanso y aquí faltaban 5 min
        f.engine.follow(config, planSeed = 9, elapsedMillis = 26 * minute, paused = false)

        assertEquals(1, f.active.index)
        assertEquals(1, f.dao.inserted.size)
        assertTrue(f.dao.inserted.single().completed)
        assertEquals(1, f.active.completedWorkSessions)
    }

    @Test
    fun `un plan largo que termino con la app cerrada se recupera sin trabarse`() = runTest {
        val first = Fixture(this)
        // 4 h con pomodoros de 5 min: decenas de sesiones
        first.engine.start(SessionConfig(totalHours = 4, workMinutes = 5, shortBreakMinutes = 5))
        val total = first.active.plan.size
        first.kill()

        advanceTimeBy(first.active.plan.sumOf { it.durationSeconds } * 1000L + minute)
        val second = Fixture(this, first.store, first.dao)
        second.engine.ensureRestored()

        assertTrue(total > 16)
        assertEquals(total, second.dao.inserted.size)
        assertTrue(second.engine.state.value is TimerState.Finished)
    }

    @Test
    fun `un plan en pausa se recupera en pausa`() = runTest {
        val first = Fixture(this)
        first.engine.start(config)
        advanceTimeBy(10 * minute)
        first.engine.pause()
        first.kill()

        advanceTimeBy(60 * minute)
        val second = Fixture(this, first.store, first.dao)
        second.engine.ensureRestored()

        assertTrue(second.active.isPaused)
        assertEquals(15 * minute, second.active.remainingMillis(second.time.elapsedRealtime()))
        assertEquals(null, second.scheduler.scheduledAt)
    }

    @Test
    fun `un plan de hace mas de un dia se descarta`() = runTest {
        val first = Fixture(this)
        first.engine.start(config)
        first.engine.pause()
        first.kill()

        advanceTimeBy(25 * 60 * minute)
        val second = Fixture(this, first.store, first.dao)
        second.engine.ensureRestored()

        assertEquals(TimerState.Idle, second.engine.state.value)
        assertEquals(null, second.store.saved)
    }

    @Test
    fun `detener o terminar borra el plan guardado`() = runTest {
        val f = Fixture(this)
        f.engine.start(config)
        assertTrue(f.store.saved != null)

        f.engine.reset()
        assertEquals(null, f.store.saved)
    }

    @Test
    fun `alargar suma minutos a la sesion actual y a la alarma`() = runTest {
        val f = Fixture(this)
        f.engine.start(config)
        advanceTimeBy(10 * minute)

        f.engine.extendCurrent(5)

        assertEquals(20 * minute, f.active.remainingMillis(f.time.elapsedRealtime()))
        assertEquals(30 * 60, f.active.current.durationSeconds)
        assertEquals(f.active.endsAtElapsed, f.scheduler.scheduledAt)
        // Al terminar se guarda con su duración nueva
        advanceTimeBy(20 * minute + 1)
        runCurrent()
        assertEquals(30 * 60, f.dao.inserted.single().actualSeconds)
    }

    @Test
    fun `alargar en pausa suma al tiempo congelado`() = runTest {
        val f = Fixture(this)
        f.engine.start(config)
        advanceTimeBy(10 * minute)
        f.engine.pause()

        f.engine.extendCurrent(5)

        assertEquals(20 * minute, f.active.remainingMillis(f.time.elapsedRealtime()))
        assertEquals(null, f.scheduler.scheduledAt)
    }

    @Test
    fun `agregar un pomodoro lo pone al final con su descanso`() = runTest {
        val f = Fixture(this)
        f.engine.start(config)
        val before = f.active.plan.size

        f.engine.addPomodoro()

        val plan = f.active.plan
        assertEquals(before + 2, plan.size)
        assertEquals(SessionType.SHORT_BREAK, plan[plan.size - 2].type)
        assertEquals(SessionType.WORK, plan.last().type)
    }

    @Test
    fun `quitar el ultimo pomodoro no toca la sesion actual`() = runTest {
        val f = Fixture(this)
        f.engine.start(config)
        // 25 · 5 · 25 · 5 · 10: se quita el pomodoro de 10 y el descanso de antes
        f.engine.removeLastPomodoro()
        assertEquals(3, f.active.plan.size)
        assertEquals(SessionType.WORK, f.active.plan.last().type)

        f.engine.removeLastPomodoro()
        f.engine.removeLastPomodoro() // Solo queda la actual: ya no se quita
        assertEquals(1, f.active.plan.size)
        assertEquals(0, f.active.index)
    }

    @Test
    fun `terminar despues de esta sesion corta el plan`() = runTest {
        val f = Fixture(this)
        f.engine.start(config)

        f.engine.finishAfterCurrent()
        assertEquals(1, f.active.plan.size)

        advanceTimeBy(25 * minute + 1)
        runCurrent()
        assertTrue(f.engine.state.value is TimerState.Finished)
    }

    @Test
    fun `los ajustes se guardan para recuperar el plan`() = runTest {
        val f = Fixture(this)
        f.engine.start(config)
        f.engine.addPomodoro()

        assertEquals(f.active.plan, f.store.saved?.state?.plan)
    }

    @Test
    fun `al entrar tarde a una sala se coloca en la sesion que va sin registrar lo de antes`() = runTest {
        val f = Fixture(this)
        // 25 de trabajo + 2 del descanso corto
        f.engine.follow(config, planSeed = 42, elapsedMillis = 27 * minute, paused = false)

        assertEquals(1, f.active.index)
        assertEquals(SessionType.SHORT_BREAK, f.active.current.type)
        assertEquals(3 * minute, f.active.remainingMillis(f.time.elapsedRealtime()))
        assertEquals(setOf(0), f.active.skippedIndices)
        assertEquals(42L, f.active.planSeed)
        assertEquals(1, f.serviceStarts)
        assertTrue(f.dao.inserted.isEmpty())
    }

    @Test
    fun `la pausa de la sala congela y al continuar retoma donde iba`() = runTest {
        val f = Fixture(this)
        f.engine.follow(config, planSeed = 7, elapsedMillis = 10 * minute, paused = false)
        f.engine.follow(config, planSeed = 7, elapsedMillis = 10 * minute, paused = true)
        assertTrue(f.active.isPaused)
        assertEquals(15 * minute, f.active.remainingMillis(f.time.elapsedRealtime()))

        advanceTimeBy(30 * minute)
        f.engine.follow(config, planSeed = 7, elapsedMillis = 10 * minute, paused = false)
        assertEquals(false, f.active.isPaused)
        assertEquals(15 * minute, f.active.remainingMillis(f.time.elapsedRealtime()))
        // Una sola vez se arrancó el plan
        assertEquals(1, f.serviceStarts)
    }

    @Test
    fun `en una sala pausar lo decide la sala y no se salta`() = runTest {
        val f = Fixture(this)
        var pauses = 0
        f.engine.follow(config, planSeed = 1, elapsedMillis = 0, paused = false)
        f.engine.roomLink = object : RoomLink {
            override suspend fun onStart() = true
            override suspend fun onPause(): Boolean {
                pauses++
                return true
            }
            override suspend fun onResume() = true
            override suspend fun onStop() = Unit
        }

        f.engine.pause()
        f.engine.skip()

        assertEquals(1, pauses)
        assertEquals(false, f.active.isPaused)
        assertEquals(0, f.active.index)
    }
}
