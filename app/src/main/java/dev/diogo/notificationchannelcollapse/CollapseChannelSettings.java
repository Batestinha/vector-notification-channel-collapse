package dev.diogo.notificationchannelcollapse;

import android.content.ContentResolver;
import android.provider.Settings;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

final class CollapseChannelSettings {
    static final String PREF_KEY = "notification_channel_collapse";
    private static final String SECURE_PREFIX = "notification_channel_collapse_";

    private CollapseChannelSettings() {
    }

    static boolean isCollapseEnabled(ContentResolver resolver, int userId, String packageName, String channelId) {
        if (resolver == null || packageName == null || channelId == null) {
            return true;
        }
        return Settings.Secure.getInt(resolver, settingName(userId, packageName, channelId), 1) != 0;
    }

    static void setCollapseEnabled(ContentResolver resolver, int userId, String packageName, String channelId, boolean enabled) {
        if (resolver == null || packageName == null || channelId == null) {
            return;
        }
        Settings.Secure.putInt(resolver, settingName(userId, packageName, channelId), enabled ? 1 : 0);
    }

    private static String settingName(int userId, String packageName, String channelId) {
        return SECURE_PREFIX + sha256(userId + "\n" + packageName + "\n" + channelId);
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                String hex = Integer.toHexString(b & 0xff);
                if (hex.length() == 1) {
                    result.append('0');
                }
                result.append(hex);
            }
            return result.toString();
        } catch (Throwable throwable) {
            return Integer.toHexString(value.hashCode());
        }
    }
}
