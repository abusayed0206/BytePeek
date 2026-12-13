# Ratelet

A small Android network meter. Turn it on and look beside the clock for combined download and upload throughput. Pull down the notification shade to see each direction separately.

## Reading the meter

The icon shows digits only. Automatic mode changes units at 1,000 B/s, 1,000 KB/s and 1,000 MB/s. For example, 2.5 could mean 2.5 KB/s or 2.5 MB/s. Select a fixed unit to remove that ambiguity. The icon truncates to fit and shows 999+ at 1,000 or more in a fixed unit. Pull down to read labeled rates.

The number describes current traffic across device interfaces, including local traffic. It cannot measure the maximum speed of your connection. VPNs and virtual interfaces can affect the totals.

Android controls notification order and visibility. Allow notifications and leave the meter channel enabled. On a crowded status bar the icon may move or disappear.

## Privacy and power

Ratelet reads Android's aggregate network byte counters. It requests no internet access and includes no analytics or ads. It does not inspect packet contents. Sampling pauses while the display is off. Turning the meter off stops the foreground service and disables automatic startup.

## Preview builds

GitHub Actions runs JVM tests, assembles the preview APK, checks release lint and builds an unsigned Android App Bundle. Download Ratelet-preview from a successful Android workflow run. The preview has a separate package ending in .debug. Ephemeral runner signing keys can require uninstalling an earlier preview before installation.

## Before distribution

Choose the final name and application ID, set up private upload signing and secure backups, and verify the release on supported Android versions. Review foreground service declarations, privacy disclosures, accessibility and battery measurements before submitting to a store. The CI bundle is unsigned. No publishing is automated.

## Pixel coverage

The design targets Pixel phones. CI uses Android emulators with display dimensions based on [Google phone specifications](https://support.google.com/pixelphone/answer/7158570) and approximate logical densities. See ci/screens.txt for shared sizes, including foldable cover and inner screens. API 35 runs the full set and API 28 runs a legacy subset. Screenshots are saved for visual review. These checks cover app layout and service state. They cannot certify Pixel firmware, hinge behavior, radio handovers, battery use or the exact position of a notification icon.

For hardware validation, compare the height of the meter and clock on the home screen. Exercise mobile and Wi-Fi traffic, check both notification rates, cycle each unit, and verify that the foreground service stops when disabled. Before release, test long screen-off periods, reboot, notification denial, large fonts and battery saver on physical phones.
