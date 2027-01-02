"""A walk through the app: connecting, talking, chat, people, settings, losing the network, coming back."""
import re, time
from phone import *

p, robin = Phone("emulator-5554", "phone"), Robin()
APK = os.environ["APK"]
VERSION = os.environ["VERSION"]


@step("opens for the first time", p)
def _():
    p.fresh(APK)
    p.open()
    p.find("Connect", 25)
    p.find("Teamsheep")


@step("connects and shows the channel and Robin", p)
def _():
    robin.mark()
    p.connect("Jamie")
    robin.hears("^came Jamie")
    p.find("Robin", 15)


@step("the ping is in the channel list", p)
def _():
    n = p.find(" ms", 10, part=True)
    return n["text"]


@step("a channel message arrives and one goes out", p)
def _():
    p.tap("Chat")
    robin.do("text Hello Jamie, can you read this?")
    p.find("can you read this?", 10, part=True)
    robin.mark()
    p.type(0, "Loud and clear")
    p.tap("Send")
    robin.hears(r"^text Jamie\|2\|Loud and clear")


@step("a private message from Robin opens its own tab", p)
def _():
    robin.do("pm Jamie|Only for you")
    p.tap("Robin", 10)
    p.find("Only for you", 10, part=True)
    robin.mark()
    p.type(0, "Got it")
    p.tap("Send")
    robin.hears(r"^text Jamie\|1\|Got it")
    p.tap("Channels")


@step("a poke shows, and goes away", p)
def _():
    robin.do("poke Jamie|Look here")
    p.find("Look here", 10, part=True)
    p.tap("Dismiss")
    p.gone("Look here", 8, part=True)


@step("Robin's window: volume, connection, poke", p)
def _():
    p.tap("Robin")
    p.find("Connection", 10)
    p.scroll_to("Ping")
    robin.mark()
    p.shot("person")
    p.d.swipe_ext("down", 0.3) if not p.sees("Poke") else None
    p.tap("Poke")
    p.type(0, "Knock knock")
    p.tap("Poke", last=True)
    robin.hears(r"^poke Jamie\|Knock knock")


@step("microphone and sound buttons reach the server", p)
def _():
    robin.mark()
    p.tap("Microphone")
    robin.hears("^updated Jamie .*client_input_muted=1")
    p.tap("Sound")
    robin.hears("^updated Jamie .*client_output_muted=1")
    p.tap("Sound")
    p.tap("Microphone")
    robin.hears("^updated Jamie .*client_input_muted=0")


@step("the Quick Settings buttons work over another app", p)
def _():
    p.sh(f"cmd statusbar add-tile {APP}/{CODE}.MicTile")
    p.sh(f"cmd statusbar add-tile {APP}/{CODE}.SoundTile")
    p.d.press("home")
    p.sh("cmd statusbar expand-settings")
    time.sleep(2)
    robin.mark()
    p.sh(f"cmd statusbar click-tile {APP}/{CODE}.MicTile")
    robin.hears("^updated Jamie .*client_input_muted=1")
    p.shot("quick-settings")
    p.sh(f"cmd statusbar click-tile {APP}/{CODE}.MicTile")
    robin.hears("^updated Jamie .*client_input_muted=0")
    p.sh("cmd statusbar collapse")
    p.open()


@step("a private message while another app is open: a notification, and a tap on it opens the chat", p)
def _():
    p.d.press("home")
    time.sleep(2)
    robin.do("pm Jamie|Are you still there?")
    p.sh("cmd statusbar expand-notifications")
    x, y = p.middle(p.find("Are you still there?", 15, part=True))
    p.shot("notification")
    p.d.click(x, y)
    time.sleep(2)
    p.find("Are you still there?", 10, part=True, app=APP)
    p.tap("Channels")


@step("Robin talks and Jamie's phone shows it", p)
def _():
    robin.do("talk 9000")
    p.talks("Robin", 9)
    p.shot("robin-talks")


@step("push-to-talk: Robin hears Jamie", p)
def _():
    p.tap("Settings")
    p.tap("Capture")
    p.scroll_to("Push-to-talk", part=True)
    p.tap("Push-to-talk", part=True)
    p.shot("settings-capture")
    p.back()
    robin.mark()
    n = p.find("Hold to talk", 8, part=True)
    x, y = p.middle(n)
    p.d.long_click(x, y, 2.0)
    line = robin.hears("^voice Jamie", 10)
    assert int(line.split()[-1]) > 40, line
    return line


def talk_by(how):
    p.tap("Settings")
    p.tap("Capture")
    p.scroll_to(how, part=True)
    p.tap(how, part=True)
    p.back()


@step("another app in front, then the screen off: heard both ways", p)
def _():
    talk_by("Continuous transmission")
    robin.mark()
    p.d.press("home")
    time.sleep(3)
    robin.do("talk 6000")
    time.sleep(3)
    behind = p.plays()
    p.sh("input keyevent SLEEP")
    time.sleep(5)
    robin.do("talk 6000")
    time.sleep(3)
    dark = p.plays()
    p.sh("input keyevent WAKEUP; wm dismiss-keyguard")
    p.open()
    talk_by("Push-to-talk")
    line = robin.hears("^voice Jamie", 10)
    assert behind and dark, f"playing behind another app: {behind}, with the screen off: {dark}"
    assert int(line.split()[-1]) > 500, line  # fifty a second, and it was more than ten seconds
    return line


@step("the talk button over another app", p)
def _():
    p.sh(f"appops set {APP} SYSTEM_ALERT_WINDOW allow")
    p.tap("Settings")
    p.tap("General")
    p.scroll_to("Push-to-talk over other apps")
    p.tap("Push-to-talk over other apps")
    p.back()
    p.d.press("home")
    time.sleep(3)
    p.shot("over-another-app")
    robin.mark()
    p.d.long_click(*p.overlay(), 2.0)
    line = robin.hears("^voice Jamie", 10)
    p.open()
    p.tap("Settings")
    p.tap("General")
    p.scroll_to("Push-to-talk over other apps")
    p.tap("Push-to-talk over other apps")
    p.back()
    assert int(line.split()[-1]) > 40, line
    return line


@step("every settings tab opens", p)
def _():
    p.tap("Settings")
    for tab in ("General", "Playback", "Capture", "UI", "Advanced"):
        p.tap(tab)
        p.shot("settings-" + tab.lower())


@step("About shows this version", p)
def _():
    p.scroll_to(f"Teamsheep {VERSION}")
    p.find("based on PocketTS", part=True)
    p.scroll_to("What's new")
    p.shot("about")
    p.tap("What's new")
    p.shot("whats-new")
    # This version isn't out yet when it's tried here, so the one on GitHub is older
    p.tap("Check for updates now")
    # GitHub answers sixty questions an hour from one address, and these machines share theirs: then the app says that
    said = "the newest version" if p.sees("You have the newest version.", 20) else p.find("GitHub didn't answer", 1, part=True)["text"]
    p.shot("whats-new-checked")
    p.back()
    return said


@step("the debug log can be turned on", p)
def _():
    p.scroll_to("Keep a debug log")
    p.tap("Keep a debug log")
    p.back()
    p.find("Robin", 5)


@step("the share window has size, frame rate, bitrate and viewers", p)
def _():
    p.tap("Share")
    p.tap("1080p")
    p.tap("60 fps")
    p.find("6750 kbit/s")
    p.shot("share-camera")
    p.tap("Screen")
    p.shot("share-screen")
    p.tap("Cancel")


@step("sharing the camera starts and stops", p)
def _():
    robin.mark()
    p.tap("Share")
    p.tap("Start")
    robin.hears("^stream-on Jamie", 25)
    time.sleep(4)
    p.shot("camera-live")
    p.tap("Stop", part=True)
    robin.hears("^stream-off", 15)


@step("the phone sideways and back", p)
def _():
    p.sh("settings put system accelerometer_rotation 0; settings put system user_rotation 1")
    time.sleep(2)
    p.shot("sideways")
    p.find("Robin", 5)
    p.sh("settings put system user_rotation 0")
    time.sleep(1.5)


@step("a short outage: the same connection goes on", p)
def _():
    since = p.now()
    robin.mark()
    p.sh("cmd connectivity airplane-mode enable")
    p.find("Connection lost", 12, part=True)
    p.shot("line-down")
    p.sh("cmd connectivity airplane-mode disable")
    p.gone("Connection lost", 20, part=True)
    p.find("Robin", 10)
    assert "Reconnecting" not in "".join(l for l in p.log().splitlines() if l > since), "it made a new connection"
    assert not any(l.startswith("left Jamie") for l in robin.lines()[robin.at:]), "the server saw Jamie leave"


@step("a long outage: back in the same channel, with the same name", p)
def _():
    robin.do("create Den")
    p.tap("Den", 10)
    robin.hears("^moved Jamie Den", 10)
    robin.mark()
    p.sh("cmd connectivity airplane-mode enable")
    time.sleep(32)
    p.shot("reconnecting")
    p.sh("cmd connectivity airplane-mode disable")
    p.find("Disconnect", 60)
    p.find(" ms", 60, part=True)
    for _ in range(12):
        where = robin.where()
        if re.search(r"Jamie@Den", where) and "Jamie1" not in where:
            return where
        time.sleep(3)
    raise AssertionError(where)


def leave_and_come_back():
    """Jamie leaves and connects again: what Robin saw of it."""
    robin.mark()
    p.tap("Disconnect")
    robin.hears("^left Jamie", 10)
    p.find("Connect", 10)
    p.scroll_to("Connect")
    robin.mark()
    p.tap("Connect", last=True)
    p.find("Disconnect", 40)
    came = robin.hears("^came Jamie", 10)
    time.sleep(3)
    return came, [l for l in robin.lines()[robin.at:] if l.startswith("moved Jamie")]


@step("a channel chosen in the list is where connecting goes", p)
def _():
    home = re.search(r"Robin@([^;]*?)(?: mic-off| sound-off|;|$)", robin.where())[1]
    p.hold("Den")
    p.tap("Join here when connecting")
    p.find("You join here when connecting", 5)
    p.shot("start-channel")
    p.tap("Close")
    p.find("You join here when connecting", 5)  # the pin in the list
    p.shot("start-channel-in-the-list")
    robin.mark()
    p.tap(home)
    robin.hears(f"^moved Jamie {re.escape(home)}", 10)
    came, moved = leave_and_come_back()
    assert came.endswith(" Den") and not moved, f"{came}; {moved}"
    return came


@step("no longer chosen: the server's default channel; or the last one, if that's wanted", p)
def _():
    p.hold("Den")
    p.tap("Don't join here when connecting")
    p.tap("Close")
    came, moved = leave_and_come_back()
    assert not came.endswith(" Den") and not moved, f"{came}; {moved}"
    p.tap("Settings")
    p.tap("General")
    p.scroll_to("Go back to your last channel")
    p.tap("Go back to your last channel")
    p.shot("settings-last-channel")
    p.back()
    robin.mark()
    p.tap("Den")
    robin.hears("^moved Jamie Den", 10)
    came, moved = leave_and_come_back()
    assert came.endswith(" Den") and not moved, f"{came}; {moved}"
    return came


@step("a chosen channel that's gone is said, and nothing else happens", p)
def _():
    p.hold("Den")
    p.tap("Join here when connecting")
    p.tap("Close")
    robin.mark()
    p.tap("Disconnect")
    robin.hears("^left Jamie", 10)
    robin.do("delete Den")
    time.sleep(2)
    p.scroll_to("Connect")
    robin.mark()
    p.tap("Connect", last=True)
    p.find("Couldn't join Den", 40, part=True)
    p.shot("start-channel-gone")
    p.tap("Close", last=True)
    return robin.hears("^came Jamie", 10)


@step("chosen with a password, and by a favourite", p)
def _():
    robin.do("create Vault|sheep")
    p.tap("Vault", 10)
    p.find("Remember the password", 10)
    p.type(0, "sheep")
    p.tap("Remember the password")
    p.shot("channel-password")
    p.tap("Join")
    robin.mark()
    time.sleep(2)
    assert "Jamie@Vault" in robin.where(), robin.where()
    p.hold("Vault")
    p.tap("Join here when connecting")
    p.tap("Close")
    # A favourite made now has the channel with it
    p.tap("Servers")
    p.tap("Add to favourites")
    p.find("Vault", 5)
    p.shot("favourite-with-its-channel")
    p.scroll_to("Save")
    p.tap("Save")
    robin.mark()
    p.tap("Disconnect")
    robin.hears("^left Jamie", 10)
    p.find("Favourites", 10)
    p.shot("favourites")
    robin.mark()
    p.tap("TeamSpeak 6 Server")
    p.find("Disconnect", 40)
    came = robin.hears("^came Jamie", 10)
    assert came.endswith(" Vault"), came
    return came


def new_folder(name):
    p.tap("New folder")
    p.type(0, name)
    p.tap("Create")


@step("a channel's files: a guest is told that the server says no", p)
def _():
    robin.do("create Arena")
    p.hold("Arena")
    p.tap("Files")
    p.find("This folder is empty.", 15)
    new_folder("Maps")
    p.find("The server doesn't let you do that here.", 5)
    p.back()


@step("a channel's files: a folder, a file sent there, and saved again", p)
def _():
    text = "Made up for this test. " * 4000
    open("/tmp/notes.txt", "w").write(text)
    run("adb", "-s", p.serial, "push", "/tmp/notes.txt", "/sdcard/Download/notes.txt")
    p.sh("content call --method scan_volume --uri content://media --arg external_primary", timeout=90)
    robin.do("admin Jamie")
    time.sleep(2)
    p.hold("Arena")
    p.tap("Files")
    new_folder("Maps")
    p.tap("Maps")
    p.find("/Maps")
    p.tap("Upload")
    p.shot("choose-a-file")
    p.tap("notes.txt", 15)
    p.find("Uploaded notes.txt", 20)
    p.find("notes.txt", 10)
    p.shot("files")
    p.tap("notes.txt")
    time.sleep(2)
    p.shot("choose-a-place")
    p.tap("SAVE" if p.sees("SAVE", 5) else "Save")
    p.find("Saved notes.txt", 20)
    # Android gives the second one another name
    same = p.sh("cd /sdcard/Download && ls && cmp notes.txt notes*1*.txt && echo the same")
    assert "the same" in same, same
    p.back()
    p.back()


@step("a TeamSpeak link: asked about, then straight into its channel", p)
def _():
    robin.mark()
    p.d.press("home")
    host, port = SERVER.split(":")
    p.sh(f"am start -a android.intent.action.VIEW -d 'ts3server://{host}?port={port}&nickname=Jamie&channel=Arena' {APP}")
    p.find("Arena", 10)
    p.shot("link")
    p.tap("Connect", last=True)
    robin.hears("^left Jamie", 15)
    came = robin.hears("^came Jamie", 30)
    assert came.endswith(" Arena"), came
    p.find("Disconnect", 20)
    return came


@step("leaving tells the server", p)
def _():
    robin.mark()
    p.tap("Disconnect")
    robin.hears("^left Jamie 8", 10)
    p.find("Connect", 10)


@step("opened again and swiped away: the server is told", p)
def _():
    p.tap("Connect", last=True)
    p.find("Disconnect", 40)
    robin.mark()
    w, h = p.d.window_size()

    def recents():
        # Until its buttons are there too, a swipe counts as a tap and opens the app again
        p.d.press("recent")
        p.sees("Screenshot", 8)
        time.sleep(1)

    recents()
    p.shot("recents")
    # Launchers differ in what they take for a swipe
    how = None
    for start, ms in ((0.6, 180), (0.7, 90), (0.5, 300), (0.75, 500), (0.45, 120)):
        p.sh(f"input touchscreen swipe {w // 2} {int(h * start)} {w // 2} {int(h * 0.01)} {ms}")
        time.sleep(2)
        if p.sees("Disconnect") and not p.sees("Screenshot"): recents()
        elif not p.sees("Screenshot"):
            how = f"from {start} in {ms} ms"
            break
    p.shot("swiped")
    if not how:  # the same as Android sees it: the app's task is gone from the list
        task = re.search(rf"taskId=(\d+):.*{APP}", p.sh("am stack list") or "") or re.search(rf"#(\d+) .*{APP}", p.sh("dumpsys activity recents") or "")
        p.sh(f"am stack remove {task[1]}; am task remove {task[1]}; cmd activity_task remove-task {task[1]}")
        how = f"the task {task[1]} taken out of the list"
    robin.hears("^left Jamie", 12)
    return how


robin.do("quit")
finish(p)
