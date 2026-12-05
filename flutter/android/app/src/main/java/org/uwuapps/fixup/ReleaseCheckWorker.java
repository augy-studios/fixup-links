/*
 * "New versions of the app" in the Google Play build (BuildConfig.PLAY): once a day, with a
 * connection, reads the newest release on GitHub (through main-site/api/app-release.js, which
 * lists the repository's android-v* releases), and if it's newer than this app says so once on the
 * releases channel. Tapping it opens the updates page, whose Update on Google Play opens the app's
 * page in the Play Store.
 *
 * GitHub's APK hears from the server instead, the moment a release is published (the
 * fixup-releases FCM topic, NewVersions). Google Play may offer the version a day or two after
 * GitHub has it, once its review is done, and the updates page says so.
 *
 * Turned on and off by NewVersions. WorkManager keeps it through restarts and updates.
 */
package org.uwuapps.fixup;

import android.app.PendingIntent;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.TimeUnit;

public class ReleaseCheckWorker extends Worker {
    private static final String NAME = "release-check";
    private static final String TAG = "release";
    // The version last said, so each is said once.
    private static final String TOLD = "releaseTold";

    public ReleaseCheckWorker(@NonNull Context context, @NonNull WorkerParameters parameters) {
        super(context, parameters);
    }

    static void schedule(Context context) {
        if (!BuildConfig.PLAY) {
            return;
        }
        Constraints constraints = new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();
        PeriodicWorkRequest work = new PeriodicWorkRequest.Builder(ReleaseCheckWorker.class, 1, TimeUnit.DAYS)
                .setConstraints(constraints)
                .build();
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, work);
    }

    static void cancel(Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(NAME);
        Notifications.cancel(context, TAG);
    }

    // As the app starts: the notification goes once the version it was about is installed.
    static void clearIfUpdated(Context context) {
        if (!BuildConfig.PLAY) {
            return;
        }
        String told = preferences(context).getString(TOLD, null);
        String installed = installedVersion(context);
        if (told != null && installed != null && !UpdateActivity.newer(told, installed)) {
            Notifications.cancel(context, TAG);
        }
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        if (!BuildConfig.PLAY || !NewVersions.isOn(context)) {
            cancel(context);
            return Result.success();
        }
        String installed = installedVersion(context);
        String version;
        try {
            version = newestVersion(installed);
        } catch (Exception exception) {
            // Offline, or GitHub or the site unreachable: tomorrow, as ever.
            return Result.success();
        }
        if (version == null || installed == null || !UpdateActivity.newer(version, installed)) {
            Notifications.cancel(context, TAG);
            return Result.success();
        }
        SharedPreferences preferences = preferences(context);
        String told = preferences.getString(TOLD, null);
        if (told != null && !UpdateActivity.newer(version, told)) {
            return Result.success();
        }
        String body = "Version " + version + " is out. Tap to see what's new and update on Google Play.";
        NotificationCompat.Builder notification = new NotificationCompat.Builder(context, Notifications.RELEASES)
                .setSmallIcon(R.drawable.ic_notification_icon)
                .setContentTitle("uwuFix has an update")
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(context, TAG.hashCode(),
                        UpdateActivity.checkIntent(context, version),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        // Said only once it's shown: with notifications off, it's said when they're on again.
        if (Notifications.show(context, TAG, notification)) {
            preferences.edit().putString(TOLD, version).apply();
        }
        return Result.success();
    }

    // The newest release's version on GitHub, or null while there's none.
    private static String newestVersion(String installed) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(MainActivity.SITE + "/api/app-release").openConnection();
        connection.setConnectTimeout(15_000);
        connection.setReadTimeout(30_000);
        connection.setRequestProperty("User-Agent", "uwuFix for Android " + installed);
        try {
            if (connection.getResponseCode() != 200) {
                throw new IllegalStateException("The site replied " + connection.getResponseCode());
            }
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            try (InputStream input = connection.getInputStream()) {
                byte[] buffer = new byte[8 * 1024];
                for (int bytesRead; (bytesRead = input.read(buffer)) != -1; ) {
                    output.write(buffer, 0, bytesRead);
                }
            }
            String version = new JSONObject(output.toString("UTF-8")).optString("version", "");
            if (version.matches("\\d+(\\.\\d+)*")) {
                return version;
            }
            return null;
        } finally {
            connection.disconnect();
        }
    }

    private static String installedVersion(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException exception) {
            return null;
        }
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(NewVersions.PREFERENCES, Context.MODE_PRIVATE);
    }
}
