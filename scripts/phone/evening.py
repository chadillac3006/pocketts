"""A long evening in a short time: everything opened and closed over and over, with a look at the memory in between."""
import json, time
from phone import *
import hprof

p, robin = Phone("emulator-5554", "phone"), Robin()
APK = os.environ["APK"]
ROUNDS = int(os.environ.get("ROUNDS", "12"))
seen, counts, threads, files = [], [], [], []


def heap(name):
    """The app's objects, after Android cleaned up."""
    run("adb", "-s", p.serial, "root")
    time.sleep(1)
    p.sh(f"rm -f /data/local/tmp/h; am dumpheap -g {APP} /data/local/tmp/h", timeout=120)
    size = 0
    for _ in range(60):
        time.sleep(1)
        now = int(p.sh("stat -c %s /data/local/tmp/h 2>/dev/null").strip() or 0)
        if now and now == size: break
        size = now
    run("adb", "-s", p.serial, "pull", "/data/local/tmp/h", f"/tmp/{name}.raw", timeout=300)
    run("hprof-conv", f"/tmp/{name}.raw", f"/tmp/{name}.hprof", timeout=120)
    # The release's classes have short names: their own ones again
    own = {}
    for line in open(os.path.join(os.path.dirname(APK), "mapping.txt")):
        if line[0] not in " #" and " -> " in line:
            real, short = line.strip().rstrip(":").split(" -> ")
            own[short] = real
    return Counter({own.get(c, c): n for c, n in hprof.count(f"/tmp/{name}.hprof").items()})


def round_(n):
    # Chat, people, settings and turning the phone
    p.tap("Chat")
    for i in range(12):
        robin.do(f"text Round {n}, line {i}: the quick brown fox jumps over the lazy dog")
    p.find(f"Round {n}, line 11", 20, part=True)
    p.type(0, f"Read round {n}")
    p.tap("Send")
    p.tap("Channels")
    for _ in range(3):
        p.tap("Robin")
        p.find("Connection", 10)
        p.back()
    for _ in range(2):
        p.tap("Settings")
        for tab in ("Playback", "Capture", "UI", "Advanced"):
            p.tap(tab)
        p.back()
    robin.do("talk 3000")
    for turn in (1, 0):
        p.sh(f"settings put system accelerometer_rotation 0; settings put system user_rotation {turn}")
        time.sleep(1.5)
    # Away from the app and back
    for _ in range(2):
        p.d.press("home")
        time.sleep(1)
        p.open()
    # The camera shared and stopped
    robin.mark()
    p.tap("Share")
    p.tap("Start")
    robin.hears("^stream-on Jamie", 25)
    time.sleep(3)
    p.tap("Stop", part=True)
    robin.hears("^stream-off", 15)
    # Left, and connected again
    p.tap("Disconnect")
    time.sleep(8)
    p.tap("Connect", 10, last=True)
    p.find("Disconnect", 60)
    p.find("Robin", 20)


@step("opens and connects", p)
def _():
    p.fresh(APK)
    p.open()
    p.connect("Jamie")
    p.find("Robin", 15)


for n in range(1, ROUNDS + 1):
    @step(f"round {n}")
    def _():
        round_(n)
        time.sleep(3)
        m = p.memory()
        seen.append(m)
        threads.append(p.threads())
        links = p.sh(f"su 0 ls -l /proc/$(pidof {APP})/fd 2>/dev/null").split("\n")
        files.append(Counter(re.sub(r"[\d\[\]]+", "", l.split(" -> ")[-1])[:60] for l in links if " -> " in l))
        if n in (3, ROUNDS): counts.append(heap(f"round{n}"))
        return json.dumps(m)


@step("nothing piles up: screens, windows, threads, files")
def _():
    first, last = seen[2], seen[-1]
    more = {n: (threads[2][n], c) for n, c in threads[-1].items() if c > threads[2][n]}
    note = f"round 3: {first}; round {len(seen)}: {last}; more threads: {more}"
    open(f"{OUT}/threads.txt", "w").write("\n".join(f"{n}: " + " ".join(str(t[n]) for t in threads) for n in sorted(set().union(*threads))))
    open(f"{OUT}/files.txt", "w").write("\n".join(f"{n}: " + " ".join(str(f[n]) for f in files) for n in sorted(set().union(*files))))
    assert last["activities"] <= 1, note
    assert last["windows"] <= first["windows"] + 1, note
    assert last["views"] <= first["views"] + 30, note
    assert last["threads"] <= first["threads"] + 6, note
    assert last["files"] <= first["files"] + 15, note
    return note


@step("the memory settles")
def _():
    grown = seen[-1]["total"] - seen[2]["total"]
    note = "MB in all: " + ", ".join(str(m["total"]) for m in seen) + "; native: " + ", ".join(str(m["native"]) for m in seen) + "; java: " + ", ".join(str(m["java"]) for m in seen)
    assert grown < 8 * (len(seen) - 3), note
    return note


@step("no object of ours or WebRTC's is left behind")
def _():
    a, b = counts
    ours = lambda c: c.startswith(("io.github.korppujauho.pocketts", "org.webrtc")) and "$$" not in c
    # One more for each round is a leak; the chat's lines and the like may grow
    grew = {c: (a[c], b[c]) for c in b if ours(c) and b[c] - a[c] >= ROUNDS - 3 and "Chat$Entry" not in c}
    open(f"{OUT}/objects.txt", "w").write("\n".join(f"{a[c]} -> {b[c]} {c}" for c in sorted(b, key=lambda c: a[c] - b[c])[:80]))
    assert not grew, f"{grew}"
    big = sorted(((b[c] - a[c], c) for c in b), reverse=True)[:4]
    return "most grown of all: " + ", ".join(f"{c.split('.')[-1]} +{n}" for n, c in big)


robin.do("quit")
finish(p)
