"""Tries the finished app out on an emulator, as a person would. See .github/workflows/phone.yml."""
import os, re, subprocess, sys, time, traceback, xml.etree.ElementTree as ET
from collections import Counter
import uiautomator2 as u2

APP = "io.github.chadillac3006.teamsheep"
CODE = "io.github.korppujauho.pocketts"
HEADPHONES = "Use connected headphones"
SERVER = "10.0.2.2:9987"  # the machine the emulator runs on
OUT = os.environ.get("OUT", "out")
ROBIN = os.environ.get("TS_ROBIN_DIR", "robin")
results = []


def run(*cmd, timeout=60):
    return subprocess.run(cmd, capture_output=True, text=True, timeout=timeout, errors="replace").stdout


class Robin:
    """The second person on the server."""

    def __init__(self):
        self.at = 0

    def do(self, line):
        with open(f"{ROBIN}/say", "a") as f:
            f.write(line + "\n")

    def lines(self):
        try:
            return open(f"{ROBIN}/heard", errors="replace").read().splitlines()
        except FileNotFoundError:
            return []

    def mark(self):
        self.at = len(self.lines())

    def hears(self, what, seconds=15):
        """Something matching [what] since the last mark."""
        end = time.time() + seconds
        while time.time() < end:
            for line in self.lines()[self.at:]:
                if re.search(what, line):
                    return line
            time.sleep(0.3)
        raise AssertionError(f"Robin didn't hear {what!r}; heard: {self.lines()[self.at:][-6:]}")

    def where(self):
        self.mark()
        self.do("where")
        return self.hears("^where ")


class Phone:
    def __init__(self, serial, name):
        self.serial, self.name = serial, name
        for left in range(9, -1, -1):  # a phone that has just started may not be ready for it
            try:
                self.d = u2.connect(serial)
                self.d.settings["wait_timeout"] = 5
                self.d.window_size()
                break
            except Exception as e:
                if not left: raise
                print(f"{name} isn't ready: {str(e)[:120]}", flush=True)
                time.sleep(12)
        self.shots = 0

    def sh(self, cmd, timeout=60):
        return run("adb", "-s", self.serial, "shell", cmd, timeout=timeout)

    def nodes(self):
        for _ in range(3):
            try:
                root = ET.fromstring(self.d.dump_hierarchy(compressed=False))
                return [n.attrib for n in root.iter("node")]
            except Exception as e:  # the screen changed under it
                last = e
                time.sleep(0.5)
        raise last

    @staticmethod
    def matches(n, label, part=False):
        texts = (n.get("text", ""), n.get("content-desc", ""))
        return any(label in t for t in texts) if part else label in texts

    def find(self, label, seconds=10, part=False, last=False, app=None):
        end = time.time() + seconds
        while True:
            found = [n for n in self.nodes() if self.matches(n, label, part) and (app is None or n.get("package") == app)]
            if found:
                return found[-1 if last else 0]
            if time.time() > end:
                seen = [t for n in self.nodes() for t in (n.get("text"), n.get("content-desc")) if t]
                raise AssertionError(f"{self.name}: no {label!r} on the screen; there is: {seen[:40]}")
            time.sleep(0.4)

    def sees(self, label, seconds=0, part=False):
        try:
            self.find(label, seconds, part)
            return True
        except AssertionError:
            return False

    def gone(self, label, seconds=10, part=False):
        end = time.time() + seconds
        while time.time() < end:
            if not any(self.matches(n, label, part) for n in self.nodes()):
                return
            time.sleep(0.4)
        raise AssertionError(f"{self.name}: {label!r} is still there")

    @staticmethod
    def middle(n):
        x1, y1, x2, y2 = map(int, re.findall(r"-?\d+", n["bounds"]))
        return (x1 + x2) // 2, (y1 + y2) // 2

    def tap(self, label, seconds=10, part=False, last=False):
        x, y = self.middle(self.find(label, seconds, part, last))
        self.d.click(x, y)
        time.sleep(0.6)

    def hold(self, label, seconds=10, last=False):
        x, y = self.middle(self.find(label, seconds, last=last))
        self.d.long_click(x, y, 0.9)
        time.sleep(0.6)

    def switch(self, label, on):
        """Turns a setting on or off, and sees that it is."""
        self.scroll_to(label)
        for _ in range(4):
            time.sleep(0.8)  # the list may still be moving
            x, y = self.middle(self.find(label))
            row = [n for n in self.nodes() if n.get("checkable") == "true" and int(re.findall(r"-?\d+", n["bounds"])[1]) <= y <= int(re.findall(r"-?\d+", n["bounds"])[3])]
            assert row, f"{self.name}: {label!r} has no switch"
            if (row[-1]["checked"] == "true") == on: return
            self.d.click(x, y)
        raise AssertionError(f"{self.name}: {label!r} doesn't change")

    def scroll_to(self, label, part=False, swipes=8):
        w, h = self.d.window_size()
        for _ in range(swipes):
            if self.sees(label, part=part):
                return self.find(label, 0, part)
            self.d.swipe(w // 2, int(h * 0.72), w // 2, int(h * 0.42), 0.25)
            time.sleep(0.4)
        return self.find(label, 1, part)

    def type(self, index, text):
        self.d(className="android.widget.EditText")[index].set_text(text)
        time.sleep(0.3)

    def back(self):
        self.d.press("back")
        time.sleep(0.6)

    def shot(self, name):
        self.shots += 1
        path = f"{OUT}/{self.name}-{self.shots:02d}-{name}.png"
        try:
            self.d.screenshot(path)
        except Exception as e:
            print("no picture:", e)

    def log(self):
        return run("adb", "-s", self.serial, "logcat", "-d", "-v", "time", "-s", "Teamsheep:I", timeout=60)

    def logged(self, what, since="", seconds=15):
        end = time.time() + seconds
        while True:
            lines = self.log().splitlines()
            hit = [l for l in lines if re.search(what, l) and l > since]
            if hit:
                return hit[-1]
            if time.time() > end:
                raise AssertionError(f"{self.name}: the app didn't log {what!r}; last: {lines[-6:]}")
            time.sleep(1)

    def now(self):
        return self.sh("date '+%m-%d %H:%M:%S.000'").strip()

    def crashes(self):
        """Crashes and hangs of the app, as Android recorded them."""
        out = run("adb", "-s", self.serial, "logcat", "-b", "crash", "-d")
        bad = [l for l in out.splitlines() if APP in l or "Fatal signal" in l and "teamsheep" in l]
        events = run("adb", "-s", self.serial, "logcat", "-b", "events", "-d")
        bad += [l for l in events.splitlines() if ("am_anr" in l or "am_crash" in l) and APP in l]
        return bad, out

    def fresh(self, apk):
        run("adb", "-s", self.serial, "uninstall", APP)
        out = run("adb", "-s", self.serial, "install", "-g", apk, timeout=300)
        assert "Success" in out, out
        run("adb", "-s", self.serial, "logcat", "-c")
        # Animations as on a phone; only the screen's sleep would get in the way
        self.sh("settings put system screen_off_timeout 1800000; svc power stayon true")
        self.sh("settings put secure immersive_mode_confirmations confirmed")  # Android's one-time hint on a full screen
        run("adb", "-s", self.serial, "logcat", "-G", "16M")
        self.wifi()
        # Android 17 silences apps that play from the background without a right to. Here it's made strict and loud
        if self.android() >= 17: self.sh("cmd audio set-enable-hardening throw")

    def wifi(self):
        """Waits for the Wi-Fi: two emulators only reach each other over that, not over their mobile data."""
        for i in range(30):
            if "connected to" in self.sh("cmd wifi status"): return
            if i % 10 == 9: self.sh("svc wifi disable; sleep 2; svc wifi enable")
            time.sleep(3)
        print(f"{self.name}: no Wi-Fi", flush=True)

    def android(self):
        return int(self.sh("getprop ro.build.version.release").strip().split(".")[0])

    def held_back(self):
        """What Android 17 kept the app from doing with sound, as it logs it."""
        out = run("adb", "-s", self.serial, "logcat", "-d")
        return [l for l in out.splitlines() if "AudioHardening" in l and APP in l]

    def plays(self):
        """Whether Android has one of the app's players running."""
        uid = re.search(r"uid:(\d+)", self.sh(f"pm list packages -U {APP}"))[1]
        return any(f"u/pid:{uid}/" in l and "state:started" in l for l in self.sh("dumpsys audio", timeout=90).splitlines())

    def headset(self, come, kind=3):
        """A headset with a microphone that comes or goes (kind: AudioDeviceInfo's number, 3 is one with a cable)."""
        if getattr(self, "fixed", False):  # always there: the app is told to use it or not
            self.tap("Settings")
            self.tap("Playback")
            self.switch(HEADPHONES, come)
            self.back()
            return
        if not getattr(self, "jack", None):
            run("adb", "-s", self.serial, "root")
            time.sleep(2)
            here = os.path.dirname(os.path.abspath(__file__))
            self.jack = subprocess.run(
                f"cd $(mktemp -d) && javac --release 11 -d . {here}/Jack.java && $(ls -d $ANDROID_HOME/build-tools/*/ | sort -V | tail -1)d8 --output jack.zip *.class && "
                f"adb -s {self.serial} push jack.zip /data/local/tmp/jack.zip", shell=True, capture_output=True, text=True).stderr or "ok"
            print("jack:", self.jack[-500:], flush=True)
        said = self.sh(f"su 1000 sh -c 'CLASSPATH=/data/local/tmp/jack.zip app_process / Jack {kind} {1 if come else 0}'")
        print("headset:", said.strip(), flush=True)
        return said

    def socket(self, fixed=False):
        """Gives the emulator a socket for a headset: its list of sound devices has none, so a longer one is laid over it. Fixed: a
        headset that's always in it."""
        run("adb", "-s", self.serial, "root")
        time.sleep(2)
        at = "/vendor/etc/primary_audio_policy_configuration.xml"
        had = self.sh(f"umount {at}; cat {at}") if fixed else self.sh(f"cat {at}")
        open(f"{OUT}/{self.name}-sound-before.xml", "w").write(had)
        now = had.replace("</devicePorts>", """<devicePort tagName="Wired Headset" type="AUDIO_DEVICE_OUT_WIRED_HEADSET" role="sink"/>
<devicePort tagName="Wired Headset Mic" type="AUDIO_DEVICE_IN_WIRED_HEADSET" role="source"/>
</devicePorts>""", 1)
        plays = re.search(r'sink="Speaker"\s+sources="([^"]+)"', had)[1]
        now = re.sub(r'(sources="[^"]*Built-In Mic)', r"\1,Wired Headset Mic", now)
        now = now.replace("</routes>", f'<route type="mix" sink="Wired Headset" sources="{plays}"/>\n</routes>', 1)
        if fixed: now = now.replace("<attachedDevices>", "<attachedDevices><item>Wired Headset</item><item>Wired Headset Mic</item>", 1)
        open("socket.xml", "w").write(now)
        run("adb", "-s", self.serial, "push", "socket.xml", "/data/local/tmp/socket.xml")
        said = self.sh(f"setenforce 0; chmod 644 /data/local/tmp/socket.xml; chcon u:object_r:vendor_configs_file:s0 /data/local/tmp/socket.xml; mount -o bind /data/local/tmp/socket.xml {at} && setprop ctl.restart audioserver; grep -c 'Wired Headset' {at}")
        print("socket:", said.strip(), flush=True)
        time.sleep(8)

    def probe(self):
        """What this emulator has to play and record with."""
        self.socket()
        self.headset(True)
        time.sleep(4)
        there = self.sh("dumpsys media.audio_policy | grep -A30 'Available output devices'", timeout=90)
        why = self.sh("logcat -d -v time | grep -iE 'APM|AudioPolicy|AudioFlinger|DeviceHal|AS[.]|AudioService|audio_hw|ranchu' | tail -80")
        open(f"{OUT}/{self.name}-socket.txt", "w").write(there + "\n=====\n" + why)
        self.headset(False)
        if "WIRED_HEADSET" not in there.split("Available input")[0]:
            print("the headset isn't taken: one that's always there instead", flush=True)
            self.socket(fixed=True)
            self.fixed = True
            return
        said = [self.sh("dumpsys media.audio_policy", timeout=90), self.sh("cmd audio help"), self.headset(True), self.sh("dumpsys media.audio_policy | head -120", timeout=90), self.headset(False)]
        open(f"{OUT}/{self.name}-probe.txt", "w").write("\n=====\n".join(said))

    def overlay(self, seconds=10):
        """The middle of the app's button over other apps."""
        end = time.time() + seconds
        while time.time() < end:
            at = self.overlay_now()
            if at: return at
            time.sleep(0.5)
        raise AssertionError("no button over other apps; " + self.sh(f"appops get {APP} SYSTEM_ALERT_WINDOW; dumpsys window windows | grep -E 'Window #|mViewVisibility|isVisible' | head -40", timeout=90))

    def overlay_now(self):
        for window in re.split(r"\n  Window #", self.sh("dumpsys window windows", timeout=90)):
            if APP in window and "APPLICATION_OVERLAY" in window:
                x1, y1, x2, y2 = map(int, re.search(r" frame=\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]", window).groups())
                return (x1 + x2) // 2, (y1 + y2) // 2

    def recover(self):
        """Back to the app's own screen after a step that broke off in a window."""
        self.sh("cmd connectivity airplane-mode disable; cmd statusbar collapse; settings put system user_rotation 0")
        self.open()
        for _ in range(4):
            if not (self.sees("Close") or self.sees("Cancel")): return
            self.back()

    def open(self):
        self.sh(f"am start -W -n {APP}/{CODE}.MainActivity")
        time.sleep(1.5)

    def connect(self, nickname):
        self.find("Connect", 20)
        self.type(0, nickname)
        self.type(1, SERVER)
        if self.d(className="android.widget.EditText").count > 2 and self.sees("Hide keyboard"):
            self.back()
        self.scroll_to("Connect")
        self.tap("Connect", last=True)
        self.find("Disconnect", 30)

    def talks(self, name, seconds):
        """Waits for the green ring around the picture of someone who talks."""
        end = time.time() + seconds
        while time.time() < end:
            im = self.d.screenshot()
            x, y = self.middle(self.find(name, 5, last=True))
            part = im.crop((int(im.width * 0.08), y - 60, int(im.width * 0.2), y + 60)).convert("RGB")
            if sum(1 for r, g, b in part.getdata() if g - r > 60 and g - b > 40) > 80: return
        raise AssertionError(f"no green ring at {name}")

    def threads(self):
        """The app's threads by name, numbers left out."""
        names = self.sh(f"ps -T -o CMD -p $(pidof {APP})").split("\n")[1:]
        return Counter(re.sub(r"[\d:_#-]+[A-F\d]*$", "", n.strip()) for n in names if n.strip())

    def memory(self):
        """What Android counts for the app, in MB, and its living screens."""
        self.sh(f"am send-trim-memory {APP} RUNNING_CRITICAL")
        run("adb", "-s", self.serial, "root")
        out = self.sh(f"dumpsys meminfo {APP}", timeout=90)
        num = lambda p: int(re.search(p, out).group(1)) if re.search(p, out) else -1
        return {
            "total": num(r"TOTAL PSS:\s+(\d+)") // 1024, "java": num(r"Java Heap:\s+(\d+)") // 1024, "native": num(r"Native Heap:\s+(\d+)") // 1024,
            "graphics": num(r"Graphics:\s+(\d+)") // 1024, "views": num(r"Views:\s+(\d+)"), "activities": num(r"Activities:\s+(\d+)"), "windows": num(r"ViewRootImpl:\s+(\d+)"),
            "threads": int(self.sh(f"ls /proc/$(pidof {APP})/task | wc -l").strip() or -1), "files": int(self.sh(f"su 0 ls /proc/$(pidof {APP})/fd 2>/dev/null | wc -l").strip() or -1),
        }


def step(name, phone=None):
    """One thing tried out: a failure is written down with a picture, and the rest goes on."""
    def wrap(f):
        t = time.time()
        try:
            note = f()
            results.append((True, name, note or ""))
            print(f"ok    {name}  ({time.time() - t:.0f} s) {note or ''}", flush=True)
            if phone: phone.shot(re.sub(r"[^a-z0-9]+", "-", name.lower()).strip("-")[:40])
        except Exception as e:
            results.append((False, name, str(e)))
            print(f"FAIL  {name}  ({time.time() - t:.0f} s): {e}", flush=True)
            if not isinstance(e, AssertionError): traceback.print_exc()
            if phone:
                phone.shot("FAIL-" + re.sub(r"[^a-z0-9]+", "-", name.lower()).strip("-")[:40])
                try: phone.recover()
                except Exception as e: print("not back on the app's screen:", str(e)[:200], flush=True)
        return f
    return wrap


def finish(*phones):
    for p in phones:
        bad, out = p.crashes()
        android = p.sh("getprop ro.build.version.release; getprop ro.build.version.sdk_full").split()
        results.append((not bad, f"{p.name}: no crash, no hang on Android {android[0]} (API {android[-1]})", "\n".join(bad[:5])))
        if p.android() >= 17:
            held = p.held_back()
            results.append((not held, f"{p.name}: Android 17's strict rules for sound held nothing back", "\n".join(held[:5])))
        open(f"{OUT}/{p.name}-log.txt", "w").write(p.log())
        # When Android started and stopped the app's screen, and its notifications
        events = run("adb", "-s", p.serial, "logcat", "-b", "events", "-d")
        open(f"{OUT}/{p.name}-events.txt", "w").write("\n".join(l for l in events.splitlines() if APP in l or CODE in l))
        open(f"{OUT}/{p.name}-crash.txt", "w").write(out)
    good = sum(r[0] for r in results)
    lines = [f"{good} of {len(results)} passed"] + [f"{'ok  ' if ok else 'FAIL'} {name}{'  — ' + note if note else ''}" for ok, name, note in results]
    open(f"{OUT}/report.txt", "w").write("\n".join(lines) + "\n")
    print("\n" + "\n".join(lines))
    sys.exit(0 if good == len(results) else 1)
