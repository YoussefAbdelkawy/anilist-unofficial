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
import io.github.youssefabdelkawy.anilistunofficial.domain.BehindAlert
import io.github.youssefabdelkawy.anilistunofficial.domain.EpisodeAlert
import io.github.youssefabdelkawy.anilistunofficial.domain.alertText
import io.github.youssefabdelkawy.anilistunofficial.domain.behindText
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
    fun show(alert: EpisodeAlert) = post(alert.mediaId, alert.title, alertText(alert), tag = null)

    /** A "you're behind" reminder. It has its own tag, so it doesn't replace the show's episode alert. */
    fun showBehind(alert: BehindAlert) = post(alert.mediaId, alert.title, behindText(alert), tag = TAG_BEHIND)

    @SuppressLint("MissingPermission") // canNotify() checks it; lint can't see through the helper.
    private fun post(mediaId: Int, title: String, text: String, tag: String?) {
        if (!canNotify()) return
        val openApp =
            PendingIntent.getActivity(
                context,
                mediaId,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        val openAniList =
            PendingIntent.getActivity(
                context,
                mediaId,
                Intent(Intent.ACTION_VIEW, "https://anilist.co/anime/$mediaId".toUri()),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        val notification =
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(context, R.color.brand))
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(openApp)
                .addAction(0, context.getString(R.string.view_on_anilist), openAniList)
                .setAutoCancel(true)
                .build()
        NotificationManagerCompat.from(context).notify(tag, mediaId, notification)
    }

    private companion object {
        const val CHANNEL_ID = "new_episodes"
        const val TAG_BEHIND = "behind"
    }
}
