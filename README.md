# Ratelet

A small Android network meter. Turn it on and look beside the clock for combined download and upload throughput. Pull down the notification shade to see each direction separately.

## Reading the meter

B, K, M and G indicate bytes, kilobytes, megabytes and gigabytes per second. Ratelet uses decimal units. The number describes current traffic across device interfaces, including local traffic. It cannot measure the maximum speed of your connection. VPNs and virtual interfaces can affect the totals.

Android controls notification order and visibility. Allow notifications and leave the meter channel enabled. On a crowded status bar the icon may move or disappear.

## Privacy and power

Ratelet reads Android's aggregate network byte counters. It requests no internet access and includes no analytics or ads. It does not inspect packet contents. Sampling pauses while the display is off. Turning the meter off stops the foreground service and disables automatic startup.

## Preview builds

GitHub Actions runs JVM tests, assembles the preview APK, checks release lint and builds an unsigned Android App Bundle. Download Ratelet-preview from a successful Android workflow run. The preview has a separate package ending in .debug. Ephemeral runner signing keys can require uninstalling an earlier preview before installation.

## Before distribution

Choose the final name and application ID, set up private upload signing and secure backups, and verify the release on supported Android versions. Review foreground service declarations, privacy disclosures, accessibility and battery measurements before submitting to a store. The CI bundle is unsigned. No publishing is automated.
