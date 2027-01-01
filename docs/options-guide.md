# Options (session)

In-game **Options** dialog groups (Program settings). A search field at the
bottom of Options filters as you type; tap a result to jump there and flash the matching row. A checkbox or a number on the hit changes that option without opening the page.

| Group | Purpose |
|-------|---------|
| **Window** | Drill in: **Text** (font, colours, wrap, light theme, timestamps, loupes, **Avoid buttons**), **Layout** (padding, scrolling, the keyboard, the ⋮ button), **Links**, **Input bar** (Edit and Send) |
| **Display** | Orientation, keep screen on, fullscreen, NAWS width/height, terminal size tip |
| **Typing** | The input bar: history, keep last, **Grow input bar** / `.wrap`, lowercase start, strip accents, hyphenation, Up matching the bar. Hardware keys are Typing → Hardware keyboard. Edit and Send are under Window → Input bar |
| **Suggestions** | Words the game just used. Four section titles stay on that page |
| **Gestures** | Screen-wide swipes on the game text (`.gesture`) |
| **Panes** | Extra text windows, gauges, the prompt line, floating buttons |
| **Chat** | Unread mark on ⋮, a line in the game window, Android notifications, keep-at-most-N messages |
| **Sound** | The bell, trigger sounds, and silence while you type |
| **Connection** | Reconnect, Wi-Fi, encoding, echo, the session log, persistent connection |
| **Protocols** | **Use GMCP / Use MCP / Use MXP** and Debug telnet on the page; **GMCP**, **MCP**, and **Telnet** drill in |
| **Mapper** | Enable, follow, float, opacity, recording, path auto-send, Use GMCP room sync, **Configure room sync…**. Regex, toolbar, levels, and move effects sit at the bottom |
| **Device** | Shake, light, battery, and the variables triggers can read |
| **Files** | Import, export, reset, and where settings files go |

Plugins add their own pages last, only while that plugin is loaded:
**Button** (`button_window`) and **Starter Tutorial** (`starter_tutorial`) in the
Free build — both below.

## Extra text windows

Under **Options → Panes → Extra text windows**:

| Option | Notes |
|--------|--------|
| **Enable extra text windows** | Master switch for overlays (slot definitions kept when off) |
| **Manage windows…** | List / add / delete / edit name, title, mode (`drawer_top` or `float`), height, opacity, **scroll speed**, **show title bar**, **show resize grip ◢** and **close button ✕** (floating only, all on by default; hiding the bar or the grip keeps the window draggable and resizable), visibility, **GMCP modules** (checkboxes + advanced CSV). Warns if Use GMCP is off. |
| **Windows JSON** | Advanced: raw JSON array of slots (prefer Manage windows…) |

Slot **name** is the public id shared with gag/replace retarget, Lua
(`CreateTextWindow`, `NoteToWindow`, `AppendLineToWindow(windowName, line)`),
and `.window`. Max 8 slots; reserved names: `main`, `mainDisplay`, `button_window`.

**Scroll speed** is per window. The first choice, *Same as main window*, is the
default and follows **Options → Window → Layout → Scroll sensitivity** (and **Android
fling?** when that is on) — so that one setting still steers every extra window
at once, and a slot only breaks away when you set it to something specific.
Changing it applies immediately; you do not have to reopen the window.

**GMCP routes:** in Manage windows, pick modules (or advanced CSV e.g. `Char.Vitals, Comm.*`).
Inbound packets for those modules appear as `[GMCP] …` in that pane and are
**not** also echoed into main when **Show GMCP in game window** is on. Optional
custom formatting still uses a `%Module` literal trigger + `NoteToWindow`
(see user-manual). In-band MUD text is separate — gag it if needed.

## Widgets

Under **Options → Panes → Widgets**:

| Option | Notes |
|--------|--------|
| **Manage widgets…** | List / add / delete overlay gauges (HP, mana, cooldown). Same ids as `.widget` / `.gauge` (lowercase `a-z` `0-9` `_`, max 12). Shape, colour, source (GMCP / MCP / variable / regex / timer / manual), tap and eight-way swipe, size, IME (stay / hide / overlay). Long-press (~½ s) edits (move/resize); tap leaves edit. Definitions stay if you hide one. |

`.widget` (and `.gauge`) is the typed command list — see the user manual.
Typical first pair: `.widget add hp ring` then `.widget source hp gmcp Char.Vitals.hp Char.Vitals.maxhp`.
No GMCP? `.widget source hp mcp hp maxhp`, Set Variable then `.widget source hp var hp maxhp`, or `.widget source hp regex "HP: (\\d+)/(\\d+)"`.
GMCP sources need **Use GMCP** on (off for new worlds). MXP `<GAUGE>` does not create a widget.

## Chat

Under **Options → Chat**. Own lines from Send are never announced.

| Option | Default | Notes |
|--------|---------|--------|
| **Unread mark on ⋮** | on | Disc on the overflow button while a conversation has unread messages and the drawer is closed |
| **New-message line in the game window** | Off | Off, every new line, or a digest. Digest waits the interval, then the cyan line is how many arrived (not only the first) |
| **Digest interval (seconds)** | 60 | Wait between digest lines. Also used for Android notification sound when the line mode is Off |
| **Android notification for new chat** | off | Master switch. Each conversation picks Tells / Channels / Auction / Other in chat ⚙ (four system channels, not one per name). Tune sound in Android Settings. Chat used to share the alerts channel with the bell — re-tune after this update. Tap opens that conversation. Count updates on every new line; sound follows Every, or once per digest window |
| **Keep at most this many chat messages** | 4000 | Oldest lines drop first, across every conversation. 0 = no practical limit (hard stop 50000) |

## Shared storage layout (`/BlowTorch/`)

Default for import/export, backups, launcher lists, session logs, maps, and app/GMCP logs is **outside** `Android/data`:

```text
/storage/emulated/0/BlowTorch/
  settings/       # session Import/Export settings (default)
  backups/        # launcher Backup All Settings
  launcher/       # server list export/import
  maps/           # Mapper JSON maps (.map export / autosave)
  session_logs/   # incremental game .txt logs
  logs/           # blowtorch2.log (errors), gmcp.log (when Log GMCP is on)
```

`gmcp.log` is a separate file on purpose: a busy world sends GMCP constantly,
and mixing it into `blowtorch2.log` used to push the crash history out of the
file you actually want after a crash. Both rotate at 2 MB.

On Android 11+ this needs **All files access** once: **Options → Files → Manage storage access** (opens the system permission screen). Without it the app falls back to `Android/data/…/files/BlowTorch/` with the same subfolders.

## GMCP

GMCP is an optional structured out-of-band channel (telnet option 201). **Use GMCP**
starts **off** for new worlds (existing profiles that never saved the key keep it on).
Enable it under Options → Protocols. Use **Manage modules…** (under Options → Protocols → GMCP) to pick what goes in
`Core.Supports.Set` (built-in, seen this session, catalog). Nothing auto-enables
from traffic. **Supports string (advanced)** is the raw list if you prefer editing
it by hand. **Log GMCP** writes the handshake and every packet to
`/BlowTorch/logs/gmcp.log` (and to the session log when that is enabled). This
is the reliable way to find out what a world really sends — text copied out of
the game window can pick up escaping on the way and is not proof of what was on
the wire. Passwords in `Char.Login.Credentials` are redacted before writing.
**Suggest modules when seen** (off by default) can toast when the server sends a
module you have not enabled. **Show GMCP in game window** (or `.gmcp feed on`)
echoes live IN/OUT packets in the mud window — noisy, but the fastest way to see
what your MUD actually sends. `.gmcp sniff on` prints the absolute path in-game;
Overflow → Crash report → Show log to view. Dot helpers: `.gmcp ask`,
`.gmcp enable|disable`, `.gmcp renegotiate`, `.gmcp feed` (see Help / user-manual).

Native handlers: **Char.Login** (primary launcher account login/password; if none
stored, sends empty `Char.Login.Credentials {}` so the MUD falls back to in-band
login — required on some MUDs),
**Client.Map** (the game's own map, `.map game`) and **Client.Media** (sound/music). `Client.Media.Stop` with no name/type/tag/key
filters (including `{"fadeaway":true}` alone) stops all tracks; fade only when
`fadeaway` or an explicit `fadeout` is sent. Audio is also hard-stopped on
disconnect and when the app is swiped away from Recents (service may stay for
persistent connection).

## MCP

Mud Client Protocol — in-band `#$#` messages, used by a number of MOOs.
**Not** the same as GMCP. **Use MCP** under **Options → Protocols**. Details under **Options → Protocols → MCP**. All advanced
flags default off except omit-from-output (hides `#$#` even when Use is off) and auto-negotiate:

| Option | Default | Notes |
|--------|---------|--------|
| **Use MCP** | off | Handshake + package negotiate |
| **Manage packages…** | — | Checkbox UI for `mcp-negotiate-can` |
| **Packages string (advanced)** | negotiate + hellmoo + simpleedit + displayurl + ping + cord + vmoo | Raw list |
| **Log MCP** | off | Session log + logcat; also `.mcp sniff`. Still logs when Use MCP is off |
| **Show MCP in game window** | off | Also `.mcp feed` |
| **Omit MCP lines from output** | on | Hide `#$#` from scrollback even when Use MCP is off |
| **Auto-negotiate packages** | on | Send can/end after `#$#mcp` |

Native handlers: **dns-org-hellmoo-status** (`.mcp vitals`), **simpleedit** (edit dialog),
**displayurl** (open browser), **ping** (auto-reply), **mcp-cord**, **vmoo-client**.
Lua: `Send_MCP_Packet`, `Get_MCP_Status`, triggers `@message-name`.
Helpers: `.mcp ask`, `.mcp cord …`, `.mcp ping`, `.mcp client`, `.mcp send`.

## Protocols and Telnet

**Use GMCP / Use MCP / Use MXP** sit together under **Options → Protocols**. `.protocols` reports what this world offered versus what is on; `.protocols enable` turns on offered-but-off switches.

**MTTS, MSDP, MSSP and MCCP** sit under **Options → Protocols → Telnet**. **MTTS and MCCP
are on by default; MSDP and MSSP are off** — enable those only if a MUD needs
them. Reconnect after changing any of these:

| Option | Default | What it does |
|--------|---------|----------------|
| **Use MTTS** | **on** | TTYPE always follows [MTTS](https://mudstandards.org/mud/mtts): name → `ANSI-256COLOR` (or `ANSI` if off) → `MTTS <bits>`. On = bits **269** (ANSI+UTF-8+256+truecolor); off = bits **1** (ANSI only). Reconnect after changing. |
| **Use MSDP** | off | Out-of-band variables (option 69). Two-way, unlike MSSP: most servers send nothing until you ask, so use `.msdp list`, then `.msdp send <var>` or `.msdp report <var>`. `.msdp` alone dumps the cache |
| **Use MSSP** | off | Server listing/status (option 70); dump with `.mssp` |
| **Use MCCP** | **on** | MUD Client Compression Protocol v2 (option 86). Saves bandwidth and is invisible when it works. If decompression fails, the client says so, drops compression for that connection and reconnects once without it — one shot, not a reconnect loop. Turn it off for a server whose compression misbehaves |
| **Use MXP** | **on** | Under **Protocols**, not Telnet. MUD eXtension Protocol (option 91). Clickable SEND / menus / EXPIRE, colours, SOUND/MUSIC (local file or `http(s)` `U=`, same player as Client.Media). No images, no `SCRIPT`/`RELOCATE`. MXP `GAUGE` writes session variables and does not mint a `.widget`. Reconnect after changing. `.mxp on\|off`. `.probe mxp` dumps a sample |
| **Log MXP** | off | Handshake notes in the session log and logcat |
| **Show MXP in game window** | off | Echo parsed MXP into the game window (debug) |

When one is off, BlowTorch answers `DONT` so the server should not send that
channel. Parse errors never disconnect — the packet is ignored.

## Telnet ECHO and the masked input bar

There is no option for this: a MUD asks for a password by taking echoing over
(telnet option 1). While the server holds it, the input bar masks what you type
and the text is kept out of the session log; it unmasks when the server hands
echoing back, or on a disconnect. `.echo on` / `.echo off` is the manual
override for a server that takes echo and never returns it, and the next change
from the server wins over the command.

Not the same as **Options → Connection → Local echo**, which decides whether your
own commands are printed into the game window at all.

## Mapper

Session group **Options → Mapper** (also overflow → **Map** / `.map`). Policy, match by room number, absolute coordinates, auto-grow, and create-exit neighbors are edited in **Configure room sync…**. They are not separate rows.

| Option | Notes |
|--------|--------|
| **Enable mapper** | Master switch for the built-in map module |
| **Prefer floating window** | Default float vs fullscreen when opening |
| **Opacity** | Overlay transparency |
| **Recording default** | Seed for new sessions (live toggle is still Rec / `.map record`) |
| **Follow player** | Camera tracks current room |
| **Path auto-send** | If on, `.map goto` sends the path; if off, prints only |
| **Use GMCP Room** | Sync from `Room.*` when GMCP is on (independent of Record/Draw) |
| **Configure room sync…** | Auto-grow, match by `num`, absolute coords (off by default), create exits |
| **GMCP: auto-grow map** | Create rooms/exits from Room.Info; off = follow existing by number only |
| **GMCP: match by room number** | Prefer `num`/`id`/`vnum` as tile identity. Leave on where the world sends one — it is the only stable identity there is. With it off, or on a world that sends no room number, the mapper falls back to the tile the walk points at, which is reliable for walking but cannot recognise a room you arrive at some other way |
| **GMCP: use absolute coordinates** | Place at x,y only when ≤1 cell away; off = grow beside previous |
| **GMCP: create exit neighbors** | Create/link missing exits; vnum stubs until visited; never deletes exits |
| **Auto reverse links** | Suggest opposite exits when linking |
| **Accept one-way specials** | ON = recording `out`/`enter` always makes a new tile. OFF (default) = if exactly one room already leads into Here, link the special back there. Also **Build → 1-way** |
| **Level-up commands (CSV)** | Moves that go to the floor above (`u,up,climb,ascend` default): while recording, and when a new room arrives after one from the game text or GMCP without z. Clear Up+Down to never auto-create levels |
| **Level-down commands (CSV)** | Moves that go to the floor below (`d,down,descend` default), same rules |
| **Toolbar actions** | Legacy CSV (still stored); map chrome uses the **Nav / Floors / Edit / Map / View** radial chips instead of the bottom strip |
| **Capture title regex** | Regex for `.map capture` and the Capture dialog title field (`mapper_capture_title_regex`). Group 1 when present; else whole match. Default: `^([A-Z].*)$` |
| **Capture exits regex** | Regex for exits field (`mapper_capture_exits_regex`). A group named `exits` when present, else group 1 (e.g. after `Exits:`); a group named `move` is the direction walked. Default: `(?i)exits?:\s*(.*)` |
| **Capture room ID regex** | For worlds without GMCP (`mapper_capture_id_regex`). A matching line (group 1 = unique room id) maps the room from text, using the two regexes above for the lines after it. Empty = off (default). Leave Record off while it is set |

Maps are stored as JSON under `/BlowTorch/maps/`. See Help → Mapper for Browse|Edit,
**Nav/Floors/Build/File** radials, Draw/Links/Paths, tile-anchored levels (List
browser, ▲/▼/◆ badges, ↑/↓ nests), the movement lexicon (`.map dirs`), and the
full `.map` command list. Capture uses **Options → Mapper** regexes via
`.map capture preview|apply`, or `.map capture` for a one-off edit of those
patterns.

## Bold from the world

**Options → Window → Text → Heavier MUD bold (SGR 1)** is off by default. When on, a world `[1m` still uses the bright palette and also redraws heavier (the same overlay as trigger Color Bold). Glyphs can spill; bold can look messy.

## Session log

- Enable: **Options → Connection → Log session to file**
- Blank directory = `/BlowTorch/session_logs/`. Use **Browse…** for SAF or an absolute path.
- Incremental plain text of **incoming game output** (ANSI stripped). Tick
  **Include local echo in session log** to also append what Local echo paints
  in the window (what you typed and saw locally). Passwords stay out while the
  server is echoing. Off by default.
- Files are named `{profile}_{yyyy-MM-dd}.txt` (one file per world per local
  day). Reconnects, option re-applies, and later sessions the same day append.
  Older `{profile}_{yyyy-MM-dd_HH-mm-ss}.txt` leftovers still list in Search.
- Writes are **near-live**: kept in an open stream, flushed about every **0.75s** or
  **4 KB**, plus **fsync** so other apps see growth; also flushed on disconnect.
  Not delayed until you leave the game.
- Disconnect writes `client disconnected at HH:mm:ss`; connect writes
  `client connected at HH:mm:ss`. Local midnight while still connected rolls
  into the next day's file.
- **Log MCP / Log GMCP / Log MXP** write protocol traces into that same
  file as `--- HH:mm:ss MCP IN … ---` (and GMCP/MXP). MCP is recorded even
  when Use MCP is off (Omit still hides `#$#` from the game window). GMCP
  also has `logs/gmcp.log`.
- Tip: check the `client connected at … → /path/...` marker at the top of a new
  day's file so you open the log that is actually being written (do not edit that
  file in another app while playing).

## Background connection / battery

- **Keep wifi alive** (Connection) holds a Wi‑Fi lock while connected (`WIFI_MODE_FULL_HIGH_PERF`). Does nothing on mobile data.
- **Keep CPU awake** (Connection, default on) holds a partial CPU wake lock while this world is connected, handshaking, or waiting to reconnect. Off saves some battery, but `.wait`, triggers and timers may not fire on time with the screen off. Other worlds that still have it on keep the lock. The duration ticker does not drop that lock.
- **Notification stack** (Connection, default **One stack**) puts the connection, trigger alerts and chat in one shade group. **Separate bars** gives connection, alerts and chat each their own bar. With several worlds open, the world you are in decides. A trigger set to **Spawn new** stays on its own bar either way. The group header goes away when that stack is empty. The connection row is not the header, so its server buttons stay on the expanded notification.
- **Battery optimization…** opens the system exemption flow; a one-shot dialog
  also appears when you are connected if BlowTorch is still battery-optimized.
- Connection duration is shown on the ongoing notification and launcher rows.

## Device (the phone's own sensors)

Not the same thing as button gestures: swipes, holds and chrome bindings live in
the **button editor**. This group is about hardware readings — proximity,
motion, light, charger, headphones, battery, screen, rotation — offered to triggers,
conditions and timers.

| Option | Default | Notes |
|--------|---------|--------|
| **Device state as variables** | off | Keep `device.facing`, `device.screen`, `device.headphones`, `device.charging`, `device.battery`, `device.covered`, `device.light` up to date as session variables. With it off nothing is registered and a condition testing one is *false*, never true |
| **Sensors…** | — | The list screen, built like the Alias / Trigger / Timer chooser: readings grouped under *A hand over the screen*, *Movement*, *Light* and *Headphones, charger, battery, screen and rotation*, each row one line of what it is or what already answers it. Tapping a row opens the trigger editor; **Test** opens a live probe. A power button at the top silences every reading in this world (`.sensor all off`); the same power button as on a trigger, on a row that already has a command, turns that reading off without opening it. **Record a shake…** stores a movement on this phone (three or more lines, a closeness slider, toward-you as well as across the screen). The pattern box for that command is grey. **Use my shakes** greys left/right/up/down and they stay quiet, and `pat:` patterns stay quiet, in this world; Shake the phone keeps its own power button. Readings this handset cannot provide fold away under *Not available on this phone*, still tappable, because a profile is shared with people whose phones do have them. The `?` in the button bar is what the screen is for; which chip provides a reading is `.sensor caps`, not the row |
| **Test** (on a row) | — | Watches the sensor while you do the gesture and says whether the phone saw it — the question `.sensor fire` cannot answer. Runs in the UI process and releases every listener when it closes. Near/far, which way up, the one-shot sensors and the system events get a verdict from the same shared code the real detector uses; **shake** and the two **light** readings show the raw number instead, because their thresholds are calibrated and kept by the service process. Where a reading has an enabled trigger the probe also offers **Run the actions**, which is `.sensor fire` |
| **Calibrate shake…** | — | Two measurements (shaking, then walking) and it picks a threshold between them; refuses when they overlap. Kept with the phone, never exported |
| **Calibrate light…** | — | Tap once somewhere dark and once somewhere bright. Lux is not comparable between phones or rooms, so this is the only way "dark" can mean yours |
| **Battery low threshold…** | 20 / 35 | Two percents: Low (`batterylow` fires once when charge crosses down through it) and Recover (`batteryok` once when it crosses back up). Recover must be at least Low+5 so 19–21% cannot flap. Kept with the phone, never exported |
| **Movement sensors with the screen off** | off | Off means shake / wave / face-down do nothing while the display sleeps, so a pocket cannot fire them |
| **Movement sensors while the app is in the background** | off | The same while another app is on top or BlowTorch is in Recents |

Both movement switches cover **movement** readings only. Headphone, charger,
battery, screen and rotation readings keep working regardless — muting speech when the
jack comes out has to work precisely when you are not looking at the screen.

`landscape` / `portrait` fire when the screen actually turns. The orientation
the phone already has when you bind the reading is not a fire — turn it the
other way, then back.

A shake pattern is several direction shakes in order. `.sensor pat:lr look`
sends `look` after a shake left and then a shake right. Letters are `l` left,
`r` right, `u` up, `d` down, two to eight of them. Each shake is as hard as
Shake, and the next one has to come within 2.5 seconds. `.sensor` is written
`pat:lr`. The trigger editor stores the literal pattern `!pat:lr`. The game
receives `look`. **Use my shakes** keeps these quiet. A phone without linear
acceleration only fires Shake.

A sensor trigger is **not aimed at one world**: it fires in every world you have
open, so with two MUDs connected one shake sends its command twice.

From the input bar the same ground is `.sensor` (`caps`, `<reading> <command>`,
`fire <reading>`, `watch on|off`, `threshold …`) and `.probe sensors`.

## Menu button, reconnect, and files

- **Overflow button corner** (Options → Window → Layout) — which corner the gameplay **⋮** sits in.
  Bottom right is the default (above the input bar). Bottom left stays above
  the input bar on the other side. Top corners sit under the status bar and
  do not rise with the keyboard. The editor strip (Undo / Done) follows; the
  jump-to-live chevron stays bottom-right.
- **Overflow button opacity (%)** / **Overflow button background** /
  **Overflow button ring** — how that **⋮** is drawn. Fade it down when it
  sits over text you want to read, drop the disc to uncover what is behind it,
  or keep a ring with no fill. Opacity stops at 15% on purpose: the button
  keeps its whole 48dp tap area however faint it looks, and an invisible ⋮ is
  a corner of the screen that quietly eats taps.
- **Persistent connection** (Options → Connection) — only with **Auto reconnect** on: after a
  brief network loss wait for connectivity before retrying, and treat a
  peer close as a flap. Does not retry on its own, and does not change the
  **Auto reconnect tries** number.
- **Export settings** / **Import settings** (Options → Files) — setup and migration jobs rather
  than things you reach for mid-session; they sit beside the storage settings
  they depend on. **Reset settings** is here too (throws away this world's
  settings after a confirm).

## Avoid buttons

Under **Options → Window → Text → Avoid buttons**. Off by default. ASCII maps and cell graphics may break. `.avoidbuttons`.

| Option | Default | Notes |
|--------|---------|--------|
| **Wrap around buttons** | off | Game text wraps around the grid pad and floating buttons instead of drawing under them. `.avoidbuttons on\|off` |
| **Flow** | Sides | Sides is one solid hole. Between puts letters in the gaps. The strip past the rightmost button is unused only when the row has two separate groups; buttons that touch are one group, so a left-hand pad still has the page beside it. What does not fit on that row is dropped. If the line does not fit beside the buttons, `.width` over 100 widens the canvas and you drag sideways. `.avoidbuttons sides` or `between` |
| **Break** | Letters | One character at a time, or a whole word kept on one side. `.avoidbuttons letters` or `words` |
| **Margin (px)** | 0 | Extra pixels around every button hole (0–200). `.avoidbuttons margin N`. On a button's Advanced tab, Extra margin is added on top, and that button can stay a hole when this is off, or let text draw under it when this is on |

## Button (plugin `button_window`)

Appears while the button plugin is loaded, which in the Free build is always —
it cannot be disabled or deleted.

| Option | Default | Notes |
|--------|---------|--------|
| **Show gesture hints** | on | Draw swipe arrows, hold (**H**) and accordion chevrons on the tiles. Off is a cleaner pad you have to remember. The same switch is in Edit mode under the gear, as **Markings on buttons**, which is where to look on a profile too old to have this row. It is the master: with it off nothing is drawn anywhere, and with it on each button may still opt out in its own Swipe tab |
| **Offer button layout wizard** | on | Show the pack picker once after connect on a new profile. Cleared when you finish, skip, or start clean; turn it back on to see the prompt again |
| **Load button set from wizard** | — | Opens the wizard right now, at any time. Same as `.layoutwizard`. First launch can start with no buttons. Writes only the sets you name; removes nothing |
| **Icon folder** | — | Opens the system folder picker. Commands look up an icon file by name in that folder. One folder for the whole app. Same as `.icon folder` |
| **Button size** | Comfortable | Compact / Comfortable / Large / Extra large / **Fit to screen**. Picking one resizes the **current** set immediately, keeping its arrangement — tile size and grid spacing move together, so a compass rose stays a rose. Also becomes the wizard's default |
| **Layout template** | Compass | Compass / Newbie / Combat / Explorer / Social. Only chooses which pack the wizard offers first — **it installs nothing on its own** |
| **Button roundness** | 6 | Corner radius of a tile (key is `roundess`, spelled that way on disk) |
| **Haptic feedback on editor launch / on press / on flip** | — | Three separate dropdowns |
| **Button label font** | Android default | List of built-in faces. A font file below replaces the list |
| **Button label style** | Bold | Regular / Bold / Italic / Bold Italic. Bold keeps existing labels heavy |
| **Button label font file** | empty | A `.ttf` or `.otf` path. Empty uses the list. A missing file keeps the default face |
| **Button label horizontal / vertical** | Center | Where the label sits, unless that button overrides it on the Advanced tab |

A short tap on empty grid in Edit buttons still makes a new tile. Long-press an
empty cell pastes copied buttons. The old **Automatically create buttons** /
**Automatically launch editor** rows are stripped on connect if a profile still
had them.

The Compass pack's rose sits **bottom-right** on a new layout (thumb reach).
A new profile starts with no pad; **Start clean — no buttons** keeps it that
way. Left / center / right in the wizard still wins.

Both dropdowns used to be free-text fields. A profile keeps whatever option
*type* it was created with, so an older profile is migrated to the dropdown on
the first connect after upgrading, carrying its previous value across.

## Starter Tutorial (plugin `starter_tutorial`)

| Option | Default | Notes |
|--------|---------|--------|
| **Show welcome on connect** | off | Print a short welcome tip when connecting to a normal MUD. The **Starter Tutorial** launcher entry always opens the full guide regardless |
| **Tips while playing?** | off | When you type a `.command` on a real MUD, print a short reminder of what it does. `.tips on` (once per command this session), `always`, or `off`. `.tutorial <topic>` still opens any lesson without this |

`.tutorial done` clears Show on connect too. The plugin can be toggled off in the Plugins
list but not deleted.

## Storage

- **Manage storage access** grants All files access and creates the `/BlowTorch/` tree.
- **Default settings directory** (Files): blank = `/BlowTorch/settings/`.
- **Export settings** / **Import settings** (Files): SAF pickers plus default-directory actions.
- Launcher **Export Server List** / **Backup All Settings** use `/BlowTorch/launcher/` and `/BlowTorch/backups/`, with SAF **Choose location…** as an alternative.
- `.settings` from the input bar is the no-cable route to the `.bak` copy kept beside this world's settings file in private app storage, refreshed on every save: `.settings` names the file and the date and size of the kept copy, `.settings backup` saves now and refreshes it, `.settings restore` puts it back and reloads. For a copy you can move off the phone, use Export or the launcher's **Backup All Settings** instead.

## Launcher (server list)

Toolbar **⋮** menu (About moved here; bottom **New** only):

| Menu item | What it does |
|-----------|----------------|
| **Import Server List** | A server list asks whether to add the ticked servers (a name already here becomes Name (2), then (3); a number is skipped when it would open another world's settings) or to replace the list after you type YES. A world settings file (old `<root>` export or a `<blowtorch>` profile) asks for a name, host, and port and is kept as that world. SAF **Pick file…** or default `…/launcher/` |
| **Export Server List** | Save launcher connections XML (default dir or SAF **Choose location…**) |
| **Backup All Settings** | Zip all private session `*.xml` settings (default `…/backups/` or SAF **Choose location…** — preferred way to keep a portable copy) |
| **Restore Settings Backup** | Restore that zip (or a scanned backup folder) into private files — restart after |
| **Check for updates** | Checkbox, app-wide. **On** by default on GitHub APKs; **off** by default on the F-Droid build. See below |
| **Check for updates now** | Ask GitHub straight away and say what it found either way |
| **About** | About dialog |

**Check for updates** — asks GitHub once a day whether a newer BlowTorch 2
release exists, when you open the launcher, with a button to the release page
and instructions for downloading the APK there. This is the only connection the
app makes to anything other than a MUD you added: a plain read of the public
releases page, with nothing about you in the request. Turn it off and the app
talks to nothing but your MUDs. The **F-Droid** build already defaults it off
(`-Pblowtorch.fdroid`); F-Droid updates you. The test flavour never checks on
its own, whatever this is set to; **Check for updates now** works there, since
you asked for it.
Failures are silent; "Skip this one" suppresses a version you do not want to be
reminded about. The setting used to live in a world's Options → Miscellaneous,
which made it look per-world; it was always app-wide, and your existing choice
carried over.

Removed: legacy **Copy Settings to Storage** / Recover (raw dump to `…/recovered/`). Use **Backup All Settings** instead.

**Account** on New/Edit connection: optional login/password/mail. Primary login/password
can be used for GMCP **Char.Login** when the MUD offers it; extra slots are notes only.
Stored as plain text in the launcher list on this device; see the warning in the dialog.

**Hostname** on New/Edit connection is labelled Hostname (not "Host Name"). The
field uses a URI keyboard so typing a dot does not insert a space. Leftover
spaces are stripped on save.

## Dot commands

Full list: in-app **Help** and `docs/user-manual.md` (keep in sync with
`BTLib/res/raw/user_manual.txt` and `Connection` / plugin `RegisterSpecialCommand`).

## Hardware keyboard

Partially experimental. Android does not read every keyboard the same way. What a key does also depends on the keyboard app installed on the phone.

Five of these are Options → Typing → Hardware keyboard. They are stored with the world. Up matching the bar stays on Typing, not in that group.

- **Hardware keyboard shortcuts** (default off) — Options → Typing → Hardware keyboard. Turn hardware keys into commands. Off, those keys type as usual. `.shortcuts` with no argument prints on or off. Example: `.shortcuts on`, then Ctrl+K can send `kill goblin`.
- **Walk with the numeric keypad** (default on) — The number pad walks after a preset. Off, those keys do not walk. Example: after Compass words and Done, 8 sends `north`.
- **Number row walks too** (default off) — The digits above the letters send the same walks as the number pad. Example: with this on, the 8 above the letters sends `north` too.
- **Direction keys type while a line is being edited** (default off) — A caret in the line types the digit. An empty bar, or the whole line selected, still walks. Example: a caret in `give 2 bread` types `2`.
- **Keep Ctrl editing keys** (default on) — Ctrl editing keys keep editing the bar. A shortcut on that chord runs when this is off. Example: Ctrl+Left moves back one word. Off, a shortcut on Ctrl+Left runs instead.
- **Up finds a command that starts with what you typed** (default off) — Options → Typing, not Hardware keyboard. Off, Up and Down step through every command, even when the bar says `ki`. On, they stay on commands that start with the bar. `.prefix` with no argument prints on or off. Example: `.prefix on`, then type `ki` and Up finds `kill goblin`. The up and down on the Edit strip follow the same switch.

A shortcut has no action list. The tap line is the command. `.kb flush` sends the bar. `.kb clear` empties it. `.clearbar` is one Escape press: a recalled line puts the draft back, any other text clears the bar, and an empty bar hides the keyboard. `.stepback` sends the reverse of the last number-pad walk. Scrolling the window from a shortcut is `.scrollv 10` (toward the text that was above) and `.scrollh 10` (to the right). `.scrollnew` jumps to the newest text. The caret moves with `.kb start` and `.kb end`. A shortcut's Local echo, on, prints that key's line even when Local echo is off. Off, that key does not print the line.

## Input bar growth

- **Options → Typing → Grow input bar** (default on) — when off, the input field stays a single non-growing line.
- Dot command: `.wrap on` / `.wrap off` (no args prints status). Distinct from **Word wrap** (game text wrapping).
- **Hyphenate long words** (default off) — with Grow on, a word that does not fit the space left on the line breaks with a drawn hyphen, including a second long word that would otherwise move down whole. Send, copy and suggestions still see the whole word. **Hyphenation language** chooses the break rules for that hyphen. English is the default. Phone language follows the phone when rules for it are built in, otherwise English. **Hyphenate more often** allows 2 letters before the hyphen; off needs 5. `.hyphen on|off`, `.hyphen lang en|phone`, `.hyphen full on|off`. The break uses the width already left of Edit and Send. A password line does not break.
- **Global gestures:** Options → Gestures. `.gesture` prints the mode. `.gesture mode classic|1|2|both`, `.gesture scroll two|hold|off` (refused in Classic and Two fingers, the same as the grey row), `.gesture edit`, `.gesture show on|off`, `.gesture preview on|off`. **A direction with no command scrolls with that finger** is off by default (also ⋮ → Gesture mode): the finger that moved scrolls in Two fingers, and in Both unless Scrolling is With two fingers. `.editbuttons` opens Edit buttons. Classic (the default) is unchanged: one finger scrolls, two fingers copy.
- **Dim repeated lines:** `.dimrepeat on|off`, `.dimrepeat lines N` (how many recent long lines stay in memory, default 12), `.dimrepeat strength N` (10–90, default 50 = half as bright; higher is darker). Also Options → Window → Text.
- **Light theme:** `.light on|off|toggle|1-5|shade N`. Five papers (1 grey … 5 near-white; 2 is the original). Ink darkens as the paper lightens. Game colours stay; whites and light greys are darkened. Extra-text follows. Launcher, Options, mapper, chat and ⋮ stay dark. Off by default. Also Options → Window → Text.
- **Use OSC 8:** `.osc8 on|off` (default on). Worlds can mark words as links even when the words are not a URL. Mudlet-style `send:` taps type a command; `prompt:` fills the input bar. Independent of **Enable hyperlinks** (that one is regex linkify of `http` / `www.` / bare domains). Hold where several tappable words sit close together (OSC 8, MXP, or a Tappable Word trigger) and a small loupe appears so you can slide to the one you meant. `.probe osc8` dumps a tappable sample without a MUD.
- **Pick loupe:** `.pick loupe` prints size and zoom. `.pick loupe size N` (50–200, default 118) and `.pick loupe zoom N` (150–350, 200 = 2×). Also Options → Window → Text. During `.pick hold`, a second finger cancels that pick so you can scroll (two fingers with pick off still copy). Bar prefix: `fix ` appends the word; `fix $1 helmet` plus pick `iron` sends `fix iron helmet` (`$1` / `$0` / `$word`). `.pick insert` (also `hold insert`, `button insert`, `button-double insert`) puts that line in the bar and sends nothing.
- **Copy loupe:** `.copy` / `.copy loupe` prints size and zoom. `.copy loupe size N` (50–200, default 118) and `.copy loupe zoom N` (150–350, 200 = 2×). Also Options → Window → Text. Copy, swap ends, close, and new trigger sit outside the circle. With **Text width** over 100, dragging the magnifier to the right or left edge pans the canvas.
- **`.protocols`** — what this world offered vs what is on. `.protocols enable` turns on offered-but-off switches (reconnect when it says so).
- **`.options`** — opens the Options screen, same as ⋮. Put it on a button.
- **`.widget` / `.gauge`** — overlay HP/mana/timer gauges. Options → Panes → Widgets. See the user manual.
- **`.buttonopacity` / `.buttonsopacity`** — force every tile opaque until `restore`. Edit buttons pauses a 0% override so the pad is visible.
- **Edit / Send:** side-by-side when both are shown (Options → Window → Input bar → Show Edit button / Show Send button).
- **Show Edit button** — `.editbutton on|off` · tools strip `.editpanel on|off`
- **Show Send button** — `.sendbutton on|off` · or keyboard Send / `.kb flush`

## Lowercase start of sent commands

- **Options → Typing → Lowercase start of sent commands** (default off) — for
  case-sensitive worlds: softens only the first letter of each outbound command
  (`Look` → `look`). Mid-line text is unchanged (`say Hello` stays `say Hello`).
  Passwords are never rewritten.
- **Bypass once:** prefix with `\` to keep a capital — `\Look` sends `Look`
  (backslash stripped, never reaches the MUD). With the option off, `\Look` is
  sent as typed.

## Strip accents when sending

- **Options → Typing → Strip accents when sending** (default off) — folds Latin
  letters with marks on the way to the game (`usiądź przy stole` →
  `usiadz przy stole`). Local echo shows the folded form; the input bar
  still shows what you typed. Passwords are never rewritten. Lua
  `SendToServer` from a plugin is not rewritten; on-screen button commands
  are.
- Dot command: `.unaccent on` / `.unaccent off` (no args prints status).

## Word completion

Completes mob / player / item words the world just used, which the soft keyboard
never learns. It lives under **Options → Suggestions**; each switch
has a dot form on `.suggest`. Nearby misspellings, skip-head, the next
word, and order by place in the line are on by default. The rest wait until
you ask.

All of these live under **Options → Suggestions**.

- **Complete words the game used** — `.suggest on|off`. While off, incoming text
  is not even sent to the completer, so it costs nothing.
- **Keep symbols in the word** — `.suggest symbols on|off`. **Off by default.**
  A symbol ends the word, so `@create_` offers `command` and taking it
  leaves `@create_ command`. On, `@create_` offers `@create_command` and
  taking it leaves `@create_command`. A space still starts the next word.
  A period or colon at the end still ends the word, and a dash at either
  end still comes off.
  Lines already on screen keep the split they had until the game says
  that name again.
- **Suggest the next word** — `.suggest next on|off`. **On by default.** After
  a finished word and a space, offer the one word that followed it in the game:
  the game shows `cave troll emerges`, you type `cave` and a space, and it
  offers `troll`, then `emerges`. Off, a finished word offers nothing until
  you type the next one. Not whole names — that offer is the phrase while the
  first word is still being typed (`.suggest phrases`).
- **Completion memory (lines)** — `.suggest lines N`. Freshness is the last `N`
  lines the world sent (default 300), not a word count; `0` keeps the whole
  session. "Recent" then means on screen what it means to the completer.
- **`.suggest 1` … `.suggest 8`** picks that chip. Meant for a super button /
  alias / trigger, not the input bar: typing into the bar replaces the word being
  completed, so the strip empties. Chips are numbered to match.
- **Skipped letters in order** — `.suggest loose on|off`. Only after an exact
  prefix finds nothing: letters in order with gaps, `grzld` → `grizzled`. First
  letter must match, four-letter minimum.
- **Correct nearby misspellings** — `.suggest typos on|off` (alias `typo`).
  **On by default** once suggestions are on. Only after an exact prefix finds
  nothing: a word close to what you typed, `helmte` → `helmet`, and
  `girz` → `grizzled` while still typing (the start of the word, not only
  the finished spelling). Two mistakes on a longer word if the first letter
  matches (`gxizzlxd` → `grizzled`). Same-length words count. Four-letter
  minimum. Works on the word at the cursor in the middle of a line as well as
  at the end. Accurate prefix matches are unchanged.
- **Skip the start of a long name** — `.suggest skiphead on|off` (alias
  `engine`). **On by default.** `onhelmet` → `ironhelmet`, including while still
  typing `onhel`. Prefix chips still win.
- **Two mistakes may change the first letter** — `.suggest firstletter on|off`.
  **Off by default.** `hxizzled` → `grizzled`; three edits still miss.
- **Show the rest of the word as you type** — `.suggest ghost on|off`. Draws the
  top suggestion after the cursor, dimmed, with a micro `1`. **Tap it to take
  it** — the ghost is a target, not just a hint. Drawn only, never inserted, so
  what you send is exactly what you typed.
  - A continuation shows only the missing letters: `gri` with `zzled` behind it.
  - A forgiven typo shows the whole word, dimmed, with a space in front:
    `grzld` then `grizzled`. Tapping replaces what you typed.
  - The rest of the word you are typing stays glued. A different word has
    one space in front (`kill` then `goblin`), and not a second if you
    already typed one. Suggestions on the same line are separated by a
    space. The little numbers stay.
  - If it does not fit the rest of the line, the bar grows by one row and the
    rest continues there, cut with `…` when even that row is short.
- **Complete at the cursor** — `.suggest caret on|off` (also `.suggest cursor`).
  **Off by default.** On, prefix chips follow the cursor into the middle of a
  line, not only the end: type two letters of a name while rewriting a command,
  or stand on the word you want to replace, and taking a chip puts it there.
  Nearby misspellings already follow the word at the cursor even when this is
  off. The inline ghost still only draws at the end of the line (it would cover
  what follows). With the ghost on, the numbered list starts after the text
  already on the line, and takes a new line under it only when that line is
  full. The input bar grows so that extra line stays above the keyboard.
- **Suggestions float over the game** — `.suggest overlay on|off`. **On by
  default.** The strip below the game window takes height, so the text jumps when
  a suggestion appears; floating over the game text costs the layout nothing and
  nothing moves. Turn it off to get the in-layout strip back. Either way the
  panel now waits a moment before hiding, rather than blinking off on the first
  prefix that matches nothing.
- **Bar of suggestions** — `.suggest where floating|bar|list|off`. `list` is a
  window like recent commands: a tap puts that word in the bar and does not
  send it. The gear sets opacity, font size, lines, wrap, tappable rows, a
  minimal frame, and keeping the fill. `.suggest where next` steps floating,
  bar, list, off.
- **Keep the suggestion bar in place** — `.suggest persist on|off`. Leaves the
  floating bar up even with nothing to suggest, so the chips change inside
  something that does not move instead of appearing under your thumb. Empty it
  shows only its grip: **tap the grip** to collapse, **long press and drag** it
  to move the bar (remembered per world and per rotation; drop it back near the
  input bar to go back to following it). `.suggest persist off` gets rid of an
  empty bar.
- **Suggestion chip opacity (%)** — `.suggest opacity N` (10–100). Fades the chip
  backing of the floating chips only; the words stay fully readable.
- The learned vocabulary is dropped on connect, so one world's names are never
  offered in another. Two worlds open at once keep separate bags.
- **Edit the bag:** `.suggest forget <word>` drops one token (session strip and
  pairings). `.suggest unpair <verb> <target>` drops one pairing.
  `.suggest weight <verb> <target> N` sets that pairing's count (`0` = unpair).
  Bare `.suggest forget` is usage, not a wipe; `.suggest clear` still throws
  everything away.

## Prompt bar

- **Prompt on its own bar** — `.prompt on|off`, **Options → Panes**, off by
  default. A MUD prompt is the line the world never finishes (your HP/EN line,
  resent after every command); on, it sits in one fixed place above the input bar
  instead of repeating down the game window.
- `.prompt` with no argument also reports **prompts seen: N** for this connection.
  Zero after a while means the world sends no prompt (many MOOs do not) — the bar
  showing nothing is then correct, not broken.

## Notification responders

The shade title is the world display name, then the title you typed
(`world-a · goblin`), so several sessions can be told apart.

Trigger/timer notification responders can use **Phone notification sound** (the
phone's notification ringtone, played on the Play a Sound volume — media by
default, not the ringer), bundled presets (soft chime/tap, mid ping/pluck, loud
alert, chirp, 5s/10s pulse), files under `/BlowTorch/` on shared storage, or
**Pick from storage…** (SAF content URI). Sound and vibrate are played by the
app; the shade entry is silent. **Default pulse** is a short double buzz.
