"""GitHub-hosted disposable emulator only. Geometry proxies, not Pixel firmware."""
import pathlib, re, subprocess, sys, time, xml.etree.ElementTree as ET
import uiautomator2 as u2

def adb(*args):
    return subprocess.check_output(['adb', *map(str, args)], timeout=45)

def shell(command):
    return adb('shell', command).decode().strip()

assert shell('getprop ro.kernel.qemu') == '1'
pkg = 'io.github.abusayed0206.ratelet.debug'
activity = pkg + '/io.github.abusayed0206.ratelet.MainActivity'
out = pathlib.Path('screens')
out.mkdir(exist_ok=True)
shell('wm size 1080x2424')
shell('wm density 420')
adb('install', '-g', 'app-debug.apk')
device = u2.connect()
# The dashboard refreshes once per second. Shell uiautomator dump can time out
# waiting for idle and leave an old XML file on disk. Request a live tree.
device.jsonrpc.setConfigurator({"waitForIdleTimeout": 0})

def tree(text='Speed meter', checked=None):
    deadline = time.monotonic() + 25
    while time.monotonic() < deadline:
        data = device.dump_hierarchy()
        if '<node' in data:
            root = ET.fromstring(data)
            # A slow emulator boot can leave a launcher ANR above our activity.
            # Never dismiss an error belonging to BytePeek.
            if any(n.get('package') == 'android' and n.get('text','').startswith('Pixel Launcher isn')
                   for n in root.iter('node')):
                print('Waiting for Pixel Launcher on disposable emulator', flush=True)
                tap(find(root, 'Wait'))
                continue
            for n in root.iter('node'):
                if text.lower() in n.get('text','').lower() and (checked is None or n.get('checked') == checked):
                    return root
        time.sleep(.4)
    (out/'timeout.png').write_bytes(adb('exec-out','screencap','-p'))
    (out/'timeout.xml').write_text(data)
    raise RuntimeError(f'Timed out waiting for {text}, checked={checked}')

def find(root, text):
    return next(n for n in root.iter('node') if text.lower() in n.get('text','').lower())

def tap(node):
    x,y,r,b = map(int,re.findall(r'\d+',node.get('bounds')))
    assert r>x and b>y
    shell(f'input tap {(x+r)//2} {(y+b)//2}')
    time.sleep(.6)

def start():
    shell('am start -W -n '+activity)
    time.sleep(.6)

def active():
    return 'isForeground=true' in shell('dumpsys activity services '+pkg)

shell('wm dismiss-keyguard')
start()
tap(find(tree(),'Speed meter'))
root = tree('Speed meter','true')
time.sleep(2)
assert active()
root = tree('Show short unit','true')
(out/'dashboard.png').write_bytes(adb('exec-out','screencap','-p'))
find(root, 'Since reboot')
find(root, 'Download')
find(root, 'Upload')
for expected in ['false','true']:
    tap(find(root, 'Show short unit'))
    root = tree('Show short unit',expected)
    actual = find(root, 'Show short unit').get('checked')
    assert actual == expected, (actual,expected)
    assert active()
for unit in ['Kilobytes/s','Megabytes/s','Gigabytes/s','Bytes/s','Automatic']:
    tap(find(tree(),'Icon unit'))
    tap(next(n for n in tree('Cancel').iter('node') if n.get('text')==unit))
    tree('Icon unit · '+unit)
    assert active()
shell('input keyevent KEYCODE_SLEEP')
time.sleep(3)
shell('input keyevent KEYCODE_WAKEUP')
shell('wm dismiss-keyguard')
start()
assert active()
profiles = pathlib.Path('ci/screens.txt').read_text().splitlines()
if int(sys.argv[1]) < 35:
    profiles = profiles[:2]
errors = []
for line in profiles:
    size,dpi,models = line.split()
    print('Testing',models,size,dpi,flush=True)
    shell('wm size '+size)
    shell('wm density '+dpi)
    time.sleep(1)
    start()
    (out/(models+'.png')).write_bytes(adb('exec-out','screencap','-p'))
    try:
        root = tree('Speed meter','true')
        assert find(root,'Speed meter').get('checked')=='true'
        find(root,'Automatic')
        assert active()
    except Exception as exc:
        errors.append((line,repr(exc)))
shell('wm size 1080x2424')
shell('wm density 420')
shell('settings put system font_scale 1.5')
shell('cmd uimode night yes')
time.sleep(2)
start()
(out/'large-dark.png').write_bytes(adb('exec-out','screencap','-p'))
tap(find(tree(),'Speed meter'))
time.sleep(1)
assert not active()
assert not errors, errors
print('Passed',len(profiles),'display profiles')
