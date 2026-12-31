# Teamsheep for Android: changelog

What Teamsheep changes on top of PocketTS. PocketTS's own changes are in [CHANGELOG.md](CHANGELOG.md).

## 0.1.0-test1 (2026-12-31)

- **Teamsheep for Android:** PocketTS 1.11.1 with what Teamsheep added on the iPhone. It has its own name and icon, and
  installs beside PocketTS.
- **Its own version in the settings:** Settings › Advanced › About shows Teamsheep's version and build, and the PocketTS
  version it's based on. The debug log says the same, and the check for a newer version looks at Teamsheep's releases.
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
- **Comes back as you were:** a reconnect takes you to the channel you were in, gives you your name back when the server had
  called you "Jamie1", and keeps your whisper list. It waits as long as a TeamSpeak 6 server wants, which makes it quicker.
- **Messages aren't lost with the connection:** what you type while the connection is away stays in the box until it can be
  sent.
- **Your ping in the channel list:** the time to the server in milliseconds and the packet loss, in green, amber or red.
- **Other people's connection:** a person's window shows their ping, packet loss, time connected and data, as their app
  reports it.
- **Microphone and sound in Quick Settings:** two buttons to add to the panel you pull down from the top of the screen. They
  work over any app and on the lock screen.
