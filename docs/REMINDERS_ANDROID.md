# Native Android reminders

## How it works

`plugins/kaloriyab-reminders` is a local Capacitor plugin (Java). `npm install` links it, and `npx cap sync android` adds it to the generated `android/` project and merges its manifest, so nothing in `android/` has to be edited by hand.

| Piece | Role |
| --- | --- |
| `ReminderScheduler` | Arms one `AlarmManager` alarm per reminder (`setExactAndAllowWhileIdle`, falling back to `setAndAllowWhileIdle` if exact alarms are not allowed). |
| `ReminderReceiver` | Woken by the alarm, **with or without the app running**. Posts the notification, then arms the next occurrence (daily / weekly). |
| `ReminderRestoreReceiver` | Rebuilds all alarms on `BOOT_COMPLETED`, app update, clock or time-zone change, and when exact-alarm access is granted. |
| `ReminderStore` | Reminders persisted natively (SharedPreferences), so restore needs no WebView or JavaScript. |
| `ReminderNotifier` | Notification channels (`water_reminders`, `general_reminders`) and the tap action. |
| `KaloriyabRemindersPlugin` | The JS bridge: define / cancel reminders, permissions, tap routing. |

JavaScript never triggers a notification. It only calls `schedule` with a definition.

Supported reminder types: `once` (an exact date and time, `at` in epoch ms), `daily` (`hour`, `minute`) and `weekly` (`hour`, `minute`, `weekdays` as ISO days 1 = Monday to 7 = Sunday). Example:

```js
const RM = Capacitor.registerPlugin('KaloriyabReminders');
RM.schedule({reminders: [
  {id: 2001, type: 'weekly', weekdays: [1, 3, 5], hour: 8, minute: 30, title: 'کالری‌یاب', body: '…', target: 'foods'},
  {id: 2002, type: 'once', at: new Date(2027, 0, 15, 9, 0).getTime(), title: 'کالری‌یاب', body: '…', target: 'water'}
]});
```

`target` is the section opened when the notification is tapped (`water` / `diary` opens the Today tab, `foods` opens Foods). Add more in `openTarget()` in `www/index.html`.

## Permissions

- `POST_NOTIFICATIONS` is requested at runtime on Android 13+ (on first launch, and when the user changes the reminder settings). If it was denied, a snackbar offers a shortcut to the system notification settings.
- `SCHEDULE_EXACT_ALARM` (Android 12+): on Android 14+ it is off by default for new installs. The app detects this and shows a snackbar that opens the "Alarms & reminders" screen. Until granted, reminders still arrive but may be delayed by a few minutes in Doze.
- `RECEIVE_BOOT_COMPLETED` restores alarms after a restart.

## Testing on a device (USB debugging on)

1. Install the APK and open the app once. Settings, then switch on "water reminder", and allow notifications (and "Alarms & reminders" if asked).
2. **App closed:** the in-app test button was removed for the store release. Use step 4 (set the morning time 2 minutes ahead) and close the app. A notification should appear on time. Tapping it opens the Today tab.
3. Confirm the alarms exist without opening the app: `adb shell dumpsys alarm | grep -B2 -A8 ir.caloriyab.app` (look for the `ir.caloriyab.reminders.FIRE` entries with `RTC_WAKEUP`).
4. **Daily time:** set the morning time 2 minutes ahead, close the app, wait.
5. **Reboot:** `adb reboot`, unlock the phone once and do **not** open the app. Re-run the `dumpsys alarm` command: the alarms are back, and a reminder due after the reboot still fires. (On an emulator or rooted device you can also run `adb shell am broadcast -a android.intent.action.BOOT_COMPLETED -p ir.caloriyab.app`.)
6. **Doze:** `adb shell dumpsys deviceidle force-idle`, then wait for a reminder; undo with `adb shell dumpsys deviceidle unforce`.
7. **Permission paths:** `adb shell pm revoke ir.caloriyab.app android.permission.POST_NOTIFICATIONS` and `adb shell cmd appops set ir.caloriyab.app SCHEDULE_EXACT_ALARM deny`, then change a reminder time to see the guidance snackbars.

Do not use `adb shell am force-stop` or Settings, then "Force stop" for step 2 or 5. Android deliberately cancels a force-stopped app's alarms until the user opens it again; that is normal system behaviour for every app. Some phone makers (Xiaomi, Huawei, Oppo, and others) also treat swiping the app away as a force-stop, or have battery or "autostart" managers that block alarms. If reminders do not arrive on such a phone, allow autostart and set battery use to "Unrestricted" for the app.

The date and time maths has JVM unit tests in `plugins/kaloriyab-reminders/android/src/test` (`./gradlew :kaloriyab-reminders:testDebugUnitTest` inside `android/`, also run in CI).
