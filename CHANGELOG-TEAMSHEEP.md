# Teamsheep for Android: changelog

What Teamsheep changes on top of PocketTS. PocketTS's own changes are in [CHANGELOG.md](CHANGELOG.md).

## 0.1.0-test4 (2027-01-02)

- **A private chat really is one:** right after you tapped Chat in someone's window, the app could show the channel's chat
  instead, and the whole channel got what you wrote. It happened when the phone was busy, for example while sharing the
  screen. Now the app goes to the private chat once it's there, and never to the channel's.
- **Ear buds in while you're connected:** the app went on recording and playing as it was set up for the phone's own
  microphone and loudspeaker, noise removal included. That can sound wrong, and crackle. Now both start afresh on the ear
  buds, and again on the phone when you take them out. Ear buds that need some seconds after connecting are waited for.
- **No crash when you leave with the camera on:** disconnecting while your camera's preview was on the screen could close the
  app.
- **A private message's notification opens its chat:** a tap on it used to open the app where you left it. Now you're in the
  chat with that person, as in Teamsheep for iPhone.
- **Messages while a stream plays in the small window:** a private message or a poke now comes as a notification there too.
  Before, the app took itself for being on screen, and you missed it. The same went for the first moments after leaving the
  app.
- **Old notifications go by themselves:** once the app is on screen, the notifications of messages and pokes are taken away.
- **Tried out on Android 17:** the whole test now runs on an emulated Pixel with Android 17, with its stricter rules for
  sound in the background switched on. Nothing in the app had to change for it.
- **A clearer debug log:** when something with a channel's files fails, the log now says what it was.

## 0.1.0-test3 (2027-01-02)

- **Choose the channel you connect to:** hold a channel in the list and tap "Join here when connecting". From then on you
  come straight into that channel, not into the server's default one. A pin in the list marks it, and the same menu takes it
  back. It works with and without a favourite. A favourite shows it under "Channel to join", where you can still type a name.
- **It finds the channel again:** also after it was renamed or moved. When it's gone, the app says so and you're in the
  server's default channel. A channel with a password needs its password remembered once, or the app asks for it.
- **Or always back to the last one:** Settings › General › Channels has "Go back to your last channel". It's off unless you
  turn it on. A channel you chose comes first.

## 0.1.0-test2 (2026-12-31)

- **Check for updates when you like:** a new button asks GitHub at once whether a newer Teamsheep is out. It's in the What's
  new window and under Settings › General › Updates. It says so when you have the newest version, or when GitHub doesn't
  answer. It works with the check at each opening turned off too, and tells you again about a version you said "Not now" to.

## 0.1.0-test1 (2026-12-31)

- **Teamsheep for Android:** PocketTS 1.11.1 with what Teamsheep added on the iPhone. It has its own name and icon, and
  installs beside PocketTS.
- **Its own version in the settings:** Settings › Advanced › About shows Teamsheep's version and build, and the PocketTS
  version it's based on. The debug log says the same.
- **Tells you about updates:** each time the app opens it looks for a newer Teamsheep, and a window tells you when there is
  one, with a button to download it. Settings › General turns that off.
- **Choose how your stream is sent:** the Share window has the resolution (480p, 720p, 1080p, 1440p or the source's own),
  the frame rate (5, 15, 30 or 60 pictures a second), the bitrate (500 to 10,000 kbit/s) and how many may watch. The camera
  and the screen each remember their own choices.
- **Your screen turns with the phone:** a shared screen takes the new shape when you turn the phone. Before, it became a
  small picture between black bars. On Android 14 and later the same goes for sharing a single app.
- **A still screen is seen at once:** whoever starts watching while nothing moves on your screen gets the picture within a
  second. Before, they saw nothing until something changed.
- **A stream without a picture starts over by itself:** it says "Connected, waiting for the picture…" until something is to
  be seen. If nothing comes, the app asks for the stream again, with another video format.
- **A share goes on when the phone's video encoder gives up:** it continues in a format the app makes itself.
- **Goes on over another network:** when the phone changes from Wi-Fi to mobile data, or loses the network for a few
  seconds, the same connection goes on. Before, it was lost and made again. "Connection lost" shows while nothing comes.
  The old network is used until the server answers over the new one, so nothing is cut off in between.
- **Comes back as you were:** a reconnect takes you to the channel you were in, gives you your name back when the server had
  called you "Jamie1", and keeps your whisper list. It waits as long as a TeamSpeak 6 server wants, which makes it quicker.
- **Messages aren't lost with the connection:** what you type while the connection is away stays in the box until it can be
  sent.
- **Your ping in the channel list:** the time to the server in milliseconds and the packet loss, in green, amber or red.
- **Other people's connection:** a person's window shows their ping, packet loss, time connected and data, as their app
  reports it.
- **Microphone and sound in Quick Settings:** two buttons to add to the panel you pull down from the top of the screen. They
  work over any app and on the lock screen.
- **Zoom into a stream:** on the full screen, pinch or double-tap to zoom in up to five times, and drag to move about. The
  microphone button is there too.
- **Four more sounds:** connected again after a lost connection, a private message, and someone put on or taken off your
  whisper list. Each has its own switch in Settings › Playback.
- **Reading back in the chat isn't disturbed:** new lines scroll into view only while you're at the end.
- **Voices catch up:** after the network stood still, people could be up to a second behind until they stopped talking. Now
  the app skips ahead.
- **Settings tabs open at their top:** not as far down as the last tab was scrolled.
- **Streams don't wait for each other:** when one connection failed, nobody could start, stop or join a stream for 20 seconds.
- **The debug log has its last lines:** the newest ones, a crash's own among them, could be missing when it was shared.
- **Nothing piles up:** each new connection left a little of the old one in memory for as long as the app was open.
