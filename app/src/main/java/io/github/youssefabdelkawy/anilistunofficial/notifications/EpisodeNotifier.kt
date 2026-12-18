package io.github.youssefabdelkawy.anilistunofficial.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.youssefabdelkawy.anilistunofficial.MainActivity
import io.github.youssefabdelkawy.anilistunofficial.R
import io.github.youssefabdelkawy.anilistunofficial.domain.EpisodeAlert
import io.github.youssefabdelkawy.anilistunofficial.domain.alertText
import javax.inject.Inject
import javax.inject.Singleton

/** Shows the "new episode" notifications. */
@Singleton
class EpisodeNotifier @Inject constructor(@ApplicationContext private val context: Context) {
    /** Creates the "New episodes" channel. Safe to call every time the app starts. */
    fun createChannel() {
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.channel_new_episodes),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = context.getString(R.string.channel_new_episodes_description) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** False on Android 13+ until the user allows notifications. */
    fun canNotify(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

    /**
     * One notification per show (its id is the show's id), so a newer episode replaces the older alert.
     * Tapping it opens the app; "View on AniList" opens the show's page.
     */
    @SuppressLint("MissingPermission") // canNotify() checks it; lint can't see through the helper.
    fun show(alert: EpisodeAlert) {
        if (!canNotify()) return
        val openApp =
            PendingIntent.getActivity(
                context,
                alert.mediaId,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        val openAniList =
            PendingIntent.getActivity(
                context,
                alert.mediaId,
                Intent(Intent.ACTION_VIEW, "https://anilist.co/anime/${alert.mediaId}".toUri()),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        val notification =
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(alert.title)
                .setContentText(alertText(alert))
                .setContentIntent(openApp)
                .addAction(0, context.getString(R.string.view_on_anilist), openAniList)
                .setAutoCancel(true)
                .build()
        NotificationManagerCompat.from(context).notify(alert.mediaId, notification)
    }

    private companion object {
        const val CHANNEL_ID = "new_episodes"
    }
}
