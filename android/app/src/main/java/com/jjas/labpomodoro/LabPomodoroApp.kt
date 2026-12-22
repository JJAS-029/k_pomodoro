package com.jjas.labpomodoro

import dagger.Lazy
import com.jjas.labpomodoro.core.runWhenIdle
import android.app.Application
import com.jjas.labpomodoro.core.di.ApplicationScope
import com.jjas.labpomodoro.data.billing.BillingRepository
import com.jjas.labpomodoro.data.remote.AnalyticsConsent
import com.jjas.labpomodoro.data.repository.UserProfileRepository
import com.jjas.labpomodoro.data.room.StudyRoomRepository
import com.jjas.labpomodoro.wear.WearSync
import com.jjas.labpomodoro.service.AutoBackup
import com.jjas.labpomodoro.service.FocusSoundController
import com.jjas.labpomodoro.service.LeagueSync
import com.jjas.labpomodoro.service.PlaceTracker
import com.jjas.labpomodoro.service.TagTracker
import com.jjas.labpomodoro.service.ShortcutPublisher
import com.jjas.labpomodoro.service.FocusDnd
import com.jjas.labpomodoro.service.ChallengeSync
import com.jjas.labpomodoro.service.RewardSync
import com.jjas.labpomodoro.service.StreakReminderScheduler
import com.jjas.labpomodoro.service.TimerEffects
import com.jjas.labpomodoro.timer.TimerEngine
import com.jjas.labpomodoro.widget.TimerWidgetSync
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class LabPomodoroApp : Application() {

    @Inject lateinit var timerEffects: TimerEffects

    @Inject lateinit var rewardSync: RewardSync

    @Inject lateinit var focusSound: FocusSoundController

    @Inject lateinit var billing: Lazy<BillingRepository>

    @Inject lateinit var placeTracker: PlaceTracker

    @Inject lateinit var tagTracker: TagTracker

    @Inject lateinit var shortcuts: Lazy<ShortcutPublisher>

    @Inject lateinit var focusDnd: FocusDnd

    @Inject lateinit var challengeSync: ChallengeSync

    @Inject lateinit var autoBackup: Lazy<AutoBackup>

    @Inject lateinit var streakReminder: Lazy<StreakReminderScheduler>

    @Inject lateinit var leagueSync: Lazy<LeagueSync>

    @Inject lateinit var widgetSync: TimerWidgetSync

    @Inject lateinit var engine: TimerEngine

    @Inject lateinit var studyRooms: Lazy<StudyRoomRepository>

    @Inject lateinit var wearSync: Lazy<WearSync>

    @Inject lateinit var analyticsConsent: AnalyticsConsent

    @Inject lateinit var userProfile: Lazy<UserProfileRepository>

    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        // Antes del primer evento: sin esto Analytics se queda con el "denegado" del manifiesto
        analyticsConsent.refresh()
        timerEffects.start()
        rewardSync.start()
        focusSound.start()
        placeTracker.start()
        tagTracker.start()
        focusDnd.start()
        challengeSync.start()
        widgetSync.start()
        // Si Android cerró la app con un plan en curso, se retoma donde iba
        scope.launch { engine.ensureRestored() }
        // Lo que no participa en la primera pantalla (Billing, Firebase, atajos, recordatorio,
        // reloj) se crea y arranca después de dibujarla: así no retrasa el arranque en frío
        runWhenIdle {
            billing.get().start()
            shortcuts.get().start()
            autoBackup.get().start()
            streakReminder.get().start()
            leagueSync.get().start()
            studyRooms.get().start()
            wearSync.get().start()
            scope.launch { runCatching { userProfile.get().forgetLegacyProfile() } }
        }
    }
}
