# Notification Channel Collapse

Minimal LSPosed module scaffold for experimenting with notification channel behavior on a Pixel 7a running LineageOS.

## Build

```sh
./gradlew :app:assembleDebug
```

For a signed release APK, create `local.properties` with:

```properties
releaseStoreFile=keystore/notification-channel-collapse-release.jks
releaseStorePassword=...
releaseKeyAlias=notification-channel-collapse
releaseKeyPassword=...
```

Then build:

```sh
./gradlew :app:assembleRelease
```

The signed APK is written to `app/build/outputs/apk/release/app-release.apk`.

The APK is a normal Android app with LSPosed metadata. LSPosed loads `dev.diogo.notificationchannelcollapse.HookEntry` from `assets/xposed_init`.

## Initial Scope

The default LSPosed scope list targets:

- `android`
- `com.android.settings`
- `com.android.systemui`

The Settings hook adds a per-channel `Collapse notifications` switch to the existing notification category behavior screen. The SystemUI hook reads that setting and starts matching notification rows collapsed by default.
