# BlowTorch 2

[![F-Droid](https://img.shields.io/f-droid/v/com.resurrection.blowtorch2?label=F-Droid&logo=f-droid)](https://f-droid.org/packages/com.resurrection.blowtorch2/)
[![Latest GitHub release](https://img.shields.io/github/v/release/Taracair/BlowTorch2?label=GitHub&logo=github)](https://github.com/Taracair/BlowTorch2/releases/latest)
[![Discord: B.U.R.N.](https://img.shields.io/badge/Discord-B.U.R.N.-5865F2?logo=discord&logoColor=white)](https://discord.gg/AvyUUtRmtQ)
[![Ko-fi](https://img.shields.io/badge/Ko--fi-tip-ff5e5b?logo=ko-fi&logoColor=white)](https://ko-fi.com/taracair)
[![Unofficial fork](https://img.shields.io/badge/unofficial-fork-orange)](#credits-and-license)
[![MIT license](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)
![Vibe-coded](https://img.shields.io/badge/vibe--coded-app-7C3AED)

<p align="center">
  <a href="https://f-droid.org/packages/com.resurrection.blowtorch2/"><img src="https://f-droid.org/badge/get-it-on.png" alt="Get it on F-Droid" height="72"></a>
</p>

BlowTorch 2 is a MUD client for Android, built for playing on a phone.

It continues BlowTorch (Offset Null Entertainment, 2010–2018), which stopped
receiving updates and no longer installs on current Android. This fork keeps
the original engine (triggers, aliases, timers, Lua plugins and on-screen
buttons) and adds what touch play needs: gesture buttons, a map, gauges, word
suggestions and a chat drawer. It is an unofficial fork and is not affiliated
with the original authors.

- **User guide:** [docs/user-manual.md](docs/user-manual.md), also in the app under **Help**
- **Options reference:** [docs/options-guide.md](docs/options-guide.md)
- **Writing plugins:** [docs/plugin-authoring.md](docs/plugin-authoring.md)

## Install

Install from [F-Droid](https://f-droid.org/packages/com.resurrection.blowtorch2/)
or from [GitHub Releases](https://github.com/Taracair/BlowTorch2/releases/latest).
The two builds come from the same source but are signed with different keys,
so one cannot be installed over the other: Android only lets you switch
after uninstalling.

Requires Android 9 or later.

## Features

**Buttons.** A grid of on-screen buttons. Each button has a tap command, a hold
command and up to eight swipe commands, one per direction including the
diagonals. A button can open a group of further buttons, or switch to another
button set: a button with `.loadset combat` replaces the walking set with a
combat set in one tap. A button can also float over the game and the keyboard.

**Triggers, aliases and timers.** A trigger watches the game text and can
colour or hide a line, send a command, set a variable, play a sound, read the
line aloud, show a notification or copy the line to another window. An alias
expands what you type: with `kk = kill $1`, typing `kk goblin` sends
`kill goblin`. A timer runs commands on a schedule. Trigger scripts are Lua.

**Map.** Builds itself from room data the game sends (GMCP), or from your
moves when recording is on. `.map go` plus a room name walks you there. The
mapper is the newest part of the app and is marked experimental.

**Gauges.** Small bars, rings or countdowns over the game text, fed by GMCP,
a variable, a timer or a pattern in the text.

**Reading and typing.** Tap marked words to send a command. Extra windows for
channels or combat. Word suggestions from recent game text, a multi-line input
bar, command history, search in the scrollback, session logs, and hardware
keyboard shortcuts.

**Protocols.** TLS, GMCP, MCCP, MSDP, MSSP, MTTS, MXP, MCP, OSC 8 links and
NAWS.

**Starter Tutorial.** An offline practice world that teaches buttons, aliases,
triggers and timers and checks what you build. It is the Starter Tutorial row
on the server list; `.tutorial` opens the same lessons as a reading tour in
any world.

## Dot commands

A line that starts with `.` is handled by the app and is not sent to the game.
The same line works in the input bar or on a button, so a setting you change
often can be one tap away.

| Command | What it does |
|---|---|
| `.help` | List every dot command |
| `.options` | Open Options |
| `.font +2` | Make the game text larger |
| `.loadset combat` | Switch to the button set named `combat` |
| `.map go Temple` | Walk to the room named Temple |
| `.search goblin` | Find text in the scrollback |
| `.last` | Send the previous command again |
| `#5 north` | Send `north` five times |

To send a line that starts with a dot to the game, type two: `..look` sends
`.look`. The full list, with arguments, is in the
[user guide](docs/user-manual.md#built-in-commands).

## Privacy and permissions

BlowTorch 2 has no ads, analytics or accounts, and talks to no server of its
own.

Apart from the worlds you connect to, the only network request the app makes
on its own is an update check: a GET of GitHub's latest-release API with
`User-Agent: BlowTorch2`, at most once a day. It sends no game text and nothing
about you. The GitHub build has it on by default; turn it off under the
launcher's **⋮ → Check for updates**. The F-Droid build has it off, because
F-Droid handles updates. Test builds never check on their own. **Check for updates now** contacts
GitHub only when you tap it. The code is in
[UpdateChecker.java](BTLib/src/com/resurrection/blowtorch2/lib/util/UpdateChecker.java).
A world can ask the client to fetch a sound or an image; that request goes to
the address the world gives.

| Permission | Why |
|---|---|
| Internet | Connecting to games |
| Foreground service | Keeping the connection open with the screen off |
| Notifications (Android 13+) | Connection state and trigger alerts; optional |
| All files access | Optional. Makes the `/BlowTorch/` folder visible in a file manager. Without it, everything works from app storage, with import and export through the system file picker |
| Display over other apps | Optional. Only for buttons or gauges drawn over the keyboard |

The **Speak Out Loud** trigger action uses the phone's text-to-speech engine.
It needs no permission and cannot record audio. If nothing is spoken, the **?**
in the action's editor lists what to check.

Notes on launcher rows are stored as plain text on the device; do not keep
passwords there. Lua plugins run with the app's permissions, as in classic
BlowTorch, so install only plugins you trust.

Settings are written atomically, so a crash during a save cannot leave a
half-written profile. The full list is in
[docs/FDROID_README.md](docs/FDROID_README.md).

## Coming from classic BlowTorch

BlowTorch 2 has a different package name, so Android does not carry anything
over, and both apps can be installed side by side.

1. Export your settings from the old app, or keep a copy of its XML files.
2. Install BlowTorch 2.
3. Import the server list or a world's settings file from the launcher's ⋮ menu.

## Building

Requirements: Android SDK (compileSdk 36, minSdk 28), NDK r26 or later, JDK 17,
and `gcc` and `make` for the native LuaJIT build.

```bash
export ANDROID_HOME=/path/to/Android/Sdk
export NDK_HOME=$ANDROID_HOME/ndk/<version>
./build_ndk_libraries.sh
./gradlew :BT_Free:assembleProductionDebug
BT_LOCAL_SIGN=1 ./gradlew :BT_Free:assembleProductionRelease
```

Release APKs are unsigned unless `BT_LOCAL_SIGN=1` is set; F-Droid and CI sign
their own. Output goes to `BT_Free/build/outputs/apk/`.

| Path | Contents |
|---|---|
| `BTLib/` | Shared library: most of the code |
| `BT_Free/` | App module; bundled Lua plugins under `assets/` |
| `LuaJIT-2.0.5/`, `LuaJIT-2.1/` | Native LuaJIT for 32-bit and 64-bit (GC64) |
| `fastlane/`, `metadata/` | Store and F-Droid text |
| `docs/` | Architecture, plugin API, working notes |

`scripts/check.sh` runs every check that does not need a device; CI runs the
same script. The `production` flavor is `com.resurrection.blowtorch2`, the
`btTest` flavor is `com.resurrection.blowtorch2.test`. F-Droid builds
`production` only; see [docs/fdroid.md](docs/fdroid.md).

New to the code: start with [docs/architecture.md](docs/architecture.md).
Before changing it: read [docs/ORCHESTRATION.md](docs/ORCHESTRATION.md).

## Reporting bugs

Open an issue on [GitHub](https://github.com/Taracair/BlowTorch2/issues) with
your Android version, the steps that cause the problem and, if you can, the log
or crash report. Questions and discussion: the
[B.U.R.N. Discord](https://discord.gg/AvyUUtRmtQ) (BlowTorch Users Rogues' Network).

## How it is developed

BlowTorch 2 is vibe-coded: one person maintains it, and nearly all of the code
and documentation is written by an AI coding assistant. Every change is tested
on a physical phone, and the maintainer decides what ships and reads every bug
report.

## Credits and license

BlowTorch was created by Daniel Block and Offset Null Entertainment, LLC
(2010–2018). The MUD engine, the Lua plugin system, triggers and buttons come
from their work, and this fork exists because they released it under the MIT
license. The fork's changes use the same license; see [LICENSE](LICENSE).


Maintainer: [taracair@gmail.com](mailto:taracair@gmail.com)
