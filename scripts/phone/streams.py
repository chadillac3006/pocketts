"""Streams between two phones, through a real TeamSpeak 6 server: Jamie shares, Riley watches, and the other way round."""
import time
from PIL import Image, ImageStat
from phone import *

jamie, riley = Phone("emulator-5554", "jamie"), Phone("emulator-5556", "riley")
APK = os.environ["APK"]


def share_screen(p, *choices):
    p.open()
    p.tap("Share")
    p.tap("Screen", last=True)
    for c in choices:
        p.tap(c)
    p.shot("share-window")
    p.tap("Start")
    # Android's own window: the whole screen or one app
    time.sleep(2)
    p.shot("android-asks")
    for one in ("Share one app", "A single app"):
        if p.sees(one):
            p.tap(one)
            p.tap("entire screen", part=True)
            break
    for go in ("Share screen", "Start now", "Start", "Next"):
        if p.sees(go):
            p.tap(go, last=True)
            break


def picture(p, name):
    """Whether what [p] shows above the channels is more than one colour."""
    p.shot(name)
    path = f"{OUT}/{p.name}-{p.shots:02d}-{name}.png"
    im = Image.open(path).convert("L")
    w, h = im.size
    part = im.crop((int(w * 0.1), int(h * 0.12), int(w * 0.9), int(h * 0.3)))
    spread = ImageStat.Stat(part).stddev[0]
    assert spread > 4, f"one colour only (spread {spread:.1f})"
    return f"spread {spread:.0f}"


def watch(p, since):
    p.open()
    p.tap("WATCH", 15)
    p.logged("The first picture is here", since, 40)


def stop_watching(p):
    p.tap("Stop watching")


@step("both connect", jamie)
def _():
    for p, name in ((jamie, "Jamie"), (riley, "Riley")):
        p.fresh(APK)
        p.open()
        p.connect(name)
    jamie.find("Riley", 15)
    riley.find("Jamie", 15)


@step("Jamie shares the screen, Riley sees it", riley)
def _():
    since = riley.now()
    share_screen(jamie)
    jamie.logged("Share live", seconds=30)
    watch(riley, since)
    time.sleep(3)
    return picture(riley, "watching-screen")


@step("a stream on the full screen: zoom in and back", riley)
def _():
    riley.tap("Full screen")
    time.sleep(3)
    riley.shot("full")
    w, h = riley.d.window_size()
    riley.d.double_click(w // 2, h // 2, 0.1)
    time.sleep(1)
    riley.shot("full-zoomed")
    riley.d.double_click(w // 2, h // 2, 0.1)
    time.sleep(1)
    if not riley.sees("Leave full screen"):
        riley.d.click(w // 2, h // 2)
        time.sleep(1)
    riley.tap("Leave full screen")
    riley.sh("settings put system user_rotation 0")
    time.sleep(2)


@step("leaving the app while watching: the stream goes on in a small window", riley)
def _():
    riley.d.press("home")
    time.sleep(4)
    riley.shot("small-window")
    assert re.search(r"[mM]ode=pinned", riley.sh("dumpsys activity activities", timeout=90)), "no small window"
    # A private message meanwhile: the chat can't be seen, so it's a notification
    jamie.open()
    jamie.tap("Riley", last=True)
    jamie.tap("Chat", last=True)
    jamie.type(0, "Did you see that?")
    since = jamie.now()
    jamie.tap("Send")
    jamie.logged("Chat: a private message sent", since, 10)  # and not one to the channel
    riley.sh("cmd statusbar expand-notifications")
    riley.find("Did you see that?", 15, part=True)
    riley.shot("notification-beside-the-small-window")
    riley.sh("cmd statusbar collapse")
    jamie.tap("Channels")
    riley.open()
    riley.find("Jamie's stream", 15)
    time.sleep(2)
    return picture(riley, "back-from-the-small-window")


@step("Jamie turns the phone: the picture turns too", riley)
def _():
    since = riley.now()
    jamie.sh("settings put system accelerometer_rotation 0; settings put system user_rotation 1")
    line = jamie.logged(r"The screen is \d+x\d+ now", since, 15)
    size = re.search(r"sharing (\d+x\d+)", line)[1]
    riley.logged(f"(Video|Preview) {size}", since, 20)
    time.sleep(2)
    riley.shot("turned")
    jamie.sh("settings put system user_rotation 0")
    time.sleep(3)
    return line.split("now:")[-1].strip()


@step("someone who starts watching a still screen sees it at once", riley)
def _():
    stop_watching(riley)
    jamie.d.press("home")
    time.sleep(6)
    since, t = riley.now(), time.time()
    watch(riley, since)
    return f"{time.time() - t:.0f} s after the tap"


@step("Jamie stops, Riley's player goes", riley)
def _():
    jamie.open()
    jamie.tap("Stop", part=True)
    riley.gone("Stop watching", 20)


@step("the camera at 480p and 15 pictures a second", riley)
def _():
    since, theirs = jamie.now(), riley.now()
    jamie.tap("Share")
    jamie.tap("480p")
    jamie.tap("15 fps")
    jamie.tap("Start")
    jamie.logged("Share live", since, 30)
    watch(riley, theirs)
    time.sleep(12)
    line = jamie.logged("Share stats", since, 20)
    m = re.search(r"video (\d+)x(\d+) (\S+), (\d+) fps, (\d+) kbit/s", line)
    assert m, line
    assert min(int(m[1]), int(m[2])) <= 480 and int(m[4]) <= 17, line
    picture(riley, "watching-camera")
    return m[0]


@step("the other camera, and both ways at once", jamie)
def _():
    jamie.tap("Switch camera")
    time.sleep(3)
    since = jamie.now()
    riley.tap("Share")
    riley.tap("Start")
    riley.logged("Share live", seconds=30)
    jamie.tap("WATCH", 15)
    jamie.logged("The first picture is here", since, 40)


@step("the network goes for a moment: the stream carries on", riley)
def _():
    riley.sh("cmd connectivity airplane-mode enable")
    time.sleep(6)
    riley.sh("cmd connectivity airplane-mode disable")
    time.sleep(20)
    riley.find("Jamie's stream", 10)
    return picture(riley, "after-outage")


@step("both leave", riley)
def _():
    for p in (jamie, riley):
        p.open()
        p.tap("Disconnect")
        p.find("Connect", 10)


finish(jamie, riley)
