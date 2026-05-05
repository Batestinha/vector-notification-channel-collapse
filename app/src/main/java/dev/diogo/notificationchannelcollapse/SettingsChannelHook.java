package dev.diogo.notificationchannelcollapse;

import android.app.NotificationChannel;
import android.content.Context;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

final class SettingsChannelHook {
    private static final String CHANNEL_SETTINGS_CLASS =
            "com.android.settings.notification.app.ChannelNotificationSettings";
    private static final String RESTRICTED_SWITCH_CLASS =
            "com.android.settingslib.RestrictedSwitchPreference";

    private SettingsChannelHook() {
    }

    static void install(XC_LoadPackage.LoadPackageParam loadPackageParam) {
        try {
            XposedHelpers.findAndHookMethod(
                    CHANNEL_SETTINGS_CLASS,
                    loadPackageParam.classLoader,
                    "onResume",
                    new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            injectPreference(param.thisObject, loadPackageParam.classLoader);
                        }
                    });
            HookEntry.log("Installed Settings channel toggle hook");
        } catch (Throwable throwable) {
            HookEntry.log("Unable to install Settings channel toggle hook", throwable);
        }
    }

    private static void injectPreference(Object fragment, ClassLoader classLoader) {
        try {
            Context context = resolveContext(fragment);
            NotificationChannel channel = (NotificationChannel) Reflection.getField(fragment, "mChannel");
            String packageName = (String) Reflection.getField(fragment, "mPkg");
            int userId = Reflection.getIntField(fragment, "mUserId", 0);
            if (context == null || channel == null || packageName == null) {
                return;
            }

            Object screen = Reflection.call(fragment, "getPreferenceScreen");
            if (screen == null) {
                return;
            }

            Object preference = Reflection.call(screen, "findPreference", CollapseChannelSettings.PREF_KEY);
            if (preference == null) {
                preference = newSwitchPreference(classLoader, context);
                Reflection.call(preference, "setKey", CollapseChannelSettings.PREF_KEY);
                Reflection.call(preference, "setTitle", "Collapse notifications");
                Reflection.call(preference, "setSummary", "Start notifications from this channel collapsed");
                Reflection.call(preference, "setOrder", 70);
                Reflection.call(preference, "setPersistent", false);
                Reflection.call(screen, "addPreference", preference);
            }

            boolean checked = CollapseChannelSettings.isCollapseEnabled(
                    context.getContentResolver(), userId, packageName, channel.getId());
            Reflection.call(preference, "setChecked", checked);
            Reflection.call(preference, "setOnPreferenceChangeListener",
                    newPreferenceChangeListener(classLoader, context, userId, packageName, channel.getId()));
        } catch (Throwable throwable) {
            HookEntry.log("Unable to inject collapse notifications preference", throwable);
        }
    }

    private static Context resolveContext(Object fragment) {
        try {
            return (Context) Reflection.getField(fragment, "mContext");
        } catch (Throwable ignored) {
            try {
                return (Context) Reflection.call(fragment, "getContext");
            } catch (Throwable ignoredAgain) {
                return null;
            }
        }
    }

    private static Object newSwitchPreference(ClassLoader classLoader, Context context) throws Exception {
        Class<?> preferenceClass = Class.forName(RESTRICTED_SWITCH_CLASS, false, classLoader);
        Constructor<?> constructor = preferenceClass.getConstructor(Context.class);
        return constructor.newInstance(context);
    }

    private static Object newPreferenceChangeListener(
            ClassLoader classLoader,
            Context context,
            int userId,
            String packageName,
            String channelId) throws Exception {
        Class<?> listenerClass = Class.forName(
                "androidx.preference.Preference$OnPreferenceChangeListener", false, classLoader);
        InvocationHandler handler = new InvocationHandler() {
            @Override
            public Object invoke(Object proxy, Method method, Object[] args) {
                if ("onPreferenceChange".equals(method.getName()) && args != null && args.length == 2) {
                    boolean enabled = Boolean.TRUE.equals(args[1]);
                    CollapseChannelSettings.setCollapseEnabled(
                            context.getContentResolver(), userId, packageName, channelId, enabled);
                    HookEntry.log("Collapse notifications set to " + enabled
                            + " for " + packageName + "/" + channelId);
                    return true;
                }
                return null;
            }
        };
        return Proxy.newProxyInstance(classLoader, new Class<?>[]{listenerClass}, handler);
    }
}
