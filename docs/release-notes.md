First release of BytePeek: a live network speed meter in the Android status bar, next to the clock.

- Combined download and upload speed as a whole number with an automatic unit: `0B` to `999G`.
- Drawn in the status-bar clock's own font family at the clock's size, calibrated on a Pixel 10a.
- Survives reboot (starts before the first unlock), app updates, and the process being killed.
- Samples only while the screen is on. About 26 MB of memory in a debug build on a Pixel 10a.
- No internet, location or usage-access permission.

Install `BytePeek-v1.0.0.apk`, open it, turn on **Speed meter** and allow notifications. Requires Android 8.0 or later.
