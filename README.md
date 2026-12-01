# Gold Candle Timer

Gold-chart candle countdown widget for Windows and Android: **1M, 5M and 1H** timers, synced to the broker/chart clock, with a compact always-on-top overlay.

- **Windows:** Electron frameless widget; drag it anywhere and keep it above the chart. Source/build steps: [`timer-app/BUILD_WINDOWS.md`](timer-app/BUILD_WINDOWS.md).
- **Android:** native foreground service + floating overlay. Android requires the user to grant **Display over other apps** permission. APK build steps: [`BUILD_APK.md`](BUILD_APK.md).

## Timer behavior

- Sync once by entering the chart clock (`HH:MM:SS`). The broker-minus-local offset is saved on-device.
- Countdown values derive from the wall clock plus that offset, not a free-running stopwatch.
- The timer displays the true remaining seconds (rounded up); the final second is `0:01`, and the dial resets/flashes at the candle boundary.
- No network connection is needed at runtime.

## Project layout

- `timer-app/` — Windows Electron app and JavaScript countdown tests.
- `android/` — native Android timer app and draggable floating overlay.
