package dev.diogo.notificationchannelcollapse;

import android.app.NotificationChannel;
import android.content.Context;
import android.service.notification.StatusBarNotification;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;

final class SystemUiNotificationHook {
    private static final String ROW_CLASS =
            "com.android.systemui.statusbar.notification.row.ExpandableNotificationRow";
    private static final ThreadLocal<Boolean> APPLYING_POLICY = new ThreadLocal<>();

    private SystemUiNotificationHook() {
    }

    static void install(XC_LoadPackage.LoadPackageParam loadPackageParam) {
        hookRowMethod(loadPackageParam, "setEntryAdapter",
                "com.android.systemui.statusbar.notification.collection.EntryAdapter");
        hookRowMethod(loadPackageParam, "performAddAnimation",
                long.class, long.class, boolean.class, boolean.class, Runnable.class);
        hookSetUserExpanded(loadPackageParam);
        hookIsExpanded(loadPackageParam);
    }

    private static void hookRowMethod(XC_LoadPackage.LoadPackageParam loadPackageParam, String methodName, Object... signature) {
        try {
            Object[] hookArgs = new Object[signature.length + 1];
            System.arraycopy(signature, 0, hookArgs, 0, signature.length);
            hookArgs[signature.length] = new XC_MethodHook() {
                @Override
                protected void afterHookedMethod(MethodHookParam param) {
                    applyExpansionPolicy(param.thisObject);
                }
            };
            XposedHelpers.findAndHookMethod(ROW_CLASS, loadPackageParam.classLoader, methodName, hookArgs);
            HookEntry.log("Installed SystemUI row hook: " + methodName);
        } catch (Throwable throwable) {
            HookEntry.log("Unable to install SystemUI row hook: " + methodName, throwable);
        }
    }

    private static void hookSetUserExpanded(XC_LoadPackage.LoadPackageParam loadPackageParam) {
        try {
            XposedHelpers.findAndHookMethod(ROW_CLASS, loadPackageParam.classLoader,
                    "setUserExpanded", boolean.class, boolean.class, new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) {
                            if (Boolean.TRUE.equals(APPLYING_POLICY.get())) {
                                return;
                            }
                            if (shouldForceExpanded(param.thisObject)) {
                                param.args[0] = true;
                            }
                        }

                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            if (!Boolean.TRUE.equals(APPLYING_POLICY.get())
                                    && shouldForceExpanded(param.thisObject)) {
                                applyExpansionPolicy(param.thisObject);
                            }
                        }
                    });
            HookEntry.log("Installed SystemUI row hook: setUserExpanded");
        } catch (Throwable throwable) {
            HookEntry.log("Unable to install SystemUI row hook: setUserExpanded", throwable);
        }
    }

    private static void hookIsExpanded(XC_LoadPackage.LoadPackageParam loadPackageParam) {
        try {
            XposedHelpers.findAndHookMethod(ROW_CLASS, loadPackageParam.classLoader,
                    "isExpanded", boolean.class, new XC_MethodHook() {
                        @Override
                        protected void afterHookedMethod(MethodHookParam param) {
                            if (shouldForceExpanded(param.thisObject)) {
                                param.setResult(true);
                            }
                        }
                    });
            HookEntry.log("Installed SystemUI row hook: isExpanded");
        } catch (Throwable throwable) {
            HookEntry.log("Unable to install SystemUI row hook: isExpanded", throwable);
        }
    }

    private static void applyExpansionPolicy(Object row) {
        if (Boolean.TRUE.equals(APPLYING_POLICY.get())) {
            return;
        }
        APPLYING_POLICY.set(true);
        try {
            Context context = (Context) Reflection.call(row, "getContext");
            ChannelIdentity identity = resolveIdentity(row);
            if (context == null || identity == null) {
                return;
            }
            boolean collapseEnabled = CollapseChannelSettings.isCollapseEnabled(
                    context.getContentResolver(), identity.userId, identity.packageName, identity.channelId);
            if (collapseEnabled) {
                Reflection.setBooleanField(row, "mIsSystemExpanded", false);
                Reflection.setBooleanField(row, "mIsSystemChildExpanded", false);
                Reflection.setBooleanField(row, "mUserExpanded", false);
                Reflection.setBooleanField(row, "mHasUserChangedExpansion", false);
                Reflection.call(row, "setUserExpanded", false, false);
            } else {
                Reflection.setBooleanField(row, "mIsSystemExpanded", true);
                Reflection.setBooleanField(row, "mIsSystemChildExpanded", true);
                Reflection.setBooleanField(row, "mUserExpanded", true);
                Reflection.setBooleanField(row, "mHasUserChangedExpansion", true);
                Reflection.call(row, "setUserExpanded", true, false);
            }
            Reflection.call(row, "notifyHeightChanged", false);
        } catch (Throwable throwable) {
            HookEntry.log("Unable to apply notification expansion policy", throwable);
        } finally {
            APPLYING_POLICY.remove();
        }
    }

    private static boolean shouldForceExpanded(Object row) {
        try {
            Context context = (Context) Reflection.call(row, "getContext");
            ChannelIdentity identity = resolveIdentity(row);
            return context != null && identity != null
                    && !CollapseChannelSettings.isCollapseEnabled(
                    context.getContentResolver(), identity.userId, identity.packageName, identity.channelId);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static ChannelIdentity resolveIdentity(Object row) {
        try {
            Object entryAdapter = Reflection.getField(row, "mEntryAdapter");
            if (entryAdapter == null) {
                return null;
            }
            StatusBarNotification sbn = (StatusBarNotification) Reflection.call(entryAdapter, "getSbn");
            if (sbn == null) {
                return null;
            }
            NotificationChannel channel = null;
            try {
                Object ranking = Reflection.call(entryAdapter, "getRanking");
                channel = (NotificationChannel) Reflection.call(ranking, "getChannel");
            } catch (Throwable ignored) {
            }
            if (channel == null) {
                return null;
            }
            return new ChannelIdentity(userIdOf(sbn), sbn.getPackageName(), channel.getId());
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static int userIdOf(StatusBarNotification sbn) {
        try {
            return ((Number) Reflection.call(sbn.getUser(), "getIdentifier")).intValue();
        } catch (Throwable ignored) {
            return 0;
        }
    }

    private static final class ChannelIdentity {
        final int userId;
        final String packageName;
        final String channelId;

        ChannelIdentity(int userId, String packageName, String channelId) {
            this.userId = userId;
            this.packageName = packageName;
            this.channelId = channelId;
        }
    }
}
