# BytePeek

BytePeek shows combined download and upload speed beside the Android status-bar clock.

![Pixel 10a status bar showing 2K beside the clock](docs/screens/status.png)

## Features

Open BytePeek, turn on **Speed meter** and allow notifications.

- The [dashboard](docs/screens/dashboard.png) shows live rates and data transferred since reboot.
- The [expanded notification](docs/screens/notification.png) shows download and upload rates separately, plus screen-on session totals. Rates use whole B/s below 1 KB/s and two decimal places otherwise.
- The meter reads Android's `TrafficStats` counters about once per second while the screen is on. It reposts the notification when the icon text changes. Other detail changes trigger at most one update every five seconds.

## How the icon works

The icon shows one to three whole digits and an automatic unit. `B`, `K`, `M` and `G` mean bytes, kilobytes, megabytes and gigabytes per second, in steps of 1,000. BytePeek rounds to the nearest whole number and switches units when rounding reaches 1,000. For example, 1.5 KB/s displays as `2K` and 999.5 KB/s as `1M`.

![Labeled status-bar readings from 0 B/s to 1.2 GB/s](docs/screens/status-sweep.png)

BytePeek draws with the same font family as the status-bar clock. SystemUI's clock uses `variable-label-large-emphasized` (Google Sans Flex with rounded terminals) at 14 sp, and BytePeek requests that family at the same size. The weight and baseline were calibrated against the clock on a Pixel 10a. There, the meter's `0` and `1` have the same pixel bounds and the same amount of ink as the clock's `0` and `1` (`0` is 21 × 28 px).

![Clock and meter digits at 4x zoom](docs/screens/font-match.png)

To fit two or three digits and a unit in Android's square notification-icon slot (15 dp, 39 px on the Pixel 10a), BytePeek narrows the font's width axis as needed. It also compresses three-digit readings horizontally if necessary.

## Reliability

Tests on a Pixel 10a running Android 16 on 2026-12-14 confirmed that the enabled meter resumed in three cases.

- After an in-place update, `MY_PACKAGE_REPLACED` restarted the meter.
- After the process was killed, Android restarted it within five seconds.
- After a reboot, the meter started [before the first unlock](docs/screens/lockscreen-after-reboot.png). Direct Boot lets it read settings from device-protected storage.

Opening BytePeek also restarts a stopped meter if it remains enabled and notifications are allowed.

## Memory and battery

Measured on a Pixel 10a with the v1.0.0 release APK (34 KB). The meter ran with live traffic and the screen on for about seven minutes.

| Metric | Service only (as after a reboot) | After opening the dashboard |
| --- | ---: | ---: |
| Total proportional set size (PSS) | 9.2–12.5 MB | 37–39 MB |
| Native heap | 4.9–7.1 MB, falls back after GC | 13–14 MB |
| CPU | 0.9% (1.8 CPU s in 200 s) | 0.9% |

The dashboard's extra memory is the UI renderer. Android reclaims it when it needs memory. Before BytePeek cached its variable-font `Paint` objects, a debug build's native heap swung between 55 and 92 MB. The icon is a 4× supersampled `ALPHA_8` bitmap of about 24 KB. Battery drain was not measured.

## Privacy

BytePeek reads device byte counters without inspecting packets. It requests no internet, location or usage-access permission.

## Install

Download `BytePeek-v1.0.0.apk` from [Releases](https://github.com/abusayed0206/BytePeek/releases), open it on the phone and allow the install. A `.sha256` checksum is attached. Then open BytePeek, turn on **Speed meter** and allow notifications.

## Build and test

Version 1.0.0 (`versionCode` 1) requires API 26 and targets API 36. The package is `dev.abusayed.bytepeek`. Debug builds append `.debug`.

Download and extract **BytePeek-preview** from a successful [Android workflow run](https://github.com/abusayed0206/BytePeek/actions/workflows/android.yml). With the device connected over ADB, run `adb install -r app-debug.apk` from the extracted directory. Previews share the public debug key in `app/debug.keystore` so later CI builds install as updates.

Pushing a `v*` tag runs the [release workflow](.github/workflows/release.yml): unit tests, release lint, and a signed release APK attached to a GitHub release. The [Android workflow](.github/workflows/android.yml) builds only the debug APK on pushes that change app, build or workflow files. To run unit tests, release lint and emulator display checks and build the unsigned release bundle, start a manual run (`workflow_dispatch`) with `pre_release=true`.

To pin the debug notification and icon to 999 B/s, run the following command.

```sh
adb shell "run-as dev.abusayed.bytepeek.debug sh -c 'echo 999 > files/fake_rate'"
```

Replace `999` with any non-number and run it again to resume live readings. Release builds ignore this file.

## Project layout

- [App source](app/src/main/java/dev/abusayed/bytepeek) contains the dashboard, service, boot receiver, traffic sampler and icon renderer.
- [Unit tests](app/src/test/java/dev/abusayed/bytepeek) cover sampling and formatting.
- [CI scripts](ci) include emulator display checks and device measurement tools.
