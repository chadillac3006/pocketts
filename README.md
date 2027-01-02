# Teamsheep for Android

An unofficial TeamSpeak 6 client for Android, with voice, chat and streams (watching and sharing).

Teamsheep is built from [PocketTS](https://github.com/KorppuJauho/pocketts) by KorppuJauho. It has everything PocketTS 1.11.1
has, plus what [Teamsheep for iPhone](https://github.com/chadillac3006/Teamsheep) added. It has its own name and icon and
installs beside PocketTS.

**Status:** test builds. Every build passes some 480 automated tests, and the finished app is used from front to back on an
emulated Pixel 11 Pro XL with Android 17 (and once more with Android 16) against a real TeamSpeak 6 server. An emulator has no
real microphone, camera or phone calls, so expect bugs there first.

[**Download**](https://github.com/chadillac3006/pocketts/releases) · [**Screenshots**](#screenshots) · [**Choose your channel**](#choose-your-channel) · [**Features**](#features) · [**Install it**](#install-it) · [**What's new**](CHANGELOG-TEAMSHEEP.md)

## Screenshots

A gaming community's evening: Nova flies cover while the rest of the squad fights on the ground, four of them stream, and
you watch from your phone. In the size of a Pixel 11 Pro XL. The server, the people and the game are made up. Tap a picture to
see it larger.

**Nova's stream, from the cockpit**

<img src="docs/screenshots/teamsheep/fullscreen.jpg" width="820" alt="Nova's stream over the whole screen: a spaceship's cockpit, firing at a bunker to cover the squad below">

**Sam's stream of the same moment, from the ground**

<img src="docs/screenshots/teamsheep/fullscreen-ground.jpg" width="820" alt="Sam's stream over the whole screen: the squad in front of the bunker, and Nova's ship firing from above">

| The squad, four of them live | Watching the pilot | Watching the ground team | Chat |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/teamsheep/server.png" width="200" alt="A gaming community's channels: seven people in one of them, four with a Watch button, two talking, a pin on the channel to join when connecting, and the ping at the top"> | <img src="docs/screenshots/teamsheep/stream.jpg" width="200" alt="The pilot's stream playing above the channels"> | <img src="docs/screenshots/teamsheep/stream-ground.jpg" width="200" alt="The stream from the ground playing above the channels"> | <img src="docs/screenshots/teamsheep/chat.jpg" width="200" alt="The channel's chat with a picture in it"> |

| Going live | You are live | One person | Connecting |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/teamsheep/golive.png" width="200" alt="Choices before going live: resolution, frame rate, bitrate, viewer limit, phone sound"> | <img src="docs/screenshots/teamsheep/sharing.jpg" width="200" alt="The screen is being shared, four are watching"> | <img src="docs/screenshots/teamsheep/person.png" width="200" alt="A person's volume, poke, chat, whisper and connection"> | <img src="docs/screenshots/teamsheep/connect.png" width="200" alt="Favourites in folders and the fields to connect"> |

| Your own background | Light theme | Settings | A newer version is out |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/teamsheep/background.jpg" width="200" alt="The channels over a background picture"> | <img src="docs/screenshots/teamsheep/light.png" width="200" alt="The channels in the light theme"> | <img src="docs/screenshots/teamsheep/settings.png" width="200" alt="Microphone settings: noise removal, voice activation, push-to-talk"> | <img src="docs/screenshots/teamsheep/update.png" width="200" alt="A window telling that a newer version is out"> |

| Version and source | What's new, and looking for updates |
|:---:|:---:|
| <img src="docs/screenshots/teamsheep/about.png" width="200" alt="About: Teamsheep's version, its build, and the PocketTS version it is based on"> | <img src="docs/screenshots/teamsheep/whats-new.png" width="200" alt="What's new in this version, with a button that checks for updates now"> |

## Choose your channel

A server puts everyone into its default channel first. Choose another one, and you come straight into that channel each time you
connect.

| 1. Hold the channel | 2. A pin marks it | Your favourite shows it | Or always the last one |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/teamsheep/start-channel.png" width="200" alt="Holding the channel Frozen Gate opens its window, with Join here when connecting"> | <img src="docs/screenshots/teamsheep/server.png" width="200" alt="The channel list: a pin beside Frozen Gate, the channel chosen"> | <img src="docs/screenshots/teamsheep/start-favourite.png" width="200" alt="Edit favourite: Channel to join is Frozen Gate"> | <img src="docs/screenshots/teamsheep/last-channel.png" width="200" alt="Settings, General: Go back to your last channel is on"> |

1. Connect to the server, then press and hold the channel you want.
2. Tap **Join here when connecting**. A pin marks the channel in the list.
3. Next time you connect, you come straight into it. To take it back, hold it again and tap **Don't join here when connecting**.

- **Favourites:** the channel is saved with your favourite for that server, under *Channel to join*. You can type a name
  there as well. It also works without a favourite.
- **A channel with a password:** tick **Remember the password** once when you join it. Otherwise the app asks each time.
- **Renamed or moved,** the channel is found again. If it was deleted, the app says so and you are in the server's default channel.
- **Always back to your last channel:** turn on *Settings* → *General* → *Go back to your last channel*. A channel you chose comes
  first.

## Features

**What Teamsheep adds to PocketTS**
- Choose how your stream is sent: resolution (480p to 1440p, or the source's own), frame rate (5 to 60), bitrate (500 to
  10,000 kbit/s) and how many may watch, for the camera and the screen each
- A shared screen turns with the phone, and is seen at once while nothing moves on it
- A stream that shows no picture starts over by itself; a share goes on when the phone's video encoder gives up
- The connection goes on when the phone changes from Wi-Fi to mobile data. After a real break you come back to your channel, with
  your name and your whisper list, and what you typed is still there
- [Choose the channel you connect to](#choose-your-channel), or always go back to your last one
- Your ping and packet loss in the channel list, and other people's connection in their window
- Zoom into a stream on the full screen
- Microphone and sound buttons for Android's Quick Settings
- Tells you when a newer version is out, each time the app opens
- More sounds, and many small things: see the [changelog](CHANGELOG-TEAMSHEEP.md)

**Voice**
- Voice activation, push-to-talk (on screen, over other apps, a hardware button or your headset's) or an always open microphone
- Echo and noise removal by the phone, and AI noise removal (RNNoise) on top if you want it
- A volume for each person, one for everybody, and one for your microphone
- Whisper to people or to a whole channel
- Loudspeaker, earpiece, headphones or Bluetooth. Keeps running with the screen off

**Streams**
- Watch screens and cameras: above the channels, in full screen, as a small picture, or in a floating window over other apps
- Share your screen with the phone's sound, or your camera: front, back or both at once, with zoom, focus, flashlight and ring
  light

**Chat and servers**
- Channel chat and private chat, pokes, pictures, and the channels' files. A tap on a private message's notification opens its
  chat
- Chat history kept encrypted on the phone
- Favourites in folders, TeamSpeak links and invites, server nicknames and the community servers
- Several identities, with import, export and security level
- For those the server lets: create, edit and move channels, groups, move, kick and ban

**On the phone**
- Dark and light theme, size, background picture, four places for the buttons, sound packs
- 15 languages. No account, no ads, no tracking ([privacy](PRIVACY.md))

## Install it

For Android 10 or later. It isn't in the Play Store: you install the APK yourself. No computer is needed, and unlike on an
iPhone it doesn't stop working after a week.

### On the phone (a Google Pixel, for example)

1. On the phone, open the [**releases page**](https://github.com/chadillac3006/pocketts/releases) in Chrome.
2. Under the newest *Teamsheep for Android*, open **Assets** and tap **Teamsheep-….apk**. If Chrome says the file might be
   harmful, tap **Download anyway**: it says that about every app from outside the Play Store.
3. Open the downloaded file, from the notification or from the *Files* app under *Downloads*.
4. The first time, Android says your phone isn't allowed to install unknown apps from this source. Tap **Settings**, turn on
   **Allow from this source** and go back.
5. Tap **Install**. If Play Protect wants to scan the app first, let it, then install.

### From a computer

1. On the computer, download the APK from the [releases page](https://github.com/chadillac3006/pocketts/releases).
2. Connect the phone with a cable, choose *File transfer* on the phone, and copy the APK to its *Download* folder. Go on with
   step 3 above.

With [Android's platform tools](https://developer.android.com/tools/releases/platform-tools) and USB debugging on, it's one
line instead: `adb install -r Teamsheep-….apk`

### From 2027 on

Google is bringing in a check of who made an app, also for apps from outside the Play Store. It began in September 2026 in
Brazil, Indonesia, Singapore and Thailand, and is to reach the rest of the world in 2027. Teamsheep isn't registered with
Google at the moment. Where the check applies, such an app needs Android's *advanced flow* (set up once in the phone's
settings) or a computer with `adb`. [What Google says about it](https://developer.android.com/developer-verification)

### The first start

1. Type a nickname and the server's address, and tap **Connect**. To come into another channel than the server's default one from
   then on, [choose it](#choose-your-channel).
2. **Allow the microphone**, or nobody hears you, and **notifications**, for private messages and the buttons for
   microphone, sound and disconnecting while another app is open.
3. **To share the screen or the camera,** tap the button with the screen in the header, choose, and tap **Start**. For the
   screen, Android asks once more whether to share one app or the entire screen.
4. **Buttons in Quick Settings:** pull down from the top of the screen twice, tap the pencil, and drag Teamsheep's
   *Microphone* and *Sound* up to the others.

### Updates

The app tells you when a newer version is out. To look yourself, press **Check for updates now** in *Settings* → *General*, or in
*What's new* (*Settings* → *Advanced*). Tap **Download**, and install the new APK over the old one. **Don't uninstall
the old one first:** installed over it, your identity, servers and settings stay.

### If something doesn't work

| When | Do this |
|---|---|
| "App not installed" | Another build with another key is installed. Export your identity (*Settings* → *General* → *Identities*), uninstall it, and install again |
| There is nothing to allow for *unknown apps* | *Settings* → *Apps* → *Special app access* → *Install unknown apps* → Chrome |
| It disconnects with the screen off | *Settings* → *Apps* → *Teamsheep* → *App battery usage* → **Unrestricted** |
| Others hear themselves | In Teamsheep: *Settings* → *Playback* → *Phone call*, or use headphones |
| A stream stutters | Choose 720p, 30 fps or a lower bitrate in the Share window |
| Something else | *Settings* → *Advanced* → *Keep a debug log*, do it again, and add the log to an [issue](https://github.com/chadillac3006/pocketts/issues). It leaves out server addresses, names and messages |

## For developers

The branch `teamsheep` is this app; `main` is a plain copy of PocketTS. The code keeps PocketTS's package names, so its
updates still merge. A daily check opens an issue here when PocketTS has a new release.

- [DEVELOPING.md](DEVELOPING.md): building (everything in Docker). `scripts/dev.sh test` and `scripts/dev.sh apk` work as in
  PocketTS.
- The workflow *Teamsheep* tests and builds every push. Run by hand with *publish*, it makes a pre-release with the version's
  part of [CHANGELOG-TEAMSHEEP.md](CHANGELOG-TEAMSHEEP.md).
- The workflow *Phone* tries the finished app out on emulators against a real server: every screen, streams between two
  phones, and a long evening with the memory looked at.

## Credits and license

Teamsheep stands on **PocketTS** by [KorppuJauho](https://github.com/KorppuJauho/pocketts) and
[everyone who helped](CREDITS.md). Nearly all of this app is their work. If you like it,
[thank PocketTS's author](https://buymeacoffee.com/jauho). Please report bugs of Teamsheep here, not there.

[GNU General Public License v3.0](LICENSE), the same as PocketTS: any version you share has to come with its source code under
the same license.

The PocketTS name and icon belong to its author, so Teamsheep uses its own. Teamsheep isn't affiliated with or endorsed by
PocketTS's author or by TeamSpeak Systems GmbH. TeamSpeak is their trademark.
