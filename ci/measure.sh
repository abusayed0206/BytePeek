#!/system/bin/sh
# Run in adb shell on a debug build with the meter enabled and launcher visible.
# The app has no INTERNET permission. Generate traffic separately if desired.
set -eu
pkg=io.github.abusayed0206.ratelet.debug
pid=$(pidof "$pkg")
hz=$(getconf CLK_TCK)
ticks() {
    run-as "$pkg" cat "/proc/$pid/stat" | awk '{print $14+$15}'
}
uptime_s() { cut -d ' ' -f1 /proc/uptime; }
start=$(uptime_s)
before=$(ticks)
sleep "${1:-30}"
after=$(ticks)
end=$(uptime_s)
test "$(pidof "$pkg")" = "$pid"
awk -v start="$start" -v end="$end" -v a="$before" -v b="$after" -v hz="$hz" 'BEGIN {
    printf "Elapsed %.2f s, CPU %.2f s, %.3f%% of one core\n",end-start,(b-a)/hz,100*(b-a)/hz/(end-start)
}'
dumpsys meminfo "$pkg" | grep 'TOTAL PSS'
dumpsys power | grep 'mWakefulness='
