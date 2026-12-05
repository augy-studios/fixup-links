/*
 * "New versions of the app": one setting, shared by the switch on the updates page
 * (UpdateActivity) and the bell's sheet in the Edge Tray (FixupPlugin.setTopic, "releases"). As
 * sgbus-timings has it:
 *
 *   GitHub's APK   joins the fixup-releases FCM topic, so main-site/api/push/release.js tells it
 *                  the moment a release is published (needs Firebase, google-services.json)
 *   Google Play    checks GitHub's releases once a day instead (ReleaseCheckWorker), as the
 *                  server's push is only sent to GitHub's APK
 *
 * Remembered as "topic.releases" in the app's preferences, where topics() reads it.
 */
package org.uwuapps.fixup;

import android.content.Context;

final class NewVersions {
    static final String PREFERENCES = "fixup";
    static final String KEY = "topic.releases";

    /** The answer to set(): null once it's done, or why it couldn't be. */
    interface Done {
        void done(String problem);
    }

    private NewVersions() {}

    /** Whether this copy of the app can tell you: always on Google Play, with Firebase on GitHub's. */
    static boolean available(Context context) {
        return BuildConfig.PLAY || FixupPlugin.firebaseReady(context);
    }

    static boolean isOn(Context context) {
        return context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getBoolean(KEY, false);
    }

    /**
     * Turns it on or off, and remembers it once that's done: on Google Play by starting or stopping
     * the daily check, on GitHub's APK by joining or leaving the FCM topic.
     */
    static void set(Context context, boolean on, Done done) {
        Context appContext = context.getApplicationContext();
        if (BuildConfig.PLAY) {
            if (on) {
                ReleaseCheckWorker.schedule(appContext);
            } else {
                ReleaseCheckWorker.cancel(appContext);
            }
            remember(appContext, on);
            done.done(null);
            return;
        }
        FixupPlugin.subscribe(appContext, "releases", on, (problem) -> {
            if (problem == null) {
                remember(appContext, on);
            }
            done.done(problem);
        });
    }

    /** As the app starts, on Google Play: the daily check, if it's on, in case it was lost. */
    static void resume(Context context) {
        if (BuildConfig.PLAY && isOn(context)) {
            ReleaseCheckWorker.schedule(context.getApplicationContext());
        }
        ReleaseCheckWorker.clearIfUpdated(context);
    }

    private static void remember(Context context, boolean on) {
        context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply();
    }
}
