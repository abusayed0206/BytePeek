# BytePeek

**Network speed monitor for Pixel Phone**

[![Android checks](https://github.com/abusayed0206/BytePeek/actions/workflows/android.yml/badge.svg)](https://github.com/abusayed0206/BytePeek/actions/workflows/android.yml)

BytePeek shows the current download and upload rate as a single number beside the clock. Swipe down to see the two directions separately. Open the app to see how much data the phone has transferred since reboot.

![Pixel 10a status bar with Clock size enabled](docs/screens/status.png)

<table>
<tr><th>Dashboard</th><th>Expanded notification</th></tr>
<tr><td width="43%" valign="top"><img src="docs/screens/dashboard.png" alt="BytePeek settings with live traffic and since-reboot counters" width="320"></td><td valign="top"><img src="docs/screens/notification.png" alt="BytePeek notification reporting 3.43 KB/s in each direction and screen-on totals" width="460"></td></tr>
</table>

The status bar and notification are separate crops from a physical Pixel 10a running Android 17. The dashboard comes from an Android emulator with Pixel 10a display dimensions.

## Read the meter

1. Open BytePeek, turn on **Speed meter** and allow notifications.
2. Leave **Clock size** on for digits at clock height. The reading is never rounded to fit: three digits switch Google Sans Flex to a narrower width. The suffix appears when it fits and is hidden otherwise.
3. Turn off **Clock size** for more precision. This fits the whole reading proportionally, so longer numbers appear smaller. **Show short unit** controls the inline suffix when space permits.

| Combined traffic | Clock size, Automatic | Detailed, Automatic |
| --- | --- | --- |
| 10 B/s | 10B | 10B |
| 362 B/s | 362 | 362B |
| 6.7 KB/s | 6.7 | 6.7K |
| 24 KB/s | 24K | 24K |
| 2.5 MB/s | 2.5 | 2.5M |

The notification keeps both rates labeled at higher precision. Android decides the icon's position and can hide it when the status bar is crowded. BytePeek requests Google Sans where available. Clock size is calibrated on the Pixel 10a. Wider digit pairs may still need a small width adjustment to fit Android's notification slot.

## Where the numbers come from

BytePeek samples Android's [TrafficStats](https://developer.android.com/reference/android/net/TrafficStats) byte counters about once per second while the display is active. The dashboard and the foreground service share a single sampling loop. Unchanged idle readings skip notification updates. The renderer reuses the last icon while its displayed value stays the same.

- **Live rates** measure current traffic across device interfaces. Local traffic, VPNs and virtual interfaces can affect the totals. A quiet connection can read zero even on a fast network.
- **Since reboot** reads system receive and transmit counters when the app opens and during monitoring. These figures can differ from carrier billing or Android's monthly data usage.
- **Screen-on session** counts traffic sampled while the meter runs with the screen on. Stopping or restarting the service resets this session.

BytePeek requests no internet access, usage access or location permission. It reads byte counts without inspecting packets. It stores meter preferences on the phone and uses a foreground notification. If monitoring is enabled, the boot receiver attempts to resume it after restart.

## Pixel 10a benchmark

[Preview 0.3.0, commit 16a9bcb](https://github.com/abusayed0206/BytePeek/commit/16a9bcb) · Android 17 · screen on · launcher visible · debug APK · one sample per condition.

| Workload | Elapsed | Process CPU time | One CPU core | End-of-run PSS |
| --- | ---: | ---: | ---: | ---: |
| Ordinary background traffic | 30.26 s | 0.12 s | 0.397% | 53.3 MiB |
| Small periodic traffic stream | 30.21 s | 0.36 s | 1.192% | 57.4 MiB |

The second sample used an external ADB shell ping with a 512-byte payload every half second. [Measurement script](ci/measure.sh) reads process ticks and Android's proportional set size (PSS). To repeat on a connected debug device, enable the meter, return home and run `adb shell sh < ci/measure.sh` from a POSIX shell. These short observations exclude SystemUI and radio costs. They do not measure battery drain, sustained throughput or release performance.

The preview APK was 855,427 bytes. The unsigned, optimized release bundle was 47,098 bytes. The two formats have different packaging and signing overhead.

## Builds and tests

[Previous pre-release baseline](https://github.com/abusayed0206/BytePeek/actions/runs/49172325131) · 17 JVM tests passed · 20 Android 15 display profiles · 2 Android 9 display profiles

[GitHub Actions](.github/workflows/android.yml) builds the app on hosted Linux runners. For a preview, download **BytePeek-preview** from a successful [Android run](https://github.com/abusayed0206/BytePeek/actions/workflows/android.yml). Routine pushes build the debug APK only. Before a release, select **Run workflow** and enable **Run full pre-release checks and build the unsigned bundle**. This runs the JVM tests, release lint and emulator profiles and produces the **verification** artifact with reports and the unsigned release bundle. Preview builds keep their version until the release is prepared. Preview signing keys are temporary, so upgrading can require uninstalling an earlier preview and resetting its preferences.

- [JVM tests](app/src/test/java/io/github/abusayed0206/ratelet) cover conversions, hidden and visible suffixes, rounding, saturation, timer drift, unsupported counters and 604,800 simulated intervals with pauses and resets.
- [Device checks](ci/pixel.py) exercise the meter switch, units, foreground service, screen sleep and wake, and large text. The emulator jobs save screenshots for visual inspection.
- [Display profiles](ci/screens.txt) group Pixel phones by screen dimensions based on [Google's specifications](https://support.google.com/pixelphone/answer/7158570). API 35 runs 20 profiles, including foldable cover and inner screens. API 28 runs two legacy profiles. Logical densities are approximate. These are geometry checks on emulator images. Only the Pixel 10a was tested on physical hardware.

The project targets Pixel phones without a hardware lock. The preview retains the original package name `io.github.abusayed0206.ratelet.debug`. Public distribution still needs release signing, a final application ID decision, store declarations and longer physical-device checks for power use, reboot and network handovers.
