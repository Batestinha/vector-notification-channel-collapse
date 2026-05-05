package dev.diogo.notificationchannelcollapse;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

public final class HookEntry implements IXposedHookLoadPackage {
    static final String TAG = "NotificationChannelCollapse";
    private static final String ANDROID_PACKAGE = "android";
    private static final String SETTINGS_PACKAGE = "com.android.settings";
    private static final String SYSTEM_UI_PACKAGE = "com.android.systemui";

    @Override
    public void handleLoadPackage(XC_LoadPackage.LoadPackageParam loadPackageParam) {
        String packageName = loadPackageParam.packageName;
        if (ANDROID_PACKAGE.equals(packageName)) {
            log("Loaded target package: " + packageName);
            hookFrameworkNotificationChannel(loadPackageParam);
            return;
        }
        if (SETTINGS_PACKAGE.equals(packageName)) {
            log("Loaded target package: " + packageName);
            SettingsChannelHook.install(loadPackageParam);
            return;
        }
        if (SYSTEM_UI_PACKAGE.equals(packageName)) {
            log("Loaded target package: " + packageName);
            SystemUiNotificationHook.install(loadPackageParam);
        }
    }

    private static void hookFrameworkNotificationChannel(XC_LoadPackage.LoadPackageParam loadPackageParam) {
        try {
            XposedHelpers.findAndHookMethod(
                    "android.app.NotificationChannel",
                    loadPackageParam.classLoader,
                    "getName",
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            logOnce("NotificationChannel#getName hook is active");
                        }
                    });
        } catch (Throwable throwable) {
            log("Unable to install framework notification channel hook", throwable);
        }
    }

    static void log(String message) {
        XposedBridge.log(TAG + ": " + message);
    }

    static void log(String message, Throwable throwable) {
        XposedBridge.log(TAG + ": " + message);
        XposedBridge.log(throwable);
    }

    private static void logOnce(String message) {
        if (LogState.loggedHookActivity) {
            return;
        }
        LogState.loggedHookActivity = true;
        log(message);
    }

    private static final class LogState {
        private static boolean loggedHookActivity;

        private LogState() {
        }
    }
}
