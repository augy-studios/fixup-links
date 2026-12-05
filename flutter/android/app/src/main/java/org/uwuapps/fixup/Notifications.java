/*
 * The app's notification channels, each its own switch in Android's settings for the app:
 *
 *   releases  a new version of the app is out (main-site/api/push/release.js, or on Google Play
 *             the daily check, ReleaseCheckWorker)
 *   news      news from uwuFix, sent from the Firebase console (android/FIREBASE-SETUP.md)
 *
 * Both are turned on with the bell in the Edge Tray (FixupPlugin.setTopic), and new versions with
 * the updates page's switch too (NewVersions). The pushes name these channels
 * (main-site/api/_push/fcm.js). Android only takes a channel's
 * sound and importance from when it's made, so changing one means a new id.
 */
package org.uwuapps.fixup;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

final class Notifications {
    static final String RELEASES = "releases";
    static final String NEWS = "news";

    private Notifications() {}

    static void createChannels(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager = context.getSystemService(NotificationManager.class);

        NotificationChannel releases = new NotificationChannel(RELEASES, "New versions",
                NotificationManager.IMPORTANCE_DEFAULT);
        releases.setDescription("When a new version of the app is out");

        NotificationChannel news = new NotificationChannel(NEWS, "News from uwuFix",
                NotificationManager.IMPORTANCE_DEFAULT);
        news.setDescription("Now and then: new sites it fixes, and other news");

        manager.createNotificationChannel(releases);
        manager.createNotificationChannel(news);
    }

    /** Whether the app may show notifications at all (Android's switch for it, and on 13 and later its permission). */
    static boolean allowed(Context context) {
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    /** Shows one, replacing any with the same tag. False if notifications are off for the app. */
    @SuppressWarnings("MissingPermission") // allowed() is checked first
    static boolean show(Context context, String tag, NotificationCompat.Builder notification) {
        if (!allowed(context)) {
            return false;
        }
        NotificationManagerCompat.from(context).notify(tag, 0, notification.build());
        return true;
    }

    static void cancel(Context context, String tag) {
        NotificationManagerCompat.from(context).cancel(tag, 0);
    }
}
