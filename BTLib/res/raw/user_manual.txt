# BlowTorch User Manual

In the app this guide is **Help**: ⋮ → **Help**, or **Help** on the launcher.
`.help` in the input bar only lists commands.

<!-- Packaged as BTLib/res/raw/user_manual.txt. Help ignores this
     preface, the Contents section, and the details/summary lines. -->

## Contents

**Before you start**

- [Before you start](#before-you-start)
- [The server list](#the-server-list)

**Playing**

- [Encrypted connections (TLS)](#encrypted-connections-tls)
- [Dot commands](#dot-commands)
- [Several commands on one line (`;`)](#several-commands-on-one-line-)
- [Lines that start with a slash (`/`)](#lines-that-start-with-a-slash-)
- [Repeating a command (`#5 north`)](#repeating-a-command-5-north)
- [Waiting between commands (`.wait` / `#wait`)](#waiting-between-commands-wait--wait)
- [Passwords are hidden while the MUD asks for them](#passwords-are-hidden-while-the-mud-asks-for-them)
- [Plugin commands (when loaded)](#plugin-commands-when-loaded)
- [Session overflow menu](#session-overflow-menu)

**Input and suggestions**

- [Suggestions (`.suggest on`)](#suggestions-suggest-on)
- [Prompt on its own bar (`.prompt on`)](#prompt-on-its-own-bar-prompt-on)
- [Lowercase start of sent commands](#lowercase-start-of-sent-commands)
- [Strip accents when sending](#strip-accents-when-sending)
- [Hyphenate long words in the input bar](#hyphenate-long-words-in-the-input-bar)
- [The input bar (`.keyboard` / `.kb`)](#the-input-bar-keyboard--kb)
- [Hardware keyboard shortcuts](#hardware-keyboard-shortcuts)

**Triggers and scripts**

- [Aliases and triggers (patterns / `$1`)](#aliases-and-triggers-patterns--1)

**Recipes**

- [Recipes](#recipes)

**Built-in commands**

- [Built-in commands](#built-in-commands)

**The window**

- [Copy text from the game window](#copy-text-from-the-game-window)
- [Global gestures](#global-gestures)
- [Font size](#font-size)
- [Pick loupe](#pick-loupe)
- [Font (typeface)](#font-typeface)
- [Text avoids on-screen buttons](#text-avoids-on-screen-buttons)
- [Colours the world sends](#colours-the-world-sends)
- [Dim repeated lines](#dim-repeated-lines)
- [Light theme](#light-theme)
- [Scroll dates](#scroll-dates)
- [Line timestamps](#line-timestamps)
- [Split screen](#split-screen)
- [Newest text at top](#newest-text-at-top)
- [Padding, notch, and the keyboard](#padding-notch-and-the-keyboard)
- [Extra text windows](#extra-text-windows)
- [Chat drawer](#chat-drawer)
- [Overlay gauges (`.widget` / `.gauge`)](#overlay-gauges-widget--gauge)

**Buttons**

- [Button look](#button-look)
- [On-screen buttons: swipe + accordion](#on-screen-buttons-swipe--accordion)
- [Super-buttons (buttons on top of the keyboard)](#super-buttons-buttons-on-top-of-the-keyboard)

**The map**

- [Mapper](#mapper)

**The world and its protocols**

- [OSC 8 hyperlinks](#osc-8-hyperlinks)
- [MXP (clickable SEND)](#mxp-clickable-send)
- [GMCP (short)](#gmcp-short)
- [Frames a server opens (`mudstd.frame`)](#frames-a-server-opens-mudstdframe)
- [MCP (short)](#mcp-short)

**Other**

- [Related docs](#related-docs)

<details>
<summary>Before you start</summary>

## Before you start

**Options, Help, Chat, and the rest** live behind the three dots (⋮)
in a corner of the game window — bottom-right by default, just above
the input bar. Options → Window → Layout can move ⋮ to any corner.
Tap ⋮ → **Options** for settings. Options has a search field at the bottom; type `font` (or any other word)
and tap a hit to jump there and flash the matching row. A checkbox or a number on the hit changes that option without opening the page. ⋮ → **Help** is this guide. `.help`
in the input bar is a short list of every `.command`, printed into the
game window — not this manual. From the launcher, **Help** is also a
button at the bottom and an item in that screen's ⋮ menu.

**System encoding** is Options → Connection → System encoding. It is the
character set that turns the server's bytes into letters, and it stays on
UTF-8 unless those letters look wrong. Pick KOI8-R there when the world
sends KOI-8, GBK or GB18030 for simplified Chinese that is not UTF-8, and
Big5 for traditional.

A Chinese, Japanese or Korean character takes two columns, like in other
terminals, and lines wrap by those columns. With **Word wrap** on, a Chinese
or Japanese line may break between any two characters. Korean breaks at spaces.

If a Chinese, Japanese or Korean world sends tables whose right edge is ragged,
turn on **Options → Connection → Align tables (Chinese, Japanese, Korean)**. Such worlds count
`─ │ ┌ □ ★ “ …` as two columns. It is off by default and saved per world; leave
it off elsewhere, because it also makes Greek and Cyrillic letters, and some
accented ones such as `é`, two columns wide.

**Edit buttons:** long-press ⋮, or ⋮ → **Edit buttons**. Tap an empty
cell — that drops a blank tile. Tap the tile to select it, tap again for
Move / Edit / Copy / Delete, choose **Edit** to edit the button.

Because BlowTorch has a lot of features and tries to cover what many different
players need, this guide (and the Starter Tutorial) may occasionally be
slightly out of date in a few places. When that happens, the app itself — what
it shows on screen — is the source of truth. Please report mistakes on
[GitHub Issues](https://github.com/Taracair/BlowTorch2/issues)
or email taracair@gmail.com.

## The server list

The list starts with the built-in **Starter Tutorial** (offline — no MUD).
Hide it from ⋮ if you do not want it. **New MUD** is how a live world gets
onto the list. Deleting a row keeps it gone: the client does not scan app
storage for leftover XML, and it does not pre-fill live games.

**Import Server List** (⋮) takes an XML file. A server list asks whether to
add the ticked servers to this list, or to replace this list. A name already
here is added as Name (2), then (3). A number is skipped when it would open
another world's settings. Replacing asks you to type YES. A world
settings file does not replace the list: an old BlowTorch `<root>` export, or a
`<blowtorch>` profile, asks for a display name, host, and port — the file
has neither host nor port — and is stored as that world's buttons, triggers,
and aliases.

On the server list, long-press a world. The star is **Add to favorites** /
**Remove from favorites** — starred worlds sit under Starter Tutorial on
the list; the star does not launch anything. **Pin to home** asks Android
to put a shortcut on the home screen, labelled with that world's name.
Tapping the shortcut opens that world and connects, even if the app was
not running. Some home screens cannot pin; the app says so.

The ⋮ menu on the server list shows whether **Manage storage access**,
**Notifications**, and **Unrestricted battery** are granted. **App Settings**
opens the system page for this app; it is not itself a permission.

</details>

<details>
<summary>Playing</summary>

## Encrypted connections (TLS)

**Use TLS (encrypted)** is a checkbox on each world, in the same editor as its
host and port (add or edit a world from the launcher). The Hostname field uses
a URI keyboard so typing a dot does not insert a space; leftover spaces are
stripped on save.

Turn it on only when the world offers a TLS port. That is usually a *different
port number* from the plain one — a world might take plain connections on 4000
and TLS on 4443 — so turning the checkbox on without changing the port normally
just fails.

When it connects, the game window says what you got:

    TLS: TLSv1.3, cipher TLS_AES_128_GCM_SHA256

If that line is not there, the connection is not encrypted. That is the way to
check, rather than trusting the checkbox.

**Self-signed certificates are refused.** Some MUDs use them. The connection
fails with a message saying so rather than connecting anyway, because a
certificate nobody can vouch for gives you the padlock without the protection.
If a world only offers a self-signed certificate, leave TLS off for it — you are
no worse off than before, and the client is not pretending otherwise.

The certificate's host name is checked too, so a valid certificate for some
other site will not be accepted for this one.

Compression (MCCP) works normally with TLS on: encryption sits underneath it.

## Dot commands

Lines that start with a single `.` are handled by BlowTorch when
**Options → Connection → Process system commands** is on (the default).
Type `..` alone to toggle that processing on or off.
Prefix a server command with `..` to send a leading `.` to the game without
running a client command (e.g. `..look` sends `.look`).

Aliases that share a simple name with a command win when you type `.name newtext`
(that changes the alias’s replacement text). Plugins may register additional
commands via `RegisterSpecialCommand` when they initialise; disabling a plugin
leaves the command recognised but it does nothing until the plugin is enabled
again.

Registrations live in `Connection` (built-ins) and Lua
`RegisterSpecialCommand(...)` (plugins).

## Several commands on one line (`;`)

When **Options → Connection → Process semicolons** is on (the default), a
`;` splits what you send into several commands. You type `look;score` and
the game receives `look`, then `score`, the same as two Enter presses.

That split is this client, not a MUD protocol rule. Worlds do not all
treat `;` as a command. A semicolon the *game* should see **inside** a
command is written as `;;`:

    say hello;;world        sends say hello;world
    ;;                      sends one semicolon (a whole line)

Turn **Process semicolons** off if this world uses `;` in its own
commands and you never want the split.

## Lines that start with a slash (`/`)

A line that starts with `/` is run as Lua by BlowTorch and is not sent. You
type `/Note("hi")` and `hi` appears in the window. `/search 'phrase'`, typed or
on a button, is the exception: it searches the window, the same as `.search`.

Some worlds use `/` themselves, for example to search in a long text at a
"more" prompt. Two slashes send one: `//pattern` reaches the game as
`/pattern`. It works the same typed, on a button, in an alias, and in a
trigger's or timer's **Ack With**. A `//` line you type or put on a button is
not changed by aliases.

If you need that often, turn off **Options → Connection → Slash runs Lua** for
this world. Then `/pattern` goes to the game as you typed it, and so does a
button that sends `/code`. Aliases still run Lua, and so does a trigger
whose **Ack With** starts with `/`. `//pattern` still sends `/pattern`.

Text a trigger caught does not start a command by itself; your own aliases still
apply to it. If your **Ack With** is `$1`
and it catches `/Note("hi")`, the game receives `/Note("hi")` as a plain line. A
link the game made does the same when you tap it. `say $1` catching `hi;.note x`
still sends two lines, `say hi` and `.note x`. In a trigger that is Lua, such as
`/Note("$1")`, a `"` in the caught text does not end your string, and `/go($1)`
gets one value even when the text is `12, 34`. `${name}` variables are treated
the same way. An alias body set from a trigger, `.tar $1`, is stored so that the
caught part is sent, not run.

A plugin's own functions are different: text a function changed before it called
`SendToServer` can still start a dot command.

## Repeating a command (`#5 north`)

A line that starts with `#` and a number sends the rest of the line that many
times:

    #5 north            walks five rooms north
    #3 kick troll       kicks three times
    #4 get all from bag

It works wherever a line is sent — typed, on a button, and in each segment of a
`;` list, so `stand;#3 kick troll;sit` is stand, three kicks, sit.

The multiplier counts **what you typed**, not what it expanded into. With an
alias `kk` → `kill $1`, typing `#3 kk troll` sends `kill troll` three times.
`#3/1s kk troll` does the same with one second between each `kill troll`.

**It does not work inside an alias's replacement text.** An alias whose text is
`#3 kick troll` sends that line to the game as it stands. The multiplier is read
once, on the line you send, before aliases are expanded — so put the `#` in
front of the alias (`#3 kk troll`), not inside it.

**A pause between copies.** `#5/1s north` sends `north`, waits one second, sends
it again, and so on, five times. The last copy is not followed by a wait.
`#5 north` is still all five at once, as if you had typed
`north;north;north;north;north`.

    #5/1s north         five steps north, one second apart
    #3/500ms kick troll three kicks, half a second apart
    #4/2 get all        four times, two seconds apart

The gap is one word, the same units as `.wait`: `1s`, `500ms`, `5m10s`, or a
bare number of seconds (`2`). No space inside the gap (`5m10s`, not `5m 10s`).
Longer than one hour is refused. Zero is refused. `.wait stop` cancels the
copies that have not been sent yet. Each gap prints `[wait 1s]` in the window,
the same as if you had written the waits yourself.

**Limit: 1 to 100.** Anything outside that is refused and the line is left
exactly as you typed it, with a red note saying so. `#500 north` is nearly
always a slip, and a world may read the flood as an attack. A gap the client
does not understand (`#5/abc north`, `#5/0s north`, `#5/2h north`) is refused
the same way.

**Worlds that use `#` themselves.** Two hashes send one literal hash and skip
the repeat, the same way `..` sends a literal dot: `##5 north` reaches the game
as `#5 north`, and `##5/1s north` reaches it as `#5/1s north`. A `#` that is not
a number followed by a space or a gap is never touched, so `#help` and
`say cost is #3 gold` go out unchanged.

## Waiting between commands (`.wait` / `#wait`)

A wait pauses **the rest of that same line**, then sends what follows. Incoming
game text still prints, and a different trigger can still send immediately.

    north;.wait 2s;south
    #wait 5m10s;look
    get all;.wait 500ms;i

`.wait` and `#wait` are the same command. Units are `h`, `m`, `s`, `ms`, in any
order: `5s5m` is the same as `5m5s`. A bare number is seconds (`.wait 5` is five
seconds). Longest wait is **one hour**; longer is refused with a note.

Examples:

    .wait 50s
    #wait 5m10s
    .wait 1h
    .wait 1.5s

The same command several times, with that kind of gap, is `#5/1s north`
(see above).

`.wait stop` or `#wait 0` cancels a wait that has not finished yet, so the
commands after it are not sent. `.wait show` and `.wait info` list the queue
and how long until each remainder runs (example: `1) in 12s — south`).
`.wait change 1 60s` (or `#wait change 1 60s`) retargets that numbered row
from now — the same idea as `.timer duration heal 30`. A new
line you type while a wait is running goes out straight away — it does not sit
behind the wait.

This is not a Lua sleep and not a named `.timer`. A lone `.wait 5s` with nothing
after it on that line delays nothing later: put the wait **between** the
commands, on one line, including in a trigger action or on a button.

Worlds that have their own `#wait` should use `.wait` on the client side.
`##wait` is unescaped to `#wait` by the repeat command, so it is still a wait.

## Passwords are hidden while the MUD asks for them

A MUD asks for a password by taking echoing over (telnet ECHO). While a server
holds it, the input bar masks what you type and the text is kept out of the
session log; it unmasks when the server hands echoing back, or on a disconnect.
Not every world uses this — some do, some do not.

If a server takes echoing and never gives it back, `.echo on` unmasks the bar by
hand (`.echo off` masks it again, `.echo` alone reports the state). The next
change from the server wins over the command.

This is separate from **Options → Connection → Local echo**, which decides whether
your own commands are printed into the game window at all.

## Plugin commands (when loaded)

### `button_window` (default Free build)

    `.loadset <name>`   Load named button set
    `.icon`             Change a button's picture, or choose the icon folder
    `.clearbuttons`     Hide every button for a clear view of the game
    `.layoutwizard`     Open the button layout wizard (packs, set names, size)

**Getting the buttons back after `.clearbuttons`.** One button labelled **BACK**
is left behind — tap it and the whole set returns. While the set is hidden, a
tap on **BACK** (or any visible button) restores the set instead of sending
that button's command, so a stray tap cannot fire something you did not mean.
The set also comes back by itself when you switch to another world or reopen the
app; nothing is lost either way, and the layout editor is off while the buttons
are hidden.

### `starter_tutorial` (loaded by default)

    `.tutorial …`   Starter Tutorial: `help` / `start` / `next` / `prev` / `skip` / `done` / `topics` / `<topic>`
    `.tips on|always|off`   Short reminders when you type other `.commands` (same as `.tutorial tips …`)

On the **Starter Tutorial** pad, tap **HELP** to run `.tutorial start`. A
normal world's Compass pack HELP (under MORE) sends `help` to the MUD. The
launcher lists a built-in **Starter Tutorial** row first (offline — no MUD).
`.tutorial` opens any lesson in a real world too — it only Notes, it never
talks to the MUD.

`.tips on` prints a short reminder the first time you use a client command
that session (try `.help` or `.osc8` — `.alias` has a tip too).
`always` repeats every time; `off` stops. Also **Options → Starter Tutorial →
Tips while playing?** (off until you ask).

Disable the welcome note on normal MUDs via **Options → Starter Tutorial → Show
welcome on connect**, or type `.tutorial done`. You can also toggle `starter_tutorial` off
under **Plugins** — it stays loaded, but `.tutorial` commands stop until you
re-enable it (and welcome-on-connect stops too). It ships with the app and
**cannot be deleted** — like `button_window` and `connection_settings`, the
Plugins screen refuses to remove it.

## Session overflow menu

Grouped under ⋮ (there are no action-bar icons for Aliases / Triggers /
Timers). Options has a search field at the bottom; tap a hit to jump there
and flash the matching row. A checkbox or a number on the hit changes that option without opening the page.

- **EDITORS** — Aliases, Triggers, Timers, Button Sets (Lua), Edit buttons,
  Edit global gestures, Gesture mode.
  The pack/size wizard is **Options → Button → Load button set from wizard**.
- **SESSION** — Options, Speedwalk Directions, Map (same as `.map open`),
  Plugins
- **CONNECTION** — Reconnect / Disconnect (same as `.reconnect` /
  `.disconnect`), Quit (leave the session window)
- **TOOLS** — Chat (same as `.chat`; a disc on ⋮ means unread while the
  drawer is closed — **Options → Chat**), Search scrollback (`.search`),
  Session logs (this world's `.txt` files; same as `.search logs`), Reload
  Settings
- **ABOUT** — Crash report (Show log / Share log), About, Help (this
  manual)

**Export settings**, **Import settings** and **Reset settings** are **not** in
this menu — they live under **Options → Files**, beside the storage
settings they depend on. Storage access is there too.

Connection duration appears on the ongoing notification and launcher row.
With more than one world connected, that notification expands: every live
session is listed, and each name is a button that opens that world.

**Options → Connection → Notification stack** is **One stack** or **Separate
bars**. One stack puts the connection, alerts and chat in one shade group.
Separate bars gives each its own. With several worlds open, the world you
are in decides. A trigger set to **Spawn new?** stays on its own bar either
way.

**Persistent connection** (Options → Connection): only while **Auto
Reconnect** is on. After brief network loss (VPN/Wi-Fi flaps), wait for
connectivity before retrying, and treat a peer close as a flap. It does not
retry when Auto reconnect is off, and it does not raise the try count — the
number in **Auto reconnect tries** is what is used. Cannot keep a dead TCP
socket — the MUD session is re-established when the network returns.

If you want the same MUD session through hours of Wi-Fi / mobile / travel, use
a VPN so the world keeps seeing one IP. The client already keeps the process
alive; without a stable address many worlds still drop the character.

</details>

<details>
<summary>Input and suggestions</summary>

## Suggestions (`.suggest on`)

    .suggest on | off | lines N | 1..8 | show N
    .suggest where floating | bar | list | off | next
    .suggest order left | right
    .suggest opacity N | persist on | off
    .suggest next on | off
    .suggest phrases on | off | symbols on | off | plain on | off | short on | off
    .suggest loose on | off | typos on | off
    .suggest skiphead on | off | firstletter on | off
    .suggest ghost on | off | ghostlines N
    .suggest caret on | off | rank on | off | pairs on | off
    .suggest learned | clear
    .suggest forget <word>
    .suggest unpair <verb> <target>
    .suggest weight <verb> <target> N

(`.complete` and `.suggestions` are the same command under older names and still work.)

Type two letters of something the game has just said and it appears on a strip
above the input bar. Tap it and it goes in, correctly spaced.

    The game says:  A grizzled cave troll lumbers in.
    You type:       k gri
    The strip:      grizzled
    Tap it:         k grizzled

**Taking one without tapping it.** Each chip is numbered, and `.suggest 3`
takes the third. That is there so a super button over the keyboard can hold
`.suggest 1`, `.suggest 2` and so on — you pick a suggestion without your
thumb ever leaving the keys. Aliases and triggers can use it the same way.

Note that **typing `.suggest 3` into the input bar cannot work**, and this is
not a fault: the bar holds the half-typed command the strip is completing, so
typing anything else into it replaces what you were completing and the strip
empties. Put it on a button. Out of range does nothing, because the strip
changes as you type and inserting the wrong word is worse than inserting none.

**Why not just the keyboard.** Gboard completes from an English dictionary and
from what you have typed before, and it cannot see the screen. The words that
are slow to type in a MUD are exactly the ones it will never learn — a mob
called *grizzled*, a player called *Tonkatsu*, an item called *gnarled oaken
staff* — and it will happily correct them into something else. Type `grizz` and
it offers *grid*, *grim*, *grip*.

This completes only from what the world actually sent, newest first, because the
thing that just walked in is nearly always the thing you are about to hit.

Words shorter than four letters are ignored, and so are pure numbers; you need
to have typed at least two letters before anything is offered.

**The word that follows.** After you finish a word and type a space, the client
offers the one word that came next in the game. The game shows `cave troll
emerges`; you type `cave` and a space, and it offers `troll`, then `emerges`.
That is on by default. `.suggest next off` — **Options → Suggestions →
Suggest the next word** — leaves a finished word alone until you start the next
one. Whole names, below, are a different offer: the phrase while you are still
typing the first word.

**How far back counts as recent** is measured in lines, not words — the last 300
by default, so "recent" means here what it means on screen. `.suggest lines 80`
narrows it to roughly a screenful; `.suggest lines 0` keeps everything the
session said. Counting words instead would mean a quiet hour of a few lines kept
names from hours ago alive, while one wide room description threw out everything
you were just looking at.

**Whole names, not just the first word.** `.suggest phrases on` — **off by
default** — offers the words that followed as well. After

    A grizzled cave troll lumbers in.

typing `gri` offers `grizzled cave troll` first and plain `grizzled` right under
it, so a three-word mob is one tap instead of three. Take whichever you meant.

Three words at most, and never past the end of a line. There is nothing here
that knows where a name stops and the sentence carries on — that would need a
dictionary of English grammar, which is tens of megabytes for a language MUDs
barely speak — so the cap is what keeps `lumbers` out of the name. Short words
break a phrase rather than being skipped: `a sword of power` offers `sword`, not
`sword power`, because the world never said that.

If a name shows up somewhere else, the phrase follows it: after
`a gnarled iron gate`, `gnar` stops offering `gnarled oaken staff` and starts
offering `gnarled iron gate`.

**Which of the two comes first.** By default the whole name: it is the slow part
to type, and the plain word is one tap below it. `.suggest plain on` swaps them,
so `expl` offers `explosive` and then `explosive crates`. Four letters typed is
not yet a request for the long form, and if you work from the ghost — which
shows one suggestion — the short one is more often the one you meant.

It moves a word against **its own** name and nothing else: two different words
keep their order, newest first. It does nothing at all with whole names off, and
nothing to the typo pass, which offers single words only. One thing it does
change beyond order: the bar holds eight, and a word with a name takes two of
those places, so with more matches than chips a different one can be the one
that does not fit.

> **This used to be `.suggest short`.** It was renamed on 9 August 2026 because
> the name promised something else — "short" reads as "shorter words first", and
> that is now what `.suggest short` does. Nothing about your settings changed:
> whatever you had chosen is still chosen, it simply answers to `.suggest plain`
> now. If you have `.suggest short` in a button or a note, it now turns on the
> option described next.

### Symbols inside a word

```
.suggest symbols on
.suggest symbols off
```

**Off by default.** The same switch is **Options → Suggestions → Keep symbols in the word**.

Off, a symbol ends the word. The game says `@create_command` and you type `@create_`. The chip says `command`. Tap it and the bar reads `@create_ command`, with a space you did not want.

A hyphen in the middle already stays. On, `_` `@` `.` `/` `:` and the other marks that sit inside a name stay in the word too. `@create_` offers `@create_command`. Tap it and the bar reads `@create_command`. A space still starts the next word. A comma, a quote, a bracket, or a period or colon at the end still ends one, and a dash at either end still comes off.

It reads lines the game sends after you turn it on. A name already split stays split until the game says it again.

### Shorter suggestions first

```
.suggest short on
.suggest short off
```

**Off by default.** On, every suggestion is ordered by **length, shortest
first**, instead of by what the world said most recently.

The case it exists for: the world prints a list of message boards, one of them
called `*crime-and-punishment`. You type `look cr` and want `crate` — but
`crime-and-punishment` was said three seconds ago, so newest-first puts it in
front. With this on you get `crate`, `crates`, `crime-and-punishment`, in that
order.

It is worth knowing which of the two settings you actually want:

| | What it orders |
|---|---|
| `.suggest short` | **Every** suggestion against every other, by length |
| `.suggest plain` | One word against **the whole name built on that same word** |

They are independent and can both be on. Two suggestions of the same length keep
their newest-first order, and nothing is ever dropped — a word you could reach
before you turned this on is still reachable, just somewhere else in the list.

**With `.suggest rank on` as well**, place in the line still decides which group
of words leads — the things you use as commands at the start of a line, the
things you point commands at after one — and length decides the order *inside*
each group. Neither setting makes the other pointless.

**Ordered by where you are in the line.** `.suggest rank` is **on by
default**; `.suggest rank off` turns it off. It uses one thing the app already
knows for free: the first word of every command you send *is* a verb this world
takes, and what follows it is a thing you point commands at. `ki` at the start
of a line offers `kill` above `kindle` if `kill` is what you type commands
with, and the same `ki` after `kill ` puts the things you have aimed at first.

It only ever **reorders** — nothing is thrown out of the candidates. There is
one place that still costs you something, and it is worth knowing: the bar
holds eight chips. When more than eight words match what you have typed,
changing the order changes *which* eight you see, so a word that was on the bar
can be pushed off the end of it. One more letter narrows the matches and it is
back. It also knows nothing on a world you have just started, and fills up as
you play; and what
you type after `say`, `tell`, `chat` and the like is left out of it, or a
sentence of chat would teach the app that `should` and `think` are things in
the room.

Nothing you type is ever offered back as a suggestion — only what the *world*
said is. Typing a name the world never used does not make it completable. And a
line typed while the input bar is masked (telnet ECHO off), such as a password,
is not learned for ranking or pairings.

**What you usually do with that command.** `.suggest pairs on` — **off by
default**, and it needs `rank` above to be on as well. Ranking knows that after
a command word you are naming a *thing*; this knows *which* thing. If you have
killed the troll a dozen times and worn the trophy, then `kill tro` offers
`troll` first and `wear tro` offers `trophy` first — same letters, different
answer, because they are different questions.

It is a count of what you have aimed each command at, kept per world, a few
kilobytes. No grammar and no dictionary: it is a record of how *you* play, not a
claim about English. So it knows nothing on a world you have just started, it
fills up as you play, and it will be wrong the first time you do something new —
which is why it has its own switch. Like `rank`, it only reorders; a word it has
never seen with this command still follows, it does not vanish.

The ghost proper is **one** suggestion — it is text drawn after the cursor. The
others are listed beside it, on the rest of the line you are typing on, each
numbered the same way `.suggest 2` numbers them and each one tappable. When some
did not fit, the end of the row says how many: `+3` means three more are
waiting.

**Give it more room and it will use it.** `.suggest ghostlines 4` lets the input
bar grow downwards as well, and the list carries on under what you are typing.

    .suggest ghostlines N     (1 to 6, 1 grows by nothing)

They sit **side by side**, not one per line, so a row of short words holds
several and a line each is not spent on nothing. The number you set is the most
**extra rows** the bar may take, not how many suggestions it shows: at 1 it
takes none and fills the current line only (a list that follows the cursor
may still take one row under a full line), above that it uses only the rows it
needs and gives them straight back — send the line and the bar is its normal
size again before you have finished pressing.

**How many there are at all** is a different setting:

    .suggest show N           (1 to 8)

That is the one to turn down if eight is too many to read; `ghostlines` only
decides how much room they may occupy.

Tap any of them to take it, or use `.suggest 1` to `.suggest 8` from a button.

    .suggest learned    what your commands have taught on this world
    .suggest clear      throw all of it away, including the file
    .suggest forget swnsor
                        drop that one word from the session strip and from
                        what your commands taught (the typo verb, its
                        targets, every pairing)
    .suggest unpair kill troll
                        drop that one pairing; kill and troll can stay
    .suggest weight kill troll 0
                        set that pairing's count (0 is the same as unpair)

Bare `.suggest forget` prints usage; it does not wipe the bag. `.suggest clear`
is still the full wipe.

**It is kept per world, and it travels with a full launcher backup.** Each MUD
has its own bag, because `kill` means something different on each of them.
Session vocabulary (names the game just printed) is forgotten when you
connect, so one world's mob names are never offered in another. Pairings
your own commands taught live in a `wordpairs-*.xml` sidecar next to the
world's settings in app storage. **Export settings** writes the world XML
only; **Backup All Settings** on the launcher zips every `.xml` there,
including that sidecar.

It is small: a few kilobytes for ordinary play. Pairings cap at 100 verbs
and 40 targets each.

**When you mistype it.** `.suggest loose on` adds a second pass: if the exact
spelling finds nothing, a word whose letters you typed *in order, with gaps* is
offered instead. `grzld` finds `grizzled`. It only ever runs after an exact
match found nothing, so typing accurately never gets you a different answer than
before. The first letter still has to be right, and you need at least four
letters — below that almost every word in the room matches.

**Nearby misspellings.** `.suggest typos on` — **on by default** once
suggestions are on — is a different pass: if the exact prefix finds nothing,
offer a word the game just used that is close to what you typed. `helmte`
finds `helmet` (swap two adjacent letters, or substitute, insert or delete
one). Typing `girz` already finds `grizzled` — the swap is compared to the
*start* of the word, not only to the finished spelling. Six letters and up,
two such mistakes still match if the first letter is right (`gxizzlxd` →
`grizzled`). Same-length mistakes count, which the letters-in-order pass
does not. It only runs after an exact prefix found nothing, so typing `hel`
still only prefix-matches. Four-letter minimum. Works on the word at the
cursor in the middle of a line (`look helmte now`) as well as at the end.
`.suggest typos off` turns it off. A forgiven typo is drawn the same way,
dimmed, as the whole word with a space in front: `helmte` then `helmet`.

**Skipped start of a long name.** `.suggest skiphead on` — **on by default**
once suggestions and nearby misspellings are on. A long name can match from
its distinctive tail: `onhelmet` finds `ironhelmet`, including while you are
still typing `onhel`. One extra or missing letter in that tail is allowed
from six letters. Prefix chips still win: if an exact prefix found something,
this does not run. `.suggest skiphead off` turns it off. `.suggest engine`
is the same switch under the old name.

**Two mistakes may change the first letter.** `.suggest firstletter on` —
**off by default.** Two edits on a longer word may disagree on the first
letter (`hxizzled` → `grizzled`). Three edits still miss. One nearby mistake
already may change the first letter without this.

**The rest of the word, as you type.** `.suggest ghost on` draws the top
suggestion's remaining letters after the cursor in dimmed type, with a small `1`
marking it as the first suggestion — the same 1 that `.suggest 1` takes.

    You type:   k gri
    You see:    k gri[zzled]¹    ← the bracketed part is dimmed, and not there

**Tap the ghost to take it.** It is a target, not only a hint — the same result
as tapping the first chip or sending `.suggest 1`, without moving your thumb
off the line you are typing.

That "not there" is literal: the ghost is **drawn, never put in the input bar**.
What you send is always exactly what you typed, so there is nothing to strip off
and nothing that can go out by accident.

A forgiven typo gets a ghost too. Its letters have to change rather than
grow, so the whole word is shown, dimmed, with a space in front so it does
not stick to what you typed. Tapping it still replaces those letters:

    You type:   k grzld
    You see:    k grzld [grizzled]¹

Because the ghost is drawn, it is never part of the text you send. When it fits
the rest of the line it sits there. When it does not, the bar grows by one row
and the rest continues at the start of that row, cut short with `…` if even
that row is short.

**In the middle of a line.** Prefix chips (type `gri` and get `grizzled`) only
follow you at the *end* of what you have typed, unless **Complete at the
cursor** is on. Nearby misspellings already follow the word the cursor is
on: stand on `helmte` in `look helmte now` and it still offers
`helmet`.

Move the cursor back into `kill troll with the gnarled staff` to change
`troll` by typing a prefix and the prefix chips go away — there is nowhere
to draw the rest of a word without sitting on the text that follows.

`.suggest caret on` — **Options → Suggestions → Complete at the
cursor** — follows the cursor for prefixes too. Type two letters of the name
you meant, or stand at the front of the word you want to replace, and the
chips still offer. Taking one replaces that word and keeps what follows:

    The bar holds:  look at the old troll
    Cursor after:   look at the |
    You type:       gri
    The strip:      grizzled
    Tap it:         look at the grizzled troll

The ghost itself still only draws at the end of the line (it would cover
what follows). In the middle — Complete at the cursor, or a nearby
misspelling — the numbered list starts on the rest of the current line,
one space after the text already there unless that text already ends with
a space, and takes a new line under it only when that line is full. The
rest of the word you are typing stays glued on; a different word has one
space in front. Suggestions on the same line are separated by a space. The
little numbers stay. The input bar grows so that extra line stays above
the keyboard.
`.suggest 1` from a button still picks the first. Off again with
`.suggest caret off`, or put `.suggest caret on` / `off` on a button if you
only want prefix chips while rewriting a long command.

**Where the chips sit.** One setting, `.suggest where`, with four answers. It
is one setting and not two switches because "no bar, but floating" is not a
thing — picking one place puts the other away.

- `.suggest where floating` (the default) floats them *over* the game text,
  resting on the top edge of the input bar. They cost the layout nothing, so
  nothing moves when they appear or go.
- `.suggest where bar` puts them in a strip below the game window instead. That
  strip takes height while it is showing, so the window shrinks a little every
  time a suggestion appears and grows back when it goes, and the text hops with
  it — which is why floating is the default, and why `persist` below matters
  most here. The strip is still there for anyone who would rather have the chips
  out of the way of the game text.
- `.suggest where list` opens a window like `.lastlist`: a title, drag, gear,
  close, and one row per suggestion. `1` is what `.suggest 1` takes. A tap puts
  that word in the bar and does not send it. The gear sets the same window as
  recent commands: opacity, font size (10–32), a line between rows, one line
  per row, tappable rows, a minimal frame, and keeping the window fill. It does
  not set how many commands are kept. Close hides the window until you ask
  for the list again. **Options → Suggestions → Bar of suggestions** is the
  same choice.
`.suggest where next` steps floating, then the bar, then the list, then off.
The first step from floating is still the bar, so a button that already says
`next` keeps that step.

- `.suggest where off` shows no bar at all. **The suggestions still work**: the
  ghost still draws after the cursor and `.suggest 1`..`8` still picks, so
  `ghost on` with `where off` is completion with nothing on screen but the
  dimmed word you are typing.

(`.suggest overlay on|off` is the old name for the first two and still works.)

**Which end the first chip sits on.** `.suggest order left` is the default, and it is the order this has always used: the first suggestion is the leftmost chip. `.suggest order right` puts that first chip on the right. You type `gri` and the strip offers `grizzled`, then `grip`. Left, left to right: `1 grizzled`, `2 grip`. Right: `2 grip`, `1 grizzled`. The same order is used on the bar (`.suggest where bar`) and on the floating window (`.suggest where floating`). `.suggest where off` stays off. `.suggest order` with no side prints which one it is. Anything else is local usage and is not sent. Also **Options → Suggestions → Chip order**.

**A bar that stays put.** `.suggest persist on` leaves the floating bar up even
when there is nothing to suggest. The chips stop appearing and disappearing
under your thumb, because the bar itself stops moving — the suggestions simply
change inside a thing that is always in the same place.

Empty, it shows only its grip: the six dots at its left end.

- **Tap the grip** to collapse the bar to just that grip, and tap again to open
  it. Useful when a line of the game is underneath it.
- **Drag the grip** to put the bar somewhere else entirely. No holding first —
  take hold of the dots and the bar comes with your finger. It
  stays where you drop it, remembered **per world and per screen rotation** —
  a place that suits a portrait phone is off the side of a landscape one. Drop
  it back near the input bar and it forgets the placement and goes back to
  following the bar, which is how you undo this without an option.
- To get rid of an empty bar altogether, `.suggest persist off` — then it hides
  itself whenever it has nothing to say, as it does by default.

The grip is the handle for both gestures on purpose. The chips themselves scroll
sideways, and a long press inside something that scrolls fights the scrolling
for every touch.

Without `persist`, the chips no longer blink either: an empty panel waits a
moment before it goes, because typing walks through prefixes that match nothing
on the way to one that does.

`.suggest opacity 40` makes them see-through enough to read the line behind
them. Only the backing fades — the words stay fully readable at every setting,
because a suggestion you have to squint at is worse than none. Anything from 10
to 100.

Off by default, and while off the text is not sent to the completer at all, so it
costs nothing. The switches live under **Options → Suggestions**, and
are saved with the profile. Session vocabulary is forgotten when you connect
(see pairings above).

## Prompt on its own bar (`.prompt on`)

    .prompt on | off | (no argument = say which, and how many were seen)

**What a prompt is.** It is the short status line most MUDs print after every
command to tell you where you stand — commonly your health and energy, often
your enemy's, sometimes the room exits. `[HP 450/500 EN 300/300] >` is a prompt.
The world sends it again after every single thing you do, so on a desktop it
scrolls harmlessly up the screen, and on a phone it is half of what you can see.

**What this setting does.** It takes that line out of the flowing text and pins
it in one fixed place just above where you type, rewriting it in place each time
a new one arrives.

    [HP 450/500 EN 300/300] >     ← pinned here, always current
    ─────────────────────────
    (your input bar)

**What it does not do.** It is not a health bar. BlowTorch does not read the
numbers, does not know which of them is health, and draws no graphics — it shows
the world's own line of text, exactly as the world wrote it, in one useful place.
If you want a coloured bar that fills and empties, that is a trigger with a
capture (or GMCP on worlds that send it), not this.

**How it knows which line is the prompt** — no pattern, no guessing at its
shape. A prompt is a line the world never finishes: no newline follows it, which
is why your cursor sits on it. The client already holds an unfinished line back
so that a trigger cannot cut one in half, so it knows exactly which line that is.
Where a world marks its prompts with `IAC GA` or `IAC EOR`, the bar updates the instant the
prompt arrives.

**If the bar stays empty**, `.prompt` on its own prints `Prompts seen: N`. At
zero it adds: *this world has not sent one yet. Some worlds never do.* Many MOOs
do not, and nothing can be pinned that was never sent. The count is kept
whether the bar is on or off, and starts again each time you connect.

The bar shows the world's text after ANSI codes are stripped and the ends are
trimmed — not the raw bytes.

Off by default, because it changes where text appears. Also under **Options →
Panes**, and saved with the profile.

## Lowercase start of sent commands

Phone keyboards auto-capitalise the first letter of a “message” field. On a
case-sensitive MUD that treats `Look` as unknown while `look` works, turn on
**Options → Typing → Lowercase start of sent commands**. BlowTorch then softens
only the first letter of each command you send (`Look` → `look`). Mid-line
capitals stay put (`say Hello` stays `say Hello`). Off by default; passwords
are never rewritten.

**One-shot capital.** Prefix with a backslash to keep the capital once: `\Look`
sends `Look`. The `\` is stripped and never reaches the MUD. With the option
off, `\Look` is sent as typed (backslash included).

## Strip accents when sending

Worlds that only accept ASCII still need `usiadz` when you type `usiądź`.
Turn on **Options → Typing → Strip accents when sending** (or `.unaccent on`).
BlowTorch then folds Latin letters with marks on the way to the game
(`usiądź przy stole` → `usiadz przy stole`). Local echo shows the folded
form (`usiadz`); the input bar still shows what you typed. Off by default;
passwords are never rewritten. Lua `SendToServer` from a plugin is not
rewritten (on-screen button commands are).

`.unaccent` with no argument prints on or off. `.unaccent on|off` (also
`true`/`false`/`1`/`0`/`yes`/`no`).

## Hyphenate long words in the input bar

Off by default. With **Grow input bar** on (`.wrap on`), a word that does
not fit the space left on the line breaks with a hyphen. The rest of that
word continues underneath:

```
supercalifragilisticexpialidocious super-
califragilisticexpialidocious
```

The first copy fits. The second does not fit beside it, so you see a
hyphen at the end of the first line. Send still transmits both words
whole, with the space you typed and no hyphen. Copy and command history
do too.

Suggestions stay one chip for the whole word. At the end of the cursor the
ghost sits after the last piece. With the cursor in the middle of the line
the list still sits after the last word, not on the hyphen. A keyboard
that underlines the word you are still typing waits until that underline
goes (usually the next space).

The break uses the width already left of **Edit** and **Send**. Hiding
those buttons widens the line, so a word that was broken may fit again and
the hyphen goes away. Showing them narrows the line and a hyphen may
appear. The corner above the buttons stays empty.

The language chooses those break rules. It does not change the word you
send. **English** is the default. **Phone language** uses the phone's
language when rules for it are built in, and English when they are not.
One language for the whole line.

`.hyphen full on` allows 2 letters before the hyphen. Off, the piece has
to be at least 5 letters. A smaller gap moves the whole word to the next
line.

A password line does not break. A run of digits is not hyphenated. A
hyphen you type yourself (`iron-helmet`) is a real character: the line
may break after it, and that hyphen is sent.

```
.hyphen                    status
.hyphen on|off
.hyphen lang en|phone
.hyphen en|phone        same as lang
.hyphen full on|off
```

Also **Options → Typing → Hyphenate long words**, **Hyphenation language**,
and **Hyphenate more often**.

## The input bar (`.keyboard` / `.kb`)

Commands for the text you are typing, and for the Edit and Send
buttons beside the input bar.

### `.keyboard` / `.kb`

    *(no args)*                Print help
    `insert <text>`            Drop text at the cursor (spaces around words, not punctuation)
    `insertword <text>`        The same thing under its older name
    `insertliteral <text>`     Drop text at the cursor exactly as given, no spacing at all
    `add` / `popup` + text     Set or append input; `popup` focuses the bar and shows the IME
    `flush`                    Send current input
    `close` / `clear`          Hide IME / clear text
    `sel` / `selectall`        Select all
    `cut` / `copy` / `paste`   Clipboard
    `start` / `cursorstart`    Caret to start
    `end` / `cursorend`        Caret to end
    `stepf` / `stepr`          Caret one character right
    `stepb` / `stepl`          Caret one character left
    `stepu`                    Previous command (always — even when the bar is wrapped or multi-line)
    `stepd`                    Next command (always)
    `lineu` / `lined`          Caret one visual line up / down; does not recall history

Examples: `.kb popup reply`, `.kb sel`, `.kb cut`, `.kb start`, `.kb end`, `.kb stepf`, `.kb stepb`, `.kb stepu`, `.kb lineu`.

`.kb hello` and `.kb help` print that usage and do not put those words in the bar. Text goes in with `.kb insert` or `.kb add`.

**`insert` vs `add`.** `add` glues text onto the end exactly as given; `insert`
puts it where the cursor is and works out the spaces (words get spaces;
punctuation attaches), so the bar never ends up reading `ktroll` or `slowo ,`.
`insert` also does not expand aliases — the text goes in as typed, which is
what you want when the text is a name you pointed at. Its main use is a
tappable word bound to `.kb insert $word`; see below.

**`insertliteral`** is `insert` with the spacing rules switched off: what you
give it lands at the cursor character for character, which is the one to use
when you need a leading space or want two things run together on purpose.

**Edit** on the input bar expands Sel/Cut/Copy/Paste plus a compact **← ↑ ↓ →** pad (hidden again with **Hide**). ↑/↓ recall previous commands (same as hardware up/down and `.kb stepu` / `.kb stepd`); they do not walk visual lines of a wrapped bar. `.kb lineu` / `.kb lined` move the caret one line. ←/→ move the caret one character.

### `.last` / `.Nlast`

`.last` sends the newest command again. `.2last` sends the one before it, `.3last` the one before that. You sent `north`, then `look`, then `inventory`: `.last` sends `inventory`, `.2last` sends `look`, `.3last` sends `north`. `.last` is not sent to the world and is not kept in command history, so the next `.last` sends `inventory` again. N is 1 through Input history size (10–100). If that command is not there, the window says so and nothing goes out. `2last` with no dot is a game line. The resent line is the one ↑ would put back, so an alias on it runs again.

`.last input` puts that command in the input bar and does not send it. `.2last input` is the one before it. One space, then `input`. The caret sits at the end, so the next keystroke adds to the line. `.lastinput` (no space) and `last input` (no dot) are game lines. If that command is not there, the window says so and the bar is left as it was.

With **Keep last command after send** on, `.last` leaves the resent line in the bar, selected, the same as Send. With it off, the bar is cleared.

Each world keeps its own list. `.switch` saves the list you were looking at and loads the one for the world you land on. Up and down, `.last`, `.last input`, `.lastlist`, and `.lastbar` all use that list.

`.lastlist` opens a window of this world's recent commands, newest first. `.lastlist list` is the same window. `.lastlist float`, and `.lastfloat`, show the newest commands as chips over the game, the same shape as suggestion chips. A tap sends that command. Drag the grip to move the chips. A tap on the grip hides them, and so do `.lastlist float off` and `.lastfloat off`. `.lastlist float on` shows them. `.lastlist float toggle` flips them. `.lastfloat 5` shows the 5 newest and turns the chips on (1–100). `.lastfloat length 12` shows 12 characters of each (3–40). Until you set them, 8 chips and 20 characters, kept for this world. `.lastlist float 5` and `.lastlist float length 12` are the same. Dropped back near where they started, they follow the input bar again, on their own, whether or not suggestion chips are floating. The backing is as see-through as those suggestion chips (`.suggest opacity`). `.lastlist bar` turns on the recent-command bar (the same as `.lastbar on`) and puts the window and the float away. `.lastbar 5` is how many chips on that bar (1–100). `.lastbar length 12` is how many characters of each (3–40). `1` is what `.last` sends, `2` is what `.2last` sends. It shows only the commands kept (10–100, default 75). The window scrolls, resizes, and has a close button. The gear, and **Options → Panes → Extra text windows → Recent commands…**, set the same things: how see-through the frame is, how many commands to keep (Input history size), the font size (10–32), a thin line between entries, **Don't wrap lines**, **Tappable**, **Minimal frame**, and **Keep opacity**. Don't wrap lines keeps each command on one line, so a narrow window cuts off the end. Tappable means a tap sends that line: the row lights up, and lifting sends it. Dragging up or down scrolls the list the same way as with Tappable off, and that drag does not send. A second finger outside the list cancels the tap. Minimal frame hides the title, the gear, and close. Keep opacity leaves the window fill at the opacity you set and only hides that chrome; without it the fill disappears too. Hold a row and tap the list with a second finger to bring the frame back. `.lastlist frame on` brings it back. `.lastlist frame off` hides it. Hold the list (when it is not tappable) or open **Recent commands…** for the rest of the options. Whether the window is open, and where you left it, is remembered for this world. Leave and come back, or kill the app and open that world again, and it is still there. Back does not close it. The close button does.  It is not an extra-text slot: game lines are not written into it.

`.lastbar` is a strip of those same commands, between the suggestion chips and the edit strip, above the input row. It is off until you turn it on. `.lastbar 5` shows the 5 newest and turns it on. `.lastbar 10` shows 10. The count is 1 through 100. If fewer commands are stored, you see what is there. `.lastbar off` hides the strip and remembers that. `.lastbar on` shows it again with the saved count (5 if you never set one). `.lastbar` with no argument prints the count, how many characters, the order, and whether it is on. It does not toggle.

`.lastbar length 12` shows 12 characters of each command. The range is 3 to 40. The default is 20. A shorter command is shown whole. A longer one is cut at that many characters. Hold that chip to read the rest.

`.lastbar order left` (the default) puts First on the left and older numbers to its right. `.lastbar order right` puts First on the right. You sent `north`, then `look`, then `inventory`. Left, left to right: `1 inventory`, `2 look`, `3 north`. Right: `3 north`, `2 look`, `1 inventory`. The number is the same as `.Nlast`. A tap sends that command, so an alias on it runs again. Hold a chip and the whole command shows above it. Slide onto the next chip and the preview follows. Lift sends the command under your finger. A second finger anywhere else dismisses the preview and sends nothing. The command itself is not sent to the world. Anything else is local usage and is not sent.

Each world keeps its own on/off, count, length, and order. **Options → Typing → Recent command bar…** is the same controls.

**Options → Window → Input bar → Show Edit button** / **Show Send button** (both on by default). Dot commands: `.editbutton on|off`, `.sendbutton on|off`, `.editpanel on|off` (tools strip). With Send hidden, use keyboard Send/Enter or `.kb flush`.

### `.editbutton`

```
.editbutton
.editbutton on | off
```

Shows or hides the **Edit** button (same as Options → Window → Input bar → Show Edit button). No argument prints status.

### `.editpanel`

```
.editpanel
.editpanel on | off | toggle
```

Says whether the Edit tools strip above the input row is open. Same strip as the **Edit** button. No argument prints that and the usage. `on` and `off` force it. `toggle` flips it.

`.editrows on` puts that strip on two rows while the phone is landscape (Select, Cut, Copy, Paste, then the cursor pad). `.editrows off` (the default) keeps one full-width row in both orientations.

### `.sendbutton`

```
.sendbutton
.sendbutton on | off
```

Shows or hides the **Send** button (same as Options → Window → Input bar → Show Send button). No argument prints status. When off, send with the keyboard Send/Enter key or `.kb flush`.

## Hardware keyboard shortcuts

Partially experimental. Android does not read every keyboard the same way. What a key does also depends on the keyboard app installed on the phone.

`.shortcuts` with no argument prints on or off and does not change it. `.shortcuts on` turns them on, `.shortcuts off` turns them off, and `.shortcuts edit` opens the list. `.help shortcuts` is this explanation. The same text is the **?** card on that list. Options → Typing → Hardware keyboard holds the switches for this world: hardware keys on or off, walking with the number pad, the number row, direction keys while a line is being edited, and Ctrl editing keys. Up matching what the bar already says stays on Typing.

A chord sends a line. Ctrl+K can send `kill goblin`. A tap line of `.kb insert say` puts `say` in the bar. F1 starts empty. You can replace the key or the line. The switch on a row turns that one shortcut off, and the row stays. That key then types as usual.

A short press sends the tap line. Hold waits 450 ms, then sends the hold line once. Repeat sends the tap line immediately and again every 200 ms until you let go. A hold command and Repeat cannot both be on. Typing a hold command turns Repeat off. Turning Repeat on clears the hold command.

Local echo, checked, prints that key's line even when Options → Connection → Local echo is off. Unchecked, the line is not printed, and the game still receives it. A password prompt still hides it.

The rose is a preset you apply. Compass words fills 8 with `north`. Until Done, 8 still types. Modifier None walks on the bare number. Alt walks on Alt plus the number, and the bare number types: Alt+8 sends `north`, and 8 types. Ctrl is the same with Ctrl. Look is a second layer. With Alt walking, Ctrl+8 sends `look north`. The walk-lock button sends `.shortcuts toggle`. The bar shows Pad walks. That means the number pad is sending directions. It is not a second list of shortcuts. Alt or Ctrl alone turns it on when the pad's modifier is that key.

The shortcut form has no action list. The tap line is the whole shortcut. `.kb flush` sends the bar. `.kb clear` empties the bar. `.clearbar` does what Escape does: a recalled line puts the draft back, any other text clears the bar, and an empty bar hides the keyboard. Put `.clearbar` in a tap command to bind that to a key. The Escape key that shortcuts turn on does the same until you replace its line. `.stepback` sends the reverse of the last direction the number pad walked. After the pad walked `north`, `.stepback` sends `south`. A second `.stepback` sends `south` again. Until that pad has walked, it sends nothing. Put `.stepback` in a shortcut's tap command to bind it to a key.

`.prefix` is off at the start. Up and Down step through every command, even when the bar says `ki`. The up and down on the Edit strip do the same. `.prefix on`: type `ki` and Up finds `kill goblin`. `.clearbar`, and that Escape key, puts `ki` back. The next one clears the bar. An empty bar hides the keyboard. A dialog keeps the Escape key. While a recalled line is showing, that next press restores the draft and does not clear the bar. That row can be turned off like any other. `.prefix` with no argument prints on or off. `.prefix toggle` flips it. The switch is Options → Typing → Up finds a command that starts with what you typed.

`.scrollnew` jumps the game text to the newest line. Ctrl+Enter and Ctrl+End start as that line. Enter still sends the line. `.scrollv 10` moves toward the text that was above. `.scrollh 10` moves to the right. `.kb start` and `.kb end` move the caret. Up and Down stay in the input bar. They do not move to Send, Edit, or the overflow button.

Ctrl+Left moves back one word. Options → Typing → Hardware keyboard → Keep Ctrl editing keys, off, lets a shortcut on that chord run. `.shortcuts off` sends keys into the bar. Right Alt+a still inserts ą. Ctrl and Alt together are not a shortcut unless that exact chord was bound.

**Follow a button** lists every button set, under that set's name. Sets start closed. Tap a set to open it. Each row shows the button's id. The search box matches the words on the button, its name, its id, its command, its hold line, and the set name. Choosing one follows that button: the key sends whatever the button sends now, including after the button changes.

</details>

<details>
<summary>Triggers and scripts</summary>

## Aliases and triggers (patterns / `$1`)

BlowTorch does not use TinTin-style `%1` wildcards. Patterns are **regular
expressions** (Java regex). Captured pieces go into `$1`, `$2`, … in the
replacement or trigger action.

### Aliases

Open the alias editor from the session Options / editors list.

- **Replace** = pattern to match what you type  
- **With** = text to send (can include `$1`, `$2`, …)  
- Optional **start of line (^)** / **end of line ($)** checkboxes

Examples:

    `c`
        With: `cast`
        You type: `c fireball`
        Sent: `cast fireball`

    `^cast (.+)$`
        With: `c $1`
        You type: `cast fireball`
        Sent: `c fireball`

    `^kill (.+)$`
        With: `k $1`
        You type: `kill goblin`
        Sent: `k goblin`

Notes:

- Without `^`/`$`, BlowTorch wraps the pattern in word boundaries and uses
  normal regex `$n` groups in **With**. A word is letters, digits, and `_`,
  in any alphabet.
- With **both** `^` and `$`, `$1` is the first `(…)` group in the pattern
  (example above).
- With **only** `^` (no trailing `$`), the line is split on spaces: `$0` is
  the first word, `$1` the next, and so on.

**Changing an alias from the input bar:** for a simple word name (letters,
digits, `_`), type:

```
.name new replacement text
```

That updates the **With** field only. Example: alias key `c`, then
`.c cast 'fireball'` sets the replacement. Patterns with spaces or regex
(like `^cast (.+)$`) must be edited in the alias dialog — the `.name …`
shortcut only works for simple `\w+` keys.

**Local echo (per alias):** the alias editor has a **Local echo** spinner:

- **Use client setting** — follow Options → Connection → Local echo (default)
- **Always show** — echo this alias’s expanded text even when Local echo is off;
  also shows `[name=>…]` when a trigger/command updates the alias via `.name …`
- **Always hide** — suppress expansion echo and `.name` update echo even when
  Local echo / Echo alias updates are on

For **Use client setting**, `.name` update echoes also need **Options → Connection →
Echo alias updates** (default on).

Telnet password masking still wins: while the server holds ECHO, nothing is
echoed, including Always show. The typed shortcut is never what appears —
you see (or hide) the **expanded** command, same as today.

**Set Variable on an alias:** the alias editor has the same Set / Add number /
Subtract / Append / Unset action as a trigger. It runs when the alias matches,
in addition to **With**. `$1` is what you typed.

    Replace   `^kk`
    With      `kill $1`
    Set Variable  `target` = `$1`,  `kills`  Add `1`

You type `kk goblin` → the game gets `kill goblin`, `target` becomes `goblin`,
and `kills` goes up by one. Tick **Keep after restart** on the action if the
value should survive closing the world (sidecar next to the profile, not the
XML).

### Triggers

In the trigger editor:

- **Literal?** on → match the pattern as plain text (no regex)  
- **Literal?** off → pattern is a regular expression  
- **Keep going?** on (default) → every trigger that matches this line still
  runs. One can rewrite a channel tag and another can gag the spam inside it.
  Off → after this trigger fires, later triggers are not tried on this line.
- **Fire** → **Every time** (default); **Once, until enabled** (first match,
  then quiet until you turn the trigger off and on); **Once, until I send**
  (first match after you type a command, then quiet until you type another.
  Ack from the trigger does not count). `look` with thirty bright names:
  the first phrase is `$1`, the rest of that look is ignored, the next
  `look` is free.  
- **Order** → smaller number runs first (default **10** for every new
  trigger, so a replace you never numbered is at 10). **9 is not "on
  top"**: it runs *before* that replace, and the replace can wipe the
  colour. A colour at **11** already runs after a default replace; **20**
  is only a gap so you can slot something in between. A channel rewrite
  at 10 and a word colour at 11: `CORPCHAT: Name
  opens north` stays channel colour except `opens` is yellow. Off-channel,
  `Name opens north` is yellow throughout that word. Two triggers with the
  same number run A→Z by name;
  the editor says when they share a number — split them if that order is
  wrong. Keep going? does not set this order. Lines that arrive together
  run from the top. On each line, this number decides which trigger runs.
  A line lower in that text does not fire before a line above it. The list
  shows the number on each row. Options (`=`) can sort by sequence instead
  of group, name (the default). Sorting **All** by sequence is not fire
  order: on each line, main runs, then each plugin.  
- **Who else fires** → type a game line under Order. Other enabled triggers
  that also match that line are listed **with their numbers**, so you can
  see the replace is at 10 and put the colour at 11. It tries one line.
  It does not compare patterns.  
- **Preview** under the pattern box is three lines; **Show all** / **Show less**
  opens the rest (what the pattern will really match, alias paste, compile).
  **New Action** stays pinned above Cancel / ? / Done.  
- **Group** → optional label (e.g. `combat`); blank = ungrouped. Use the
  **Group** dropdown (existing names) or type a new name below it. The Triggers
  list shows `[group]`, sorts by group, and has **Plugin** / **Group** spinners
  under search (All / Main / plugins, and All groups / (default) / named).
  **More** is Enable/Disable all for the current filter, and on Triggers
  a sort-by-sequence toggle and **Clear group label (keeps triggers)**.
  That takes the group name off every trigger in the current filter. The
  triggers stay. **All** and **(default)** are not labels: nothing is
  cleared and nothing is deleted. Group filter is the spinner under search,
  not that menu.
- **Conditions** → extra gate after the pattern matches — not a substitute
  for the pattern. Optional AND/OR list checked before responders. Empty =
  always fire. Types: Trigger enabled/disabled (pick another trigger;
  `plugin:name` ok), **Only if trigger matches this line** (that trigger's
  Pattern + Match style; not its actions or
  conditions; off/missing/self/timer = closed), Alias enabled/disabled, Alias replacement equals,
  Variable equals/exists/below/above, Timer exists/running/remaining below or
  above a number of seconds, and whether this window is in front (the
  recent-apps list counts as not in front). Set vars with the **Set Variable** responder or
  Lua `SetVariable` / `GetVariable` / `UnsetVariable` (Lua stays session-only).
- **Match style** → Ignore / Require / Forbid each incoming colour and SGR
  flag (bright vs bold, italic, underline, strike, reverse, faint, blink,
  OSC 8 link). **ALL layers** vs **ANY layer**. Extra attributes OK vs none
  (unexpected underline is fine if you only required bold, or it is not).
  **Exact recipe** vs **Looks the same**: Exact compares how the world sent
  the colour (ANSI 32 is not xterm 2). Looks compares the RGB Colorizer
  would use before Light paper, so two greens that look the same both
  match. You can set that in the editor; `.grabber` only seeds it.
  Pattern may be blank when a Require or Forbid is set — colour-only.
  Then `$0` and `$1` are the styled run, so Ack `look $1` sends that
  phrase; there is no regex group. Pattern plus style: the text matches
  as today, and the matched span must also pass the style. Pattern is the
  line matcher; Run text is an extra layer on that match, not a second
  pattern. Colour from a
  Color action is not the world's style. `.grabber` fills these layers
  from a glyph — see `.grabber` below.

In regex mode you can capture with `(…)` and use `$1`, `$2`, … in Ack,
Replace, Toast, Notification, Speak, Set Variable text, Send to thread, and
similar actions. A Notification shade title is the world name, then the title
you typed, so several sessions can be told apart. `$` on its own is end of line, not a dollar sign: to match
`earned $70` write `earned \$70`. Invisible paste characters (a zero-width
space in front of `^`) are ignored in regex mode — they are how a pattern
that looks right matches nothing.

### Speak Out Loud

The **Speak Out Loud** action says the message with the phone's own voice — for
the line you must not miss while you are looking at something else. A tell, a
warning, a health threshold.

    `(\w+) tells you`
        Action: Speak Out Loud, say: `$1 is talking to you`

It uses the speech engine your phone already has, so it adds nothing to the size
of the app and uses whatever voice and language the system is set to. Phones
with no engine installed simply stay quiet.

**Say this at once, cutting off the previous line** decides what happens when
two things want to be said in the same second. Off, they queue and are read in
order — right for a tell, which is still worth hearing a moment later. On, this
one stops whatever is mid-sentence and is read straight away — right for
anything that is only true *now*. "You are bleeding" read out fifteen seconds
late, after four misses have been announced, is worse than not read at all.

**▶ Say it now** reads the message aloud there and then, so you can hear it
before you rely on it. Nothing is spoken when you press Done — the phone talking
by itself because someone closed a dialog is not a thing anyone wants in public.

**?** explains what to check when it stays silent, and opens Android's own
text-to-speech settings, where voices are installed.

Either way the speech never runs far behind the screen. At most a few lines wait
their turn; past that the backlog is dropped and the newest line is read
instead, because speech describing a fight that has already ended helps nobody.
The same line repeated within a second and a half is only said once.

It speaks whether or not the game window is in front, which is the point of an
alert.

**Quiet while you type** (Options → Sound) is **off** by default. Turn it on and
a speaking trigger drops anything it would have said between the first letter of
a command and sending it — dropped, not held back, because a backlog let loose
the moment you press Send would read you a fight that has already moved on. It
does **not** cut short a line that is already being spoken, so a sentence that
started before you touched the keyboard finishes. Worth it if you write long
tells while a chatty trigger reads the screen at you. Leave it off if your
speaking triggers are alerts: you type most in a fight, and that is the moment
this makes the phone go quiet.

Timers have the same action, so a timer can say "potion ready" instead of only
printing it.

Examples (Literal off):

    `You hit (.+) for (\d+)`
        Action text: `emote crushed $1 ($2 dmg)`
        Meaning: Name → `$1`, damage → `$2`

    `A (.+) appears`
        Action text: `kill $1`
        Meaning: Auto-target the thing that appeared

**Patterns across several lines.** A trigger can match a block, not just one
line. Write `\n` where the line break is:

    Pattern        You see (.+) here\.\nIt looks (\w+)
    Meaning        thing → $1, condition → $2, from two different lines

Two rules worth knowing:

- **`.` never crosses a line break.** `.+` stops at the end of its line, so a
  block pattern has to say `\n` for every break it spans. This is what keeps a
  greedy pattern from swallowing your whole screen.
- **`^` and `$` bind to each line**, not to the block, which is the readable way
  to write one:

      ^\+-+\+$\n^\| (.+) \|$\n^\+-+\+$
      matches a three-line box and captures what is inside it

A **Gag** on a multi-line pattern removes the whole block, not just its first
line — one trigger to hide a five-line advert. With **Send to window** set, the
whole block is forwarded there, in the order it arrived.

Colour still marks the first line of a match; colouring a whole block is not
done yet.

**Sample — fire only if another trigger is enabled:** create trigger
`combat_mode` (any pattern; leave it disabled until you want the mode on). On
a second trigger, under **Conditions**, Add → Trigger enabled → pick
`combat_mode`. Responders on the second trigger run only while `combat_mode`
is enabled (`.trigger on combat_mode`).

**Sample — gag a channel line, leave a minimap `--`:** trigger `tag` with
Pattern `[chan]:` and Match style on the tag colour. Trigger `dash` with
Pattern `--` and Match style on the dash colour. Trigger `spam` with the
same `--` pattern and dash style, Conditions → *Only if trigger matches
this line* → pick `tag`, action Gag. A minimap `--` has no tag, so `tag`
would not match that line and the gag stays closed. `tag` and `dash` need
no actions; they are the conditions `spam` looks at.

**Using an alias in the pattern.** Type an alias's **name on its own** in the
pattern box and the trigger watches for that alias's *text* instead of the name.
Edit the alias later and every trigger using it follows at once.

    Alias   item → circuit
    Pattern `item`
    Matches the word `circuit` in the game text

To use one **inside a longer pattern**, write `$alias{name}`:

    Pattern `You see a $alias{item} here\.`
    Matches `You see a circuit here.`

Both work in Literal and regex mode — in regex mode the alias's text is pasted
in as regex, in Literal mode as plain text. The braces are required in the
second form, so `$1` is still a capture and never an alias. The preview under
the pattern box always names the alias it found and the text it will watch for.

**Changing the alias updates the triggers straight away** — whether you edit it
in the Aliases dialog or set its text from the input bar with `.name newtext`.
Nothing has to be reopened and no new line has to arrive: the lines already on
screen are re-marked, so a tappable word loses its frame on the old text and
gains it on the new one where it stands.

**Four aliases cannot be used.** The pattern is then left exactly as you wrote
it, so the trigger visibly does not fire rather than quietly watching for
something else. The preview says which of the four it was:

1. **No alias of that name.**
2. **The alias is several commands** — `sip health;stand`. That is not one
   piece of text the game can print.
3. **The alias uses `$1`-style captures from what you type** — `get $1 from
   bag`. A trigger has nothing to fill those from.
4. **The alias names another alias.** One level only, so a pair of aliases
   naming each other cannot loop.

A **disabled** alias still gives its text: disabling stops it expanding what you
*type*, and the trigger is only borrowing the words.

**If you want the name itself as text:** only a pattern that is *exactly* the
name is replaced. Turn **Literal?** off and write `^name$` and it is a pattern of
its own again.

The **?** button says all of this on the phone. There is one on each of the
Aliases, Triggers and Timers lists — what that kind of thing is for, with
examples — and one beside Done in each of the three editors, for the fields in
front of you. (**More** on a list is its actions menu, not help.)

**Trying a trigger without the game:** `.simulate some text` feeds a line in as
if the server had sent it, so the trigger fires and a colour, a gag or a
tappable word can be checked on a line you wrote yourself. Nothing is sent to
the server. `\n` starts a new line: `.simulate You are hungry.\nYou are thirsty.`
Write `;;` for a `;` in the text: a single `;` ends the command, and what
follows it is sent to the world as usual. It needs a connection; the offline
tutorial world counts.
`.note some text` only prints the line; triggers do not see it.

**GMCP note:** a **literal** trigger whose pattern starts with `%` (default
GMCP character) is a GMCP hook (`%module.path`), not a line wildcard. See
GMCP below.

Options → Connection → **Regular expression warning** controls the reminder
dialog when you turn Literal off.

### Aliases and Timers list filters

Triggers, Aliases, and Timers lists show **Plugin** (All / Main / plugins) next
to search. Triggers and Timers also show **Group** (All groups / (default) /
named). Changing a spinner rebuilds the list and shows a short toast.
Enable/Disable all (Triggers/Aliases) stays under **More**. Triggers
also have **Sort by sequence** there (list view only; fire order is still
the Order number).

Timers support an optional **Group** in the timer editor (same idea as
triggers): list subtitle `[group]`, sort by group, XML `group` attribute.
**More → Clear group label (keeps timers)** takes that name off the timers
in the current filter. The timers stay. **All** and **(default)** do not
clear a label.

Timers also support **Conditions** in the timer editor — an extra gate when
the timer fires (same AND/OR types as triggers). Empty = always fire
responders. Types: Trigger enabled/disabled, Alias enabled/disabled, Alias
replacement equals, Variable equals/exists/below/above, Timer exists/running/remaining
below or above a number of seconds, and whether this window is in front
(the recent-apps list counts as not in front). *Only if trigger
matches this line* stays closed on a timer (no game line). Set vars with the **Set
Variable** responder (Set, Add number, Subtract number, Append, Unset; optional
**Keep after restart**) or Lua `SetVariable` / `GetVariable` / `UnsetVariable`
(Lua stays session-only). Use `${name}` in alias or action text — variables are not
typed into the trigger pattern.

### Finding a command without leaving the game

    .help            every dot command, one line each
    .help sound      only the ones whose name contains "sound"
    .commands        the same thing

Grouped by what they are for, printed into the game window. The list is built
from the commands the app actually has, not from a list written by hand, so a
command added later cannot go missing from its own help. Many commands print
usage when typed with no arguments (e.g. `.sound`, `.map`); others act
immediately (e.g. `.disconnect`).

### The menu a tapped word opens

Tap a word that has more than one action and a short menu opens right next to
your finger, over the game text. Because it sits on top of the thing it is
about, it can be made see-through:

    .tapmenu opacity N     (20 to 100)
    .tapmenu               (what it is set to now)

Only the backing fades. The commands stay fully readable at every setting —
same rule as the suggestion chips, because a menu you cannot read is worse than
one that covers something. Also in **Options → Window → Layout → Tapped-word menu opacity (%)**.

### Making a trigger make a noise

Four ways, and they answer different questions.

**Play a sound.** Give the trigger a **Play a Sound** action and it plays a
short sound file. In a fight this is the one you want: a ping is over in a fifth
of a second where a spoken sentence takes two, and a MUD can print six lines a
second. Each trigger carries its **own** sound, so a tell and a critical hit do
not have to sound alike.

    Pattern:  ^\w+ tells you
    Action:   Play a Sound → Soft chime

Where the sound comes from, in the order the picker offers them:

- **The sounds that ship with BlowTorch.** These can never go missing and
  need no permissions. Start here.
- **Your own files, from `/BlowTorch/sounds` on the phone's shared storage.**
  Drop `.wav`, `.ogg`, `.mp3` or `.m4a` files in that folder and they appear in
  the list. The folder is created the first time you open the picker.
- **Anything else on the phone,** through *Pick from storage*.

**Keep your own sounds in that folder and leave them there.** A sound of yours is
remembered by *where it is* — the app does not copy it inside itself, so it stays
your file and costs the app nothing to carry. The price is that moving or
deleting it makes the trigger go quiet. That case is not passed over in silence:
the action's editor shows **MISSING** next to the name and says where the file
should be, and the error log records it once. The fix is on the same screen —
put the file back, or open the action and pick another sound.

**Which volume it uses.** By default the **media** volume — the game-and-video
one your phone's side buttons reach for. That is a decision with a story: the
first build played on the *notification* volume, which follows the ringer, so a
silenced phone meant silent triggers and no clue why. Nobody turns their ringer
on for a game.

    .sound stream media | notification | alarm
    .sound warn on | off
    .sound                       (what it is set to now)

`alarm` is the loudest and usually gets through Do Not Disturb — for the one
trigger you must not miss. `notification` is still there if you want trigger
sounds to follow the ringer switch along with everything else.

And because a volume turned to zero has no symptom at all — the trigger fires,
the sound plays, nothing comes out — the app says so: a short message, at most
one every thirty seconds, naming the volume to turn up.

Two ways to switch that off. **Per action**, with the *Warn me if the volume is
off* box in the Sound and Speak editors — on by default, so a trigger you have
deliberately pointed at a muted phone can stop nagging while every other one
still tells you. And **globally**, `.sound warn off`. The thirty-second limit is
shared, so ten alerting triggers still produce one message, not ten.

Two numbers on that editor:

- **Volume %** — how loud, 0 to 100, on whichever stream **Trigger sounds play
  on** is set to (Options → Sound, default **media**). A phone on silent still
  silences **notification**-stream triggers; **media** and **alarm** follow
  their own volume sliders.
- **Gap (ms)** — the shortest time between two of *this* trigger's sounds,
  250 ms by default. It stops a trigger that matches every line from turning
  into a buzz. `0` turns it off. Each trigger counts its own gap, so one noisy
  trigger never silences another.

Timers can play a sound too — same action, same editor.

**Speak it.** Give the trigger a **Speak** action and it says the line out loud.
Good for something you need the words of — a tell, a name, a number. It runs in
the connection service, so it is heard with the game in the background and the
screen off. Speech is queued three deep and the newest wins, so a fight does not
put you a minute behind. **Quiet while you type** (Options → Sound, **off** by
default) drops new speech while you are composing a command; turn it **on** if
chatty triggers should not talk over your typing.

**Ring the bell.** Give the trigger an **Ack With** action of `.dobell` and it
fires the bell reaction — whichever of vibrate, notification and the on-screen
bell are turned on in **Options → Sound**. Better than speech in combat for one
reason: a buzz is over in a moment and a sentence is not, and a MUD can print
six lines a second.

    Pattern:  ^\w+ tells you
    Action:   Ack With → .dobell

If nothing happens, type `.dobell` by hand: with every bell reaction turned off
it now says so and names the three switches, instead of leaving you guessing
whether the trigger fired. Only **Vibrate** is on by default, and a phone in
silent mode, Do Not Disturb, or some OS profiles can still swallow
the buzz.

`.dobell vibrate` (optional `short`, `long`, `strong`, or `burst`; default `short`)
buzzes **now**, even if Options → Sound → Vibrate is off. `burst` is three
quick taps — easier to feel in a pocket than short vs long. `.dobell alert`
shows the on-screen bell icon **now**, even if Display bell is off. Neither
needs Notification or Display bell. Use them to check the phone; they do not
change those switches.

What the bell cannot do: it is **one reaction for the whole profile**, so every
trigger that rings it sounds the same, and it plays the system notification
sound rather than a file of your choosing. That is what **Play a Sound** above
is for; the bell is still the quickest way to get a buzz out of a trigger
without choosing anything.

**Notification.** Posts a line in the shade. The Sound and Vibrate boxes on
that action play through the same paths as **Play a Sound** and `.dobell
vibrate` — not through the Android notification channel (that one follows the
ringer, so a silenced phone is silent, and Android 8+ ignores a per-notification
tone on a channel). **Phone notification sound** is the ringtone the phone uses
for notifications, played on the Play a Sound volume (media by default).
**Default pulse** is a short double buzz. The shade still appears if you turn
both off.

### Send to thread

**Send to thread** copies a matching line into a chat thread. The line still
appears in the game window — this does not gag it. You write the pattern;
there is no built-in channel or tell pack.

    Pattern:  the regex that matches the line
    Action:   Send to thread → thread id (a name you choose, or `$1`)

Thread is the conversation key (a name you choose, or `$1` for whoever sent
a tell). Title and body are optional; a blank body stores the matched line.
A body of `$1 $3` stores those captures, and each keeps the color and bold
it had on the line. `\27[1m` before text sets bold, `\27[32m` is green,
`\27[1;31m` is bright red, and `\27[0m` goes back to the color on the line.
The code is not shown in the bubble.
On the trigger, Reply may be `tell $1 $text` — `$1` becomes the name when
the thread is created; `$text` stays for the reply box. That capture form is
not what Send uses. In ⚙ **Reply**, put the name in the template:
`tell Bob $text`, `ooc $text`, or `$text` alone. Leftover `$1` is refused.
The Send to thread editor uses the same labels as ⚙ (Reply, not a
separate “template” name).

**Chat → ⚙ → tap My lines** in that conversation. Type the name the world
prints when you speak, not the channel tag and not a pasted line. A one-word
name already matches `Ada says` and `Ada asks`. If you typed the verb,
add the other form: one per line, or `Ada says; Ada asks`. Tap **?** in
that submenu for My lines and Reply examples. Worlds print chat
differently — there is no one prefix. `[ooc] Ada says, "hi"` is yours if
My lines is `Ada`. `[ooc] Bob says, "hi Ada"` is Bob's. Colour chips in
the submenu are that chat only.

### `.alias` forms

```
.alias                         how many are on (same as status)
.alias help                    this list
.alias list                    every alias and whether it is on
.alias status [name]           counts, or one alias and what it expands to
.alias on|off|toggle <name>    turn one on or off
.alias all on|off              every alias in main settings
```

Use `plugin:name` when the same name exists in more than one plugin. A disabled
alias stops matching immediately.

### Session variables in alias text

Write `${name}` in an alias replacement to drop in a session variable:

    `att`
        Replacement: `kill ${target}`
        Variable: `target` = `goblin`
        Sent: `kill goblin`

Set the variable from a trigger's **Set Variable** action, from an alias that
matches what you type (same action in the alias editor), or from Lua with
`SetVariable("target", "$1")`. That is how text the *game* printed reaches a
command you type: the trigger captures it, the alias spends it. An alias can
also set the name itself — you type `kk goblin` and **Set Variable** `target` =
`$1` while **With** sends `kill $1`.

Braces are required, so `${name}` never collides with the numeric `$1`
captures, and a bare `$` in text is left alone. An **unset** variable is left
written as-is rather than becoming empty — sending `kill` with no target is
worse than sending something visibly wrong.

The name inside `${…}` may contain only letters, digits, and `_`. Spaces,
hyphens, and dots are not substituted in alias text (use conditions or Lua for
names like `device.battery`).

Variables are per session unless **Keep after restart** is ticked on the Set
Variable action. Lua `SetVariable` stays session-only.

### Switching alias sets by mode

`EnableAlias(name)` returns whether an alias is live; `EnableAlias(name, true|false)`
turns it on or off. A disabled alias stops matching immediately.

In Lua, `EnableAlias` only toggles aliases in **the plugin that runs the
script**. For aliases in the main profile, use `.alias on|off <name>` — from the
input bar or an **Ack With** action (e.g. `.alias on kk`). Example for a
**plugin** alias set:

```lua
EnableAlias("kk", true)
EnableAlias("travel_home", false)
```

Triggers and timers go further: both carry **conditions** (trigger/alias on or
off, alias replacement equals, variable equals/exists, combined with and/or)
that decide whether they fire at all, edited in their own editors. Aliases
themselves have no conditions — use `EnableAlias` or `.alias` to turn an alias
on or off; a trigger condition can *read* that on/off state or the alias
**With** text.

</details>

<details>
<summary>Recipes</summary>

## Recipes

**Ready examples** you can copy into the editors, then slower walkthroughs
(items 1–15). Field names match what you see. If a field is not listed, leave
the default.

### Ready examples — aliases

Copy these into Options → Aliases → new. **Replace** is the pattern box;
**With** is what is sent. Do not type `^` or `$` into Replace — use the
**start of line (^)** / **end of line ($)** boxes. Those ticks change how
`$1` is filled — see **Aliases** above.

**A1. Word shortcut that keeps the rest of the line**

    Replace              `c`
    start of line (^)    off
    end of line ($)      off
    With                 `cast`

You type `c fireball` → the game receives `cast fireball`. The match is only
the word `c`; the rest of the line is kept. Without word-boundary wrapping,
`c` would also fire inside `cast`.

**A2. Shortcut that takes the next words (`^` only)**

    Replace              `kk`
    start of line (^)    on
    end of line ($)      off
    With                 `kill $1`

You type `kk goblin` → `kill goblin`. With only `^`, the whole typed line is
split on spaces: `$0` is `kk`, `$1` is `goblin`, `$2` the word after that.
`kk goblin sword` with With `kill $1 with $2` sends `kill goblin with sword`.

A bare Replace `kk` and With `kill $1` (no group, no `^`) sends the characters
`kill $1` — there is no capture to fill.

**A3. Whole-line regex (`^` and `$`)**

    Replace              `cast (.+)`
    start of line (^)    on
    end of line ($)      on
    With                 `c $1`

You type `cast fireball` → `c fireball`. `$1` is the first `(…)` group, not
the second word of the line.

**A4. Repeat in front of the alias, not inside With**

With A2 built, type `#3 kk goblin`. The game receives `kill goblin` three
times. An alias whose With is `#3 kick troll` sends that string as one
command — `#` is read before aliases expand.

**A5. Two commands and a pause from one shortcut**

    Replace              `gc`
    start of line (^)    on
    end of line ($)      on
    With                 `get all;.wait 400ms;i`

Needs **Options → Connection → Process semicolons** on (the default). You type
`gc` → `get all`, wait 400 ms, then `i`. `.wait` pauses the rest of **that
same line** (max 1 h). A semicolon the game should see is `;;`.

**A6. Hide a password-like shortcut**

    Replace              `pw`
    start of line (^)    on
    end of line ($)      on
    With                 `password hunter2`
    Local echo           **Always hide**

The typed shortcut is never what appears; Always hide suppresses the
**expanded** echo even when Local echo is on. Telnet password masking still
wins while the server holds ECHO.

**A7. Remember the target and count kills as you type**

    Replace              `kk`
    start of line (^)    on
    end of line ($)      off
    With                 `kill $1`
    Set Variable  name `target`, value `$1` (Set)
    Set Variable  name `kills`, Add number `1`
                  tick **Keep after restart** on `kills` if the count should
                  survive closing the world (sidecar next to the profile, not
                  the XML)

You type `kk goblin` → game gets `kill goblin`, `target` becomes `goblin`,
`kills` goes up by one. `$1` here is the next word (A2 rule).

**A8. Spend a sticky note the game filled in**

    Replace    `att`
    With       `kill ${target}`

A trigger (or A7) must have set `target` first. Braces are required. Only
letters, digits, and `_` inside `${…}` — `${device.battery}` is not
substituted in alias text (use Conditions or Lua for dotted names). An unset
variable stays written as `${target}` rather than vanishing.

**A9. Rewrite With from the input bar**

    Replace    `tgt`
    With       `nothing`

Type `.tgt goblin` (or tap a Tappable Word whose command is `.tgt $1`). The
shortcut only works for a simple `\w+` key — no spaces, no regex in Replace.
Then buttons that say `kill tgt` follow whatever you last set.

**A10. Turn a travel alias off while fighting**

Aliases have no Conditions. From the input bar or a trigger **Ack With**:

    .alias off travel_home
    .alias on kk

Lua `EnableAlias` only toggles aliases in **the plugin that runs it**. Main
profile aliases use `.alias on|off`. `.alias list` shows every alias and
whether it is on.

**A11. A plugin alias from a trigger in that same plugin**

Ack With (leading `/` = inline Lua), only when this trigger lives in the
plugin that owns the alias:

    /EnableAlias("kk", true)
    /EnableAlias("travel_home", false)

**A12. Literal dollar in With**

    Replace    `price`
    With       `say it costs $5`

`$5` is left as written when there is no capture 5.

### Ready examples — triggers

Copy these into Options → Triggers → new. **Literal?** off means regex.
**New triggers default to Literal on** — turn it off for every regex below.
**Keep going?** defaults on. **Fire** defaults to Every time. **Order**
defaults to 10. **Conditions** empty means always fire after the pattern
matches. Conditions → Add: Type starts as **Only if trigger is ON**. Set Type
to **Variable equals** (or another variable type) so **The phone** row
appears, then pick a label such as Headphones are plugged in. Each action
has **Open** (game window on screen) and **Closed**
(window in the background). Tick both to always run; tick neither and that
action never fires.

**T1. Literal spam gag**

    Pattern     `This is spam.`
    Literal?    on
    Action      Gag

Matches those characters, not a regex. `[ 9 | -4 | 1 ]` as Literal is those
glyphs, not a character class.

**T2. Something appears — send a kill**

    Pattern     `A (.+) appears`
    Literal?    off
    Action      Ack With `kill $1`

`$1` is the first `(…)` group. Add a second action **Ack With**
`.note FIRED: $1` while you are building it (recipe 15).

**T3. Rewrite a channel tag, then colour a word**

Two triggers, **Keep going?** on both:

    Name / Order  `chan_tag` / `10`
    Pattern       `^CORPCHAT:`
    Literal?      off
    Action        Replace  (rewrite the tag as you like)

    Name / Order  `opens_word` / `11`
    Pattern       `\bopens\b`
    Literal?      off
    Action        Color  (yellow on that word)

Order 11 runs **after** a default replace at 10, so the colour is not wiped.
**9 is not "on top"** — it runs *before* the replace. **Who else fires**
under Order: type a sample line to see the other numbers.

**T4. Gag, then stop later triggers on that line**

    Pattern        `You are hungry`
    Keep going?    **off**
    Action         Gag

Later triggers are not tried on this line. Leave Keep going on when one
trigger should rewrite a tag and another should still colour a word inside
it (T3).

**T5. First name after you look, then quiet until you type again**

    Pattern     `\b([A-Z][a-z]+)\b`
    Fire        **Once, until I send**
    Action      Color  (or Tappable Word on group 1)

`look` with thirty bright names: the first phrase is `$1`, the rest of that
look is ignored, the next `look` is free. **Ack from this trigger does not
count** as a send — you have to type, or tap a word whose command takes the
input-bar road (not Ack).

**T6. Welcome banner once per enable**

    Pattern     `Welcome to`
    Fire        **Once, until enabled**
    Action      Toast  `session started`

Fires on the first match, then stays quiet until you turn the trigger off
and on (`.trigger off` / `.trigger on`, or the list).

**T7. Hide a three-line box**

    Pattern     `^\+-+\+$\n^\| (.+) \|$\n^\+-+\+$`
    Literal?    off
    Action      Gag

`.` never crosses a line break; write `\n` for every break. `^` and `$` bind
to each line. Gag removes the **whole block**. `$1` is still the text inside
the box (Toast / Set Variable can use it). Colour still marks only the first
line of a match.

**T8. Colour-only, blank pattern**

Seed with `.grabber`, or by hand:

    Pattern        (leave blank)
    Match style    Require the colour/style you care about
    Action         Color or Ack `look $1`

`$0` and `$1` are that styled run — there is no regex group. Pattern plus
style: the text matches as usual, and the matched span must also pass the
style. Colour you paint with a Color action is not the world's style.

**T9. Tappable name plus a colour**

    Pattern          `(\w+) is standing here`
    Literal?         off
    Tappable Word    part `1`, command `.tgt $1`
    Color            on the same trigger (colour is not a Tappable field)

Tap goes through aliases, `.` commands, and `;`. See recipe **9c**.

**T10. Move a line to an extra window**

    Pattern     `^\[ooc\]`
    Action      Gag, retarget `chat`

The line leaves the main window and appears in the extra-text slot named
`chat` (recipe 8). This is not the chat drawer.

**T11. Copy a tell into the chat drawer**

    Pattern           `(\w+) tells you, '(.+)'`
    Literal?          off
    Send to thread    thread id `$1`
    (line still stays in the game window — this does not gag)

Thread is a name you choose, or `$1` for whoever sent it. Reply templates in
⚙ do not keep leftover `$1` — put the name in the template (`tell Bob $text`).

**T12. Speak a tell only in your ears**

    Pattern      `(\w+) tells you`
    Action       Speak Out Loud  `$1 is talking to you`
    Conditions   Add → Type **Variable equals** → **The phone** →
                 Headphones are plugged in

Turn on **Options → Device → Device state as variables** (or `.sensor watch
on`). With it off, `device.*` conditions are **false** and the trigger never
speaks. This is a condition, not a `headphonesin` sensor trigger.

**T13. Shade ping when the window is in the background**

    Pattern        `(\w+) tells you`
    Notification   title `tell`, body `$1` — **Closed** on, **Open** off
    Toast          `$1` — **Open** on, **Closed** off

Notification shade title is the world name, then the title you typed.

**T14. Make a noise**

    Pattern     `You are hungry`
    Action      Sound  (pick a file)  and/or Ack `.dobell`

`.sound stream notification` chooses which volume. `.dobell` fires the Bell
options (vibrate / notification / on-screen).

**T15. Combat group from the input bar (main profile)**

Give healing triggers **Group** `combat`. Then:

    .trigger group on combat
    .trigger group off combat

That reaches main settings **and** every plugin. Lua
`EnableTriggerGroup("combat", true)` in **Ack With** `/…` only toggles
triggers in **the plugin that runs it**. The **Script** action field is a
Lua **function name**, not inline code and not a dot command.

**T16. Gag channel dashes, leave a minimap `--`**

    Trigger `tag`   Pattern `[chan]:`  Match style on the tag colour  (no actions)
    Trigger `dash`  Pattern `--`       Match style on the dash colour (no actions)
    Trigger `spam`  Pattern `--`       same dash style
                    Conditions → **Only if trigger matches this line** → `tag`
                    Action Gag

A minimap `--` has no tag, so `tag` would not match that line and the gag
stays closed. Looks at the other trigger's Pattern + Match style, not its
actions or conditions. Missing, disabled, or **self** is closed. On a
**timer** this condition stays closed (no game line).

**T17. Sip when a numeric variable is low**

    Pattern      (whatever prints after you already stored `hp`)
    Conditions   **Variable is below**  name `hp`  value `30`
    Action       Ack With `sip health`

Equal is false (`30` below `30` does not fire). Non-numeric is false.
**Variable equals** is an exact string (`1` is not `01`).

**T18. All of these must be true (AND)**

Conditions spinner **AND** (the default). Hint: "All conditions must be true
(AND)." One flat list — there is no nested `(A AND B) OR C`.

    Variable equals     `fighting` = `1`
    Variable is below   `hp`  `30`

**T19. Any of these may be true (OR)**

Conditions spinner **OR**. Hint: "Any condition may be true (OR)."

    Only if alias is ON    `kk`
    Only if alias is ON    `att`

**T20. Alias With equals a specific command**

    Conditions   **Alias replacement equals**  alias `tgt`  value `goblin`
    Action       Color

True only while that alias's **With** text is exactly `goblin`.

**T21. Ack with a pause (same road as typing)**

    Pattern     `You see a pile of coins`
    Action      Ack With `get all;.wait 400ms;i`

Semicolon split and `.wait` run on the outbound line, same as A5.

**T22. Watch for whatever an alias currently says**

    Alias     name `item`, With `circuit`
    Pattern   `You see a $alias{item} here\.`
    Literal?  off

Matches `You see a circuit here.` Edit the alias later and the trigger
follows. Four aliases cannot be used (preview says which): missing name;
several commands (`sip health;stand`); `$1` in the alias; nested alias.
A **disabled** alias still gives its text. A pattern that is *exactly* the
alias name (no `$alias{…}`) also pastes that text.

**T23. Phone in a pocket — do not send**

    Pattern      `A (.+) attacks you`
    Action       Ack With `flee`
    Conditions   Add → Type **Variable equals** → **The phone** →
                 Nothing is over the screen

Needs Device state as variables, and a proximity sensor (`.sensor caps`).
Hardware sensor **triggers** (`wave`, `cover`, …) fire in **every open
world**. A condition on one trigger does not.

**T24. Wave the hand over the screen**

Quick: `.sensor wave flee`. Or Triggers editor, **Fires on:** *Wave a hand
over the screen*, Ack `flee`. `.sensor fire wave` runs it without moving the
phone. More than one trigger can answer the same reading — both run.

**T25. GMCP hook is not a line trigger**

A **Literal** trigger whose pattern starts with `%` (default GMCP character)
is a GMCP hook (`%Char.Vitals`), not a line wildcard. It is taken out of the
text cascade. The hook registers a **Script** action (Lua function name) as
a watcher — Ack / Color / Gag on that pattern will not paint game text.
**Options → Protocols → Use GMCP** must be on. See **GMCP
(short)**.

### Ready examples — aliases, triggers, timers and conditions

Build these as a set. Timers: Options → Timers → new. Same Conditions
AND/OR as triggers. Timer actions have Open/Closed too. Timers have no
Tappable Word and no Send to thread. There is no `.timer group` command
(the Group field is only for finding them in the list).

**C1. Combat kit: flag, alias, gated heal timer**

1. Alias A2 (`kk`, start of line on) → `kill $1`, plus Set Variable `target` = `$1`.
2. Trigger named `fight_start` (pattern as your world prints a fight starting;
   Literal on if that line is fixed text):

       Action  Set Variable  `fighting` = `1`

3. Trigger named `fight_end`:

       Action  Set Variable  `fighting` = `0`

4. Timer `heal`: Every `15` s, Repeat on, Ack With `drink health`.
   Conditions → **Variable equals** `fighting` = `1`.
   Optionally tick **Show as overlay widget**.

Leave the timer running. It ticks all the time but only acts while
`fighting` is `1`. Prefer this over start/stop (recipe 12). `.timer play
heal silent` if a trigger must start it without a toast.

**C2. Hungry flag, then auto-eat only when hungry**

1. Trigger `You are hungry` → Set Variable `hungry` = `1`.
2. Trigger `You are satiated` → Set Variable `hungry` = `0` (or Unset).
3. Trigger `A loaf of bread is here`:

       Conditions  Variable equals  `hungry` = `1`
       Action      Ack With `get bread;eat bread`

**C3. Game names a target; you type `att`; a timer considers it**

1. Trigger (Literal off):

       Pattern   `A plush suede (\w+) sits against the wall\.`
       Action    Set Variable  `target` = `$1`

2. Alias A8: `att` → `kill ${target}`.
3. Timer `consider`, Repeat on, Every `30` s, Ack With `att`
   (that **alias** spends `${target}`; putting `kill ${target}` on the
   timer Ack does **not** substitute the variable — only alias With does).
   Conditions → **Variable exists** `target`.

Walk into the room, then type `att`. The timer keeps sending `att` while
`target` is set.

**C4. Tap a standing name onto every button**

Recipe **9c**: alias `tgt` = `nothing`; trigger Tappable Word `.tgt $1`;
buttons `kill tgt`, `look tgt`. To hide those taps out of combat, put the
tappable trigger in Group `combat` and `.trigger group off combat` — that
**disables** it, and disabled triggers are not marked. A **Variable equals**
`fighting` = `1` condition does **not** unmark words: tap rules ignore
conditions.

**C5. Mode switch: travel aliases vs fight aliases**

1. Aliases `travel_home`, `kk` in the **main** profile.
2. Trigger `You attack`:

       Ack With  `.alias off travel_home;.alias on kk`
       Set Variable  `fighting` = `1`

3. Trigger `You flee` / fight end:

       Ack With  `.alias on travel_home;.alias off kk`
       Set Variable  `fighting` = `0`

One Ack line, Process semicolons on. For plugin-owned aliases use A11
instead.

**C6. Heal only in combat and only when hp is low**

Timer `sip`, Repeat on, Every `8` s, Ack With `sip health`.
Conditions **AND**:

    Variable equals      `fighting` = `1`
    Variable is below    `hp`  `30`

A separate trigger must **Set Variable** `hp` from a **finished line in the
game window** (`You have (\d+) hp` → name `hp`, value `$1`, Literal off).
Leave `.prompt on` **off** for that capture: the prompt bar takes the
unfinished prompt and does not run triggers on it. Gauges can still read
that line; this Set Variable trigger cannot while the bar is on.

**C7. Trigger starts a one-shot reminder**

1. Timer `pot_ready`: Repeat **off**, Every `30` s, Notification
   "potion ready" (Closed on so it shows if you switched away).
2. Trigger `You quaff a potion`:

       Ack With  `.timer play pot_ready silent`

**C8. Combat group plus a gated timer**

Healing triggers in Group `combat`. Trigger fight start:

    Ack With  `.trigger group on combat`
    Set Variable  `fighting` = `1`
    Ack With  `.timer play heal silent`

Fight end: group off, `fighting` = `0`. The timer can still use
Conditions on `fighting` so a missed group-off does not keep sipping.

**C9. Speak tells on headphones; notify when the screen is off**

Conditions sit on the **trigger**, not on each action. Open/Closed can
differ per action (T13); two different phone gates need two triggers.

    Pattern  `(\w+) tells you`

    Trigger `tell_speak`
      Speak Out Loud  `$1`
      Conditions      Add → Type **Variable equals** → **The phone** →
                      Headphones are plugged in
      Open and Closed both on

    Trigger `tell_shade`
      Notification    `$1`
      Conditions      Add → Type **Variable equals** → **The phone** →
                      Screen is off
      Closed on

Device state as variables must be on. Two triggers on the same line both
run when Keep going is on (default).

**C10. Auto-loot while an alias is armed**

    Alias `lootmode`  Replace `lootmode`, both ^ and $ on, With `loot`
    (or any With you like)

    Trigger `A corpse is here`
      Conditions  Only if alias is ON  `lootmode`
      Action      Ack With `get all from corpse`

`.alias on lootmode` / `.alias off lootmode` from a button.

**C11. `.wait` on a button, alias, and trigger together**

    Alias `gc`     With `get all;.wait 400ms;i`          (A5)
    Button         Command `gc`                          (alias expands)
    Trigger        Ack With `open bag;.wait 200ms;gc`    (then the alias)

Ack and button commands take the same outbound road as typing: aliases,
`;`, `.wait`, `#n` in **front** of the alias.

**C12. Debug the chain before you trust it**

On the capture trigger, extra Ack `.note got target=$1`.
On the timer, extra Toast `heal tick` (Open on) while testing.
`.trigger status fight_start` / `.alias status att` / `.timer info heal`.
Delete the `.note` when it works (recipe 15).

### 1. A shortcut that takes an argument

**Want:** type `kk goblin`, send `kill goblin`.

Options → Aliases → new:

    Replace   `kk (.+)`
    With      `kill $1`

The `(.+)` captures what you typed after `kk`, and `$1` puts it back. **The
pattern must contain a group** — a bare `kk` has nothing to capture, and `$1`
would be sent literally.

### 2. Remember something the game said, use it later

**Want:** the game names a target; you attack it without retyping the name.

This is the one thing aliases cannot do alone: an alias only sees what *you*
type. A trigger sees what the *game* prints. Two common ways to join them:
a **session variable**, or **rewriting an alias's With text** with
`.name newtext` (see **Changing an alias from the input bar** under
**Aliases** above).

#### Route A — session variable (automatic)

**Trigger** — Options → Triggers → new:

    Pattern    `A plush suede (\w+) sits against the wall\.`
    Literal?   **off** (this is a regex)
    Action     **Set Variable**, name `target`, value `$1`

**Alias** — Options → Aliases → new:

    Replace   `att`
    With      `kill ${target}`

Walk into the room, then type `att`. The client sends `kill recliner`.

Braces are required: `${target}` is a variable, `$1` is a capture. An unset
variable is left written as `${target}` rather than vanishing, so you can see
what went wrong.

The variable **name** is yours (`target`, `mob`, `test1` — whatever you like).
In alias text you read it as `${name}`. Only letters, digits, and `_` work
inside the braces: `${my_target}` yes, `${my-target}` or `${foo.bar}` no. (Names
with a dot, such as `device.battery`, are built-in session variables for
conditions and Lua — not for `${…}` in aliases.)

#### Route B — rewrite the alias (`.att kill recliner`)

Same room line, but instead of a variable you keep a plain alias and change
what it expands to.

**Alias** — Options → Aliases → new:

    Replace   `att`
    With      `nothing`

`nothing` is only a placeholder until something sets a real command.

**Trigger** — Options → Triggers → new (same pattern as above):

    Pattern        `A plush suede (\w+) sits against the wall\.`
    Literal?       **off**
    Action         **Tappable Word**
    Tappable part  `1`
    Command        `.att kill $word`

Tap `recliner` in the game text. The client runs `.att kill recliner` locally —
the same shortcut as typing it yourself. For a simple word alias named `att`,
`.att …` updates **With** only; nothing is sent to the game. Then type `att`
and the client sends `kill recliner`.

You can skip the tap and type `.att kill recliner` by hand after you read the
line. The `.name newtext` shortcut only works for simple `\w+` alias keys (no
spaces, no regex in the key).

**Tip while building one of these:** add a second action to the trigger,
**Ack** with `.note got target=$1`. That prints a line only you can see, so you
know whether the trigger fired before you start blaming the alias.

Route A remembers the target as soon as the line appears. Route B fits when you
already use a word alias on buttons (`kill tgt` — see **9c. Tap a name to
retarget every button** below) or you want a tap to pick the target yourself.

### 3. Combat mode: a set of triggers that arm and disarm together

**Want:** healing triggers that only run while you are fighting.

1. Give each combat trigger the same **Group**, e.g. `combat`.
2. Make one trigger that spots the fight starting. Its action is **Ack With**
   (a leading `/` runs inline Lua):
   ```
   /EnableTriggerGroup("combat", true)
   ```
3. Another spots it ending: **Ack With** `/EnableTriggerGroup("combat", false)`.

Turn the whole group on or off by hand any time with
`.trigger group on combat` / `.trigger group off combat` — that reaches main
settings and every plugin. Lua `EnableTriggerGroup` only toggles triggers in
the **plugin that runs it**; the **Script** action field is a Lua function
name, not inline code.

### 4. A trigger that only fires under a condition

**Want:** auto-eat, but only when a `hungry` flag is set.

On the trigger, under **Conditions**: Add → *Variable equals* → name `hungry`,
value `1`. Empty conditions mean "always fire".

Set the flag from another trigger's **Set Variable** action, or from Lua with
`SetVariable("hungry", "1")`.

Timers take the same conditions, which is how you get "heal every 10s, but only
in combat".

### 5. Two alias sets, one for travel and one for fighting

Aliases have no conditions, but they can be switched:

```
/EnableAlias("travel_home", false)
/EnableAlias("kk", true)
```

Put those in a trigger's **Ack With** action (leading `/` = inline Lua).
`EnableAlias` in Lua only toggles aliases in **that plugin**; for aliases in
the main profile use **Ack With** `.alias off travel_home` / `.alias on kk`, or
type the same from the input bar. `.alias list` shows every alias and whether
it is on.

### 6. One button, ten commands

Edit buttons (⋮ → Edit buttons), then edit a tile:

- **Command** — plain tap
- **Swipe** — eight directions: up, down, left, right, and the four corners
  (↖ ↗ ↙ ↘); each can run a different command
- **Hold** — press-and-hold (~0.45 s)

Set **Switch to named button set** on a tile and tapping it swaps the whole pad
— a movement pad that becomes a combat pad. Same as `.loadset combat`.

### 7. Walk a route

```
.run 3n2ew
.rev 3n2ew
```

Three north, two east, one west. `.rev 3n2ew` walks that path backwards:
e, w, w, s, s, s (undo the last west, then the two east, then the three
north).

Add your own direction **letters** under ⋮ → Speedwalk Directions. Each row
is **Direction** (one letter), **Command** (what `.run` sends), and
**Reverse** (what `.rev` sends). Compass pairs fill Reverse when you leave
it blank: n↔s, e↔w, u↔d, in↔out, enter↔leave, and the diagonals. Custom
exits (`door`, `cave`, `portal`) have no opposite — type the reverse
command in Reverse or `.rev` stops on that letter and tells you to fill it.

Commas insert literal commands and **stay as written** when reversed
(not guessed as `close door`):
`.run 2n,open door,n` then `.rev 2n,open door,n` sends `s;open door;s;s`.

`.walk` needs no letters: every step is a count and the command, sent as
written. `.walk 1ne1sw2e3nw` sends `ne;sw;e;e;nw;nw;nw`, and
`.walk 1nw1climb vine2s` sends `nw;climb vine;s;s`. A command runs up to the
next digit, so it cannot contain one (use `.run` with commas for that).
`.walk back` walks the same string in reverse: `.walk back 1nw1climb vine2s`
sends `n;n;climb vine;se`. The way back for each command is the Reverse of the
Speedwalk Directions row with that Command, else the compass opposite, else
the command as written. Name one on the spot with `<command|way back>` before
the path: `.walk back <climb vine|down> 1nw1climb vine2s` sends `n;n;down;se`.
As with `.run`, a `;` ends the `.walk` (when semicolons split commands), and an
alias named `walk` takes `.walk` over.

### 8. Put chat in its own window

For tells and channels with a reply box, use the **chat drawer** instead
(⋮ → **Chat**, or `.chat` — see **Chat drawer** below). This recipe is an
extra-text pane: the line *leaves* the main window.

Options → Panes → Extra text windows → **Manage windows…** → add a slot named
`chat`. Then either:

- **GMCP**: tick the modules to route into it, e.g. `Comm.*`.
- **Triggers**: on a matching trigger, add a **Gag** or **Replace** action and
  set **retarget** to `chat`. The line leaves the main window and appears in
  the slot; **Replace** lets you rewrite it first (`$1` works). Lua
  `NoteToWindow("chat", "…")` adds client-only text without touching MUD output.

Each slot keeps its own scrollback while closed and shows what it missed when
you open it.

### 9. Highlight or hide a line

On a trigger:

- **Color** action — recolour the matching text. xterm 256 or truecolor
  (`#RRGGBB`), independently for text and background, and styles (bold,
  italic, underline, …). Old saved triggers keep their numbers.
  Tick **Bold** and the match is drawn heavier — a second pass, the same
  overlay as Tappable Word Bold, so cells do not move. It does not send
  `[1m`. A Color on `fox` with Bold ticked makes `fox` heavier; a grey
  `fox` stays grey rather than turning white. The world's `[1m` is still
  the bright palette unless you turn on Options → Window → Text → Heavier MUD
  bold (SGR 1)?.
- **Gag** action — hide it entirely (optional **retarget** sends the line to
  an extra text window instead of discarding it).
- **Replace** action — swap text in it, `$1` works here too (also has
  **retarget**).

Several actions on one trigger run in order. **Replace** alone rewrites the
line in place. **Gag** removes it from the main window — use **retarget** on
the gag if you want the original in an extra window. Gag followed by Replace
does not show a rewritten line in the main window, because the gag already
removed it.

### 9b. Make a word in the game text tappable

On a trigger, add the **Tappable Word** action. The trigger's pattern decides
what lights up, and tapping it sends a command.

- **Tappable part** — `0` marks the whole match. `1`–`9` marks only that
  bracketed part of the pattern, which is what you usually want: the pattern
  needs the rest of the line to recognise it. Pattern
  `You see (.+) lying here` with `1` lights up just the thing on the floor.
- **In the command**: `$word` is the text that was tapped, `$0` the whole
  match, `$1`–`$9` the bracketed parts. Pattern `(\w+) drops (\w+)` with
  `get $2` picks up what was dropped.
- **More than one command** — press *Add another command* and a tap opens a
  small menu at the word instead of sending straight away. The first command
  stays at the top of it. Long commands are shortened in the menu with `(...)`;
  the whole command is still what gets sent.
- **Put the word in the input bar instead of sending it** — type the command
  `.kb insert $word` into a command box. Tapping the word then types it into the
  input bar at the cursor, correctly spaced, and sends nothing. Type `k`, tap
  the mob's name, and the bar reads `k grizzled ` waiting for Send. Two taps
  build one command: `k` + *grizzled* + *troll* gives `k grizzled troll `. This
  is the fastest way to name something the game just mentioned without spelling
  it out on a phone keyboard. Put it beside a real command and a tap offers
  both — e.g. `kill $word` and `.kb insert $word`.
- **Tap sends the first command, hold to choose** — off by default, and set per
  action, not once for the whole world. Off, a tap on a word with several
  commands opens the list, which is what the app has always done. On, a tap
  sends the first command straight to the game and *holding* the word opens the
  list instead. Worth turning on for `kill $word` on a mob you fight all day —
  one touch instead of two. Leave it off wherever sending the wrong thing would
  cost you something, because a tap then goes to the game with nothing in
  between. Holding still works on a word with several commands whether this is
  on or not, so the list is never out of reach; sliding your finger off the word
  cancels the hold and scrolls the text as usual. Hold where several *different*
  tappable words sit close together on one line, or one under the other in the
  same column (Tappable Word from a trigger, or a game-marked MXP / OSC 8 link)
  and a small loupe appears beside the finger instead, highlighting one word so
  you can slide to the one you meant. A long capture such as "a rusty sword"
  next to "a leather bag" still opens the loupe if you hold on the first word.
  Two matches stacked (the hitboxes overlap) do the same.
- **Underline / Bold / Frame** — any combination, or none. **Bold** is
  heavier glyphs (a second draw; cells do not move), the same overlay as
  Color Bold. Colour is not here: put a **Color** action on the same trigger.
- Two Tappable Word actions on one trigger behave as one word that offers both
  sets of commands, and the look comes from the first of them — including
  whether a tap sends.

The word stays tappable for as long as the line is in the buffer, not just at
the moment the trigger fired, and scrolling back does not change that.

**Worked examples.** Literal? is **off** in all of them (these are regexes).

    Pattern        You see (.+) lying here
    Tappable part  1
    Command        get $1
        "You see a rusty sword lying here" — only "a rusty sword" lights up,
        pressing it sends `get a rusty sword`.

    Pattern        (\w+) drops (\w+)
    Tappable part  2
    Commands       get $2
                   kill $1
        "Goblin drops sword" — "sword" lights up; a press offers both
        `get sword` and `kill Goblin`, because the command may use any part of
        the match, not only the part that was pressed.

    Pattern        (\w+) the (\w+) is standing here
    Tappable part  0
    Commands       kill $1
                   look $word
                   consider $1
        Whole match lights up; the menu offers three things to do with it.

    Pattern        \b(\d+) (?:gold|credits)\b
    Tappable part  1
    Command        get $1 gold
        Digits only are pressable; the currency word is context.

    Pattern        \[(\w+)\] (\w+):
    Tappable part  2
    Commands       tell $2
                   ignore $2
        A chat line "[ooc] Fred:" — press the speaker's name to reply.

Things worth knowing when the pattern gets ambitious:

- **A match may cross a colour change.** Matching runs on the whole line, so a
  phrase the MUD colours halfway through still matches; each coloured piece is
  marked in its own colour and pressing either piece does the same thing.
- **Several matches on one line** are each pressable — "You see a sword, a
  shield and a lamp lying here" with pattern `a (\w+)` gives three separate
  words. At most 16 matches per coloured run are marked, so a pattern that
  matches almost everything cannot cover the screen in boxes.
- **A group the pattern does not have** substitutes as empty, not as a literal
  `$7`.
- **Literal? on** matches the pattern as plain text, exactly as it does for
  firing the trigger — `[ 9 | -4 | 1 ]` is those characters, not a regex
  character class.
- **Disabled unmarks; a false condition does not.** `.trigger off` (or a
  group off) skips that trigger in the tappable-word list. Conditions are
  not consulted when words are marked, so a **Variable equals** gate will
  not hide a tap.
- **Overlapping triggers**: two different triggers matching the same word each
  mark it; the press uses the last box drawn there. Two Tappable Word actions
  on *one* trigger are merged instead (see above).
- **MXP SEND on the same word**: the tappable trigger wins. An `http`/`https`/
  `mailto` link on that spot still wins over both — opening a browser is the
  surprise to get wrong.

A word nobody marked is still usable: type `.pick`, put a prefix in the input bar
(`fix `, or a template `fix $1 helmet`), then tap the word. The client sends
`fix helmet` or `fix iron helmet` and leaves the prefix in the bar. See
**`.pick` forms** under Built-in commands.
While pick is armed, it wins over an existing tappable-word trigger for
that tap.

### 9c. Tap a name to retarget every button

A command sent by a tappable word takes **the same road as a line you type**:
aliases expand, `.` commands run, `;` splits into several commands. So a tap can
change what your buttons do.

**Set up once.** Options → Aliases → new:

    Replace   `tgt`
    With      `nothing`

**The tappable trigger.** Options → Triggers → new (Literal? off):

    Pattern        (\w+) is standing here
    Action         Tappable Word
    Tappable part  1
    Command        .tgt $1

`.name text` is the built-in "change this alias" command, so tapping a monster's
name rewrites the alias `tgt` to that name — nothing is sent to the game.

**Your buttons.** Give them `kill tgt`, `look tgt`, `throw dagger at tgt`. A
word alias expands anywhere in the line, so every one of them follows whatever
you last tapped.

Variables do the same job with `${target}` instead: use a **Set Variable**
action on the trigger and write `kill ${target}` in the alias. The alias route
is the one a tap can change on its own, without a second trigger.

**Careful:** because a tapped command goes through alias expansion, an alias
whose name is an ordinary word ("sword", "north") will also rewrite what a tap
sends. Name aliases you use this way so they cannot collide — `tgt`, `_it`.

### 9d. One trigger that reads several lines

Write `\n` in the pattern where the line break is. Literal? is **off** for all
of these.

**Hide a whole block.** An advert, a banner, an ASCII box — one trigger instead
of one per line, and no leftover fragments.

    Pattern   ^\+-+\+$\n^\| (.+) \|$\n^\+-+\+$
    Action    Gag
        Removes all three lines. $1 is the text that was inside the box, so a
        Toast or Set Variable on the same trigger can still use it.

**Take two facts from two lines at once.**

    Pattern   You see (.+) here\.\nIt looks (\w+)
    Action    Ack   get $1
        "You see a rusty sword here." / "It looks battered" — $1 is the sword,
        $2 is "battered", and both arrive in one firing. No variable, no second
        trigger waiting for the line after.

**A two-line event.**

    Pattern   You hit (\w+) for \d+\.\n\1 collapses
    Action    Ack   loot corpse
        `\1` refers back to the first capture, so this only fires when the thing
        that collapsed is the thing you hit — not when someone else's kill
        happens to print underneath yours.

**A row under the right heading.**

    Pattern   ^Name +Price$\n^(\w+) +(\d+)$
    Action    Set Variable
        Only matches a row that comes directly under that heading, so you pick
        up the table you meant and not a similar-looking line elsewhere.

**Send a block to another window.**

    Pattern   ^\[quest\] (.+)$\n^  (.+)$
    Action    Gag, Send to window: quests
        Both lines leave the main window together and arrive in the quest
        window in the order they were sent.

**The two rules.** `.` never crosses a line break — `.+` stops at the end of its
line, which is what keeps a greedy pattern from swallowing the screen, and why
every break has to be written out. `^` and `$` bind to each line rather than to
the block, which is what makes the box example above readable.

**Colour** still marks only the first line of a match.

### 10. Start mapping

First check which kind of world you are on (Help → Mapper → *Which way of
mapping fits your world*). Record is only for worlds that send neither GMCP
nor room ids:

1. Open the map: ⋮ → **Map**, or `.map open`
2. Switch **Browse** → **Edit**
3. **Nav → Record** on, then walk. Rooms appear as you go.

No GMCP, but the game text has room ids (BatMUD with a proxy, for
example)? Leave Record off and see *Map from game text* in the Mapper section.

If your MUD sends GMCP `Room.Info`, leave Record off, switch the map to **Edit**
and turn on **Options → Protocols → Use GMCP** (off for new worlds). **Use GMCP room sync**
and **View & sync → GMCP sync** already default on — tapping that wedge
turns sync *off*. Then just walk. `.map find <text>`
locates a room. `.map goto <room>` prints a path; it walks only if
**Auto-send path** is on (off by default). `.map go <room>` always walks.

Maps are per world, saved under `/BlowTorch/maps/`.

### 11. A timer that does something every N seconds

**Want:** sip a health potion every 15 seconds while fighting.

Options → Timers → new:

    Timer Name       `heal`
    Every            `0` h `0` m `15` s
    Repeat           on
    Action           **Ack With** → `drink health`

**Every** is three boxes — hours, minutes, seconds — with quick presets
(`30s`, `1m`, `5m`, `15m`, `1h`) and a running `= 15s` summary under them. The
boxes are added up rather than range-checked, so `90` in the seconds box is the
same as `1m 30s`. Timers are still stored as a total number of seconds.

Control it from the input bar, by name:

```
.timer play heal      start it
.timer pause heal     hold it where it is
.timer reset heal     back to full duration
.timer stop heal      stop and reset
.timer info heal      status in the game window
.timer dump heal      same as info
.timer dump           every timer, in the window
.timer duration heal  same as info
.timer duration heal 30   set the length and restart from full
.timer duration heal 50s  add 50 seconds to the time left (2m, 1h too)
.timer duration heal -50s subtract from the time left (floor 0; -2m too)
```

A bare number sets the stored length and restarts from full: one that was
running starts again on that length; one that was stopped stays stopped.
`50s`, `2m` and `1h` (and a leading `-`) only change the time left and leave
the stored length alone. A running timer keeps running when time is still
left. Use `.timer stop` to stop it.

Add `silent` as a last word to suppress the toast: `.timer play heal silent`.
Useful when a trigger drives the timer and you do not want a popup each time.

### 12. A timer that only fires in combat

Timers take the same **Conditions** as triggers. On the `heal` timer:

Conditions → Add → *Variable equals* → name `fighting`, value `1`.

Now leave the timer running permanently. It ticks all the time but only acts
while `fighting` is `1`. Set that flag from your combat triggers:

- fight starts → **Set Variable** `fighting` = `1`
- fight ends → **Set Variable** `fighting` = `0`

**Set Variable modes** (one action): **Set** (replace), **Add number** /
**Subtract number** (empty or junk starts at 0), **Append** (concatenate as
typed — first tell with `, $1` is `, Bob`), **Unset**. `$1` is a capture, not
arithmetic (`$1+1` with capture `3` is `3+1`, which adds 0). Tick **Keep after
restart** to still have `kills=17` after the world is closed; the value sits in
a sidecar next to the profile, not in the exported XML.

**Variable is below** / **Variable is above** compare as numbers (`kills` above
`9` after ten deaths; `hp` below `30`). Equal is false. Non-numeric is false.

This is usually nicer than starting and stopping the timer, because you never
end up with a timer that was left paused.

### 13. A trigger that starts and stops a timer

**Want:** the timer runs only while a specific enemy is up.

On the trigger that spots the enemy appearing, add a **Set Variable** action:
`fighting` = `1`. On the one that spots it dying: `fighting` = `0`.

Dot commands ride the same outbound path as typing, so **Ack With**
`.timer play heal` (or **Ack With** `/SendToServer(".timer play heal")`) *can*
start a timer from a trigger. Prefer a variable + timer **Conditions** (recipe
12) when you want the timer always armed and gated; use Ack when you truly want
play/stop. Keep process-period on (default), or a leading `.` goes to the MUD.
The **Script** action field is a Lua function name, not inline code or dot
commands.

### 14. One-shot reminder

Leave **Repeat** off and the timer fires once, then stops. Combined with a
trigger that starts it, that is a "remind me in 30 seconds" — a Notification
action makes it show up even if you have switched away from the app.

### 15. Debugging any of this

The single most useful habit: add an extra **Ack With** action printing a
`.note`, which is client-side only and never reaches the game.

```
.note FIRED: target=$1
```

Put one on a trigger while you are building it and you can see whether it
matched at all, and what it captured, before you start suspecting the alias or
the timer downstream. Delete it when the thing works.

`.trigger status <name>` and `.alias status <name>` tell you whether something
is enabled; `.alias list` shows every alias at once.

</details>

<details>
<summary>Built-in commands</summary>

## Built-in commands

    `.colordebug <0|1|2|3>`             ANSI color debug: `0` normal; `1` color on + codes; `2` color off + codes; `3` color off, no codes
    `.debug renderer show on|off|toggle`  Top-left label while text is drawn: `typeset`, `tiles`, or `bake`. Off until you turn it on. Not saved. See below
    `.grabber [once|hold|tap|off]`         Inspect colour/style under a finger; copy layers or open a trigger. See forms below
    `.pick [once|hold|tap|button|button-double|off|loupe …]`  Prefix plus a word from the game text (bar or a pad tile). See forms below
    `.copy [loupe …]`                   Copy-widget magnifier size/zoom. See forms below
    `.closewindow`                      Leave the game window (dirty exit). Not the same as `.window hide` (one extra-text window)
    `.tutorial …`                       Starter Tutorial lessons (`start` / `next` / `topics` / `<topic>`). Works in any world
    `.tips on|always|off`               Short reminders the first time you type a `.command` that session
    `.osc8 [on|off]`                    Words the game marks (OSC 8); tap to send / fill the prompt / open a link
    `.prompt [on|off]`                  Pin the world's prompt above the input bar
    `.protocols`                        What this world offered vs what is on; `.protocols enable` turns on offered-but-off switches. Any other word is an error and does not reprint the survey
    `.note <text>`                      Client-only echo to the game window; never sent to the MUD. Triggers do not see it. Useful for button tips and debugging
    `.simulate <text>`                  As if the game sent that text: triggers, gauges and the mapper see it; nothing goes to the MUD. `\n` starts a new line. A single `;` still ends the command and the rest is sent as usual; write `;;` for a `;`. Needs a connection (the offline tutorial counts)
    `.probe`                            List available probes in this window. Type `.probe` for the list; `.probe connection` dumps why a freeze looks frozen
    `.probe connection on|off|report|reset`  When the game looks frozen: socket vs held UI vs silence. A one-shot `.probe connection` dump works without turning it on; `on` adds a 15s heartbeat. Also session log; logcat tag `BlowTorchNet`
    `.probe sensors [state|shake|light [seconds]]`  What sensors this phone has, what they deliver, and the current `device.*` values; see below
    `.probe lines on|off|report|reset`  Optional chunk measurement (how text is cut up on the way in); see below. Not the default of `.probe`. Off by default, costs nothing when off
    `.sensor …`                          What this phone can measure and what triggers do with it: `caps`, `<reading> <command>`, `<reading> on|off`, `fire <reading>`; see below
    `.trigger …`                        No argument prints how many are on (same as `.trigger status`). `.trigger help` is the usage wall. `on`/`off`/`toggle`/`status`/`group`/`all`/`plugin`; see below
    `.alias …`                          No argument prints how many are on (same as `.alias status`). `.alias help` is the usage wall. `list`/`status`/`state`/`on`/`off`/`toggle`/`all`; see below
    `.timer <action> <name> [silent]`   Timer control: `play`, `pause`, `reset`, `stop`, `info`, `dump`. `info` and `dump` write status into the game window. `silent` suppresses toasts on play/pause/reset/stop
    `.timer dump` / `.timer list` / `.timer info`   Every timer's status in the game window
    `.timer duration <name>`   Same as `.timer info <name>` (time left, including time added with `50s`)
    `.timer duration <name> <seconds> [silent]`   Bare number sets the length and restarts from full. `50s` / `2m` / `1h` add to the time left and keep the stored length. `-50s` / `-2m` subtract (floor 0)
    `.wait <duration>` / `#wait <duration>`  Pause the rest of this line (`5s`, `5m10s`, `500ms`; max 1h). `.wait stop` / `#wait 0` cancels. `.wait show` / `.wait info` lists the queue. `.wait change 1 60s` retargets that row from now. Add `silent` at the end (`.wait 5s silent`) and no `[wait …]` line is printed; errors still are
    `.options`                          Open the Options screen, the same one the ⋮ menu opens. Takes no arguments. Put it on a button to reach settings without the menu — useful in landscape or with the keyboard up, where ⋮ can be hard to reach
    `.settings …`                       Settings file housekeeping. No argument (or `status`) names this world's settings file and the date/size of the `.bak` copy kept beside it; `backup` saves now and refreshes that copy; `restore` puts it back and reloads. For a copy you can move off the phone use Export / **Backup All Settings** instead
    `.echo [on|off]`                    Show or hide what you type when the server has taken telnet ECHO (a password prompt). No argument prints the current state. Any other word is an error and does not change it. The next change from the server wins
    `.login [n|label]` / `.password [n|label]`   Send the login or the password stored for this world in the launcher (long-press the world → Edit). No argument is the first account; a number or the account's label picks another. The password is sent straight to the server: it is not shown, not written to the session log, and aliases do not touch it. Put it in an alias (`signin` → `.login;.wait 2s;.password`). A trigger whose Send action is `.password` also works, but only if a trigger fires on that prompt: many servers send it without a line end. Both also work inside a line as separate words: `connect .login .password` sends `connect kamil <password>` using the first account, and the window shows the password as `********`. Such a line skips aliases. `my.password` or `..password` stay as typed. Nothing is sent if that account has no value stored. Launcher edits apply on the next connect
    `.accounts`                         List this world's launcher accounts by number, label and login. Passwords are never printed
    `.help [word]` / `.commands`        Every dot command, one line each, grouped by what it is for. With a word, only the ones whose name contains it. A close miss names the one command you likely meant: `.help lastlst` and `.lastlst` both say `.lastlist`, and the mistyped command is not sent. Built from the commands the app actually has, so nothing can go missing from it
    `.sound …`                          Which volume a trigger's Play a Sound action uses (`stream media|notification|alarm`), and whether to say so when that volume is off (`warn on|off`). No argument prints the current setting
    `.tapmenu opacity <20-100>`         How solid the little menu a tapped word opens is. Only the backing fades; the commands stay readable. Also Options → Window → Layout
    `.dobell`                           Fire the bell reaction now — vibrate, notification, on-screen bell, whichever are on in Options → Sound. `.dobell vibrate [short|long|strong|burst]` buzzes now even if Vibrate is off (default `short`; `burst` is three quick taps); `.dobell alert` shows the on-screen bell even if Display bell is off. This is how a trigger makes a noise; see "Making a trigger make a noise"
    `.togglefullscreen`                 Flip fullscreen every time it is typed, including `.togglefullscreen off` (old buttons keep working)
    `.fullscreen [on|off|toggle]`       Say whether the status bar is hidden. No argument prints that. `on`, `off`, and `toggle` set it
    `.wrap [on|off]`                    Input bar growth (default on); also Options → Typing → Grow input bar
    `.prefix [on|off|toggle]`           Up and Down stay on commands that start with the bar. Off (the start): they step through every command, even when the bar says `ki`, and the up and down on the Edit strip do the same. On: type `ki` and Up finds `kill goblin`. No argument prints on or off. The switch is Options → Typing → Up finds a command that starts with what you typed
    `.stepback`                         Sends the reverse of the last direction the number pad walked. After the pad walked `north`, this sends `south`. Until that pad has walked, it sends nothing. Put it in a shortcut's tap command to bind it to a key
    `.clearbar`                         One Escape press on the input bar. A recalled line puts the draft back. Any other text clears the bar. An empty bar hides the keyboard. `.kb clear` only empties the bar. Put `.clearbar` in a shortcut's tap command to bind it to a key. The Escape key shortcuts turn on does this until you replace its line
    `.unaccent [on|off]`                Strip accents when sending (`usiądź przy stole` → `usiadz przy stole`); local echo shows the folded form. Also Options → Typing. Off by default. Passwords and Lua SendToServer are not rewritten.
    `.hyphen [on|off|lang en|phone|full on|off]`  Draw a hyphen when a long input word does not fit the space left on the line. Not sent. Needs `.wrap`. Off by default. Also Options → Typing → Hyphenate long words
    `.editbutton [on|off]`              Show or hide the Edit button; also Options → Window → Input bar → Show Edit button
    `.editbuttons`                      Open Edit buttons (same as ⋮ → Edit buttons)
    `.gesture`                          Screen swipes on the game text. `.gesture mode classic|1|2|both`, `.gesture scroll two|hold|off`, `.gesture edit`, `.gesture show on|off`, `.gesture preview on|off`
    `.editpanel [on|off|toggle]`        Say whether the Edit tools strip is open. No argument prints that. `toggle` flips it
    `.editrows [on|off|toggle]`         Landscape Edit strip on two rows (Select/Cut/… on one, cursor pad on the next). Off by default: one full-width row, including in landscape. Also Options → Window → Input bar → Edit strip: two rows in landscape
    `.sendbutton [on|off]`              Show or hide the Send button; also Options → Window → Input bar → Show Send button
    `.font [size|+n|-n|default]`        Game font size without leaving the game. No argument prints it. `.font +2` steps up from where you are; clamped to 6–96. Also Options → Window → Text → Font size
    `.width [percent|+n|-n|toggle|off]` Text canvas width as a percent of the screen (100–200). Over 100 the text is drawn wider than the screen and you drag it sideways with one finger. The copy widget at the right or left edge pans the same way. `toggle` flips to 100% and back to the last wide setting — put it on a button for ASCII maps. Also Options → Window → Text → Text width (% of screen)
    `.scrollv <N>`                          Move the main game window by N lines from where it is now. `.scrollv 10` moves toward the text that was above. `.scrollv -10` moves toward the text that was below. With no number, the command says it needs one and does not pick a count. 0 does not move. Sending it does not jump to the newest text. A shortcut can send the line. Not sent to the world
    `.scrollh <N>`                          Move the text canvas sideways by N columns from where it is now, so a line wider than the screen can be read from the keyboard. `.scrollh 10` moves right. `.scrollh -10` moves left. Only when `.width` is above 100. At 100 there is nothing to scroll sideways. Sending it does not jump to the newest text. A shortcut can send the line. Not sent to the world
    `.scrollnew`                            Jump the main game window to the newest text. No number. A shortcut can send the line. Ctrl+Enter and Ctrl+End start as that line. Not sent to the world
    `.avoidbuttons [on|off|toggle|letters|words|sides|between|margin N]`  Wrap game text around on-screen buttons on the rows they overlap (grid pad and floating copies) instead of drawing under them. `sides` (default) is one solid hole from the leftmost button to the rightmost. `between` puts letters in the left strip and in every gap. The strip past the rightmost button is unused only when the row has two or more separate groups; buttons that touch are one group, so a pad on the left still has the page beside it. What does not fit on that screen row is dropped. If the line does not fit beside the buttons on the right, `.width` over 100 widens the canvas and you drag sideways. `letters` (default) moves one character at a time; `words` keeps a whole word in one gap, and moves it to the next gap on that row when it does not fit. `margin N` is extra pixels around every hole (0–200). Off by default — ASCII maps and cell graphics may break. Not HP widgets or extra-text windows. Reflows while you drag a floating button. Also Options → Window → Text → Avoid buttons
    `.jumpsend [on|off|toggle]`         After you send a line, scroll to the newest text. On by default. Incoming text near the live edge still snaps there. Also Options → Window → Layout → Jump to the live edge when you send
    `.dimrepeat [on|off|toggle|lines N|strength N]` Dim a long line that comes back identical (the same room on look). No argument prints status. `lines` is how many recent long lines stay in memory (1–80, default 12 — after that many other long lines an old room is bright again). `strength` is how hard to dim (10–90, default 50 = half as bright; higher is darker). Also Options → Window → Text
    `.light [on|off|toggle|1-5|shade N]` Light paper and dark ink. No argument prints on or off and the shade (1 grey … 5 near-white; 2 is the original warm paper). Ink darkens as the paper lightens. Extra-text follows; launcher, Options, mapper, chat and ⋮ stay dark. Off by default. Also Options → Window → Text → Light theme
    `.when [on|off|toggle|opacity N]`    Day and time to the left of ⋮ while scrolled into history; `.search 14:32` / `18 Aug` jumps there. `opacity` is 15–100. Also Options → Window → Layout → Scroll dates
    `.timestamp [on|off|toggle|log on|off|hour|minute|second|month|year]`  When each line arrived, on the right. Does not change wrapping, triggers or copy. `log` prefixes the session log. Also Options → Window → Text → Line timestamps
    `.split [on|off|horizontal|h|vertical|v|left|right|top|bottom|15-85]`  Two views of the same game text; each pane scrolls on its own. `horizontal`/`h` (or `left`/`right`) is left/right; `vertical`/`v` (or `top`/`bottom`) is top/bottom. Primary (left or top) gets the percent (default 50). Buttons, mapper, chat and NAWS stay on the primary. `.split off` is one pane again.
    `.ping`                             One ICMP echo to this world's host. Not sent to the world. A world that drops ICMP can still answer on the game port.
    `.gmcp …`                           GMCP status with no argument (same as `.gmcp status`). `.gmcp help` is the usage wall. sniff / version / supports / dump / send; see below
    `.frame …`                          Frames a server opened (`list`, `close <id>`, `close all`, `reopen`/`open <id>`); see below. Not the same as `.window`
    `.mcp …`                            MCP status with no argument (same as `.mcp status`). `.mcp help` is the usage wall. See below
    `.mssp`                             Dump the cached MSSP server listing. No argument dumps it. Any other word is an error and does not dump
    `.msdp …`                           Dump the MSDP cache, or ask the server: `list`, `send <var>`, `report <var>`, `unreport <var>`, `reset <group>`. No argument dumps the cache. An unknown word is an error and does not dump
    `.mxp [on|off]`                     MXP (SEND links, colours, SOUND/MUSIC). Status with no argument. Reconnect after changing. `.probe mxp` dumps a sample
    `.suggest …` / `.complete …` / `.suggestions …`  Suggest words the game just used. `on|off`, `1`..`8` to take one, `lines N`, `show N` (how many are offered), `where floating|bar|list|off|next`, `order left|right` (first chip on the left, or on the right; the bar and the floating window), `phrases`/`next`/`loose`/`typos`/`skiphead`/`firstletter`/`ghost`/`persist`/`rank`/`pairs`/`short` (shorter first)/`plain` (plain word before the whole name) `on|off`, `ghostlines N` (extra rows for them), `opacity N`, `learned`, `clear`. See the Suggestions section
    `.keyboard` / `.kb`                 Input-bar control — see `.kb` section below
    `.shortcuts [on|off|toggle|edit]`   Hardware shortcuts, partially experimental. No argument prints on or off and does not change it. `edit` opens the list. `.help shortcuts` is the explanation. A hardware key follows the keyboard app you selected, the same app that shows the on-screen keys
    `.last` / `.Nlast`                  Resend a recent command. `.last` is the newest, `.2last` the one before it. `.last input` puts that line in the bar and does not send it. Not sent to the world. `2last` with no dot is a game line. See the input bar section
    `.lastlist`                         This world's recent commands, newest first. `.lastlist list` is that window. `.lastlist float` (or `.lastfloat`) shows them as chips over the game; a tap sends. Drag the grip to move them. `.lastlist float off` (or `.lastfloat off`) hides them. `.lastlist bar` turns on the recent-command bar (`.lastbar 5` is how many chips, `.lastbar length 12` is characters) and puts the window and the float away. `.lastlist frame` toggles the title, gear, and close. `.lastlist frame on` shows them. `.lastlist frame off` hides them (`Frame off` works). Same window as Options → Panes → Extra text windows → Recent commands…. Not a game-text pane
    `.lastfloat`                       Same as `.lastlist float`. `.lastfloat off` hides the chips. `.lastfloat 5` is how many (1–100). `.lastfloat length 12` is characters of each (3–40). Not sent to the world
    `.lastbar [N|on|off|length N|order left|right]`  Chips of this world's recent commands above the input row. `N` is 1–100 and turns the bar on. No argument prints count, length, order, and whether it is on. `length` is 3–40 characters (default 20). `order left` puts First on the left; `order right` puts First on the right. A tap sends that command. Hold a chip to read the whole command; slide to another and lift to send that one. A second finger elsewhere sends nothing. Same controls as Options → Typing → Recent command bar…. Not sent to the world
    `.disconnect`                       Disconnect the current session (same as overflow **Disconnect**). An extra word is an error and does not disconnect
    `.reconnect`                        Reconnect the current session (same as overflow **Reconnect**). An extra word is an error and does not reconnect
    `.run <directions>`                 Speedwalk; mapping from **Speedwalk Directions**; commas insert free-text commands
    `.walk <path>` / `.walk back <path>`  Speedwalk where every step is a count and a command sent as written: `.walk 1nw1climb vine2s`. `back` reverses it; `<climb vine|down>` before the path names a way back
    `.rev <directions>`                 Same letters as `.run`, walked backwards. Reverse per letter in Speedwalk Directions; compass n↔s / in↔out if Reverse is blank; door/cave need Reverse filled. Comma text stays (not close door)
    `.loadset <setname>`                Load that button set. No name prints usage and does not look up a set
    `.icon`                             The icon folder. `.icon set LOOK marks/sword` sets that button's picture. A tile with no words is `.icon set b12` — `b12` is the grey id beside Name on Advanced. `.icon folder` chooses the folder. `.icon list` names the built-in sets. See Buttons
    `.clearbuttons`                     Hide every on-screen button; one **BACK** button stays to bring them all back
    `.heatmap`                          Show the heatmap and list the counts. Taps, holds, swipes and accordion opens are kept for this world. While it is on, every tile is the same white and brighter means used more. `.heatmap off` hides that and the numbers; counting continues. `.heatmap reset` forgets this world's counts. Any other word is an error and does not show the overlay.
    `.buttonopacity [100|restore]` / `.buttonsopacity`  Force every tile fully opaque until `restore`. `.loadset` keeps that override. Entering Edit buttons pauses a 0% override so the pad is visible to edit; leaving edit puts it back
    `.switch <connection>`              Switch foreground UI to another open connection by exact display name; bare `.switch` lists open sessions (unknown names are refused — they used to black-screen the UI)
    `.search …`                         Scrollback and old session logs; see forms below
    `.chat …`                           Toggle the left-hand chat drawer. `.chat open` stays open; `.chat close` stays closed; see forms below
    `.map …`                            Built-in Mapper (record/draw/links/find/path/maps); see Mapper
    `.window …`                         Extra text windows (list/show/hide/font/create/destroy); see below
    `.widget …` / `.gauge …`            Overlay gauges (HP/mana/timer bars). `.gauge` is the same command; see below

### `.trigger` forms

```
.trigger                        how many are on (same as status)
.trigger help                  this usage
.trigger on <name|plugin:name>
.trigger off <name|plugin:name>
.trigger toggle <name|plugin:name>
.trigger status [name]
.trigger group on <group>
.trigger group off <group>
.trigger group toggle <group>
.trigger all on
.trigger all off
.trigger plugin <plugin> all on|off
```

Unqualified names resolve **main settings** first, then a unique plugin
match; use `plugin:name` when names collide. Names and groups may contain
spaces (rest of line after the action). `.trigger` with no argument, and
`status` with no name, print main + plugin counts. `.trigger help` prints
the usage wall. Empty group name matches the default group (exact
string match, same as Lua `EnableTriggerGroup`). Group commands apply to
**main + all plugins**. `.trigger all` affects main only; use
`.trigger plugin <plugin> all on|off` for one plugin.

### `.debug renderer`

```
.debug
.debug renderer
.debug renderer show on|off|toggle
```

No argument says whether the label is on. It stays off until you turn it on,
and it is not saved.

The label sits at the top-left of the game text. All three names stay up.
The number is how many lines took that path this frame. Zero means none.

- `typeset` — the font is drawn on the window canvas (a still screen, or a line the tile path will not take)
- `tiles` — that line is a stored bitmap; the font is not drawn again this frame
- `bake` — the font is drawn into a new line bitmap this frame
- `hw` / `sw` — the window canvas is hardware or software

A still screen: `typeset 40 · tiles 0 · bake 0 · hw`. A scroll can mix them:
`typeset 0 · tiles 30 · bake 4 · hw`.

### `.grabber` forms

```
.grabber
.grabber once
.grabber hold
.grabber on
.grabber tap
.grabber off
```

`.grabber` copies the colour and style of a glyph into a new trigger, or
onto the clipboard. It does not dump CSI codes — that is still `.colordebug`.

No argument is **once**: stays until the first Copy or New trigger, then off.
**hold** / **on** stays until `.grabber off`. **tap** is one gesture.

Type `.grabber`, tap a coloured glyph. Drag still scrolls the feed — grabber
does not pin you to the live edge. A ring sits on the **centre** of that
character (not the top of the contact) and a magnified copy of the phrase sits
next to the list so the pad is not covering the target. A long phrase is cut
with `...` in the list; Copy and New trigger still get the whole phrase. ✕ in
the corner turns grabber off.

The first line of the list is the title **Grabber** (not a tap). Only
attributes that are **on that glyph** appear — underline, bright, a painted
background, a link. Empty off-rows stay out. Foreground starts ticked; Text
does not (tick Text if the new trigger's **pattern** should be that phrase —
it does not fill Run text).

**Copy** puts the ticked layers on the clipboard. **New trigger** opens the
editor with those layers already Required and actions empty. Pattern may be
left blank: `$0` and `$1` are that styled run, so Ack `look $1` sends the
phrase (there is no regex group).

**ALL layers** / **ANY layer** and **Extra attributes OK** / **No extra
attributes** are the same switches as Match style in the editor.

**Exact recipe** / **Looks the same** does not change what you see under the
finger. It only sets how the **new trigger** will compare colour (same words
as Match style; you can change it in the editor later). Default is Exact.

Example: the world paints one green as ANSI 32 and another as xterm 2. They
look the same on screen. Exact, with Foreground required, fires only on
ANSI 32. Looks the same fires on both, because Colorizer's RGB before Light
paper is the same.

A Color action you painted is not the world's style; the grabber skips it.

### `.pick` forms

```
.pick
.pick once
.pick hold
.pick on
.pick tap
.pick button
.pick button-double
.pick insert
.pick hold insert
.pick button insert
.pick button-double insert
.pick loupe
.pick loupe size 118
.pick loupe zoom 200
.pick loupe default
.pick off
```

Type `.pick`, then put a prefix in the input bar (`fix `), then pick a
word from the game text. The client sends `fix helmet` and leaves `fix `
in the bar. A template puts the word where `$1` is: `fix $1 helmet` and
pick `iron` sends `fix iron helmet`. `$word` and `$0` are the same token
(as on tappable words). With no `$1` / `$0` / `$word`, the word is
appended as before. Empty bar, or a client `.` command left in the bar (Keep Last
after `.pick`), is not a game prefix: that send is refused and pick stays
on. Put `.pick hold` on a button and leave `fix ` (or `fix $1 helmet`) in
the bar.

**insert** does the same gesture and puts the line in the bar instead of
sending it. `.pick insert` with `get ` in the bar and a tap on `iron`
leaves `get iron ` and turns off. `.pick hold insert` stays on, so the
next tap adds the next word (`get iron ` then `helmet` becomes
`get iron helmet `). `.pick button insert` and `.pick button-double insert`
use the button's command as the prefix and replace the bar with that
line; the next swipe uses the button again. Nothing is sent until you
press Send. An empty bar still does nothing, same as a normal pick.

No argument is **once**: one word, then off. **hold** / **on** stays until
`.pick off` (or a second `.pick hold`). **tap** is the same as once.

**Scrolling while pick is on.** One finger is pick. A **second finger**
cancels that pick so you can drag to scroll. (With pick off, two fingers
still open the copy widget.)

**button**: on an existing pad tile, swipe (for example up on an 8-way
North), keep holding, then slide onto a word. The prefix is that swipe's
command (`look n helmet`, or `put $1 in bag` + pick `iron` →
`put iron in bag`). Stay on the tile and a release still fires
the swipe or tap as usual. Leave the tile and the gesture belongs to
pick even if there is no word under the finger. **button-double**: hold the tile with
one finger (prefix is the tile's tap command) and tap a word with the
other. The pad stays visible. A second `.pick button` / `.pick
button-double` turns that mode off.

The loupe is a round magnifier of the **game text** around the finger
(not only the chosen word), with that word highlighted. The phrase
(`fix helmet`, or `fix iron helmet` from `fix $1 helmet`) sits **above**
the circle. Dragging to the screen edge
scrolls a frozen buffer. Size and zoom: Options → Window → Text → **Pick loupe
size (%)** / **Pick loupe zoom (%)**, or `.pick loupe size 118` /
`.pick loupe zoom 200` (size 50–200, default 118; zoom 150–350, 200 is
2×). `.pick loupe` prints the current values.

Tokens are letters and digits: `iron-helmet` is two words. Prefix mode
wins over existing tappable-word triggers for that pick.

### `.copy` forms

```
.copy
.copy loupe
.copy loupe size 118
.copy loupe zoom 200
.copy loupe default
```

Size and zoom for the two-finger copy widget (not `.pick`). Same ranges
as pick (size 50–200, default 118; zoom 150–350, 200 is 2×). `.copy` and
`.copy loupe` print the current values; `.copy loupe default` restores
both. Also Options → Window → Text → **Copy loupe size (%)** / **Copy loupe
zoom (%)**.

### `.probe`

```
.probe
.probe connection
```

Type `.probe` to see the list. Each name is one or two lines of what question it
answers. `.probe connection` dumps why a freeze looks frozen (socket waiting vs
text sitting in a hidden UI). A one-shot dump works without `on`.

`.probe on` / `.probe report` / `.probe reset` without a name are an error.
They do not start a measurement and they do not print the list. A bad
`.probe lines` argument is the same error. The chunk measurement is
`.probe lines`, not the default of `.probe`.

### `.probe lines`

```
.probe lines on
.probe lines off
.probe lines report     (or .probe lines)
.probe lines reset
```

Optional. Answers one question about the world you are on: **do several lines of
game text arrive together, or cut up?**

Text does not arrive one line at a time. It arrives in whatever pieces the
network hands over, and a trigger sees a whole piece at once. That is why a
pattern can only ever match across several lines if those lines came in the same
piece. This tells you whether they do.

Turn it on, play normally for a few minutes — walk around, fight something, read
a long room description — then `.probe lines report`. It costs nothing while it
is off, and next to nothing while it is on: it counts, it does not store your
text.

The reading looks like this:

    Chunks seen:        412
    Complete lines:     1180
    Lines per chunk:    1: 190  2: 96  3-5: 88  6-10: 30  11+: 8
    Longest run:        14 lines in one chunk
    Ended mid-line:     171 of 412 (41%)

**Reading it.** A high *ended mid-line* percentage, or a *longest run* of only
one or two, means lines usually arrive separately on this world — so a pattern
spanning several lines would miss often. Plenty of chunks in the 3-5 and 6-10
buckets means blocks of text do arrive whole.

Nothing in the client uses this yet. It exists so that a decision about
multi-line triggers rests on a measurement from a real session rather than on a
guess about how the network behaves.

### `.probe connection`

```
.probe connection on
.probe connection off
.probe connection report     (or .probe connection / .probe net)
.probe connection reset
```

Answers one question when the game looks frozen but the phone still has
internet: **is the TCP read waiting forever, or did bytes arrive and sit in a
hidden UI?**

A one-shot `.probe connection` dump works without turning it on — type it
while the freeze is happening (the command is local; it does not go to the
world). That snapshot is also written to the session log. Logcat tag
`BlowTorchNet`.

`.probe connection on` adds a 15-second heartbeat so a freeze that happens
with the game in the background still has a trail. It costs nothing while
off. `.ping` is ICMP to the host; it does not test this TCP socket.

**Reading it.** `soTimeout=0` means a read waits until a byte or a close —
Auto reconnect starts only after a close or error, not after silence.
Inbound silence with the read stack in `getData`/`read` and `connected=yes`
is a socket that still looks open. Held bytes growing while inbound is
recent means the socket is alive and the UI is not being pushed until you
come back.

### `.probe bleed`

```
.probe bleed on
.probe bleed off
.probe bleed report
.probe bleed reset
```

Records what a colour trigger restored, on which thread, and what the finished
dump still held. Off by default; one null check when off.

Turn it on, play until the leak (a colour trigger that paints a later line
is the case that prompted it), then `.probe bleed report`. That dump also goes
into the session log. Logcat tag `BlowTorchBleed`.

Each event names the trigger, the match, paint fg/bg, the bleed ops (colour
before the match), the restore ops (what went back after), whether the trigger
colour was left open across a packet, and the line's unit list. `DUMP` is the
last few lines of that dispatch as they left the service. It is taken *before*
the tree is emptied; an empty `lines=0` dump means the probe ran with nothing
left to show. `SUSPECT_MAGENTA`
means an SGR that reads purple/magenta on black was already in that restore or
dump — if the screen is purple and the dump is not, the colour appeared after
the service finished.

`.probe color` is still the 24-bit sample, not this.

### `.probe truecolor`

```
.probe truecolor
.probe color
```

Dumps a 24-bit RGB sample into this window so you can see truecolor without
waiting on the game.

### `.probe osc8`

```
.probe osc8
```

Dumps OSC 8 hyperlink samples into this window (BEL and ST terminators, display
text need not be the URL). Does not wait for a MUD. Turn the feature off with
`.osc8 off`.

### `.probe mxp`

```
.probe mxp
```

Dumps MXP SEND/colour samples into this window (already interpreted, so it does
not need a MUD or a handshake). Tap the marked words. Turn the feature off with
`.mxp off`.

### `.probe sensors`

```
.probe sensors
.probe sensors shake [seconds]
.probe sensors light [seconds]
.probe sensors state
```

Answers two questions about **your phone**, which no amount of reading the app
can answer: which sensors it actually has, and what they deliver.

`.probe sensors` lists every sensor the device reports — name, power draw,
range, whether it can wake the phone — and then says which of the ones a sensor
reading would need are present or missing. Sensor hardware differs enormously between
models; plenty of recent phones report no separate proximity sensor at all, so
"wave over the screen" is a reading some phones simply cannot offer.

`.probe sensors shake` registers a motion sensor for ten seconds (or the number
of seconds you give, 3 to 60) and reports what arrived:

    registration  : accepted in the service process (:stellar)
    samples       : 487 in 9.9 s
    measured rate : 49 Hz
    largest gap   : 41.2 ms
    peak          : 27.4 m/s2

    Readings a detector would have crossed (500 ms dead time):
      above  12.0 m/s2 : 3
      above  20.0 m/s2 : 3
      above  25.0 m/s2 : 1

**Reading it.** Run it once while shaking the phone the way you would in a
fight, and once while walking with it in your hand. A usable threshold is the
lowest one that counts your shakes and counts the walk as zero. If the walking
run fires anything, a shake trigger at that threshold would fire while you are on
your way to the shop.

*Registration refused* or *samples: NONE* is not a failure of the probe — it is
the answer, and a more important one than the threshold.

`.probe sensors state` shows the `device.*` values as they are right now:

    device.headphones = no
    device.charging = yes
    device.battery = 74
    device.screen = on
    device.covered = no
    device.facing = up
    device.light = bright

These are ordinary session variables, set only while **Options → Device →
"Device state as variables"** is on for this world. Use them in a trigger's or
timer's Conditions tab (`variableEquals`, e.g. `device.covered` equals `yes`), or
read them from Lua with `GetVariable("device.charging")`.

A name missing from that list is something this phone cannot tell — a device
with no proximity sensor never sets `device.covered` — and a condition testing a
name that is not set is **false**, not true. That is deliberate: a profile you
share with someone whose phone lacks the sensor goes quiet rather than firing at
the wrong moment.

Nothing is registered while the setting is off, and turning it off releases the
proximity sensor immediately. The other four values come from broadcasts the
system sends anyway.

All of these cost nothing until you type them. The sensor is released when the
run ends.

### Sensors — `.sensor`

```
.sensor                  what this phone can measure, and what is set up
.sensor caps             which hardware provides each reading here
.sensor wave look        make a reading send a command
.sensor wave             what that reading does now
.sensor wave on|off      without deleting it
.sensor all on|off       every reading in this world; the power buttons stay
.sensor fire wave        try it now, without moving the phone
.sensor threshold battery 15 40   low % and recover % on this phone
```

Your phone has hardware a desktop MUD client never will — proximity, motion,
light, charging, headphones. BlowTorch turns each **reading** from that
hardware into an ordinary trigger, so anything a trigger already does — send a
command, run Lua, speak, play a sound, ring the bell, set a variable, gate on a
condition, start or stop a timer — works with it too.

**Not button gestures.** Swipes and holds on the input bar, Send button and
chrome are configured in the **button editor** (gesture hints on tiles, Hold
command, chrome bindings). This section is only about the phone's own sensors.

`.sensor wave flee` is the quick way to set the common case; open the same thing
in the Triggers editor (source picker: *Wave a hand over the screen*, and so on)
to add a script, a sound, or a condition.

The readings (each has a short name for `.sensor` and triggers):

| Name | What the hardware sees | Measured with |
|---|---|---|
| `wave` | Hand passes over the top of the screen and away | Proximity, or light if there is none |
| `cover` | Hand covers the top of the screen for a moment | Proximity |
| `facedown` | Phone laid screen-down | Gravity, or accelerometer |
| `faceup` | Phone turned back over | Gravity, or accelerometer |
| `shake` | Phone shaken hard | Linear acceleration, or accelerometer |
| `shakeleft` / `shakeright` / `shakeup` / `shakedown` | The louder axis of that same shake | Linear acceleration only |
| `pat:lr` (and other `l` `r` `u` `d` sequences, two to eight letters) | Those shakes in order, each within 2.5 seconds of the last. `.sensor pat:lr look` | Linear acceleration only |
| `headphonesout` / `headphonesin` | Headphones unplugged or plugged | System broadcast |
| `powerout` / `powerin` | Charger unplugged or plugged | System broadcast |
| `batterylow` / `batteryok` | Charge crossed down through low, or back up through recover | System broadcast |
| `pickup` | Phone lifted off the table | Pick-up sensor, where present |
| `moving` | Real movement begins | Significant motion |
| `still` | Untouched for a while | Stationary detect |
| `gotdark` / `gotbright` | Room gets dark or bright | Light sensor |
| `screenoff` / `screenon` | Screen locks or comes back | System broadcast |
| `landscape` / `portrait` | Screen goes sideways or upright | System configuration |

A shake pattern is several of the direction shakes in order. `.sensor pat:lr look` sends `look` after you shake left and then right. The letters are `l` left, `r` right, `u` up and `d` down, two to eight of them (`pat:ud`, `pat:lrl`). Each shake is as hard as Shake, and the next one has to come within 2.5 seconds of the last. `.sensor` is written `pat:lr`. The trigger editor stores that as the literal pattern `!pat:lr`. The game receives `look`. A phone without linear acceleration only fires plain `shake`. **Use my shakes** keeps these patterns quiet.

The last block needs **no extra sensor chip** — Android tells every app. A
profile built on `headphonesout`, `powerin`, `batterylow` and `screenon` works
on any phone. `headphonesout` in particular is worth setting up before you play
in public.

**My shakes**, on that same list, records a movement you repeat. Each try is
drawn on top of the last: one plot is across the screen, the other is toward
you and away. Three lines before it will save. The slider on that shake is how
close a later one has to be; when two saved shakes both fit, the closer one
wins. **Use my shakes** is off until you turn it on. While it is on, left,
right, up and down are grey on the list and stay quiet in this world, and
letter patterns stay quiet too. **Shake the phone** keeps its own power
button. The shape stays on this phone and is not in an
exported profile. The command is an ordinary trigger (`.sensor slash look`
once you have named it `slash`). A name already used by a saved shake or a
built-in reading is refused (`That name is already used`). Another phone has
to record the shake again.

The power button at the top of the Sensors list, and `.sensor all off`, silence
every reading in **this** world. The power buttons on the rows are remembered.
Another open world is not affected. A row's own button appears once something
is set up, the same one as on a trigger. A recorded shake's pattern is filled
in and grey: the reading fires it, so the box is not a regex.

`facedown` is the classic "stepping away" reading: bind it to `afk` and `faceup`
to `afk off`. It waits for the phone to settle. A phone in your hand or pocket
is neither face up nor face down, so neither fires there.

**Phones differ, so ask yours.** `.sensor caps` says which chip provides each
reading *on this device*, whether it is a fallback, and whether it works with the
screen off. A reading your phone cannot measure is listed as unavailable with the
reason — never offered as if it worked.

`wave` and `cover` share proximity and are told apart by **how long your hand
stays**: a quick pass is a wave, held a second is a cover.

**`.sensor fire wave` runs the trigger without moving the phone.** Use it to
check what you set up, or to test a profile on hardware you do not have — the
trigger still works from a button even where the sensor is missing.

### What these are actually for

The useful cases are nothing like "shake your phone at the game." Every one is
something that goes wrong while playing on a phone in public, and most are two
taps. `.sensor examples` prints this list into the game window.

**1. Your MUD stops shouting in public.** Bind `headphonesout` to a script that
turns speech off when the jack catches on a bag strap.

**2. Speech that only ever happens in your ears.** Not a sensor trigger — a
*condition*. On any trigger that speaks, add Conditions → *The phone* →
"Headphones are plugged in".

**3. Someone talks to you and you put the phone down.** `.sensor facedown afk`
and `.sensor faceup afk off`.

**4. Alerts that know whether you are looking.** Condition "Screen is off" on
bell/notification actions; "Screen is on" on the quiet on-screen ones.

**5. A panic button you do not have to find.** `.sensor cover flee` — hand over
the top of the screen, one-handed.

**6. Nothing fires from inside a pocket.** Hardware readings (shake, wave,
cover, light, pickup, …) are held back while the screen is off unless you turn
on **Movement sensors with the screen off**. For belt and braces, add condition
"Nothing is over the screen" on anything that sends a command.

**7. The long session at a desk.** Condition "Phone is charging" on noisier
alerts.

**8. The map when you turn the phone sideways.** `.sensor landscape .map open`
and `.sensor portrait .map close`. The orientation the phone already has
when you bind it is not a fire — turn it the other way, then back. The
game window rebuilds on rotate, so the map may open a moment after the
new layout. Off until you add the trigger. A profile that *locks*
landscape does not fire these (you never leave that orientation). Lying
on a sofa on your side can look like landscape.

### Gating a trigger on the phone

Any trigger or timer can be gated on what the phone is doing — often more useful
than a sensor trigger at all. Conditions → **The phone** fills in
"Phone is face down", "Headphones are plugged in", "Phone is charging" without
typing variable names.

Behind the picker these are session variables (`device.*`). `.sensor state`
lists every name, what it can hold, and whether this phone can tell:

    device.facing      up | down | unknown   = up
    device.screen      on | off              = on
    device.headphones  yes | no              = no
    device.charging    yes | no              = yes
    device.battery     0 to 100              = 74
    device.covered     yes | no              (not set — no proximity sensor)

**Only while Options → Device → "Device state as variables" is on** (or after
`.sensor watch on`). With it off, conditions on `device.*` are *false*. Values
are text compared exactly for **equals**. **Variable is below** / **Variable is
above** parse as numbers (`device.battery` `74` below `80` is true; `74`
equals `74.0` stays false). For a fire when charge *crosses* a line, use the
`batterylow` / `batteryok` readings instead; those are gestures, not a
less-than condition.

### Where to find them: Options → Device → Sensors

`.sensor facedown afk` is the quick way, but you should not have to remember it.
**Options → Device → Sensors** lists every reading, which hardware provides it
on this phone, and what triggers answer it. Tap a row to set up or edit; each
row has a **Test** button.

**More than one trigger can answer the same reading.** If `facedown` sends `afk`
and a second trigger also fires on face down, **both run**. The Sensors screen
says how many answer each reading; `.sensor facedown <command>` refuses to guess
which one you meant when there is more than one.

### When sensor triggers are allowed to fire

Two settings in **Options → Device**, both **off by default**:

- **Movement sensors with the screen off** — shake, wave, cover, light, and the
  other hardware readings do nothing while the display is asleep.
- **Movement sensors while the app is in the background** — the same while
  another app is on top or BlowTorch is in Recents.

**A sensor trigger is not aimed at one world.** It fires in **every world you
have open**, including background connections. With two MUDs connected, one
shake sends twice.

Both settings cover **hardware** readings only — everything except headphone,
charger, battery, screen and rotation events (those are system events and keep working).
Hushing speech when the jack comes out has to work with the screen off.

**A warning about names.** Commands are looked up *after* your aliases, so an
alias called `sensor` hides this command completely. If `.sensor` stops
responding, check your alias list first.

### Calibrating light

**Options → Device → Calibrate light.** Stand somewhere as dark as the dark you
care about and tap; stand somewhere bright and tap again. That is the whole
screen.

It has to be done rather than shipped, because lux readings are not comparable
between phones — the sensor sits under different glass — and not between rooms
either. On one Pixel 9a an unlit room read 0 and an ordinary lit room 150 to 350.
Your "dark" might be a hallway light at night.

The two thresholds are placed a quarter and three quarters of the way between
your readings, so there is a **band in the middle that is neither dark nor
bright**. That band is the point: with a single line, a room sitting on it would
flip back and forth as a cloud went past, and every trigger gated on it would
fire each time.

The light sensor reports **only when the light changes**, so a still number on
that screen is normal and not a fault. What it measures stays with this phone and
is never exported with a profile. By hand: `.sensor threshold light 40 900`.

Useful with it: `gotdark` bound to a command for walking into an unlit place, or
the condition "It is dark around the phone" on a Speak action so the game only
reads aloud at night. `device.light` holds `dark`, `dim` or `bright`.

### Battery low threshold

**Options → Device → Battery low threshold.** Two whole percents: Low (when
`batterylow` fires) and Recover (when `batteryok` fires). Charge is already a
percent, so this is not a trip somewhere dark.

Default is **20** and **35**. The phone sitting at 80% does nothing. It hits 20%
→ `batterylow` once. Sitting at 18% then 19% is silent. Charging back through
35% → `batteryok` once. Oscillating 19–21% cannot flap, because recover sits
higher than low. Recover must be at least five points above low.

Kept with **this phone**, never exported with a profile. By hand:
`.sensor threshold battery 15 40`. `.sensor fire batterylow` tests the trigger
without waiting for the charge to move.

A condition on `device.battery` still compares **exactly** for **equals**
(`equals 74`). **Variable is below** / **above** parse the same text as a
number (`74` below `80` is true). These two readings are the fire when the
number *crosses* a line.

### Calibrating the shake

**Options → Device → Calibrate shake.** Two short measurements: six seconds
shaking the phone the way you would to flee a fight, then ten seconds walking
about with it. The app picks a threshold under the first and over the second, and
**refuses** when the two overlap — because a threshold that catches your shake and
your walk is one that sends commands to the game from your pocket. If it refuses,
shake harder or use `wave` instead, which has no such problem.

What it measures stays with **this phone**. It is not written into the world
profile, so exporting your settings for a friend does not hand them a threshold
measured on your arm. By hand: `.sensor threshold shake 14.5`.

Shaking needs a threshold, and how hard a shake is differs between phones and
between people. The current one is a starting value measured on one device; if
`shake` fires when you walk, or never fires at all, `.probe sensors shake 10`
will tell you what your phone actually reports. `.probe sensors light 10` does
the same for how bright the room is, in lux — run it in the dark, under a lamp
and outdoors, and the three readings are what "dark" and "bright" should mean
on your phone.

### `.search` forms

```
.search phrase
.search 'phrase with spaces'
.search "phrase"
.search next | n
.search prev | previous | p
.search close | hide | clear
.search logs
.search logs 7 phrase
.search logs 7 'multi word'
```

Empty argument opens the search UI. Buttons may also use `/search 'phrase'`.
With **Scroll dates** on (`.when on`), `.search 14:32` or `.search 18 Aug` jumps
to text that arrived then.

`.search logs` (no phrase) opens the in-app session-log browser for this world
(⋮ → **Session logs**). It reads the folder **Options → Connection → Session Log
Directory** names (blank = `/BlowTorch/session_logs/`). Choose From/To (or 7d /
All) and tap **Load** — a folder that still holds older per-session files can
take a while; new logs are one file per world per day. The dialog says so
instead of a bare “Loading…”. The box filters file names
as you type (`Filter names`). **Search** looks inside the files still listed
(not the whole folder), stays on the list of matching files with a hit
count, and stops after 16 MB or 100 files if the range is too wide. ✕ in an
open file returns to that list (query kept, so `goblin` does not become a
name filter). ✕ on the list clears the box and shows the last Load.
Hardware Back does the same: file → list → clear search → dismiss.
With a file open, Search / ‹ › find in that file only (`3/12`) after one
scan. **Change**
(tap the folder line) lists another directory without moving where new logs
are written. Files are `{world}_{yyyy-MM-dd}.txt` (one file per world per
local day; reconnects append). Older `{world}_{yyyy-MM-dd_HH-mm-ss}.txt`
files still list. Tap a file to
read it; large files page with **Older** / **Newer**.

`.search logs 7 goblin` searches the live window first, then session log files
from the **last 7 days** (including today's file) in `/BlowTorch/session_logs/`
— or the folder in Options → Connection → Log Session directory. A file you are
still writing to is included. To search every saved file as well as the window,
use `.search logs 0 goblin`. Quote the word if you mean it: `.search 'logs'`
finds “logs” in the window.

Tick **Logs** on the search bar and set the day count (default 7) to do the same
from Find. The preview line shows `3 in window, 12 in logs` and the folder path.
After the window hits, **Next** walks log hits and opens the viewer scrolled to
that file and line — the game window cannot jump into a file it does not hold.

Example: you are looking for a fight from earlier this week. `.search logs 7 goblin`
will find “goblin” in the current scrollback, then in this world's log files
touched in the last 7 days.

</details>

<details>
<summary>The window</summary>

## Copy text from the game window

- **First finger** — touch where selection should start (marks the start).
- **Second finger** — while holding the first, touch with a second finger to
  open the selection / copy widget (if the second touch is elsewhere, the range
  between the two fingers is selected immediately). **Exception:** during
  `.pick hold` (or another sticky pick), that second finger **cancels the
  pick** so you can drag to scroll. Copy is unchanged when pick is off.
- One-finger long-press alone does not open copy.
- Drag the cursors, then use **copy** / **swap ends** / **close** /
  **new trigger** around the magnifier (outside the circle, not on the text).
  **New trigger** opens the trigger editor with that selection already in
  the pattern, and **Literal** on, so `$` and `.` stay characters. The
  action list is empty — you pick gag, colour, sound, or whatever else.
  Nothing is saved until Done. A blank selection does nothing. A slow drag follows
  the finger. A flick moves further across the text. On-screen buttons
  may hide while selecting so the widget stays usable.
  Size and zoom: Options → Window → Text → **Copy loupe size (%)** /
  **Copy loupe zoom (%)**, or `.copy loupe size 118` / `.copy loupe zoom
  200`. `.copy` prints the current values; `.copy loupe default` restores
  both.
- If **Text width** is over 100 (`.width 150`), drag the magnifier to the
  right edge and the canvas pans so you can copy the overflow; left edge
  pans back.
- The same two-finger gesture works in **extra text** windows (float/drawer).
  Extra text stays on this copy gesture. Global gestures are the main window only.

## Global gestures

Optional swipes on the main game text. **Classic** is the default: one finger
scrolls, two fingers copy. One mode at a time, saved with that world.

- **⋮ → Gesture mode** sets the mode and the scrolling choice. The same scrolling
  choice is under Options → Gestures. `.gesture mode classic|1|2|both`.
  `.gesture scroll two|hold|off` sets that choice. Classic and Two fingers
  refuse it, the same as the grey row.
- **One finger** — Scrolling is **With two fingers**, **Hold, then gesture**
  (80–800 ms, 280 is the default), or **Off**. A stationary long-press on a
  word still opens that word's menu. With two fingers, a one-finger swipe sends
  a command and two fingers scroll the text. One finger may move faster than
  the other.
- **Two fingers** — one finger scrolls. The scrolling choice is grey. A
  two-finger swipe can send a command, and a short tap can copy.
- **Both** — Scrolling is the same choice as One finger. **With two fingers**
  scrolls with two fingers. The both-fingers switch is only for Hold or Off,
  and it is grey in the other modes. While it is on, fingers moving the same
  way scroll even when one is faster. A finger that stays put can still draw
  a gesture.
- **A direction with no command scrolls with that finger** is off by default.
  The switch is in ⋮ → Gesture mode and under Options → Gestures. In Two
  fingers, and in Both unless Scrolling is With two fingers, the finger that
  moved scrolls the text when that direction has no command. It is grey in
  Classic, in One finger, and while Scrolling is With two fingers. It does
  nothing while **One finger stays put, the other moves** is off. While
  **Both fingers moving together scroll the text** is on, fingers moving the
  same way still scroll together.
- A blank direction sends no command. Before the hold, a move still scrolls. After
  the hold, a blank direction scrolls the text. Lift without a direction
  and nothing is sent. A second finger cancels a one-finger gesture, including
  one you have already drawn and not released, and that tap does not open the
  copy widget. On a two-finger swipe, lifting the finger that is not drawing
  the line cancels it. Lifting the finger that is drawing the line sends the
  command. A third finger cancels a two-finger gesture.
- `.gesture` prints the current setup. `.gesture edit` opens the direction
  commands (also ⋮ → **Edit global gestures** and Options → Gestures → **Edit global gestures**).
- `.gesture show on|off` is the label near the top-right, inset from the
  corner. It shows the gesture mode, and in One finger and Both the scrolling
  choice as well. Off by default.
- `.gesture preview on|off` shows the arrow and the command together. The two
  can be split in Options.
- `.editbuttons` opens Edit buttons. Long-press ⋮ still does that until you
  replace the hold under Edit buttons → gear → Extra gestures. An empty hold
  does nothing. You can put `.options` in that hold to open Options.

## Font size

New profiles start at font size **20** (readable on phones). Change under
Options → Window → Text → Font size (6–96; a tablet often wants 40–60). The value
is kept when you close the world.

## Pick loupe

The round magnifier during `.pick` shows the **game text** around the
finger, with the chosen word highlighted and the phrase (`fix helmet`)
above the circle. Options → Window → Text → **Pick loupe size (%)** (50–200,
default 118) and **Pick loupe zoom (%)** (150–350, default 200 = 2×), or
`.pick loupe size 118` / `.pick loupe zoom 200`. `.pick loupe` prints the
current values; `.pick loupe default` restores both.

The two-finger copy widget has its own size and zoom (Options → Window →
**Copy loupe size (%)** / **Copy loupe zoom (%)**, or `.copy loupe`); copy,
swap ends, close, and new trigger sit outside the circle.

## Font (typeface)

Options → Window → Text → Font. The list is a handful of faces that actually look
different, not every file under `/system/fonts/`.

- **DejaVu Sans Mono** — default; box drawing and Block Elements.
- **Fairfax HD** — MUD / roguelike Unicode, looks like a scalable terminal.
- **JetBrains Mono**, **Ubuntu Sans Mono**, **Atkinson Hyperlegible Mono**,
  **Inconsolata**, **Liberation Mono**, **Noto Sans Mono**.
- Phone aliases: System monospace, Sans serif, Android default.
- A few system files if present (Droid Sans Mono, Roboto Mono, …).

**Load from storage…** copies a `.ttf` or `.otf` into the app so it survives
when the original Downloads file is gone. You can also drop files into
`/BlowTorch/` or `/BlowTorch/fonts/`.

A proportional face such as Sans serif also sits on a grid: every letter
gets the same narrow column and a Chinese character gets two, so wide
letters such as `W` are drawn narrower.

Ligatures are off on the grid (maps stay columns). Missing glyphs on a thin
face fall back to DejaVu, then to emoji.

Old profiles that still name Bitstream Vera keep that file; it is no longer
in the list because it is the same design as DejaVu.

## Text avoids on-screen buttons

**Options → Window → Text → Avoid buttons → Wrap around buttons** (off by
default), or `.avoidbuttons on|off`. With it on, an on-screen button is a
hole. That includes the ordinary grid pad and floating copies.

**Flow** (`.avoidbuttons sides|between`, default **sides**):
`sides` makes every button on the row one solid hole from the leftmost edge
to the rightmost. Letters sit to the left of that hole, and to the right of
it when there is room. `between` puts letters in the strip left of the first
button and in each gap. A word that does not fit one gap moves to the next
gap on that row. The strip past the rightmost button is used only when the
row has a single cluster. Buttons that touch or overlap are one cluster, so a
pad that sits only on the left still has the page beside it. Two separate
groups, one on each side, leave that right-hand strip empty, so the line does
not run off the screen there.

What does not fit in those openings on this screen row is dropped. The lines
below stay put. If the line does not fit beside the buttons on the right,
widen the canvas with `.width` (over 100) and drag sideways to read the rest.

**Break** (`.avoidbuttons letters|words`, default **letters**):
how text packs around a hole while avoid is on. `letters` moves one
character at a time. `words` keeps a whole word in one gap. With `between`,
a word that does not fit the current gap moves to the next gap on that row.
A word that fits nowhere on the row is split only when it is longer than
every gap, and the rest of that word is dropped.
Global **Word wrap** is a different option and is unchanged. When
avoid is off, text paints normally and these choices are ignored.
With `.width` over 100 a Chinese character on the edge of a hole is cut by the
button, so the text can follow your finger sideways.

**Margin (px)** (`.avoidbuttons margin N`, default **0**, at most 200):
extra pixels around every hole. A button's own margin on its **Advanced**
tab sits beside two checkboxes and is added on top when that button is a hole.
**Game text avoids this button** starts off. Turn it on and press Done, then
leave the button screen: that one button is a hole even when this switch is
off. **Game text draws under this button** is the other way: text paints
through that button even when this switch is on. Both off, the button follows
this switch. The two cannot both be on. `.avoidbuttons margin` with no number
prints the current value.

This follows **Text width** (`.width`): at 100% the line already ends at
the screen; over 100% you can still drag the canvas sideways, and the holes
stay on the screen while the text pans. HP widgets and extra-text windows
are not holes. The holes update while you drag a floating button.

**Caveat:** ASCII maps and other cell graphics will look wrong. Leave this
off for those games. NAWS (the width reported to the world) does not
change.

## Colours the world sends

A world that sends `[1m` (SGR 1) still uses the **bright palette** by
default, not a heavier typeface: grey `#BBBBBB` becomes white `#FFFFFF` on
the 16-color set. xterm 256 and truecolor ignore that bright step. You see
`[1mHP: 12[22m` and the digits go white; they do not get heavier. A letter
that grew wider would bend the column grid (maps, prompts). The window Font
option can still pick a bold face for the whole window.

**Options → Window → Text → Heavier MUD bold (SGR 1)** is off by default. Turn
it on and `[1m` also redraws heavier — the same second-draw overlay as
trigger Color Bold and Tappable Word Bold, so cells do not move — *in
addition* to the bright palette, not instead of it. Glyphs can spill into
the next cell; bold can look messy.

Trigger Color **Bold** is a different tick: it always paints heavier glyphs
and never sends `[1m`. A Color on `fox` with Bold ticked makes `fox`
heavier; the world's `[1m` on the rest of the line is still bright unless
that switch is on.

Italic (3),
underline (4), strike (9), reverse (7) and faint (2) are painted: a world that
sends `[3mlook[23m` shows `look` slanted; `[4m` puts a line under the word;
`[9m` a line through it; `[7m` swaps ink and paper; `[2m` is dimmer.

Double underline (21) is two lines, not "bold off" — that is 22. Blink (5)
and fast blink (6) hide the glyph on a slow tick while the cell stays;
`[38;5;3m` is still colour index 3, not blink (the same 5 that starts an
xterm palette). 25 turns blink off.

MXP `<I>` / `<U>` / `<S>` inject those same codes, so they follow.

Emoji and other wide glyphs occupy **two cells** when drawn (so an animal is
not a vertical sliver), and lines wrap by those cells. ASCII maps (`█` `░` `▒` `▓`, and
`[ ]-[ ]` room maps) stay one cell; Word wrap will not break those lines at
the spaces inside the tiles.

## Dim repeated lines

**Options → Window → Text → Dim repeated lines** (off by default). When a long line
comes back identical — you typed `look` and the room description is the same —
it is painted dimmer so the new bits (a mob that walked in, a door that opened)
stand out. Very short lines (`Ok.`, `>`) stay bright so they do not fill
the memory. A wrapped leftover such as `water.` is long enough to dim.
Turn it on per window; it does not change what is stored, only how it is drawn.

Memory is the last **N long lines** in that window (not the whole app, not
forever). Default **12** — about a screen of combat — then an old room is
bright again. **Dim strength (%)** is how hard to dim: **50** keeps half the
colour; higher is darker (10–90).

Dot command (same three knobs):

```
.dimrepeat
.dimrepeat on|off|toggle
.dimrepeat lines 12
.dimrepeat strength 50
```

`.dimrepeat` with no argument prints the current on/off, N, and strength.

## Light theme

**Options → Window → Text → Light theme** (off by default). The game canvas uses a
warm grey paper and dark ink. Colours the world sends (red *You bleed*, cyan
names, yellow highlights) stay; whites, default grey, and other light greys
are darkened so they stay readable. Extra-text windows follow the main
window. Colour triggers are unchanged — they still inject the same SGR; only
the paint changes. The launcher, Options, mapper, chat drawer and ⋮ stay
dark. Factory pad colours are unchanged (pale on light paper).

Five paper shades, 1 grey through 5 near-white. 2 is the original warm grey.
Ink is recomputed against the current paper (darker on whiter sheets). Extra-text
follows the main window's shade.

```
.light
.light on|off|toggle
.light 1|2|3|4|5
.light shade N
```

`.light` with no argument prints on or off and the shade. `.light 3` turns
the theme on at ivory. `.light shade N` stores the shade even while the
theme is off.

## Scroll dates

**Options → Window → Layout → Scroll dates** (off by default). While you are scrolled
into history, a small day and time sits to the left of ⋮ (same
calendar day: `14:32`; another day: `18 Aug, 23:10`), and a short mark to the
right of the date shows where you are in the buffer (thumb at the bottom =
live text). The jump-to-live arrow stays bottom-right above the input bar
(the same corner as ⋮ by default). Dates are not printed into
the game text, so triggers, wrapping and copy are unchanged.
**Scroll date opacity (%)** (default 75) only affects that date and mark.

`.search 14:32` or `.search 18 Aug` jumps to text that arrived then. The window
only keeps a few thousand lines, so a week of busy play will have aged out;
the session log is the archive for that.

```
.when
.when on | off | toggle
.when opacity N
```

## Line timestamps

**Options → Window → Text → Line timestamps** (off by default). Each line shows
when it arrived, on the **right** of its first row. The game text itself is
unchanged: wrapping, triggers, maps and copy stay as they were. Extra-text
windows stay off unless that window's option is on (those tokens are not
saved for extra-text slots).

**Timestamps in session log** prefixes the same stamp on the **left** of
each incoming line written to the session log. Copy from the screen does
not add it.

`.timestamp hour | minute | second | month | year` chooses parts (default
hour and minute, e.g. `14:32`). Month adds the day (`18 Aug 14:32`). This
is not `.when`, which is history chrome to the left of ⋮ while you have
scrolled back.

```
.timestamp
.timestamp on | off | toggle
.timestamp log on | off | toggle
.timestamp hour | minute | second | month | year [on|off]
```

## Split screen

`.split 40` shows the same game text twice: the left (or top) pane is about
40 percent wide, each pane scrolls on its own, and buttons still hit the
primary pane. Default percent is 50. `.split horizontal` / `.split h` (or
`.split left`) is left/right; `.split vertical` / `.split v` (or `.split top`)
is top/bottom. `.split off` returns to one pane. This is not a second buffer
and not an extra-text window.

```
.split
.split on | off
.split horizontal | h | left | right
.split vertical | v | top | bottom
.split 40
```

## Newest text at top

By default, fresh game output sits at the **bottom** of the window (classic
terminal). Enable **Options → Window → Text → Newest text at top** to put live lines
at the **top** and older scrollback below — handy when on-screen buttons cover
the bottom edge. Drag **up** to dig into history; the home chevron stays in the
**bottom-right** and points **up** toward live output.

**Caveat:** this reverses the on-screen order of consecutive lines. MUD maps,
room diagrams, and other ASCII graphics drawn line-by-line will appear
**upside down**. Leave the option off for those games. To keep buttons usable
without flipping text, see **Padding, notch, and the keyboard**.

## Padding, notch, and the keyboard

**Options → Window → Layout → Avoid camera cutout (portrait)** and **Avoid camera
cutout (landscape)?** keep chrome out of the camera hole in that orientation.
Both default on. Landscape uses the left or right edge (where the hole sits
when the phone is on its side). Portrait only adds space if the hole sticks
past the status bar — for a punch-hole that already sits in that bar, use
**Top padding (px)** as well. Turn an option off to use the pixels under the
hole (text may sit under the camera).

The on-screen **keyboard is a separate system window**. Gboard (and the
AOSP keyboard from Android 15) leave a gap the width of the camera hole
so keys are not under the lens. BlowTorch cannot stretch those keys.

**Options → Window → Layout → Top padding (px)** is extra empty space above game text
on top of **Avoid camera cutout** (on-screen buttons are unaffected). Try
values like `40`–`80` if the automatic inset is not enough.

**Options → Window → Layout → Bottom padding (px)** does the same at the bottom edge, all
the time — use it to keep the newest line clear of the input bar or a gesture bar.

**Options → Window → Layout → Bottom padding with keyboard (px)** adds further space below
game text only while the soft keyboard is open. The two are independent: set
either on its own, or both, in which case they add up while the keyboard is out.
The gap is measured from the bottom of the text area, which rises with the
keyboard unless **Keep text still with keyboard** is on.

**Options → Window → Layout → Keep text still with keyboard** — when on, opening the soft
keyboard lifts only the input bar; game text stays put (may sit under the IME).
Works with either text direction. Off = classic lift (text rises with the keyboard).

**Options → Window → Layout → Android fling** (off by default). After you lift your
finger, the text coasts with the speed of the swipe, like a web page or
gallery. Dragging still follows your finger 1:1. While this is on,
**Scroll sensitivity** (50–500%) is greyed out. Extra-text windows set to
*Same as main window* follow this; a slot with its own % keeps the old gain.

## Extra text windows

This is not the chat drawer (⋮ → **Chat** / `.chat`) — that is a left-hand
conversation list, described after this section. Extra text windows are named
slots you create (chat, tells, combat, …) beside the main game output.

Optional top-drawer or floating panes beside the main game
output. Each slot has a public **name** (lowercase `a-z`, `0-9`, `_`, max 8
slots). The same name is used for gag/replace **retarget**, Lua, and `.window`.

Configure under **Options → Panes → Extra text windows** (**Enable**, **Manage windows…**,
**Recent commands…**, or advanced JSON). **Recent commands…** is this world's command
history (`.lastlist`): it scrolls, resizes, and closes. `.lastlist float` (or `.lastfloat`) is those commands as chips over the game. Drag the grip to move them. `.lastfloat off` hides them. `.lastfloat 5` is how many chips. `.lastfloat length 12` is how many characters of each. `.lastlist bar` turns the bar on. `.lastbar 5` is how many chips. `.lastbar length 12` is how many characters of each. The gear and this row set
opacity, font size, lines between entries, one line per command, tappable rows,
a minimal frame, keeping the window fill, and how many commands are kept.
`.lastlist frame on` shows the title. `.lastlist frame off` hides it. Open or
closed, and where you left it, is remembered for this world. Back does not close it.
It is not a slot. Game lines are not written into it.
Modes: **`drawer_top`** (top strip, no title bar — show/hide via
`.window show|hide` or Manage → Show window) or **`float`** (titled, draggable panes).
Overlay geometry (drawer height ≥ 50dp, float position, **opacity 40–100%**) is owned by
the UI; buffers are named `WindowToken`s.

A floating pane's chrome is per slot, in **Manage windows… → Edit**:

- **Show title bar** — the strip across the top, with the ☰ grip and the window's
  title. On by default. Turning it off **hides** it rather than removing it: the
  strip is still there and still drags the window, it is simply not drawn.
- **Show resize grip ◢** — the corner marker at the bottom right. Same idea: off
  hides the marker, the corner still resizes the window.
- **Close button ✕** — hides the window; bring it back with `.window show <slot>`
  or Manage → Show window. On by default. Off means gone, not invisible — an
  unseen ✕ inside the drag strip would close the window every time you missed.

All three off gives a bare pane with no visible chrome at all: still draggable
by its top strip and resizable from its bottom-right corner if you know they are
there, and closed only by `.window hide` or Options.

**Scroll speed** is per slot, in Manage windows. The default, *Same as main
window*, follows **Options → Window → Layout → Scroll sensitivity** (and **Android
fling?** when that is on), so that one control still steers every extra window
at once and a slot only breaks away when you set it to a specific speed.
Changes apply straight away, with the window open.

A slot keeps collecting text while it is hidden (`.window hide` / ✕ on a float).
The UI buffer holds up to about **512 KB** per slot; when you show it again you
normally see what accumulated. A separate **128 KB** replay cap applies only
when the window process re-registers after a UI restart — then only the newest
128 KB of held history is replayed.

In **Manage windows…**, pick GMCP modules with checkboxes (advanced CSV for patterns
like `Comm.*`). Routes need **Options → Protocols → Use GMCP** on.

### `.window` forms

```
.window
.window list
.window show <slot>
.window hide <slot>
.window clear <slot>
.window create <slot> [title…]
.window destroy <slot>
.window opacity <slot> [40-100]
.window font <slot> [6-96 | +1 | -1 | default]
.window <slot> font [6-96 | +1 | -1 | default]
```

### Gag / replace retarget

In the trigger gag or replace editor, pick a known slot from the spinner
(**None** = no retarget) or type a custom name. An empty retarget string means
no retarget. Gag removes the line from the main window and can forward it to the
slot; replace can rewrite text and optionally send the line to the slot.

Lua `NewTrigger` tables:

```lua
{ type = "gag", output = true, log = true, retarget = "chat" }
{ type = "replace", text = "[redacted]", retarget = "tells" }
```

### Lua (extra text)

```lua
CreateTextWindow("chat", "Chat")   -- create/update slot
DestroyTextWindow("chat")
ListTextWindows()                  -- array of names
ShowTextWindow("chat", true)
ClearTextWindow("chat")
NoteToWindow("chat", "hello")      -- client-only note into the slot
WindowExists("chat")
AppendLineToWindow("chat", line)   -- (windowName, line) — matches Java
```

### GMCP → window

**Options → Panes → Extra text windows → Manage windows… → Edit** has GMCP checkboxes (and an
advanced CSV). Matching inbound GMCP packets are written into that slot as
`[GMCP] ModuleName {json…}` (passwords redacted). Patterns: exact (`Char.Vitals`),
family (`Char.` / `Char.*`), or `Comm.*`.

GMCP is out-of-band — it does **not** appear in the main mud buffer unless **Show
GMCP in game window?** is on. When a module is routed to an extra window, that
module is **not** also fed into main (intercept for the live feed only). Lua GMCP
watchers and mapper/native handlers still run. In-band MUD lines are unchanged —
use gag/replace if you also want to hide related room text.

## Chat drawer

⋮ → **Chat**, or `.chat`. A panel slides in from the left — not a
permanent bar, and not an extra-text window (recipe 8). A trigger
**Send to thread** action copies a matching line into a named conversation;
the line also stays in the game window.

### `.chat` forms

```
.chat
.chat open
.chat close | hide
.chat <name>
.chat help
```

No argument toggles the drawer. `.chat open` opens it, and if it is already
open it stays open. `.chat close` and `.chat hide` close it, and if it is
already closed it stays closed. ✕ or the dim area closes it. Back from a
conversation returns to the list; Back from the list closes it. Overflow
**Chat** always opens it.

`.chat <name>` opens that conversation. The name matches the thread id or
the title shown in the list, case-insensitive — `.chat ooc` if the list
says ooc.

A thread is one conversation. Tap it to read history and reply. Send fills
`$text` in that thread's reply template (`tell Bob $text`, `c $text`). Set
the template on the trigger's Send to thread action, or **Reply** under ⚙
while that conversation is open.

⚙ in an open conversation:

- **My lines** — tap the row for the submenu. The name the world prints
  when you speak, not the channel tag and not a pasted whole line. Worlds
  print chat differently (start of line, after a `]` or `)`, `You say`).
  `[ooc] Ada says, "hi"` is yours if My lines is `Ada`; `[ooc] Bob says,
  "hi Ada"` is not. A one-word name already matches says and asks. Verb
  phrases: one form per line, or `Ada says; Ada asks`. Kept in the chat
  file, so those bubbles stay yours after you leave the app. Colour chips
  in the submenu are this chat only.
- **Reply** — tap the same submenu. The command sent to the world;
  `$text` is the reply box. Example: `tell Bob $text`, `ooc $text`, or
  `$text` alone. A lone `$1` is treated as `$text` (`C $1` → `C hello`).
  `tell $1 $text` is the trigger's capture form, not a Send template —
  Send refuses leftover `$1`. Tap **?** in the submenu for both fields.
- **Notify** — which Android channel this conversation uses: **Tells**,
  **Channels**, **Auction**, or **Other** (default). Four channels, not
  one per name. Mute auction without muting tells in Android Settings →
  Notifications. Chat used to share the alerts channel with the bell;
  after this update, pick sound per bucket there (the old alerts
  setting does not follow chat). The master switch is still
  **Options → Chat → Android notification** (off by default).
- **ANSI colors** — this conversation only. Bubbles show the color and
  bold the world sent. A body of `$1 $3` keeps the color each capture
  had on the line. `\27[1m` in the body sets bold on the text after it
  (the code is not shown). Off leaves the text in the bubble's own color.
  A line that arrived with no color codes stays plain.
- Date **From** / **To** / **7d** / **All** live behind ⚙, not on the thread
  face. **Find in this thread** stays visible; ‹ › step through matches
  like `.search` and do not hide other messages.
- **Save** writes My lines and Reply, and updates a matching Send to thread
  trigger whose Thread field is this conversation's id.
- **Delete conversation** (confirm) removes stored messages. It does not
  delete the trigger. Use this when a thread exists with no trigger
  attached (orphan). Long-press a thread in the list also deletes.

**Options → Chat:** unread mark on ⋮ on/off; game-window line Off / Every
message / Digest + interval; Android notification (off by default);
keep at most N messages (default 4000; 0 still caps at 50000 so the phone
does not run out of RAM). Tap the
shade to open that conversation. ⚙ **Notify** picks the system channel
for that conversation (Tells / Channels / Auction / Other). Digest waits
the interval, then the cyan line is how many arrived (five tells → 5,
not 1); the notification count updates on each message. That cyan line
is its own line in the window.
The unread disc on ⋮ is brighter while there is unread and the drawer is
closed. In-game line example (cyan client text, not sent to the MUD):
`Thread ooc has new messages: 5`. ⚙ **Delete conversation** removes
the messages and keeps the trigger.

Send from the drawer paints an own-bubble immediately and does not rename
the conversation. The world's echo of that same text, within a few
seconds, replaces that bubble instead of adding a second one. Dual display
(main window and the drawer) is the trigger's job; the drawer only shows
what was stored.

## Overlay gauges (`.widget` / `.gauge`)

A small HP bar, ring, or countdown on the game window. You make them; the MUD
does not. An MXP `<GAUGE>` tag never creates one — it still only writes session
variables (see [MXP](#mxp-clickable-send)).

`.gauge` is the same command as `.widget`. Ids are lowercase `a-z`, `0-9`, `_`,
length 1–24, not `main` / `mainDisplay` / `button_window`. At most **12**.

Configure under **Options → Panes → Widgets** (**Manage widgets…**), or type
the commands. GMCP sources need **Options → Protocols → Use GMCP**
on, and the world actually sending those keys.

Typical first pair:

    .widget add hp ring
    .widget source hp gmcp Char.Vitals.hp Char.Vitals.maxhp

No GMCP? A trigger can **Set Variable** `hp` / `maxhp` from `$1` / `$2`, then
`.widget source hp var hp maxhp`. Or skip the variables and **Ack With**
`.widget set hp $1 $2` (or `.widget set hp 80/100`). MCP status keys:
`.widget source hp mcp hp maxhp`. Regex on visible text:
`.widget source hp regex "HP: (\\d+)/(\\d+)"`.

Shapes: `hbar` (default), `vbar`, `ring`, `timer`. On `add`, `bar` / `vertical`
/ `circle` / `countdown` fold to those. A cooldown follows a client `.timer` by
name:

    .widget add stun timer
    .widget source stun timer stunwait

**Gestures.** Tap and eight-way swipe run the commands you set with `.widget tap`
/ `.widget swipe` (Manage widgets… has the same fields). Long-press (~½ s)
enters edit: yellow border, drag to move, bottom-right corner to resize. Tap
again to leave edit. Long-press does not fire a hold command (`.widget hold` is
stored but unused).

Numbers on the face are optional (`.widget value hp off`). So is the name tag
(`.widget caption hp off`). `.widget warn hp 25` switches to the warn colour at
that percent (default 25). Fill colour is `.widget color`; the empty track is
`.widget track`. Names: `red` `green` `blue` `yellow` `orange` `cyan` `magenta`
`white` `black`, or `#RRGGBB`. Opacity 10–100 (default 85).

**Keyboard.** `.widget ime <id> stay|hide|overlay|pin`:

- **stay** (default) — stays on the game window, following IME lift
- **hide** — gone while the keyboard is up
- **overlay** — may sit over the keyboard (`TYPE_APPLICATION_OVERLAY`, same
  **"Display over other apps"** permission as [super-buttons](#super-buttons-buttons-on-top-of-the-keyboard))
- **pin** — stays visible and does not follow the lift

`.bind` is the same verb as `.source`. Bare `.widget` prints usage.

`create` is the same as `add`. Adding an id that already exists keeps the
widget as it is instead of failing, so a trigger can run `.widget create mob hbar`
every time a fight starts, and removing an id that is not there is not an
error either, so `.widget remove mob` on a second death message is harmless. Any form ending in `silent` prints no confirmation
(`.widget set mob 30 100 silent`); errors still print. A label that really ends
in the word silent loses that word.

### `.widget` / `.gauge` forms

```
.widget
.gauge
.widget list
.widget add|create <id> [hbar|vbar|ring|timer|bar|vertical|circle|countdown]
.widget remove|delete|rm <id>
.widget show|hide <id>
.widget shape <id> hbar|vbar|ring|timer
.widget color <id> <name|#RRGGBB>
.widget track <id> <name|#RRGGBB>
.widget opacity <id> <percent>
.widget size <id> <w> <h>
.widget move <id> <x> <y>
.widget label <id> [text]
.widget value <id> on|off
.widget caption|nametag <id> on|off
.widget source|bind <id> manual
.widget source|bind <id> gmcp|mcp|var <path> [maxPath]
.widget source|bind <id> timer <timerName>
.widget source|bind <id> regex <valueRegex> [maxRegex]
.widget set <id> <value> [<max>]
.widget set <id> <value>/<max>
.widget tap <id> [command]
.widget swipe <id> up|down|left|right|upleft|upright|downleft|downright [command]
.widget hold <id> [command]
.widget warn <id> <percent> [color]
.widget warn <id> off
.widget ime <id> stay|hide|overlay|pin
```

</details>

<details>
<summary>Buttons</summary>

## Button look

**Options → Button** sets the label font, style, and alignment for every
button that does not override them. The list is the same faces as the
window font, plus Android default, serif, and sans serif. **Bold** is the
default style, so existing labels stay heavy. A font file (`.ttf` or
`.otf`) replaces the list; a missing file keeps the default face, and the
label stays visible. A glyph the file does not have falls back to the
system face.

Edit one button and open **Advanced**:

- **Button icon** replaces the whole button. Tap the tile. The picker has a
  set along the top (Marks, Signals, Relics, Wards, Embers, Voyage) and a
  grid of that set, or **Choose image file** (PNG, JPEG, or SVG). Magenta
  `#FF00FF` (and near it) and PNG transparency are see-through. The icon is
  drawn in the same rounded rectangle, or in an oval if the floating copy is
  round. A picture with either edge over 8192 pixels, or a file over 2 MB, is
  refused. A smaller picture is drawn at most 1024 pixels on a side, so a
  5000 pixel photo is not loaded at full size. If the file cannot be read, the
  colored pad stays and the label stays.
- **From the input bar.** `.icon` prints the icon folder. `.icon folder` opens
  the system folder picker. The same row is **Options → Button → Icon folder**.
  One folder for the whole app. `.icon set LOOK marks/sword` puts that built-in
  picture on the button labelled LOOK in the set on screen. `marks/sword` stays
  built-in even when the folder also has `sword.png`. A name with no slash,
  `.icon set LOOK sword`, uses a file in the folder when exactly one of
  `sword.png`, `sword.svg`, `sword.jpg`, or `sword.jpeg` is there. Two of
  them: the command refuses, and you write `sword.png`. None of them: the
  built-in with that name, when only one set has it. `bell`, `diamond`,
  `rune`, `spark`, and `spiral` are in two sets, so name the set
  (`signals/bell`). The button stores the file name. Replacing that file
  changes the picture. A second file beside it does not. If the file is
  missing when you type the command, the button stays as it was. A file over
  2 MB, or with either edge over 8192 pixels, is refused the same way. If the file
  disappears later, the colored pad shows until that name is back. The
  words on the tile come first, and `LOOK` and `look` are different
  buttons. Two tiles that say LOOK: nothing changes, until you name one
  of them another way. **Name** on Advanced is that other way, an optional
  word: `.icon set door marks/sword` is the button whose Name is door,
  when no single tile says door. Every button has a small grey id on
  that same row, such as `b12`. A tile with no words and no Name is
  `.icon set b12 marks/sword`. The id still works after you type a Name.
  It is not the set called default.
  A row inside an accordion is not a button, so it does not count, and a
  label that is only a row does not change. A label with a space is quoted:
  `.icon set "look north" sword.png`. A file name with a space is quoted
  too: `.icon set LOOK "my icon.png"`. `.icon set LOOK held wards/lock` is the
  picture under your finger. `.icon set LOOK held darken` darkens the main
  picture instead. `.icon set LOOK flip relics/mask` is the picture after a
  flip. `.icon set LOOK flip same` keeps the main picture.
  `.icon set LOOK off` clears the main picture only. `.icon list` names the
  six sets. `.icon list marks` names that set. `.icon list files` names the
  folder and its subfolders (not what is inside them). A file in a subfolder
  is its path with the extension: `.icon set LOOK portrait/knight.png`. A
  slash without an extension is still a built-in set. Built-in names ignore capitals. A file name is exact, capitals
  included. Choosing one image in the button editor still copies that file
  into the app. Those buttons are unchanged.
- **While held** is the icon under your finger. Tap it and choose
  **Darken** and the main icon darkens instead. **When flipped** is the
  icon after a flip. Choose **Same icon** and the main icon stays (the
  colored pad still uses the flip color when there is no icon). While you
  are aiming a swipe, that held icon and the flip icon stay off; the
  direction arrow is the swipe mark.
- **Button opacity** under the icon tiles shows the pad's transparency until
  you drag it. Then it fades the pad and the icon. 100% is fully solid. The
  colour picker sets the colour only. With several buttons selected, the same
  slider is on the Advanced page: drag it to store that percent on each of
  them. Until you drag it, a colour change leaves each button's transparency
  as it was. If they do not already match, the slider says **mixed**.
- **Label opacity** is under Label on the same Advanced page. It fades the
  words only. With several buttons selected, drag it the same way. Until you
  drag it, each label keeps its own transparency. If they do not already
  match, the slider says **mixed**. A button that already faded the pad, the
  icon and the words together keeps that fade on the pad and the icon. The
  words go back to the transparency in the label colour until you drag Label
  opacity.
- **Show label** off hides the words only when an icon actually drew.
  **Wrap label** sits beside it and splits a long name onto two lines. Off by
  default. **Enter in the Label field** (Tap / Flip) is a hard break even
  when Wrap label is off.
- Alignment is a full-width nine-dot grid, or **Follow global button options**.
- **Change** on the font row opens the faces and the styles as a list.
  Cancel and Done stay at the bottom of that list. Each face is drawn in that typeface.
  Styles are Regular, Bold, Italic, and Bold italic, or **Follow global
  button options**. **Choose font file** opens the file picker. Bold and
  italic on a file face are drawn on that face. The Label and Flip label
  boxes use that same font, so a character the font provides is visible
  while you type it.
- A label that starts with `{font:bold}` or
  `{font:italic:fonts/DejaVuSansMono.ttf}` uses that face for this label
  only. The braces are not shown. Anything that is not a real token is left
  on the button, braces included, so you can see the mistake.
- **Game text avoids this button** is off until you turn it on and press
  Done. On: that button is a hole even when `.avoidbuttons` is off.
  **Game text draws under this button** is off until you turn it on and
  press Done. On: text paints through that button even when `.avoidbuttons`
  is on. Both off: the button follows `.avoidbuttons`. Turning one on
  turns the other off. **Break around every hole** is **Letters** or **Words**,
  the same switch as `.avoidbuttons letters` and `.avoidbuttons words`: one
  character at a time, or a whole word kept off the hole, for every hole.
  Flow (`sides` or `between`) is a window setting, not per button.
  What does not fit on the row is dropped; `.width` widens the canvas.
  **Extra margin** is pixels on top of **Avoid buttons → Margin (px)**. Leave the
  button screen (not only this dialog) before the hole is drawn.

## On-screen buttons: swipe + accordion

**Load a button set from the wizard:** **Options → Button → Load button set from wizard**
(or type `.layoutwizard`). That is also how you come back to the wizard later.
Check one or more packs (Compass, Newbie, Combat, Explorer, Social), give each
a set name, and pick size / alignment / colors. On a new profile the wizard
offers **Start clean — no buttons** (the first-connect prompt also has
**No buttons**): the screen stays empty until you add tiles yourself or run
the wizard again. Packs install complete — there is no Simple/Advanced choice
any more; it was worth three tiles on Compass and nothing at all on Newbie, and
an unwanted tile is easier to delete than a missing one is to discover. Apply
only writes the named sets you checked — other sets stay put; same name
overwrites after a warning. In the wizard packs, **N / E / W / S** are amber so
the four cardinals stand out from the rest of the pad.

Set names are folded to lowercase and to `a–z 0–9 _ -` when you Apply (spaces
become `_`), because the name also goes into the `.loadset <name>` cross-links
the packs write between each other; the wizard tells you the name it will
actually use.

New MUD profiles start with **no buttons** on screen and may offer a prompt once
after connect. Choose a pack, tap **Start clean — no buttons**, or skip; turn
**Options → Button → Offer button layout wizard** back on to see that prompt
again. Offline Starter Tutorial keeps its own teaching pad.

The pad lands just under the action bar, high enough that the soft keyboard
cannot cover it — a pad anchored near the bottom of the screen disappears behind
the keyboard the moment you type. On a new layout the Compass rose (LOOK in the
middle) sits **bottom-right** for thumb reach. Left / center / right in the
wizard still wins. Existing worlds keep saved positions until you run the wizard
or reset.
Accordion parents in the wizard packs use labels like **MORE**, **NAV**, **TIP**,
**CAST**, **DOORS**, and **CHAT** — each pack puts its own on its bottom row,
opening **downward** into the empty game area beneath it, so they never cover
the compass rose above them.

Named sizes are capped so the whole pad stays above the keyboard: Compass has
five rows, so **Extra large** comes back a little under 72dp on a tall phone —
still clearly bigger than Large, and wholly visible, which is the point.
**Fit to screen** is the exception. It sizes a pack so its columns span the
width, which for a tall pack means part of it sits below the keyboard line.

**Change the size later:** **Options → Button → Button size** is a dropdown
(Compact, Comfortable, Large, Extra large, Fit to screen). Picking one resizes
the set on screen straight away, keeping its arrangement — the grid spacing
moves with the tiles rather than leaving them to overlap, and nothing is
re-flowed into rows. **Layout template** next to it only chooses which pack the
wizard offers first; it installs nothing on its own.

**Edit layout:** open **⋮ → Edit buttons**, `.editbuttons`, or long-press **⋮**. The long-press can be replaced under the gear → Extra gestures. An empty hold does nothing. In edit mode ⋮ is hidden — use the strip icons: gear (set options), **Cancel** left, **Done** right. The editor strip follows the ⋮ corner from Options → Window → Layout. In the gear, **Grid opacity** fades the lines. **Background opacity**, under it, fades the black behind them so the game text shows through while you place buttons. The lines keep their own opacity.

A short tap on empty grid makes a new button. Long-press an empty cell pastes
copied buttons, and only when something has been copied.

**Enter in the Label field** (Tap / Flip) is a hard break even when Wrap label is off: `LOOK` then Enter
then `NORTH` shows as two lines. Typed `\\n` is not a break.
**Draw / border** (Advanced → Colors) paints a coloured outline. **Name** on
Advanced is an optional word for `.icon set`. The small grey id beside it
(`b12`) is the same command when the words on the tile and Name do not
pick one button.
**Active** (same row, on by default) hides the tile in play without deleting
it — Edit buttons still shows it, so you can tick Active again.

The default `button_window` plugin supports more than tap:

- **Swipe** — eight directions (up, down, left, right, and the four corners);
  each can run a different command (edit button → Swipe). Overrides classic Flip.
  Drag about **24dp** off the tile (~a finger-width on most phones).
- **Hold** — optional command after press-and-hold.
- **Accordion** — pin existing grid tiles, or type up to twenty label+command rows. In **Edit buttons**: tap the parent, then tap another tile and choose **Pin to "MORE"** (or tap several after the parent to pin them all). Long-press still pins. Toast: Pinned to MORE. Tap a pinned tile and choose **Unpin from "MORE"**. A tile belongs to one parent only. You cannot pin an accordion inside another (toast: Can't nest accordions). Pinned tiles hide in play until the parent opens, then they appear where you placed them. **Accord.** still has direction, Open with (tap/hold/swipe), typed rows for wizard packs, and **Columns / Rows** (type `2` for two columns beside the parent, not on it). The gesture that opens the accordion cannot also send its own command. Super / floating buttons cannot have an accordion. Editor badges: **T** tap, **H** hold, **S** swipe. Options can draw gesture hints (uncheck to hide **U/D/L/R**, diagonal arrows, Hold, and accordion badges).

### Copying buttons between sets

Select the buttons you want (tap one, or tap several), tap one of them to open
the menu, and choose **Copy**. They go to the system clipboard.

To paste, either:

- **long press an empty grid cell** in any set — the buttons land with the block's
  top-left at that cell, keeping the shape they were copied in; or
- open the editor settings sheet and press **Paste copied buttons**, which drops
  them in the middle of the grid.

A short tap on empty grid still makes a new button — only a long press pastes,
and only when something has been copied.

The copy carries each button's *own* settings and leaves inherited ones
inherited, so buttons pasted into a set with different defaults take on that
set's look rather than dragging the old set's factory values with them.

### Copying a button set

The button sets list gives each set four icons: load, edit, **copy**, delete.
Copy duplicates the set — every button and the set's own defaults — as
`<name> copy`, saved straight away, and the new set appears in the list without
closing it. Copy it again and you get `<name> copy 2`.

Useful for trying a rearrangement without losing the pad you already trust:
copy, edit the copy, and switch between them with `.loadset`.

## Super-buttons (buttons on top of the keyboard)

Any button can also be put **on the screen itself**, over the game and over the
soft keyboard. Edit the button → **Advanced** → **Float over the game**.

Two modes, in the **When** picker:

- **Always visible** — the button stays on screen wherever you dragged it.
- **Show with keyboard** — the button exists only while the keyboard is open,
  and is hidden the rest of the time, including from the button grid. This is
  the keyboard-assistant mode: pair it with `.kb` commands
  (`.kb stepb`, `.kb stepf`, `.kb stepu`, `.kb paste`, `.kb close` — see
  [`.keyboard` / `.kb`](#keyboard--kb)) to get caret keys, command recall and
  paste next to your thumb while typing.

The button keeps everything it already had — tap, hold, flip, all eight swipe
directions, colours, size, `switchTo`. It can also be drawn as a circle, with
an optional outline. **Very long press (~2 s)** picks it up and moves it; a
normal hold (~0.45 s) still runs the Hold command. Where you drop it is
remembered per world. Accordion children cannot be saved on a super-button —
use a normal tile if you need an accordion.

**Permission.** Android does not let an app draw on top of the keyboard without
**"Display over other apps"**. BlowTorch asks when you first save a super-button
and the floating layer rebuilds without that permission — not at startup, and
not merely from ticking the box if you have not saved yet. The button is saved
either way. If you refuse, the button still exists, drawn **clear of the
keys** instead of on top of them — so it is worth granting if you want it
over the keyboard.

**Android 9 and 10:** the client often cannot tell whether the keyboard is
open, so **Show with keyboard** may never appear there. Android 11 and newer
are fine. **Always visible** works everywhere.

</details>

<details>
<summary>The map</summary>

## Mapper

Built-in room map (not the legacy ForgeMap plugin). Open from overflow **Map**,
or `.map open` / `.map close` / `.map toggle`. Bare `.map` prints help.
Prefer floating or
fullscreen with `.map mode float|fullscreen` (also **Options → Mapper**).
Floating windows can be dragged and resized; opacity is in Options. **View →
Minimal** hides the title bar, the tools bar, and the resize handle, and
leaves the window fill at the opacity you already set. A two-finger tap on
the map brings that chrome back. The overlay
stays under the ⋮ chrome so overflow remains reachable.

**Work in progress.** A mapper that builds itself while you play is usually a
desktop client feature, with a big screen, a mouse and a side panel. Here it
has to fit in a small window over the game text on a phone, so some things
take more steps than they would on a PC, and some are still missing or rough.
Treat it as work in progress: if the map draws something wrong, `.map capture
preview` and `.map undo` are your friends, and a report with what you typed and
what the game printed helps more than anything.

### Which way of mapping fits your world

Some worlds give you a finished map, see *The game's own map* below. Otherwise
there are three ways to build one. Pick the one your world supports; they
are not meant to be mixed.

1. **The world sends GMCP `Room.Info`** (IRE games, many modern MUDs). Turn on
   **Options → Protocols → Use GMCP**, switch the map to **Edit** and just
   walk. Rooms, ids and exits come from the server. Record stays off.
2. **The world prints a room id in its text** (or a proxy or trigger adds one),
   for example BatMUD with a proxy printing:

        @roomid acoOalAfoxAOQewBzEi2v1
        @roomname Church of all Gods
        @dir east, north,east,south,west

   Set **Options → Mapper → Capture room ID regex** to `^@roomid (.*)$`,
   **Capture title regex** to `^@roomname (.*)$` and **Capture exits regex**
   to `^@dir (?<move>[^,]*), (?<exits>.*)$`, switch the map to **Edit**, then
   walk. Record stays off.
   See *Map from game text* below.
3. **Nothing of the above** (many MOOs and older MUDs). Switch to **Edit**,
   turn **Nav → Record** on and walk: each move you type draws the next room.
   Draw and Links fix what Record got wrong.

### The game's own map

Some worlds, for example StickMUD, tell the client where to download a map of
the whole game (GMCP `Client.Map`, a file in the MUD Mapping Protocol format).
GMCP is off for a new world; the game window says once that the game offers it.
With **Options → Protocols → Use GMCP** on, and after a reconnect, it says once
"this game has a map of its own". Type `.map game`, or pick **Game's own map**
in **Map → Maps**. Nothing is downloaded before you ask.

- The map is shown one area at a time. Walk into another area and it opens by
  itself. A passage to another area is marked ○; tap it to look there, and the
  next room you enter brings you back.
- It shows the rooms you have not visited yet too.
- Its rooms cannot be moved or deleted, and your own map is kept as it was.
  `.map game off`, or
  your map in **Map → Maps**, goes back to it. The choice is kept per world.
- `.map find`, `.map path` and `.map go` work across the whole game. `.map go
  market square` takes the nearest room of that name, `.map go city of tristeza`
  the nearest room of that area, and `.map go 46870` that very room; `.map find`
  lists the numbers, nearest first. **Nav → Find** in the map window does the same.
- A walk goes one step at a time: the next command is sent when the game has
  named the next room. It ends by itself when another room comes, when the game
  refuses the step (a closed door, if it sends GMCP `Room.WrongDir`), or when no
  room comes within 8 seconds, and says how to go on. On a way of your
  own it waits longer: 60 seconds for the first room, and once aboard up to 10
  minutes for the one the way leads to. Getting off the ship is up to you. `.map stop`, or
  **Nav → Stop walk**, ends it. The way ahead is blue on the map.
- Only ways in the game's file, and your own, are used. A ship or a portal that is
  in neither is not a way: the map then says so.
- **Your notes.** Long-press a room → **Add note…**, or `.map note buys gems` for
  the room you are in. A yellow corner marks the room, and `.map find gems` and
  `.map go gems` find it. `.map note -` removes it.
- **Your own ways.** Stand in front of the portal and type `.map route enter
  portal`: it is sent, and the next room is linked by it, if the game names that
  room within 4 seconds. For a ship, long-press the room it takes you to → **Add a
  way here from your room…**, or type `.map link board ship from 58829 to 46870`.
  `.map go` uses these ways; one with the name of an exit in the game's file, or
  to the same room, goes before it. `.map unlink board ship from 58829` removes it.
- Notes and ways stay when the game sends a newer map. `.map game notes` lists
  them. They are kept in the app, not in `/BlowTorch/maps/`.
- On each connect BlowTorch asks whether the file has changed and downloads it
  again only then. `.map game update` asks now.
- The marker needs the room numbers in `Room.Info` to be those of the map file.
  A room missing from the file leaves the marker where it was.

### Concepts

    **Tile**         One room cell on a grid (x, y) plus a **level**
    **Exit**         Edge from tile A to B via a walk command (`n`, `go west`, `out`, …)
    **Current**      Where the mapper thinks you are (green highlight)
    **Selected**     Tile you tapped (yellow outline); used by Edit / Here / Links
    **Follow**       Camera keeps current centered; pan/pinch turns Follow off until you Center
    **Level nest**   A floor anchored on a door/stairs tile (not one global stack)

Maps are JSON files under `/BlowTorch/maps/` (autosave ~2s after changes; **Save**
in **Map** or `.map export` / `.map save` forces a write). With a path,
`.map export|save <path>` writes JSON there (absolute or BlowTorch-relative).
`.map import <path|name>` loads JSON from an absolute/BlowTorch-relative path
or a maps-dir name, then copies it into `/BlowTorch/maps/`.

Title bar shows a breadcrumb when you are on a nested floor, e.g.
`[Edit] mymap · LCellar ← Hallway [REC]` (`[Browse]` or `[Edit]`, map name,
level, door you entered from; `[REC]` when recording is on). The title has **Browse | Edit** and **Float | Full** segments
(**Browse** / **Float** default). **Browse** is view/navigate only — no
recording, Draw, Links, or tile edits, and a room you walk into that is not on
the map yet is not drawn: the game window says once "the map is in Browse mode,
so new rooms are not drawn". The marker still follows you through rooms already
on the map. Browse/Edit is not saved: a new session starts in Browse. **Edit** is required to record, create
nests, use **Draw** / **Links**, and delete levels. Long-press the title opens
the **Floors** radial.

### Category radials (bottom chips; hide with ▾ tools)

Bottom chrome: **Nav** · **Floors** · **Edit** · **Map** · **View**, plus
**Browse|Edit** and **Float|Full**. The chip row scrolls if it does not fit. Tap
**▾ tools** in the title to hide that chrome when you want more map. Each
category opens an in-map pie menu (no system status-bar flash) that fills the
map window, so it grows and shrinks with it. Toggle wedges
show their current state under the label (e.g. Follow **on**).

    **Nav**
        What it is for: Getting around
        Actions: Path to, Go there, Find, Center, Follow, Record.
        While Record is on, or a Capture room ID regex is set, **Name** is there too (`.map name`): it sets
        the current room's name from recent lines and does not run on every step.

    **Floors**
        What it is for: Levels of this map
        Actions: Floor list, Floor ↑/↓, Root floor, To entrance, Rename floor, Delete floor

    **Edit**
        What it is for: Changing the map by hand
        Actions: Draw, Link mode, Set Here, Edit tile, Spacing (spread/packed), Tidy now, 1-way specials, Moves, Link map, Undo

    **Map**
        What it is for: The map as a file
        Actions: Save, Maps, New map, Export, Capture

    **View**
        What it is for: Standing preferences
        Actions: Opacity…, Minimal, Arrow labels, Window echo, GMCP sync, GMCP grow
        **Minimal** hides the title bar, the tools bar, and the corner
        handle. The map keeps the opacity you set. A two-finger tap on
        the map turns it off and brings that chrome back. The View chip is
        on the tools bar, so it is not there while Minimal is on. Each world
        remembers Minimal. `.map close` still closes the map while the bars
        are hidden.

**Close** is only the title **✕** (not in the pie menus).

Two names worth separating: **Spacing** (Edit) is a standing preference for how
far apart tiles are drawn, while **Tidy now** re-runs the layout once. **Undo**
is in Edit because it undoes edits.

**New map** works in Browse as well as Edit — starting a map is a file
operation, like Maps and Save.

**Floors → Floor list**: tap a floor to view; long-press = Go Here. In **Edit**,
**Rename…** / **Delete…** on the selected row. You cannot delete the last level.

**Draw** (Edit): grid on; tap empty cell to place; long-press empty = place + Here.
**Link mode** (Edit): tap FROM then TO, then pick a Moves verb (or unlink).
**Layout**: **spread** spaces tiles for arrows + labels; **packed** is compact
(arrows only, thinner heads). **Opacity…** (View): pick a percent — 100% is fully opaque.

While **Record**ing, outbound exits store your typed command; the reverse edge is
guessed. Walking back the same path overwrites that guess with your return
command (e.g. guessed `s` → your `go south`). Specials (`out`/`enter`) with
**1-way off** (default) close to the unique room that already leads into Here
(e.g. freezer `out` → hallway). **1-way ON** always places a new nearby tile.
**Follow** (without Record) advances Here along known exits so the map camera
tracks you.

Long-press a tile: **Path to here** (sticky status + dialog: Copy / Go / OK) or
**Go there** (status + send commands so the character walks). **Path to** and
**Go there** need a selected tile (tap one first). Find dialog **Go** does the
same.
Long-press a tile and drag to move it on the grid (release without moving opens the
tile menu). **Double-tap** a tile = **Set as Here**. Double-tap empty map = center on
current.

Exits with a known destination draw as **arrows** between tiles. In **spread**
layout, walk-word labels sit on the shaft; in **packed**, only the shaft + heads
(including diagonals) — and **Arrow labels** in View only apply in **spread**.
If more than two commands share an edge in spread mode,
the label shows `cmd1 · cmd2 +N` — tap it for the full list.

Badge glyphs on a tile:

    **▲** / **▼**
        Meaning: Exit to another **floor** of this map
        Tap: Jump camera / Here to that floor

    **◆**
        Meaning: Special same-map nest (`enter` / `out`, …)
        Tap: Jump to that floor

    **○**
        Meaning: Portal to **another map file**
        Tap: Save current map, then open the linked map in the overlay

To create a portal: Edit → long-press tile → **Link to map…** (or **Edit → Link map**),
pick the destination map and Moves command. Walking that command with **Follow**
also loads the other map.

### Levels (tile-anchored)

Floors nest **per Here tile**: each stairs/door can have its own basement or attic.
**↑** / **↓** (Floors radial) follow an existing nest from Here or return to the
anchor door when leaving (**Browse**). Creating a nest needs **Edit**.

**Browse floors:** **Floors → Floor list** (name, tile count, “via …” for nests;
tap = view; long-press = Go Here), or tap ▲/▼/◆/○ badges. **Root floor** /
**To entrance** jump to the root floor or the nest’s anchor door.

Hierarchy: **map file** → **floors (levels)** → **tiles**. Same-map height or
independent floors stay in one file; a wholly separate zone is another map + **○**.

Recording still maps `up`/`down` while you walk. Use **↑**/**↓** when you need a
pocket floor that is not a simple vertical stack.

### Movement lexicon

Planar grid: **+x = east**, **+y = south** (north decreases y).

    `n`/`north`, `s`/`south`, `e`/`east`, `w`/`west` (and `go`/`walk`/`move` prefixes)   Neighbor on the same level
    `ne`/`nw`/`se`/`sw`                                                                  Diagonal
    `u`/`up`/`climb`/`ascend`                                                            Level +1 (Record, or a new room id after it)
    `d`/`down`/`descend`                                                                 Level −1 (Record, or a new room id after it)
    `in`/`enter`, `out`/`leave`/`exit`, other text                                       Special exit (nearby cell, not a compass step)

Recording prefers this built-in compass lexicon before Speedwalk key bindings
(default `.run`: `h`=nw, `j`=ne, `k`=sw, `l`=se), so typing `go se` still places a
southeast neighbor. Custom Speedwalk commands still apply for non-compass verbs.
Print the summary with `.map dirs`.

### Commands

    `.map`                                                                  Prints help. `.map open` shows the map
    `.map open|close|toggle`                                                Show or hide the map UI
    `.map mode fullscreen|float`                                            Presentation mode
    `.map mode browse|edit|toggle`                                          Map interaction mode (Browse default: draws no new rooms; Edit for walking new rooms onto the map, nests/Draw/Links/delete)
    `.map record`                                                           Say whether recording is on. `on` and `off` set it. `toggle` flips it (`rec` alias)
    `.map name`                                                             While recording, set the current room's name from recent lines (Nav → Name). Does not run on every step.
    `.map follow on|off|toggle`                                             Keep the view centered on you
    `.map level list|prev|next|set <name>`                                  List / nest down (prev) / nest up (next) / jump by name
    `.map level delete <id|name>`                                           Delete a floor and all its tiles (Edit; cannot delete last)
    `.map level move <tileId> <level>`                                      Move a tile onto another level
    `.map find <query>`                                                     Search rooms (`search` alias)
    `.map path <query>`                                                     Show path commands (no send)
    `.map goto <query>`                                                     Path; send only if **Auto-send path** is on (default off)
    `.map go <query|id>`                                                    Path and **always** send walk commands (tile long-press **Go there**)
    `.map stop`                                                             End a walk on the game's own map
    `.map center`                                                           Center on current room
    `.map undo`                                                             Undo last graph change
    `.map dirs`                                                             Movement lexicon / grid offsets
    `.map maps` / `.map load <name>` / `.map new <name>`                    List / open / create (new name must be unique)
    `.map game` / `.map game off` / `.map game update`                      Show the map the game provides (downloads it the first time) / back to yours / check for a newer one
    `.map game notes`                                                       List your notes and ways on that map
    `.map deletemap <name>`                                                 Delete a saved map file (UI: **Map → Maps** → long-press)
    `.map portal|linkmap <cmd> map <name> [from <id>]`                      Portal exit to another map file
    `.map levelink <cmd> new|to <levelId>|independent <name> [from <id>]`   Floor link (↑/↓ / existing / independent)
    `.map level rename [<id|name>] <newName>`                               Rename a floor
    `.map opacity [40-100]`                                                 Overlay opacity
    `.map export` / `.map save`                                             Save now (`/BlowTorch/maps/`)
    `.map export|save <path>`                                               Write JSON to that path
    `.map import <path|name>`                                               Import JSON (Edit mode; path or maps-dir name); copy into maps
    `.map zoom in|out|reset`                                                Zoom the open map UI
    `.map zoom <factor>`                                                    Zoom by scale factor (map UI must be open)
    `.map add [x y] [title] [here]`                                         Place a tile (optional title; `here` sets current)
    `.map here [id]`                                                        Mark current position
    `.map delete [id]`                                                      Remove a tile (and links to it)
    `.map neighbor <cmd> [from <id>]`                                       Create/link a neighbor by walk verb
    `.map move [id] <x> <y>`                                                Reposition a tile on the grid
    `.map shift <dir> [n]`                                                  Edit: move every room on this floor beyond Here n cells that way (default 1)
    `.map shift`                                                            Edit: alone, put the last new room that did not fit where you walked
    `.map title` / `.map note`                                              Edit current tile text. A note keeps its line breaks (Enter in the tile editor)
    `.map title for <id> <text>` / `.map note for <id> <text>`              Edit one tile. `<id>` is the mapper tile id or the game room id
    `.map link <cmd> [from <id>] to <tileId>`                               Manual link
    `.map unlink <cmd> [from <id>]`                                         Remove an exit
    `.map conflict` / `list` / `list all`                                   List open conflicts (or all, including resolved)
    `.map conflict resolve|ignore <id|n>`                                   Mark one conflict resolved
    `.map conflict resolve|ignore all`                                      Mark all open conflicts resolved
    `.map conflict purge`                                                   Remove resolved conflicts (open ones kept)
    `.map capture preview`                                                  Match Options title/exits/room id regex on the last 20 lines
    `.map capture apply`                                                    Read the last 20 lines again and apply them to the current tile
    `.map route <cmd>`                                                      Send `cmd`; when the room id changes, link the two rooms by it
    `.map room <id> [| <exits> [| <title> [| <move>]]]`                     A trigger's Send or Lua names the room you are in; the last field is how you arrived and is not sent

**Options → Mapper:** enable module, float/fullscreen default, opacity,
recording defaults, follow, **Auto-send path**, **Use GMCP room sync**,
**Configure room sync…** (room number / absolute coords default off / create exits),
auto reverse links, legacy toolbar CSV (UI uses **Nav/Floors/Edit/Map/View** chips),
**Capture title regex** / **Capture exits regex** (keys
`mapper_capture_title_regex` / `mapper_capture_exits_regex`; used by
`.map capture`).

**Map from game text (no GMCP):** set **Capture room ID regex**
(`mapper_capture_id_regex`, empty = off). A line matching it opens a room; group
1 (or a group named `id`) is the room's unique id. The title regex fills the
name from the lines after it, and the exits regex closes the room. In the exits
regex a group named `exits` is the exits list (commas, spaces or `and`), and an
optional group named `move` is the way the server says you came, which beats the
command you typed. Without named groups, group 1 is the exits. The room is then
mapped as a GMCP room would be, under the same Room Sync policy. If no exits
line comes, the next id or your next command closes it. Example for a world
that prints `@roomid oefjo#3eijfk` and `@dir north, south,east,west`:

    Capture room ID regex:  ^@roomid (.*)$
    Capture exits regex:    ^@dir (?<move>[^,]*), (?<exits>.*)$

The mapper reads the text before triggers run, so gagging those lines hides
them without stopping the map.

`.map capture preview` shows what the three regexes match in the last 20 lines.
The room id and exits come from the newest match there, so a room you just
walked out of no longer shows up instead of the one you are in. With a room id
in view, the title is looked for only in the lines after the newest id line, so the name
of the room before is not paired with this room's exits. `.map capture apply`
reads the lines again when you run it and leaves a locked title alone. The line
*Last room from the game text* is read back from the map after the room arrives:
its id, the title the room now has, its exits, and the way the server says you
came (the exits regex's `move` group). If no room with that id is on the
map, it says so, for example because the Room Sync policy is Follow, which only moves to
rooms already drawn. It is empty after you open another map or change a capture
regex.
When the room id line is not among them, it says why: an id followed by *seen
in the game text, but not in these lines* means the mapper caught it and the
line is gagged or scrolled away. *The last exits line came with no room id
open* is followed by the lines just before that exits line, exactly as the
mapper got them, so a prompt stuck in front of `@roomid` shows up there. To try
the regexes without walking, type:

    .simulate @roomid a1\n@dir north, south,east
    .simulate @roomid b2\n@dir south, north

Leave **Record** off while mapping from text; the id lines draw the map without
it. If you turn it on anyway, the mapper says so in the game
window (when mapper messages go to the window, `.map echo`) and tells you how
to turn it off. On your first map, *How do you want
to map?* offers *Room ids in the game text*, which switches to Edit and leaves
Record off. Record draws a room for every move you type, so a move that fails (a wall,
a guard) leaves a room that is not there. To link rooms only by where you
actually walked, turn off **Create missing exit neighbors** (Options → Mapper →
Configure room sync…); otherwise each listed exit gets a neighbour: a new
empty room, or whatever room already sits in that direction. A
special exit such as `drawbridge` is linked when the `move` group names it.
`up` and `down` (from the `move` group or typed) put a new room on the floor
above or below, in the same cell when it is free; a room you already know
is found by its id wherever it is.

When the server names no move (an empty `move` group), a typed `drawbridge`
is not taken as a move, because the mapper cannot tell it from `say hi`. Send it
as `.map route drawbridge` instead: the command goes to the game as typed, and
if a new room id arrives within 4 seconds, the two rooms are linked by
`drawbridge`. Nothing is drawn if no new room arrives (the bridge is up). Give it
its own line: on a line such as `n;.map route drawbridge` or
`.map route drawbridge;look` it is sent but not linked, and so is a route typed
while the room for your last move (or last route) has not arrived yet or that
move failed; it says so. After a speedwalk such as `n;n`, wait until you stand
in the last room. The mapper only remembers directions, so a route sent right
after another special command (`enter`) can take the room `enter` leads to:
wait for that room first. Any other command sent before the room arrives cancels it,
including one a trigger, timer or script sends. The server's `move` still
wins when it names one. Aliases do not run on the routed command, so an alias
`drawbridge` → `.map route drawbridge` is safe; a button works the same way.

**Naming the room from a trigger.** When the game text has no id line a regex
can read, but something else tells rooms apart (a description you colour with
a trigger, a line a script recognises), let the trigger name the room. Put
`.map room $1` in the trigger's **Send** action, or call
`SendToServer(".map room " .. id)` from Lua. The room is found again by that
id when you come back, and it is linked from where you were. No Capture Room ID
Regex is needed. Exits, a title, and the way you arrived can follow after `|`:
`.map room temple | north,east | Temple | enter`. The optional fourth field is
the way you arrived, and it is not sent to the game. Omit it and the mapper
still uses the last move you typed. `.map route` is still how you send a
special exit. `north` is stored as `n`, and `enter` as `in`, the same as a
capture group named `move`. A field may contain spaces; `|` separates fields.
The trigger has to fire in every room: walk `n`, `n` through a room it misses
and the next room is drawn one step from where you started. Use either this
or a Capture room ID regex, not both: each takes the move you typed, so the
second room has none left. If the mapper is off, or `$1` is empty, it says so
once, not on every room.

**GMCP Room:** with **Use GMCP** and **Use GMCP room sync** on (and **Room** in Manage
modules…), `Room.Info` builds the map as you walk:
- **num/id/vnum** → stable tile identity (IRE games and others)
- **coords** / **coord** `{x,y,z}` → place on the grid only if **GMCP: Use
  absolute coordinates?** is on (off by default). `z` still picks a floor
  when grow is on
- **exits** `{n:123,…}` → create/link neighbors (destination stubs by vnum)

Does not delete verified or hand-edited exits absent from GMCP; it may remove
**guessed** exits that contradict the current Room exits list. Does **not** parse
ASCII maps from game text. Without GMCP, use a Capture room ID regex if the
text has room ids (*Map from game text* above); otherwise **Rec** while walking
and **Edit** for **Draw** / **Links**.

### Typical workflows (mini-tutorial)

1. **Record while exploring:** `.map new mymap` → open map → **Edit** mode → **Nav → Record** → walk → Record off → **Map → Save**.
2. **Draw by hand:** **Edit** mode → **Edit → Draw** → tap empty cells → **Link mode** → **Set Here** on your room.
3. **Floors:** **Edit** mode → long-press a tile → **Add level…** → Floor ↑/↓
   (new or existing) / Independent floor / Another map….
4. **Jump maps:** after linking, tap **○** on the tile (or walk the portal command with Follow on).
5. **Fix layout:** long-press-drag a tile. Use **Edit → Spacing** (spread) to see arrow labels.
6. **Map from game text:** set the three Capture regexes (see *Which way of
   mapping fits your world*), leave Record off, turn off **Options → Mapper →
   GMCP: create exit neighbors** (the same switch as *Create missing exit
   neighbors* in Configure room sync…; it applies to text mapping too), then walk. Try the regexes first without walking:

        .simulate @roomid a1\n@roomname Hall\n@dir , north
        .simulate @roomid b2\n@roomname Yard\n@dir north, south

   The map now shows Hall with Yard north of it, linked by `n`.
7. **Check what the mapper saw:** `.map capture preview`. The *Last room from
   the game text* line is what the map got, for example
   `b2, title "Yard", exits [south], came by north`. *no room with id b2 on the
   map* means it was not drawn (often: Room Sync policy is Follow).
8. **A special exit the game does not name:** `.map route drawbridge` instead of
   `drawbridge`, alone on its line. When the next room arrives, the two rooms
   are linked by `drawbridge`. An alias `db` → `.map route drawbridge` or a
   button does the same with one tap.
9. **Rooms that do not fit the grid:** the world goes east, south, west, north
   and you are somewhere new, but the cell is taken, so the room lands beside it.
   With **Create missing exit neighbors** off, the way you walked is drawn as a
   solid amber link, with a corner when there is a free cell for one. With it
   on, that exit was usually already linked, dashed, to the room in the way.
   When the game names the move (the `move` group) or you used `.map route`,
   the walk replaces that dashed link with a solid one to the new room. A move
   you only typed does not, because a failed move followed by a flee would
   otherwise re-aim a correct link. A dashed line has not been walked yet. Stand in the room next to the gap, switch to **Edit** and
   type `.map shift east` (or `west`, `north`, `south`, `southeast`, …): every
   room on this floor beyond you moves one cell that way and a free column
   (or row, for north and south) opens next to you. Other floors stay put. `.map shift south 2` moves two cells. Then long-press-drag
   the room into the gap. `.map undo` puts everything back.
   When the map draws a room away from where you walked, it says so in the
   game window: *you went east from «West wall», but the map already has
   «Main level of southwest tower» east of it…*. Then `.map shift` on its own
   (Edit) does both steps for you: it moves the rooms east of «West wall» one
   cell east and puts the new room in the gap. It works until the map draws
   another new room; after that, use `.map shift east` and drag.

### `.run` / `.rev` defaults

Direction letters (editable in Speedwalk Directions): `n e s w u d`,
`h`=nw, `j`=ne, `k`=sw, `l`=se. Each letter has **Command** (`.run`) and
**Reverse** (`.rev`). Prefix with a count. Examples:
`.run 3desw2n`, `.run 3ds,open door,3w`, `.rev 3n2e` (sends `w;w;s;s;s`).

Reverse blank uses compass pairs (n↔s, in↔out, enter↔leave). Custom
letters (`c` → cave) have no pair — fill Reverse or `.rev` errors on that
letter. Comma commands stay as written: `.rev 2n,open door,n` sends
`s;open door;s;s`, not `close door`.
Mapper recording still treats `se`/`sw`/… as compass diagonals even when those
letters are Speedwalk *keys*.

</details>

<details>
<summary>The world and its protocols</summary>

## OSC 8 hyperlinks

Some worlds mark words as links even when the words are not a URL — `click here`
can open `https://example.com/real`. That is OSC 8 (`ESC ]8;params;URI`).
`http`/`https`/`mailto`/`ftp` open in the browser. Mudlet-style `send:` taps
type that command to the game; `prompt:` fills the input bar. `javascript:`,
`data:`, `vbscript:`, `file:`, and `preset:` are ignored.

**Options → Window → Links → Use OSC 8** (on by default). This is
independent of **Enable hyperlinks** (that one is regex linkify of `http` /
`www.` / bare domains). Both sit under Links. OSC 8 is words the game marks, not a typical
web hyperlink.

```
.osc8
.osc8 on | off
.probe osc8
```

## MXP (clickable SEND)

Some worlds mark exits and items with [MXP](https://www.zuggsoft.com/zmud/mxp.htm)
so a tap sends a command. Handshake is telnet option 91. **Options → Protocols →
Use MXP** (on by default). Reconnect after changing.

```
.mxp
.mxp on | off
.probe mxp
```

Tap a SEND word and the game receives that command, the same as typing it. A
SEND with several `|` commands opens a small menu (hint labels after the first
`|` are the row names). SEND with `PROMPT` fills the input bar instead of
sending. After you move, the world often sends `<EXPIRE>` so old exit links
stop working; they stay visible in scrollback. Bare `<EXPIRE>` clears
SEND/A links that had an expire group; links with no group stay tappable.

This is not OSC 8 (web links). MXP SEND is a command to the MUD.

**What works**

- Handshake (telnet option 91), colours, bold/italic/underline/strike.
- `FONT` / `COLOR` **colour** (named, hex, RGB). Face and size are ignored —
  changing the typeface mid-line would break ASCII maps.
- `SEND` (tap sends a command), menus (`|` commands), `PROMPT` (fills the
  input bar), `EXPIRE` (old exits stop working; they stay visible in
  scrollback). Bare `<EXPIRE>` clears SEND/A that had an expire group.
- Custom `ELEMENT` / `ATTLIST`, `ENTITY` / `VAR` (session variables).
- `SOUND` / `MUSIC` — same player as Client.Media, on the **media** volume.
  A file already in `/BlowTorch/sounds` (or previously cached) plays at
  once. `U=` with `http`/`https` downloads like Client.Media and then plays.
  `<SOUND Off>` / `<MUSIC Off>` (or `Stop`, or `L=0`) stop that kind.
  `MUSIC` `C=1` does not restart the same track if it is already playing.
- `<DEST>` / `<FRAME redirect>` with a name matching an extra-text window
  already open (ignore-case); otherwise the main window. Does not create
  windows.
- Line breaks: `BR`, `NOBR`, `P`, `SBR`, `HR`, `H1`–`H6`.
- `VERSION` / `SUPPORT` — the client answers honestly (`+sound` `+music`,
  `-image`, no `+gauge`).

**What does not (and will not, unless this list changes)**

- `SCRIPT`, `RELOCATE` (and `USER` / `PASSWORD`), `FILTER` — ignored, on
  purpose. The server does not run code on the phone or move the connection.
- `telnet://` in `<A>` does not open a new connection (only `http` /
  `https` / `mailto` leave the app).
- `IMAGE` — the tag is consumed so it does not print; pictures are not drawn.
- `GAUGE` / `STAT` — name and value become session variables. That does
  **not** mint an overlay widget; make one with `.widget` (or bind those
  variables with `.widget source <id> var …`).
- `FLAG RoomName` and friends — stored as `mxp.RoomName` session variables.
  The mapper does not read them. Automapper CSI (`ESC [10z]`–`[12z]`) is a
  no-op.
- `FONT FACE` / `SIZE` — ignored (colour still applies).
- MSP (`!!SOUND` / `!!MUSIC`) — not MXP; not implemented.
- `file:`, `javascript:` and other non-`http(s)` `U=` URLs — not fetched.
  A SOUND with no local file and no usable URL is silent (logcat
  `GmcpMedia`).

A Tappable Word trigger on the same glyph wins over MXP SEND; a web link
still wins over both.

Without a live SEND: `.probe mxp`.

## GMCP (short)

Enable under **Options → Protocols**. Starts **off** for new worlds;
existing profiles that never saved the key keep it on. Prefer **Manage modules…**
over editing the raw Supports String.

**If you need to know exactly what a world sends**, turn on **Log GMCP** and
read `/BlowTorch/logs/gmcp.log`. That file is the real traffic. Text copied out
of the game window can pick up escaping on the way to the clipboard, so it is
not evidence of what was on the wire — a lesson learned the expensive way.

Helpers:

```
.gmcp                 — status (same as .gmcp status)
.gmcp help            — this list
.gmcp ask|handshake   — Hello / enabled / native / seen (honest)
.gmcp modules         — enabled vs seen this session
.gmcp enable|disable  — toggle modules (+ live Add/Remove)
.gmcp renegotiate     — re-send Hello + Supports.Set
.gmcp status          — flags
.gmcp sniff [on|off]  — log handshake/packets to logs/gmcp.log
.gmcp sniff tail [N]  — last N lines from gmcp.log in-game (0–100, default 40)
.gmcp feed [on|off]   — live IN/OUT GMCP in the mud window
.gmcp version         — client hello / syntax notes
.gmcp supports […]   — show or set supports modules
.gmcp dump [path]     — dump cached GMCP table
.gmcp send <payload>  — queue a GMCP packet
```

## Frames a server opens (`mudstd.frame`)

Some servers can ask the client to open a window of their own — a stats panel, a
map image — through the `mudstd.frame` GMCP package. It is **off by default**:
Options → Protocols → GMCP → Manage modules….

**Pictures are drawn.** When a server sends an image frame you get the picture
itself, and where it goes is your choice: Options → Protocols → GMCP → **Pictures the server
sends**.

* **In a floating separate window** (the default) — a small window over the game text.
  Drag it by the ☰ handle, resize it from the ◢ corner, close it with the ×.
  **Long-press its title** for a short menu: switch it to a drawer, change its
  opacity, or close it. Where you leave a frame is where the next one opens.
* **In the game text** — the picture is printed into the scrollback where it
  arrived, next to the room description it belongs to, and scrolls away with it.
  Set how tall it is with **Picture height in the text (lines)**.

A picture that is still being fetched says *Loading…*, and one that could not be
fetched says why. A blank box is the one thing it will not do.

Text content (`frame.terminal`) still arrives in the game window labelled
`[frame <id>]`. There is no webview, so a webview frame is reported rather than
shown.

The conversation is complete in both directions. When a server opens a frame,
BlowTorch answers `frame.opened`, and `frame.resized` once the window has
measured itself; when a server asks for something it cannot have, BlowTorch
answers `frame.closed` with `reason: system` rather than going quiet. And when
**you** close a frame — the × or `.frame close` — the server is told, with
`reason: user`.

```
.frame                — what the server has open here
.frame list           — the same
.frame close <id>     — close it and tell the server you did
.frame close all      — close every one
.frame reopen <id>    — put back one you closed (`.frame open` is the same)
.frame reopen         — what can come back
```

Frame ids are chosen by the server and are case-sensitive; `.frame list` shows
them exactly. This is **not** `.window`, which is BlowTorch's own extra text
windows — those are yours, frames are the server's.

## MCP (short)

Mud Client Protocol ([MCP 2.1](https://www.moo.mud.org/mcp/)) — in-band `#$#…`
(not GMCP). Off by default. **Options → Protocols → Use MCP**. Prefer **Manage packages…** under **Options → Protocols → MCP**.
**Omit MCP lines from output** (on by default) still hides `#$#` when Use MCP
is off; turning Omit off is what shows the raw lines in the scrollback.
**Log MCP** writes `--- HH:mm:ss MCP IN … ---` into the day's session log
(when Log session to file is on), including while Use MCP is off.

Native packages (when enabled): hellmoo-status vitals, simpleedit editor,
displayurl (browser), ping auto-reply, mcp-cord, vmoo-client info.

```
.mcp                  — status (same as .mcp status)
.mcp help             — this list
.mcp ask|status       — handshake / flags
.mcp packages         — enabled vs seen
.mcp enable|disable   — toggle packages
.mcp renegotiate      — re-send mcp-negotiate-can
.mcp sniff|feed|dump|vitals|send|ping|client
.mcp cord open|close|send|list
```

Lua: `Send_MCP_Packet(s)`, `Get_MCP_Status()`, literal triggers `@message-name`
(same idea as GMCP `%module`).

Optional protocols. **Use GMCP / Use MCP / Use MXP** under Options → **Protocols**. **MTTS, MCCP** (and MSDP / MSSP) under **Protocols → Telnet**. **MTTS, MCCP and MXP are
on by default; MSDP and MSSP are off.** Reconnect after changing any of them.

```
.protocols        — what this world offered vs what is on
.protocols enable — turn on offered-but-off switches
.mssp   — dump MSSP cache (enable Use MSSP first, reconnect)
.msdp   — dump MSDP cache (enable Use MSDP first, reconnect)
.mxp    — MXP on/off/status (on by default; reconnect after changing)
```

**Use MTTS** — TTYPE always follows the MUD Terminal Type Standard
(`BlowTorch` → `ANSI-256COLOR` → `MTTS 269` when on; `ANSI` → `MTTS 1` when
off). 269 is ANSI + UTF-8 + 256 colours + truecolor. Reconnect after changing so the MUD sees the new advertisement.

**Use MCCP** — MUD Client Compression Protocol v2 (telnet option 86), on by
default; it saves bandwidth and you should not be able to tell it is there. If
decompression ever fails, the client says so, turns compression off for that
connection and reconnects once without it, rather than dumping the compressed
stream on screen. Turn the option off for a server whose compression
misbehaves.

**Use MXP** — MUD eXtension Protocol (telnet option 91), on by default.
Worlds can mark exits and items so a tap sends a command, and can play
`SOUND` / `MUSIC` (files in `/BlowTorch/sounds`, or `http(s)` `U=` like
Client.Media). Images, `SCRIPT` and `RELOCATE` are not done. MXP `GAUGE` /
`STAT` still only write session variables — they do not mint a `.widget`.
`.mxp on|off`. `.probe mxp` dumps a tappable sample. Reconnect after changing.

</details>

<details>
<summary>Other</summary>

## Related docs

- [`plugin-authoring.md`](plugin-authoring.md) — write Lua plugins (API, limits, packaging)
- [`options-guide.md`](options-guide.md) — Options / storage layout  
- [`FDROID_README.md`](FDROID_README.md) — permissions for F-Droid

</details>
