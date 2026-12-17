# Wrist Guard: fix Galaxy Watch "Raise wrist to wake" turning off by itself

A tiny Wear OS app for Galaxy Watch that turns **Raise wrist to wake** back on
when the watch switches it off by itself.

Made for everyone who is fed up with raising their wrist to a black screen
because the watch quietly turned the gesture off again.

<p align="center">
  <img src="docs/screenshot.png" alt="Wrist Guard on/off switch on a Galaxy Watch" width="240">
</p>

On some Galaxy Watch firmware the gesture stays off after power saving mode
ends, after taking the watch off the charger, or at random. Wrist Guard watches
the setting and restores it.

It does **not** fight the watch while the gesture is meant to be off. Nothing
is changed while one of these modes is active:

- Power saving
- Sleep (bedtime) mode
- Theater mode
- Water lock

When the mode ends, the setting is restored.

> Not affiliated with or endorsed by Samsung. Uses an undocumented system
> setting (`ambient_tilt_to_wake`); a firmware update may rename it.

## Symptoms this fixes

- Raise wrist to wake keeps turning off on its own.
- The wake-up gesture is disabled again a few hours or a day after you turn it
  on, even when you re-enable it on the watch or in the Galaxy Wearable app.
- The screen does not turn on when you raise your wrist or lift the watch.
- Raise to wake stops working after power saving mode, after sleep mode, or
  after taking the watch off the charger.
- "Wake-up gesture", "Raise wrist to wake", "Lift to wake" or "Tilt to wake"
  is switched off in Settings → Display, and you did not turn it off.

Similar reports exist for Galaxy Watch6 Classic, Watch7 and Watch8 on the
Samsung Community forums. Only the Watch6 Classic is tested with this app so
far, see [Compatibility](#compatibility).

## Compatibility

| Watch | Software | Status |
|---|---|---|
| Galaxy Watch6 Classic (SM-R960) | Wear OS 6 (Android 16) | Tested |

Other Galaxy Watch models on Wear OS 4 or later will likely work. Reports are
welcome in the issues.

Check whether your watch uses the same key (with ADB connected, see below):

```sh
adb shell settings get global ambient_tilt_to_wake
```

It should print `1` when Raise wrist to wake is on and `0` when it is off.

## Install

You need a computer with [ADB](https://developer.android.com/tools/releases/platform-tools)
and the watch on the same Wi-Fi network.

1. **Enable developer options on the watch.** Settings → About watch →
   Software → tap **Software version** 7 times.
2. **Enable debugging.** Settings → Developer options → turn on
   **ADB debugging** and **Wireless debugging**.
3. **Pair.** In Wireless debugging, tap **Pair new device**. Run, using the
   IP address, port and code shown on the watch:
   ```sh
   adb pair <ip>:<pairing-port> <code>
   ```
4. **Connect** with the port shown on the main Wireless debugging screen
   (it differs from the pairing port):
   ```sh
   adb connect <ip>:<port>
   ```
5. **Install and grant the permission.** Download `wrist-guard.apk` from
   [Releases](../../releases), then:
   ```sh
   adb install wrist-guard.apk
   adb shell pm grant io.github.tarasverq.wristguard android.permission.WRITE_SECURE_SETTINGS
   adb shell dumpsys deviceidle whitelist +io.github.tarasverq.wristguard
   adb shell am start -n io.github.tarasverq.wristguard/.MainActivity
   ```
   The `deviceidle whitelist` line exempts the app from battery optimization.
   Without it, Samsung's background app freezer can freeze the app, and its
   jobs fail with `timed out while binding`.
6. Turn off Wireless debugging on the watch. It is not needed any more and
   drains the battery.

The permission survives reboots and app updates. It is lost only if the app is
uninstalled.

## How it works

- A `JobScheduler` job with content triggers fires when `ambient_tilt_to_wake`
  or any of the mode settings changes. No background process is kept alive.
- A periodic job every 15 minutes acts as a safety net.
- Jobs are re-armed after a reboot and after an app update.
- Opening **Wrist Guard** from the app list shows an on/off switch. Turn it
  off when you want Raise wrist to wake to stay off: the jobs are cancelled
  and the setting is left alone. Turning it back on re-arms the jobs.

### Known limitation

When the screen is off and the watch is in deep Doze, Android postpones jobs
until the watch wakes up. If the setting is switched off during that time,
the first wrist raise may not wake the screen. Tap the screen or press a
button once and the setting is restored within a few seconds. Power saving
usually ends while charging, when there is no Doze, so the fix is immediate
in that case.

## Logs

```sh
adb logcat -s WristGuard
```

## Uninstall

```sh
adb uninstall io.github.tarasverq.wristguard
```

## Build

Requires Docker. No local Android SDK is needed: the script downloads a
minimal SDK into the `android-sdk` Docker volume.

```sh
./build.sh
```

The APK is written to `build/wrist-guard.apk`. Without signing variables it is
signed with a generated local debug key. For a release build, keep the
keystore inside the repository folder (it is gitignored) and run:

```sh
SIGNING_KEYSTORE=release.keystore \
SIGNING_STORE_PASSWORD_FILE=release.pass \
SIGNING_KEY_ALIAS=wristguard \
./build.sh
```

`release.pass` holds the keystore password on one line (gitignored). Use
`SIGNING_STORE_PASSWORD` instead to pass the password directly.

Create a release keystore once with:

```sh
keytool -genkeypair -keystore release.keystore -alias wristguard \
    -keyalg RSA -keysize 2048 -validity 36500
```

Back it up. Updates must be signed with the same key.

## License

[MIT](LICENSE)
