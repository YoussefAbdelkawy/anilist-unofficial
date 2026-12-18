package io.github.youssefabdelkawy.anilistunofficial

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import io.github.youssefabdelkawy.anilistunofficial.notifications.EpisodeNotifier
import io.github.youssefabdelkawy.anilistunofficial.work.CheckAiringWorker
import javax.inject.Inject

@HiltAndroidApp
class EpisodeAlertsApp :
    Application(),
    Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory

    @Inject lateinit var notifier: EpisodeNotifier

    /** Lets WorkManager create workers with Hilt, so they can get repositories injected. */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        notifier.createChannel()
        CheckAiringWorker.schedule(this)
    }
}
