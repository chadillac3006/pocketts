"""Sound that moves: ear buds in and out, the phone changing from Wi-Fi to mobile data, both noise filters on, and all of it in a pocket."""
import time
from phone import *

p, robin = Phone("emulator-5554", "phone"), Robin()
APK = os.environ["APK"]
BUDS = r"\(type (3|4|22)\b"
SPEAKER = r"\(type 2\b"


def sent(seconds):
    """Jamie's voice as Robin gets it: fifty pieces a second, and the longest wait between two."""
    def count():
        robin.mark()
        robin.do("count Jamie")
        return list(map(int, re.findall(r"\d+", robin.hears("^count Jamie", 14))))  # not while Robin talks
    start = count()[0]
    time.sleep(seconds)
    total, wait = count()
    n = (total - start) / seconds
    assert n > 42, f"{n:.0f} pieces a second, {wait} ms the longest wait"
    return f"{n:.0f} pieces a second, {wait} ms the longest wait"


def heard():
    """Robin talks: from where the phone plays it."""
    robin.do("talk 4000")
    time.sleep(2.5)
    assert p.plays(), "nothing is played"


def buds(come):
    """The ear buds in or out, and the app's sound with them: playing and recording."""
    since = p.now()
    robin.do("count Jamie")
    p.headset(come)
    robin.do("talk 6000")
    to = BUDS if come else SPEAKER
    p.logged("Voice goes to .*" + to, since, 10)
    p.logged("Voices play from .*" + to, since, 10)
    p.logged("Microphone: .*" + (BUDS if come else r"\(type 15\b"), since, 10)
    p.logged("Another microphone: ", since, 5)
    robin.mark()
    robin.do("count Jamie")
    return "no voice for " + robin.hears("^count Jamie", 14).split()[-1] + " ms at the change; "


@step("opens and connects, with both noise filters and the microphone always on", p)
def _():
    p.fresh(APK)
    p.probe()
    p.open()
    p.connect("Jamie")
    p.find("Robin", 15)
    if getattr(p, "fixed", False): p.headset(False)
    p.tap("Settings")
    p.tap("Capture")
    p.tap("Continuous transmission", part=True)
    p.switch("Remove background noise", True)
    p.switch("AI noise removal (RNNoise)", True)
    p.shot("settings")
    p.back()
    p.logged("AI noise removal on", seconds=10)
    heard()
    return sent(5)


@step("ear buds in, over Wi-Fi", p)
def _():
    return buds(True) + sent(5)


@step("ear buds out again", p)
def _():
    return buds(False) + sent(5)


@step("from Wi-Fi to mobile data, and then the ear buds in", p)
def _():
    since = p.now()
    p.sh("svc wifi disable")
    p.logged("On the new network", since, 20)
    time.sleep(3)
    change = buds(True)
    heard()
    return change + sent(8)


@step("back to Wi-Fi with the ear buds in, and then out", p)
def _():
    since = p.now()
    p.sh("svc wifi enable")
    p.logged("On the new network", since, 40)
    change = buds(False)
    heard()
    return change + sent(8)


@step("in and out quickly, with the network changing in between", p)
def _():
    p.sh("svc wifi disable")
    for come in (True, False, True, False, True):
        p.headset(come)
        time.sleep(0.7)
    since = p.now()
    robin.do("talk 8000")
    p.logged("Voices play from .*" + BUDS, seconds=12)
    time.sleep(3)
    back = [l for l in p.log().splitlines() if "Voices play from" in l][-1]
    assert re.search(BUDS, back), back
    n = sent(8)
    p.sh("svc wifi enable")
    buds(False)
    return n


@step("in a pocket: the screen off, the connection lost for long, and the ear buds in where they can come then", p)
def _():
    fixed = getattr(p, "fixed", False)
    p.d.press("home")
    p.sh("input keyevent SLEEP")
    p.sh("cmd connectivity airplane-mode enable")
    time.sleep(45)
    if not fixed: p.headset(True)
    since = p.now()
    robin.mark()
    p.sh("cmd connectivity airplane-mode disable")
    robin.hears("^came Jamie", 90)
    time.sleep(8)
    robin.do("talk 6000")
    time.sleep(3)
    dark = p.plays()
    p.logged("Voices play from .*" + (SPEAKER if fixed else BUDS), since, 10)
    said = sent(5)
    p.sh("input keyevent WAKEUP; wm dismiss-keyguard")
    p.open()
    assert dark, "nothing was played"
    return said


robin.do("quit")
finish(p)
