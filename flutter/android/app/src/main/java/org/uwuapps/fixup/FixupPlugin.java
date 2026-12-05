/*
 * The app itself, to the Dart side (flutter/lib/native/native_bridge.dart): the same calls the
 * site's page made of it when the app was a WebView (main-site/js/app-bridge.js), and a few more.
 *
 *   info()                    { version, versionCode, features, quick, android, release, model }: what this app
 *                             can do. quick is { from: "share" | "select" | "copied", replace,
 *                             text } in the quick screen (FixActivity), or null in the app itself
 *   share({ title, text, url })   Android's share sheet
 *   paste()                   { text }: the clipboard (Android 10 and later only let the app in
 *                             front read it, which it is whenever Paste can be pressed)
 *   open({ url })             a link in whatever app opens it (the browser, or X for fixupx.com)
 *   update({ check, version })  the updates page (UpdateActivity): check, the Edge Tray's
 *                             Updates, looks first and asks before downloading. On Google Play
 *                             its Update opens the Play Store instead
 *   finish({ text })          the quick screen's Replace or Done: the text back to the app that
 *                             asked, when it can take it, then closes (FixActivity.finishWith)
 *   background()              to the background, for Back pressed twice on the home page
 *   topics()                  { releases, news }: which notifications you've turned on
 *   setTopic({ topic, on })   turns "releases" (new versions) or "news" on or off, as an FCM topic
 *                             subscription, so the server needs no list of phones. On Google
 *                             Play, "releases" is a daily check of GitHub instead (NewVersions)
 *   openSettings({ what })    the app's notification settings ("notifications") or its page in
 *                             Android's settings ("app")
 *
 *   "open" events             { url }: the site's address for what the app was opened with
 *                             (MainActivity.pageFor), kept until the Dart side listens
 *   "quick" events            the quick screen's { from, replace, text }, again when it changes
 *                             (a widget's paste button reads the clipboard once it's in front)
 */
package org.uwuapps.fixup;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;

import org.uwuapps.fixup.bridge.AppPlugin;
import org.uwuapps.fixup.bridge.JSArray;
import org.uwuapps.fixup.bridge.JSObject;
import org.uwuapps.fixup.bridge.Plugin;
import org.uwuapps.fixup.bridge.PluginCall;
import org.uwuapps.fixup.bridge.PluginMethod;

import java.lang.ref.WeakReference;

@AppPlugin(name = "Fixup")
public class FixupPlugin extends Plugin {
    // FCM topics are shared by every app in the UwU Apps Firebase project, hence the prefix.
    // The server sends new versions to fixup-releases (main-site/api/push/release.js); news goes
    // to fixup-news from the Firebase console (flutter/FIREBASE-SETUP.md).
    private static final String TOPIC_PREFIX = "fixup-";
    private static final String PREFERENCES = "fixup";

    // The main app's plugin, for links it's opened with. The quick screen has its own.
    private static WeakReference<FixupPlugin> mainPlugin = new WeakReference<>(null);
    private static String pendingOpenUrl;

    @Override
    public void load() {
        if (getActivity() instanceof MainActivity) {
            mainPlugin = new WeakReference<>(this);
            if (pendingOpenUrl != null) {
                String url = pendingOpenUrl;
                pendingOpenUrl = null;
                open(url);
            }
        }
    }

    /**
     * What this app is and can do, for the Dart side: its version, the features it offers (the
     * updates page on both builds, though only GitHub's APK installs from it; notifications from
     * the server only with Firebase set up), the quick screen's state, and the phone's Android
     * version and model for bug reports.
     */
    @PluginMethod
    public void info(PluginCall call) {
        JSObject result = new JSObject();
        try {
            PackageInfo info = getContext().getPackageManager().getPackageInfo(getContext().getPackageName(), 0);
            result.put("version", info.versionName);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                result.put("versionCode", info.getLongVersionCode());
            } else {
                result.put("versionCode", (long) info.versionCode);
            }
        } catch (PackageManager.NameNotFoundException exception) {
            result.put("version", JSObject.NULL);
        }
        JSArray features = new JSArray();
        features.put("share");
        features.put("paste");
        features.put("open");
        features.put("background");
        // UpdateActivity: on Google Play too (1.2.1), where its Update opens the Play Store.
        features.put("update"); // for the update bar
        features.put("checkupdate"); // its check, for the Edge Tray's Updates
        // Firebase is set up for this build (google-services.json): notifications can come.
        if (firebaseReady(getContext())) {
            features.put("push");
        }
        // "New versions of the app" (NewVersions): from the server, or on Google Play from a
        // daily check of GitHub (1.2.1).
        if (NewVersions.available(getContext())) {
            features.put("releases");
        }
        result.put("features", features);
        result.put("quick", quickOf(getActivity()));
        result.put("android", Build.VERSION.SDK_INT);
        // Report a bug's "Android 16 · Google Pixel 9" (lib/features/bug/bug_report.dart).
        result.put("release", Build.VERSION.RELEASE);
        // The maker's name first, unless the model's name already starts with it.
        String model;
        if (Build.MODEL.toLowerCase().startsWith(Build.MANUFACTURER.toLowerCase())) {
            model = Build.MODEL;
        } else {
            model = Build.MANUFACTURER + " " + Build.MODEL;
        }
        result.put("model", model);
        result.put("play", BuildConfig.PLAY);
        call.resolve(result);
    }

    private static Object quickOf(Activity activity) {
        if (!(activity instanceof FixActivity)) {
            return JSObject.NULL;
        }
        FixActivity fixActivity = (FixActivity) activity;
        JSObject quick = new JSObject();
        quick.put("from", fixActivity.from);
        quick.put("replace", fixActivity.canReplace);
        quick.put("text", fixActivity.text);
        return quick;
    }

    /** The quick screen's link, to its own Dart side. */
    static void quick(FixActivity activity) {
        if (activity.bridge() == null) {
            return;
        }
        Plugin plugin = activity.bridge().getPlugin("Fixup");
        if (!(plugin instanceof FixupPlugin)) {
            return;
        }
        JSObject quick = (JSObject) quickOf(activity);
        ((FixupPlugin) plugin).notifyListeners("quick", quick, true);
    }

    /** A page of the site the app was opened with, to the main app's Dart side. */
    static void open(String url) {
        FixupPlugin plugin = mainPlugin.get();
        if (plugin == null) {
            pendingOpenUrl = url;
            return;
        }
        JSObject event = new JSObject();
        event.put("url", url);
        plugin.notifyListeners("open", event, true);
    }

    @PluginMethod
    public void share(PluginCall call) {
        String text = call.getString("text", "");
        String url = call.getString("url", "");
        String body;
        if (text.isEmpty()) {
            body = url;
        } else if (url.isEmpty()) {
            body = text;
        } else {
            body = text + " " + url;
        }
        Intent sendIntent = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, body);
        String title = call.getString("title");
        if (title != null && !title.isEmpty()) {
            sendIntent.putExtra(Intent.EXTRA_SUBJECT, title);
        }
        getActivity().startActivity(Intent.createChooser(sendIntent, title));
        call.resolve();
    }

    @PluginMethod
    public void paste(PluginCall call) {
        JSObject result = new JSObject();
        result.put("text", clipboardText(getContext()));
        call.resolve(result);
    }

    // What's copied, or "" if nothing is (or this app isn't the one in front, on Android 10+).
    static String clipboardText(Context context) {
        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) {
            return "";
        }
        ClipData clipData = clipboard.getPrimaryClip();
        if (clipData == null || clipData.getItemCount() == 0) {
            return "";
        }
        CharSequence item = clipData.getItemAt(0).coerceToText(context);
        if (item == null) {
            return "";
        }
        return item.toString();
    }

    @PluginMethod
    public void open(PluginCall call) {
        String url = call.getString("url", "");
        Uri uri = Uri.parse(url);
        if (!"https".equals(uri.getScheme()) && !"http".equals(uri.getScheme())) {
            call.reject("Only web links can be opened.");
            return;
        }
        try {
            getActivity().startActivity(new Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE));
            call.resolve();
        } catch (ActivityNotFoundException exception) {
            call.reject("Nothing on this phone opens that link.");
        }
    }

    @PluginMethod
    public void update(PluginCall call) {
        UpdateActivity.start(getActivity(), Boolean.TRUE.equals(call.getBoolean("check", false)), call.getString("version"));
        call.resolve();
    }

    @PluginMethod
    public void finish(PluginCall call) {
        String text = call.getString("text");
        call.resolve();
        getActivity().runOnUiThread(() -> {
            if (getActivity() instanceof FixActivity) {
                ((FixActivity) getActivity()).finishWith(text);
            } else {
                getActivity().moveTaskToBack(true);
            }
        });
    }

    // Back with nothing left to close, pressed twice: to the background rather than closed.
    @PluginMethod
    public void background(PluginCall call) {
        getActivity().runOnUiThread(() -> {
            if (getActivity() instanceof FixActivity) {
                getActivity().finish();
            } else {
                getActivity().moveTaskToBack(true);
            }
            call.resolve();
        });
    }

    @PluginMethod
    public void topics(PluginCall call) {
        SharedPreferences preferences = getContext().getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        JSObject result = new JSObject();
        result.put("releases", NewVersions.isOn(getContext()));
        result.put("news", preferences.getBoolean("topic.news", false));
        call.resolve(result);
    }

    /**
     * Turns "releases" (through NewVersions, shared with the updates page's switch) or "news" on
     * or off, and once that's done remembers the choice for topics(). Rejected when it can't be.
     */
    @PluginMethod
    public void setTopic(PluginCall call) {
        String topic = call.getString("topic", "");
        boolean on = Boolean.TRUE.equals(call.getBoolean("on", false));
        if (!"releases".equals(topic) && !"news".equals(topic)) {
            call.reject("Unknown topic");
            return;
        }
        Done answer = (problem) -> {
            if (problem != null) {
                call.reject(problem, problemCode(problem));
                return;
            }
            JSObject result = new JSObject();
            result.put("topic", topic);
            result.put("on", on);
            call.resolve(result);
        };
        if ("releases".equals(topic)) {
            NewVersions.set(getContext(), on, answer::done);
            return;
        }
        subscribe(getContext(), topic, on, (problem) -> {
            if (problem == null) {
                getContext().getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).edit()
                        .putBoolean("topic." + topic, on).apply();
            }
            answer.done(problem);
        });
    }

    /** setTopic's answer: null once it's done, or why it couldn't be. */
    interface Done {
        void done(String problem);
    }

    private static final String NO_FIREBASE = "This copy of the app can't get notifications yet.";
    private static final String OFFLINE = "Couldn't reach Firebase. Check you're online, then try again.";

    private static String problemCode(String problem) {
        if (NO_FIREBASE.equals(problem)) {
            return "unavailable";
        }
        return "offline";
    }

    /** Joins or leaves the FCM topic fixup-<topic>, answering null once Firebase confirms. */
    static void subscribe(Context context, String topic, boolean on, Done done) {
        if (!firebaseReady(context)) {
            done.done(NO_FIREBASE);
            return;
        }
        FirebaseMessaging messaging = FirebaseMessaging.getInstance();
        messaging.setAutoInitEnabled(true);
        Task<Void> subscriptionChange;
        if (on) {
            subscriptionChange = messaging.subscribeToTopic(TOPIC_PREFIX + topic);
        } else {
            subscriptionChange = messaging.unsubscribeFromTopic(TOPIC_PREFIX + topic);
        }
        subscriptionChange.addOnCompleteListener((task) -> {
            if (task.isSuccessful()) {
                done.done(null);
            } else {
                done.done(OFFLINE);
            }
        });
    }

    @PluginMethod
    public void openSettings(PluginCall call) {
        String packageName = getContext().getPackageName();
        Intent intent;
        if ("notifications".equals(call.getString("what")) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            intent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName);
        } else {
            intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null));
        }
        try {
            getActivity().startActivity(intent);
        } catch (ActivityNotFoundException exception) {
            getActivity().startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
        call.resolve();
    }

    // Built with google-services.json, which starts Firebase as the app starts. Without it there
    // is no Firebase, and FirebaseMessaging would throw.
    static boolean firebaseReady(Context context) {
        return !FirebaseApp.getApps(context).isEmpty();
    }
}
