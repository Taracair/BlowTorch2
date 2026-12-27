# BlowTorch 2 — Plugin authoring guide

**Audience:** developers who want to write Lua plugins for BlowTorch 2.  
**As of:** 26 December 2026 (v2.5.3 / settings `xmlversion="2"`).

This is the developer-facing reference for what plugins can do, what they
cannot, hard limits, security, packaging, and the Lua API. Player-facing
commands live in [`user-manual.md`](user-manual.md). Architecture and process
model live in [`architecture.md`](architecture.md) and
[`ORCHESTRATION.md`](ORCHESTRATION.md).

---

## 1. What a plugin is

A BlowTorch plugin is:

1. An XML descriptor (`<blowtorch xmlversion="2">` → `<plugins>` → `<plugin>`),
   and optionally
2. Sibling Lua modules / assets next to that XML.

Each plugin gets its **own Lua 5.1 VM** (LuaJIT) in the **service** process
(`:stellar`). If the plugin declares a `<window script="…">`, that window gets
a **second** Lua VM in the **UI** process, with a different API (drawing,
menus, `PluginXCallS`).

Plugins can own triggers, aliases, timers, scripts, options UI, and windows.
They can talk to the MUD (send text, GMCP, MCP), other plugins, and their own
UI windows.

Built-in plugins shipped with the Free build:

| Name | Role |
|------|------|
| `button_window` | On-screen button pad (cannot be deleted or disabled) |
| `starter_tutorial` | Interactive `.tutorial` guide and optional in-play command tips (cannot be deleted) |
| `connection_settings` | Host settings root (not a player plugin) |

Their Lua lives under `BT_Free/assets/share/lua/5.1/` and is synced into app
data at startup. Their XML is embedded in
`BT_Free/config/default_settings_*.xml`.

---

## 2. Trust model and limits

### 2.1 Security — not a sandbox

**Plugins are trusted code with the app’s privileges.** There is no Lua
sandbox, no capability allowlist, and no SecurityManager.

From [`FDROID_README.md`](FDROID_README.md):

> A Lua plugin runs with the app’s privileges … full Lua libs plus Android
> helpers. Only load plugins you trust. The plugin folder is not a sandbox.

| Capability | Allowed? |
|------------|----------|
| Full Lua stdlib (`io`, `os`, `package`, `debug`, …) | Yes (`openLibs()`) |
| Arbitrary Java via LuaJava (`luajava.bindClass`, …) | Yes — no allowlist |
| Android `Context` global | Yes (`context`) |
| Filesystem (Lua `io` / Java `File`) | Yes (Android storage perms apply) |
| Network sockets / HTTP | Yes (app has `INTERNET`) |
| Talk to the MUD | Yes (`SendToServer`, GMCP, MCP) |
| Other apps’ private data | No (Android UID isolation), unless the user grants broader storage |
| Escape a Lua CPU/time quota | N/A — **there is no timeout** |

Treat every installed plugin as full app code in `:stellar`.

### 2.2 Hard limits (enforced)

| Limit | Value |
|-------|-------|
| Extra text windows (`CreateTextWindow`) | **8** slots; names `[a-z0-9_]+`, length 1–24 |
| Reserved window names | `main`, `mainDisplay`, `button_window` |
| Alias expansion recursion | **20** passes |
| Undeletable plugins | `button_window`, `starter_tutorial`, `connection_settings` |
| Disable `button_window` | Forbidden |

### 2.3 Soft / practical constraints

- **No count cap** on plugins, triggers, aliases, timers, or script size.
- **No zip packaging** for plugins (zip is only for settings backups). Install
  UI accepts **`.xml` only**, under BlowTorch storage.
- External plugins need **mounted shared storage**; otherwise links fail as
  “storage not mounted”.
- Session variables (`SetVariable` / `GetVariable`) are **session-only** — not
  persisted across reconnects. A Set Variable action with Keep after restart
  is the exception: that one name is written beside the profile and restored
  on the next load.
- `NewWindow(...)` is legacy; size arguments are largely ignored. Prefer XML
  `<window>` layouts or `CreateTextWindow` for extra panes.
- Only **window** (UI) Lua can add global menu items (`PopulateMenu`).
- Lua can `NewAlias`, `NewTimer`, `EnableAlias`, and fully create/delete triggers.
- **No plugin `Send_MSDP`** — MSDP is Options / `.msdp` only.
- ForgeMap (`forgemap`) is skipped at load in this build.

### 2.4 Process and threading (read this)

| | UI process | Service (`:stellar`) |
|--|------------|----------------------|
| Owns | Windows, overlays, **window Lua** | Connection, **plugin Lua** |

Binder is **asymmetric**:

- **UI → service is synchronous.** `PluginXCallS` runs plugin Lua on the
  **calling UI thread**. Slow Lua freezes the UI.
- **Service → UI is one-way and cannot return anything.** `WindowXCallS` /
  `WindowXCallB` go over `IWindowCallback`, which is a `oneway` AIDL interface,
  so they hand the data over and return immediately. There is no result to read
  and no way to add one — a callback method with a return value or an
  `out`/`inout` parameter will not compile. If your window has to answer a
  question, have it call **back** into the plugin with `PluginXCallS`, which is
  the direction that may block.
- That `oneway` is a barrier, not a style choice: Android freezes a backgrounded
  UI process after a couple of minutes, and a *synchronous* transaction into a
  frozen process kills it (`am_kill … Sync transaction while frozen`).
- `SaveSettings` posts on the **same** service handler queue as `WindowXCallB` —
  a heavy save can delay button / window IPC behind it.

Triggers run on the connection thread; plugin timers on a per-plugin timer
thread. Keep shared mutable state local to one thread.

---

## 3. How to build and install a plugin

### 3.1 Minimal hello-world

Create `/storage/emulated/0/BlowTorch/plugins/hello.xml`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<blowtorch xmlversion="2">
  <plugins>
    <plugin name="hello" id="90001">
      <author>You</author>
      <description>Minimal plugin example.</description>
      <options title="Hello" summary="Demo options">
        <boolean title="Greet on startup" key="greet"
                 summary="Print a note when the session starts">true</boolean>
      </options>
      <script name="bootstrap" execute="true"><![CDATA[
local greet = true

function OnOptionChanged(key, value)
  -- Option values from XML arrive as strings.
  if key == "greet" then
    greet = (value == "true" or value == true)
  end
end

function OnBackgroundStartup()
  if greet then
    Note("hello plugin loaded\n")
  end
end

function sayHi(arg)
  Note("hi from hello: " .. tostring(arg) .. "\n")
end

RegisterSpecialCommand("hello", "sayHi")
      ]]></script>
    </plugin>
  </plugins>
</blowtorch>
```

In a live session: **Plugins → Load** → pick the file → **Install**.  
Type `.hello` in the input bar.

The main settings file gains a link (not a copy of the plugin body):

```xml
<link file="plugins/hello.xml"/>
```

### 3.2 Directory layout

| Form | Supported? |
|------|------------|
| Single `.xml` with inline `<script>` CDATA | Yes — simplest |
| Directory: `.xml` + sibling `.lua` (+ assets) | Yes — load modules with `dofile` (see below) |
| `.zip` plugin package | **No** |
| Multiple `<plugin>` nodes in one XML | Yes (“plugin group”) |

Preferred on-device layout:

```text
/storage/emulated/0/BlowTorch/plugins/
  hello.xml
  hellomodule.lua          # optional
```

Install / browse fallbacks if classic storage is unavailable:

- `{getExternalFilesDir()}/plugins`
- `{getFilesDir()}/plugins`

Link resolution order for a stored relative path `plugins/foo.xml`:

1. `/sdcard/BlowTorch/plugins/foo.xml`
2. `{externalFilesDir}/plugins/foo.xml`
3. `{externalFilesDir}/BlowTorch/plugins/foo.xml`

### 3.3 Loading sibling Lua modules (`require` caveat)

At construction, `package.path` includes the plugin directory. **During
bootstrap the path is rewritten to the shared Lua tree only**
(`{dataDir}/lua/share/5.1/?.lua`). The append of the plugin directory is
commented out in the parser.

So **do not rely on `require("hellomodule")` for files next to your XML.**
Prefer:

```lua
local dir = GetPluginInstallDirectory()  -- parent of the plugin XML
dofile(dir .. "/hellomodule.lua")
```

Or extend `package.path` yourself after bootstrap. Built-in modules such as
`serialize`, `copytable`, `buttonserver` live in the shared path and
`require` fine.

`GetPluginInstallDirectory()` uses the external plugin’s XML path; it is not
meaningful for internal/bundled plugins (`fullPath` is null).

### 3.4 Bundled vs user-installed

| | Bundled | User-installed |
|--|---------|----------------|
| Source | Inside default/main settings XML | External XML + `<link file="…"/>` |
| Location | `INTERNAL` | `EXTERNAL` |
| Delete | Refused | Removes link + reloads |
| Disable | `starter_tutorial` yes; `button_window` no | Yes |

Disable keeps the plugin loaded but skips triggers/aliases/callbacks that
check `isEnabled()`.

### 3.5 Testing tips

1. Iterate external plugins **without** rebuilding the APK.
2. Lua errors show as **red text** in the game window; the connection stays up.
3. Check `/sdcard/BlowTorch/logs/blowtorch2.log` and logcat.
4. Gradle does **not** syntax-check Lua. For shipped modules:
   `luac5.1 -p BT_Free/assets/share/lua/5.1/*.lua`
5. Option and XML values are **strings** in Lua (`1 ~= "1"`).
6. Offline **Starter Tutorial** launcher row is useful for client-only tests.
7. Failed links appear as missing rows — restore the file or delete the link.

---

## 4. Plugin XML reference

Root must be modern format (`xmlversion="2"`). Legacy root `<root>` is probed
for migration; new plugins must use `<blowtorch>`.

```xml
<blowtorch xmlversion="2">
  <plugins>
    <plugin name="…" id="…" enabled="true">
      <author>…</author>
      <description>…</description>
      <version>1.0</version>   <!-- human metadata; not read by PluginParser -->
      <windows>…</windows>
      <aliases>…</aliases>
      <triggers>…</triggers>
      <timers>…</timers>
      <options title="…" summary="…">…</options>
      <script name="bootstrap" execute="true"><![CDATA[ … ]]></script>
    </plugin>
  </plugins>
</blowtorch>
```

### 4.1 `<plugin>` attributes

| Attribute | Required | Meaning |
|-----------|----------|---------|
| `name` | yes | Identity used everywhere (commands, CallPlugin, UI) |
| `id` | yes | Integer (`Integer.parseInt` — missing/non-numeric fails parse) |
| `enabled` | no | `"false"` loads but disables; default enabled |

INTERNAL vs EXTERNAL is **not** an XML attribute; it depends on how the file
was loaded (embedded vs link).

### 4.2 `<script>`

There is **no** wrapping `<scripts>` node. Each `<script>` is a direct child
of `<plugin>`.

| Attribute | Meaning |
|-----------|---------|
| `name` | Script id; window `script="…"` and `ExecuteScript` use this |
| `execute` | `"true"` → run at load. Name `"bootstrap"` also forces execute |

### 4.3 Triggers, aliases, timers

**Alias** attrs: `pre`, `post`, `enabled`, optional `localEcho` (`on` /
`off`; omit = follow the connection Local echo setting). An `<alias>` may
nest `<setVariable>` the same way a trigger does (`name`, `value`, optional
`mode` / `persist`). That runs when the player types a matching line, in
addition to `post`. Live values of kept names are **not** in this XML.

**Trigger** attrs:

| Attr | Meaning |
|------|---------|
| `title` | Name (not `name`) |
| `pattern` | Match text or regex |
| `regexp` / `interpretLiteral` | Regex mode (`regexp="true"` preferred on save) |
| `fireOnce` (`true` / `"send"`), `hidden`, `enabled` | Behaviour flags |
| `sequence` | Order (default 10) |
| `group` | Group name |
| `keepEvaluating` | Continue after match. Default true (omit the attribute). Write `keepEvaluating="false"` to stop later triggers on that line. |

Nested responders: `<ack>`, `<toast>`, `<notification>`, `<script function="…">`,
`<replace>`, `<color>`, `<gag>`, `<setVariable>`. Common attr: `fireWhen`
(window open / closed / both / never). `<setVariable>` also takes `name`,
`value`, optional `mode` (`set` / `add` / `subtract` / `append` / `unset`;
omit when set) and `persist="true"` (Keep after restart; omit when false). Live
values of kept names are **not** in this XML.

Conditions:

```xml
<conditions op="and|or">
  <condition type="triggerEnabled|triggerDisabled|aliasEnabled|aliasDisabled|aliasEquals|variableEquals|variableExists|variableBelow|variableAbove"
             name="..." plugin="optional" value="for aliasEquals/variableEquals/variableBelow/variableAbove"/>
</conditions>
```

**Timer** attrs: `name`, `seconds`, `repeat`, `playing`, `ordinal`, `group`.
Timers can nest the same responder/condition machinery as triggers.

**GMCP / MCP triggers:** literal patterns starting with `%Module.Name` (GMCP)
or `@message-name` (MCP) route into the plugin’s GMCP/MCP callback path and
typically call a Lua function via a `<script>` responder.

### 4.4 Windows

```xml
<windows>
  <window name="my_win" id="91001" script="ui_script">
    <layoutGroup target="normal">
      <layout orientation="landscape" width="fill_parent" height="200"
              above="40"/>
      <layout orientation="portrait" width="fill_parent" height="200"
              above="40"/>
    </layoutGroup>
    <options>
      <option key="font_size">14</option>
      <option key="line_extra">2</option>
    </options>
  </window>
</windows>
```

| Attr | Meaning |
|------|---------|
| `name` | Window id |
| `id` | Unique integer |
| `script` | Named `<script>` loaded into **window** Lua |

Layout attrs include `width` / `height` (`N`, `fill_parent`, `wrap_content`),
`above` / `below` / `leftOf` / `rightOf`, `alignParent*`, margins.
`layoutGroup target` is a size bucket: `normal`, `large`, `xlarge`.

Useful window option keys: `font_size`, `line_extra`, `font_path`,
`buffer_size`, `word_wrap`, `pick_loupe_size`, `pick_loupe_zoom`,
`copy_loupe_size`, `copy_loupe_zoom`,
`hyperlinks_enabled`, `hyperlink_color`,
`hyperlink_mode`, `hyperlink_bare_domains`, `hyperlink_extra_tlds`,
`color_option`.

### 4.5 Options UI

Container attrs: `title`, `summary`. Children:

| Tag | Notes |
|-----|-------|
| `<boolean key="…" title="…" summary="…">true</boolean>` | |
| `<string>` / `<integer>` / `<encoding>` | Text body is the value |
| `<color>` | `#AARRGGBB` (alpha, red, green, blue) |
| `<callback>` | Body = Lua function name invoked when tapped |
| `<list>` | Children `<value>` (selected index), `<item>` (labels) |
| `<file>` | Children `<value>`, `<path>`, `<extension>` |

Options appear under **Options → \<title\>**. Changes call Lua
**`OnOptionChanged(key, value)`** — older Doxygen text says
`OnOptionsChanged`; that name is **wrong**. Values arrive as **strings**.

**A saved profile keeps the option shape it was created with.** The `<options>`
block in your XML seeds a profile once; after that the player's settings file is
the record. Editing the XML — adding an option, or changing a `<string>` into a
`<list>` — therefore only ever reaches **new** profiles. Everyone already using
your plugin keeps the old one.

To change an option's *type* in place, drop the old key and add the new one from
Lua, through the `SettingsGroup` that `GetPluginSettings()` returns:

```lua
local settings = GetPluginSettings()
if not settings:isListOption("my_key") then          -- still the old StringOption
  -- Carry the value across, or the player is snapped back to the default.
  local previous = settings:getOptionValue("my_key")
  settings:removeOptionByKey("my_key")               -- no-op if it was never there
  local ListOption = luajava.bindClass(
    "com.resurrection.blowtorch2.lib.service.plugin.settings.ListOption")
  local opt = luajava.new(ListOption)
  opt:setKey("my_key"); opt:setTitle("My key")
  opt:addItem("First"); opt:addItem("Second")
  opt:setValue(indexFor(previous) or 0)
  settings:addOption(opt)
end
```

Two rules on that pair, both learned the hard way:

- **`isListOption(key)` exists because Lua has no `instanceof`.** LuaJava
  exposes `bindClass` / `new` / `newInstance` / `array` / `loadLib` /
  `createProxy` and nothing else, so without it a plugin cannot tell an
  already-migrated option from the one it replaced — and would drop and rebuild
  it, losing the player's choice, on every single connect.
- **`removeOptionByKey(key)` is only safe outside a walk of `getOptions()`.**
  Run the migration from a ready/startup hook, never from inside
  `OnOptionChanged` — mutating the option tree while the host is dumping it is a
  crash on connect. (`Plugin.dumpOption` snapshots the list for exactly this
  reason.) `button_window` does this in its `buttonLayerReady` path; copy that
  shape.

### 4.6 Custom XML (`OnPrepareXML` / `OnXmlExport`)

For data the stock parser does not know (e.g. `button_window`’s
`<buttonsets>`), define `OnPrepareXML(rootElement)` to attach SAX listeners,
then rewrite custom nodes in `OnXmlExport(XmlSerializer)` on save.

---

## 5. Lifecycle and host callbacks

```text
Parse XML → new Plugin + initLua (register API)
         → run bootstrap / execute="true" scripts
         → optional OnPrepareXML + second parse pass
loadPlugins → init timers, build triggers/aliases
            → push all options via OnOptionChanged
Connection ready → OnBackgroundStartup()   (before TCP connect)
About to open the socket → OnConnected()   (bytes flushed after TCP and TLS,
                                            before the first read)
Each finished server chunk → OnIncoming(data)   (before display and triggers)
Each aliased send batch     → OnOutgoing(data)   (before unaccent and the socket)
Each GMCP message           → OnGmcp(module, body) (before mapper, triggers, gauges)
UI attaches windows → OnCreate / OnDraw / …
Option change → OnOptionChanged(key, value)
Save → OnXmlExport(out)
Shutdown → window OnDestroy; plugin Lua state dropped
```

### 5.1 Service (plugin) callbacks

| Callback | When |
|----------|------|
| Bootstrap / `execute="true"` | During load |
| `OnPrepareXML(root)` | After bootstrap, if defined |
| `OnOptionChanged(key, value)` | Load dump + each Options change |
| `OnBackgroundStartup()` | All plugins loaded, before connect |
| `OnConnected()` | About to open the socket. Returned bytes are flushed after TCP and TLS, before the first read. See §5.3 |
| `OnIncoming(data)` | Finished server lines, before display and triggers. See §5.4 |
| `OnOutgoing(data)` | Aliased send batch, before unaccent and the socket. See §5.5 |
| `OnGmcp(module, body)` | One GMCP message, before the mapper, triggers, and gauges. See §5.6 |
| `OnXmlExport(serializer)` | Settings save |
| Trigger `<script function="fn">` | Match → global `fn` |
| `RegisterSpecialCommand(cmd, fn)` | Player types `.cmd …` |

Java also calls a **global** `OnCommandTip(commandName)` on `starter_tutorial`
after any other `.command` runs. That is how in-play reminders work; a third-party
plugin does not get that callback unless it is named `starter_tutorial`.

### 5.2 Window callbacks

| Callback | When |
|----------|------|
| `OnCreate` | Window created |
| `OnMeasure` / `OnSizeChanged` | Layout |
| `OnMapperGeometry(payload)` | Map frame, before and after it is written. See below |
| `OnDraw(canvas)` | Each frame (when not scrolling) — `android.graphics.Canvas` |
| `PopulateMenu(menu)` | Overflow / action menu |
| `OnDestroy` | Teardown. Also runs before a window script is replaced. Scheduled callbacks are cancelled after it. `OnPreDrawListener` proxies created with `luajava.createProxy` are removed from this window, from the rest of that screen (the map included), and from a view the script called `getViewTreeObserver` on, including a dialog shown afterwards. If the view already has a size, `OnSizeChanged` runs so the new script can rebuild what `OnDestroy` freed |

Drawing belongs in **window** Lua only. Service-side `DrawWindow` is disabled.

### 5.2.1 `OnMapperGeometry` — the map frame, in the same pass

Runs in the window Lua state, on the UI thread, only when the map's frame is about to change (a drag, Float/Full, a reload that actually moves it). An unchanged `.map load` does not call it.

```lua
function OnMapperGeometry(payload)
  local phase, mode, x, y, w, h = payload:match(
    "^(%S+)\t(%S+)\t(%-?%d+)\t(%-?%d+)\t(%-?%d+)\t(%-?%d+)$")
  if phase == "will" and mode == "float" then
    return x .. "," .. y .. "," .. w .. "," .. h
  end
end
```

`payload` is one string: `will` or `did`, then `float` or `full`, then x, y, width, height, separated by tabs. `will` is before the write. Return `x,y,width,height` (commas or spaces) to replace a **float** frame. Width and height have to be greater than 0. Anything else, including no return, keeps the host frame. A fullscreen frame ignores the return. `did` runs after the write; its return is ignored.

Every window script that defines the function is called. If more than one returns numbers, the last one is the frame that is written. Keep the function fast. It runs on the UI thread, including once per drag step.

### 5.3 `OnConnected` — first bytes on the wire

```lua
function OnConnected()
  if connection_host ~= "example.org" then
    return
  end
  return "\027hello 1\n"
end
```

`\027` is byte 27, ESC. Lua's `\ddd` escape is decimal, so `\033` is byte 33.

Some servers pick a mode from the first application bytes they read, before they send a banner. Return those bytes here. The function runs on the connection thread when this client is about to open the socket, after settings have been replayed. The socket opens after it returns. The bytes are kept and flushed after TCP connect and, when TLS is on, after the handshake, before the writer starts and before the first read. The terminal size goes out on its own once the connection thread sees the socket is up, which can be after that read has started. A connect that never comes up still ran the function, and wrote nothing. Reconnect runs it again. The offline tutorial does not.

| Return | Effect |
|--------|--------|
| nothing, `nil`, or not a string | This plugin writes nothing |
| a string | Those exact bytes are part of the one write. Nothing is added, stripped, aliased, or IAC-doubled |
| `""` | This plugin writes nothing |

Main settings run first, then each **enabled** plugin in load order. The pieces are concatenated. A later plugin does not edit an earlier one. A disabled plugin is skipped. A Lua error skips that plugin, prints the red error line, and the connect continues. With no `OnConnected` defined anywhere, the function is not called and nothing extra is written.

Define it in the plugin body or in `OnBackgroundStartup`. The window VM does not have this callback.

`SendToServer` from inside the function is kept and sent as a normal line once the socket is up. Aliases run, and a newline is added. It does not wait for the terminal-size negotiation: that happens only if the server asks, after reading has started, and some servers never ask. Waiting for it would drop the line. The line is not part of the first write, and the client may already be reading by then. Bytes the server has to see before it speaks go in the return value. A plain text hello is the same shape: `return "VERSION 1\n"`. The newlines you want have to be in the string. A connect that never comes up drops the kept lines.

`connection_host` is the world host. A plugin enabled on only one world can return the bytes with no host check.

`OnIncoming` is the later path. It sees each finished server chunk and can rewrite it. This function sees no server text, because none has been read yet.

### 5.4 `OnIncoming` — rewrite server text in place

```lua
function OnIncoming(data)
  return data
end
```

The argument is the **bytes** of one finished arrival, in the world's
encoding. Telnet, MXP, and GMCP have already been taken out. MCP has already
rewritten the stream when that filter is on. A line split across two packets
arrives whole. Several lines in one arrival, newlines included, are one call.
The held tail is a later call: a prompt the client gave up waiting on, often
with no newline. The half-line shown because the connection died is not
passed to `OnIncoming`. It is shown as the server sent it.

The call sits before the window, triggers, the mapper's text capture, gauges,
the prompt bar, and the session log. Those see the chunk that is left after
every plugin has returned.

| Return | Effect |
|--------|--------|
| nothing, `nil`, or not a string | This plugin leaves the chunk alone |
| a string | Replaces the chunk, including colour codes you insert |
| `""` | Replaces the chunk with nothing. A later plugin still sees that empty string. The chunk is dropped when it is still empty after the last plugin. A dropped prompt clears the prompt bar |

Main settings run first, then each **enabled** plugin in load order. Each one
sees the previous plugin's text. A disabled plugin is skipped. A Lua error
leaves that plugin's input unchanged, prints the red error line, and the next
plugin still runs. With no `OnIncoming` defined anywhere, the chunk is not
passed to Lua.

Define it in the plugin body or in `OnBackgroundStartup`. It is picked up when
the world loads and again when triggers are rebuilt. The window VM does not
have this callback. `buttonwindow.lua` never sees it.

`Note()`, `AppendLineToWindow()`, and `SendToServer()` from inside the
function are separate messages. They run after this chunk, so they cannot
land in the middle of the line you are looking at. Return the line when the
change has to be part of that line. `Note("sp3")` after a trigger is a new
line later. The return value is the line the window parses now, which is why
a colour code or an OSC 8 link in the string shows up on that line.

The display parser drops `ESC` plus the next byte when that byte does not
open CSI (`[`), OSC (`]`), DCS, APC, or PM. Trigger matching does not: it
only strips `ESC[` colours and OSC. A private `ESC<…>` tag is therefore
missing its introducer on screen and still present in the text triggers see.
Rewrite it here if both should see the same line.

A list whose length changes, which a fixed tappable trigger cannot name in
advance, can be marked in the returned bytes. `.osc8` is on by default. The
window keeps `http`, `https`, `mailto`, and `ftp` (opened in the browser),
`send:` and `prompt:`, and the MXP schemes `mxp-send:`, `mxp-menu:`,
`mxp-prompt:`, and `mxp-expire:`. `javascript:`, `data:`, `vbscript:`,
`file:`, and `preset:` are ignored. The same form as `.probe osc8`:

```lua
function OnIncoming(data)
  return (data:gsub("spells: ([^\r\n]+)", function(list)
    local parts = {}
    for name in list:gmatch("[^,]+") do
      name = (name:gsub("^%s+", ""):gsub("%s+$", ""))
      if name ~= "" then
        parts[#parts + 1] = "\27]8;;send:help spell " .. name .. "\7"
            .. name .. "\27]8;;\7"
      end
    end
    return "spells: " .. table.concat(parts, ", ")
  end))
end
```

Tapping `heal` sends `help spell heal`. `gsub` also returns a count. Only
the first return is kept, and that first return is the string.

`SendToServer(".map room " .. id)` from this function tells the mapper about
a room the way a trigger's Send action does. The command runs after this
chunk. Leave the id line in the text as well and both that command and a
Capture room ID regex will see a room.

`Simulate()` on the same bytes feeds them back through `OnIncoming`. Return
the text instead of simulating it.

### 5.5 `OnOutgoing` — rewrite a send after aliases

```lua
function OnOutgoing(data)
  -- The player typed: kk goblin
  -- The alias ^kk (.+)$ → kill $1 has already run.
  if data == "kill goblin\r\n" then
    return "kill goblin\r\nlook\r\n"
  end
end
```

You type `kk goblin`. The alias turns that into `kill goblin`. The hook sees `kill goblin` plus the newline this client adds before the write, as one string: `kill goblin\r\n`. Several commands joined on one line are still one call, separated by `\r\n`, the same way `OnIncoming` receives several lines in one chunk.

The call sits after aliases, semicolon splitting, `#N`, and dot-commands, and before unaccent, MCP quoting, IAC doubling, the socket write, local echo, and the mapper. Those see the string that is left after every plugin has returned.

| Return | Effect |
|--------|--------|
| nothing, `nil`, or not a string | This plugin leaves the batch alone. Echo stays as the client built it |
| a string equal to the batch | The batch is unchanged, and echo stays as the client built it |
| a different string | Replaces the batch. The new string is what is written. When echo is on, the window shows that string |
| `""` | Drops the batch. Nothing is written, nothing is echoed, and the mapper does not hear it |

Returning `kill goblin` with no `\r\n` writes those exact characters. The hook does not add a newline, and it does not run the returned text through aliases, semicolon splitting, or dot-commands. A return of `.map room 1` is text on the wire. To drive the mapper, send that command the way a trigger does (`SendToServer(".map room " .. id)` from `OnIncoming`, or a trigger Send).

Main settings run first, then each **enabled** plugin in load order. Each one sees the previous plugin's text. A disabled plugin is skipped. A Lua error leaves that plugin's input unchanged, prints the red error line, and the next plugin still runs. With no `OnOutgoing` defined anywhere, the batch is not passed to Lua.

Define it in the plugin body or in `OnBackgroundStartup`. It is picked up when the world loads and again when triggers are rebuilt. The window VM does not have this callback.

`SendToServer` from inside the function is a second, later send. Aliases run on it, and `OnOutgoing` runs on it when that send is written. The return value is this send.

Pressing Enter on an empty line is not passed to the function. A line that only schedules a `.wait` and writes nothing is not passed either. The commands after that wait are a later batch, and the hook sees them when they are written. Typing `;;` sends `;` and the hook sees `;` plus the newline.

Commands already queued ahead of `.password` are their own batch. You type `name;.password`. The hook sees `name` plus the newline. When it leaves that batch alone, the window still shows `name` with the rest of the line (`name;look` stays one echo). When it returns a different string, the window shows that string and does not also show `name`. When it returns `""`, `name` is not written and not shown. Rewriting `look` in `name;.password;look` changes `look` only. `name` stays on screen. A note that is not itself a send, such as the `[alias=>text]` line from `.alias text`, stays either way. The stored password is not an argument of this function.

Unaccent, when the input-bar option is on, folds the hook's string. The hook itself sees the characters the player produced. Telnet ECHO off still hides the line. A send that was already hidden stays hidden when the hook rewrites it.

### 5.6 `OnGmcp` — rewrite one GMCP message

```lua
function OnGmcp(module, body)
  if module ~= "Room.Info" then
    return
  end
  return (body:gsub('"name":"Hall"', '"name":"Temple"', 1))
end
```

The server sends `Room.Info {"name":"Hall","num":1}`. The function sees the module and the JSON text. The string it returns is the body every later reader uses: the mapper, a GMCP trigger, a gauge, an extra-text pane, and the native handlers (`Room.*`, `Client.Media`, `Char.Login`, frames). The module name does not change.

| Return | Effect |
|--------|--------|
| nothing, `nil`, or not a string | This plugin leaves the body alone |
| a string equal to the body | The body is unchanged. JSON is not reformatted |
| a different string | Replaces the body. That text is parsed as the message |
| `""` | Drops the message. The mapper, triggers, gauges, extra text, and the main-window GMCP feed do not see it |

A message that is only a module name, such as `Core.Ping`, arrives with `body` equal to `""`. Return nothing to keep it. `return body` drops it, because `""` drops the message.

`gmcp.log` still records the line the server sent, including a message this function dropped. The main window, when Feed GMCP is on, shows the body that is left.

Main settings run first, then each **enabled** plugin in load order. Each one sees the previous plugin's body. A disabled plugin is skipped. A Lua error leaves that plugin's input unchanged, prints the red error line, and the next plugin still runs. With no `OnGmcp` defined anywhere, the message is not passed to Lua.

The returned text is not a client command. A return of `.map room 1` is JSON that will not parse, not a mapper command. `SendToServer` from inside the function is a second, later send. The window VM does not have this callback. MCP is not this function.

---

## 6. Lua API — service (plugin) VM

Registered in `Plugin.initLua`. Inline Doxygen in
`BTLib/.../service/plugin/Plugin*LuaFunctions.java` is the historical API
comment set; this section is the maintained summary.

### 6.1 Globals

| Global | Meaning |
|--------|---------|
| `triggers` | Java `HashMap` of **this plugin’s** triggers |
| `context` | Android `Context` (service process) |
| `connection_display` | Connection display name |
| `connection_host` | Hostname |

### 6.2 Host / environment

| Function | Description |
|----------|-------------|
| `Note(text)` | Client-only note to the main window |
| `SendToServer(str)` | Send as if typed (aliases / special commands apply), with exceptions: see below |
| `GetPluginID()` | Numeric `id` from XML |
| `GetPluginName()` | Plugin name |
| `GetPluginInstallDirectory()` | Parent dir of external plugin XML |
| `GetExternalStorageDirectory()` | External storage root |
| `GetDisplayDensity()` | Display density |
| `GetStatusBarHeight()` / `GetActionBarHeight()` | UI metrics |
| `UserPresent()` | Whether the foreground window is showing |

`SendToServer` differs from typing in three ways:

- `/code` goes to the server and is not run as Lua. Call the function instead.
- `.login` and `.password` inside a line go out as written, so
  `SendToServer("connect .login .password")` does not log in.
  `SendToServer("signin;.password")` does work.
- Inside a trigger, the part of the line the trigger caught cannot start a dot
  command, a `#N` or a wait. This compares text: if your function changed the
  caught text first, a `;.disconnect` in it does run. GMCP handlers, `OnIncoming`
  and scheduled callbacks have no such check: clean the text there yourself.

An alias set with `SendToServer(".name /code")` is stored as text to send, not as
Lua. In a **window** script `SendToServer` takes the button path, where a leading
`/` does run: do not pass game text to it unchecked.

### 6.3 Windows and extra text

| Function | Description |
|----------|-------------|
| `NewWindow(name, x, y, w, h, script)` | Legacy token create (sizes largely ignored) |
| `GetWindowTokenByName(name)` | Raw `WindowToken` Java object |
| `AppendLineToWindow(name, line)` | Append `TextTree.Line` or string |
| `AppendWindowSettings(name)` | Nest window options into plugin Options UI |
| `InvalidateWindowText(name)` | Force redraw |
| `WindowBuffer(name, state)` | Buffer into named window |
| `WindowXCallS(token, function, data)` | Call window Lua with a string |
| `WindowXCallB(token, function, bytes)` | Same, binary-safe |
| `CreateTextWindow(name [, title])` | Extra-text slot (max 8) |
| `DestroyTextWindow(name)` | Remove slot |
| `ListTextWindows()` | 1-based array of slot names |
| `ShowTextWindow(name, visible)` | Show / hide overlay |
| `ClearTextWindow(name)` | Clear buffer (`main` → `mainDisplay`) |
| `NoteToWindow(name, text)` | Colored client-only note into a slot |
| `WindowExists(name)` | Slot or token exists |

### 6.4 Settings, scripts, commands

| Function | Description |
|----------|-------------|
| `ExecuteScript(name)` | Run a named `<script>` body |
| `GetPluginSettings()` | Plugin `SettingsGroup` Java object. Beyond `getOptionValue` / `addOption` it carries **`isListOption(key)`** and **`removeOptionByKey(key)`** — the pair you need to change an option's *type* in a profile that already has it. Read §4.5 before using them: one is only safe outside `OnOptionChanged` |
| `ReloadSettings()` | Full settings reload |
| `SaveSettings()` | Persist connection settings (queued) |
| `RegisterSpecialCommand(shortName, callbackName)` | `.shortName` → global Lua fn |

### 6.5 Triggers, aliases, variables

| Function | Description |
|----------|-------------|
| `NewTrigger(name, pattern, config, action…)` | Create trigger + responder tables |
| `DeleteTrigger(name)` / `DeleteTriggerGroup(name)` | Remove |
| `EnableTrigger(name [, state])` | Name only reads the flag. Pass true or false to change it |
| `EnableTriggerGroup(name, state)` | Group enable |
| `NewAlias(pattern, replacement)` | Create an alias on this plugin. `true`, or an error string |
| `NewTimer(name, seconds [, function])` | Stopped timer the editor saves. `true`, or an error string |
| `HttpRequest(method, url, body, function [, options])` | GET or POST off the connection thread. `options.headers`, `options.followRedirects`. Returns an id, or an error string |
| `ScheduleCallback(id, function, delayMillis)` | Call a global function later, on the connection thread. Nothing, or an error string |
| `CancelCallback(id)` | Drop every pending `ScheduleCallback` with that id |
| `EnableAlias(name [, state])` | Name only reads the flag. Pass true or false to set it and rebuild the matcher |
| `SetVariable(name, value)` | Session var for `${name}` |
| `GetVariable(name)` | Read (nil if unset) |
| `UnsetVariable(name)` | Clear |

**`NewAlias(pattern, replacement)`** creates the same alias the editor saves.
`pattern` is the Match field, `replacement` is the With field. You type
`kk goblin` and the game receives `kill goblin`:

```lua
NewAlias("^kk (.+)$", "kill $1")
```

Called from a plugin, the alias belongs to that plugin. Disabling the plugin
disables it. Called from main-settings Lua, it belongs to the world's alias
list. It is enabled, and local echo follows the world setting. The window
Lua VM does not get this function.

The name is the pattern with one leading `^` and one trailing `$` removed,
so `^kk$` is the alias `kk`. A second call with that name returns an error
and leaves the first alias. `map` is refused because `.map` is a system
command. A pattern the matcher cannot compile is refused. So is a name
the editor's circular check expands back into an alias
(`NewAlias("a", "a")`). `NewAlias("^(.+)$", "say $1")` is stored. The
error is a string, and in Lua a string counts as true, so check
`NewAlias(...) == true`. `SaveSettings`, or leaving the world, writes it
into the settings file the editor reloads.

**`NewTimer(name, seconds [, function])`** stores the timer the editor's New
button saves. `seconds` is a whole number, at least 1. Repeat is off, and
the timer is not started:

```lua
NewTimer("heal", 45, "OnHeal")

function OnHeal()
  SendToServer("cast heal\n")
end
```

`.timer play heal` starts it. It fires `OnHeal` once and stops. If two
plugins use the same name, `.timer play` starts the world's timer when
that name is there, otherwise the first plugin that has it. Opening
Timers shows `heal`, 45 seconds, stopped. Called from a plugin, the timer
belongs to that plugin. Called from main-settings Lua, it belongs to the
world's timer list. The window Lua VM does not get this function. A second
call with that name returns an error and leaves the first timer. The error
is a string, so check `NewTimer(...) == true`. `SaveSettings`, or leaving
the world, writes it. Omit `function` when the timer should only count.

**`HttpRequest(method, url, body, function)`** fetches a page without
stopping reads and sends. `method` is `GET` or `POST`. `url` is `http` or
`https`. `body` is a string; GET refuses one that is not empty. The call
returns a number immediately. The function runs later:

```lua
local id = HttpRequest("GET", "https://example.org/room/1", "", "OnHttp")

function OnHttp(id, ok, status, body, err)
  if ok then
    Note(body)
  else
    Note(tostring(err) .. "\n")
  end
end
```

`ok` is true for a 2xx status whose body fits in 256 KB. A page over
that cap is `ok` false and `body` is empty, even when the status was 200.
A 404 is `ok` false, `status` 404, and `body` is the error page. `err` is
nil when `ok` is true. Connect and read each wait at most 10 seconds. A POST
is sent as `text/plain; charset=utf-8` unless `options.headers` sets
`Content-Type`. The window Lua VM does not get this function.

The optional 5th argument is a table. `headers` is sent as given (names and
values are strings; `Content-Length`, `Transfer-Encoding`, `Host` and
`Connection` are refused, so is a line break in a value). `followRedirects =
false` returns a 3xx as itself (`ok` false, empty body), so its `Set-Cookie`
and `location` are readable. Setting `Accept-Encoding` yourself turns off
decompression: `body` is then the compressed bytes. `OnHttp` gets a 6th argument: the response headers, names in lower
case. A header sent more than once, like `Set-Cookie`, is one string with the
values on separate lines, in no promised order. There is no cookie jar: read
`Set-Cookie` and send `Cookie` yourself. A form POST, after a GET that set a
session cookie:

```lua
local session

function OnPage(id, ok, status, body, err, headers)
  local token = ok and body:match("name='csrf_token' value='([^']*)'")
  if not token then
    Note("no form: " .. tostring(err) .. "\n")
    return
  end
  session = (headers["set-cookie"] or ""):match("^([^;\n]+)") or ""
  HttpRequest("POST", "https://example.org/info.php",
    "csrf_token=" .. token .. "&q=orc&submit=Submit", "OnResult",
    { headers = {
        ["Content-Type"] = "application/x-www-form-urlencoded",
        ["Cookie"] = session,
        ["Referer"] = "https://example.org/info.php" } })
end

HttpRequest("GET", "https://example.org/info.php", "", "OnPage")
```

Not checked on a phone: which other headers Android's HTTP stack overrides. An error string is truthy, so check
`type(HttpRequest(...)) == "number"`. A Lua error inside `OnHttp` is
reported and does not disconnect.

**`ScheduleCallback(id, function, delayMillis)`** works as it does in window
scripts. The function gets the id as a string. Scheduling the same id twice
fires twice; `CancelCallback(id)` drops both. A call that comes due while the
plugin is disabled is dropped, so a loop that reschedules itself stops and
must be started again. A delay over 30 days is cut to 30 days. Pending calls are dropped when the plugin is reloaded or the
world closes. Pending calls are not saved. Window scripts no longer need a
`ScheduleCallback` there plus `PluginXCallS` to run something later in a plugin:

```lua
function OnPoll(id)
  SendToServer("score")
  ScheduleCallback(1, "OnPoll", 60000)
end
ScheduleCallback(1, "OnPoll", 60000)
```

**`NewTrigger` config table** (common keys): `regex`, `group`, `once`
(`true` = until enabled again; `"send"` = until you type a command; also
accepted as `fireOnce`), `enabled`, `sequence` (number; smaller runs first, default 10),
`style` (nested table — match incoming SGR, not a Color action):

```lua
NewTrigger("red_says", "says", {
  regex = false,
  style = {
    fg = 196,          -- number is xterm 256; or "ansi:32" / "xterm:208" / "rgb:#ff8700"
    bright = true,     -- SGR 1 (require). false = forbid. omit = ignore
    italic = true,
  },
}, { type = "gag" })

NewTrigger("any_red", "", { style = { fg = 196 } },
  { type = "color", foreground = "#ff8800", background = false })

NewTrigger("any_bright", "", { style = { bright = true }, once = "send" },
  { type = "send", text = "look $1" })
```

A blank pattern has no regex group; `$0` and `$1` are both the styled run,
so `send` `$1` is the bright phrase. Do not put match keys on `{ type = "color", ... }` — `bold` there is Color Bold
(private SGR 66), not MUD `[1m`. Prefixed `style_fg` / `style_bright` keys still
work if you prefer a flat config table.

**Action tables** (`type` required):

| `type` | Useful fields |
|--------|----------------|
| `notification` | `title`, `message`, `soundpath`, `vibrate`, `spawnNew` |
| `toast` | `message`, `duration` (0 short / 1 long) |
| `send` | `text` |
| `gag` | `output`, `log`, `retarget` |
| `replace` | `text`, `retarget` |
| `color` | `foreground`, `background`: xterm number, `#RRGGBB`, `false`/`"keep"`, `"default"` (background RESET), `{ xterm = n }`, `{ rgb = "#rrggbb" }` or `{ r=, g=, b= }`. Absent keys keep defaults (fg 256, bg 232). Styles: `bold` (heavier glyphs — same overlay as the Color Bold checkbox, not SGR 1 / bright), `faint`, `italic`, `underline`, `reverse`, `strike`. `backgroundMode = "xterm"` paints a numeric background including 0/16/231. |
| `script` | Lua function name (via XML responder; see also script responder in XML) |

Example:

```lua
NewTrigger("fox_color", "fox", { regex = false },
  { type = "color", foreground = "#ff8800", background = false, bold = true },
  { type = "send", text = "listen fox" })
```

The matched word is orange and heavier; the MUD background stays. `bold = true` is that Color Bold checkbox, not MUD `[1m`. Old xterm still works: `{ type = "color", foreground = 36, background = 75 }`.

### 6.6 Inspect (player main sets — read-only)

| Function | Returns (TSV, one record per line) |
|----------|-------------------------------------|
| `GetPlayerTriggers()` | `name\tpattern\tregex\tenabled\tResponderClass,…` |
| `GetPlayerAliases()` | `pre\tpost\tenabled\tlocalEcho` (`inherit`/`on`/`off`) |
| `GetPlayerTimers()` | `name\tseconds\trepeat\tplaying` |

These cannot mutate the player’s work (by design, for the tutorial).

### 6.7 Interop and protocols

| Function | Description |
|----------|-------------|
| `CallPlugin(plugin, function, data)` | Call another plugin’s global (one string arg) |
| `PluginSupports(plugin, function)` | True if that global exists |
| `Simulate(data)` | Inject bytes as server input (triggers fire) |
| `Send_GMCP_Packet(str)` | Outbound GMCP |
| `Send_MCP_Packet(str)` | Outbound MCP |
| `Get_MCP_Status()` | Table of MCP status cache |

---

## 7. Lua API — window (UI) VM

Registered on `Window` for scripts attached via `<window script="…">`.

| Function | Description |
|----------|-------------|
| `Note` | Echo to main |
| `SendToServer` | Send text |
| `PluginXCallS(function, data)` | UI → owning plugin. Queued: runs on the connection thread, after triggers already waiting there (**keep fast — it delays them**) |
| `WindowCall(name, fn, arg)` | Call another window’s Lua |
| `WindowSupports(name, fn)` | Probe |
| `WindowBroadcast` | Broadcast to windows |
| `AddOptionCallback(fn, title, icon)` | Overflow menu item |
| `PushMenuStack` / `PopMenuStack` | Nested menu levels for that item |
| `ScheduleCallback` / `CancelCallback` | Timed callbacks. Plugins have them too (§6.5) |
| `Invalidate` | Ask for a redraw (`OnDraw` next frame) |
| `GetBounds` | The view’s current bounds |
| `GetActivity` | Host activity Java object |
| `PluginInstalled(name)` | Plugin loaded? |
| `GetOptionValue` | Read option |
| `CloseOptionsDialog` | Dismiss options |
| Metrics / paths | `GetDisplayDensity`, `GetStatusBarHeight`, `GetActionBarHeight`, `IsStatusBarHidden`, `GetExternalStorageDirectory`, `GetPluginInstallDirectory` |

Global: `view` = the Android `Window` view.

**There is no `PluginXCallB`.** A Doxygen note in `Window.java` still recommends
it as the faster binary route; it was never registered in the window VM. Use
`PluginXCallS` with a serialised string.

---

## 8. Inter-process communication diagram

```text
┌─────────────────────┐   CallPlugin / PluginSupports   ┌─────────────────────┐
│ Plugin A Lua        │ ──────────────────────────────► │ Plugin B Lua        │
│ (service)           │                                 │ (service)           │
└──────────▲──────────┘                                 └─────────────────────┘
           │ PluginXCallS
           │ (UI → service, SYNCHRONOUS on UI thread, returns a value)
┌──────────┴──────────┐
│ Window Lua          │
│ (UI process)        │
└─────────────────────┘
           ▲
           │ WindowXCallS / WindowXCallB
           │ (service → UI, ONEWAY — fire and forget, no return value)
```

Shared session variables and the special-command namespace are other ways
plugins interact.

---

## 9. Native Lua libraries

Language surface is **Lua 5.1** (LuaJIT). Packaged native modules on
`package.cpath` include **lsqlite3**, **sqlite3**, **bit**, **marshal**,
**luabins**. Shared pure-Lua helpers: `serialize`, `copytable`, and the button
/ tutorial modules under `BT_Free/assets/share/lua/5.1/`.

---

## 10. Worked examples in the tree

### `starter_tutorial` (simple)

- XML in `default_settings_*.xml`: options + bootstrap `require("startertutorial")`.
- Module: `BT_Free/assets/share/lua/5.1/startertutorial.lua`.
- Uses `RegisterSpecialCommand`, `Note`, `GetPlayerTriggers` / Aliases /
  Timers, `CallPlugin("button_window", …)`, and `OnBackgroundStartup`.
- Options: `show_on_connect` (welcome note on a normal MUD) and
  `tips_while_playing` (short reminders when the player types a `.command`).
  `.tutorial` itself works in any world. `.tips on|always|off` (also
  `.tutorial tips …`).
  Java calls global `OnCommandTip` after each other `.command`.

### `button_window` (full-featured)

- XML window + options + bootstrap `require("buttonserver")`.
- Window script `require("buttonwindow")`.
- Custom `<buttonsets>` via `OnPrepareXML` / `OnXmlExport`.
- Service ↔ UI via `WindowXCallB` / `PluginXCallS`.
- Special commands `.loadset` / `.clearbuttons` / `.layoutwizard`.
- The layout wizard (`buttonlayoutwizard.lua`) is a **window**-side dialog driven
  from a service-side `<callback>` option — a worked example of the round trip.

Study these two before inventing a new IPC pattern.

Sample settings / plugin material also lives under `samples/` in the repo.

---

## 11. Checklist

1. Write `<blowtorch xmlversion="2"><plugins><plugin name="…" id="uniqueInt">`.
2. Put logic in `<script name="bootstrap" execute="true">` and/or sibling
   `.lua` loaded with `dofile(GetPluginInstallDirectory() .. "/…")`.
3. Optional: `<options>`, `<triggers>`, `<aliases>`, `<timers>`, `<windows>`.
4. Implement `OnBackgroundStartup` / `OnOptionChanged` as needed.
5. Copy to `/sdcard/BlowTorch/plugins/….xml`.
6. Session: **Plugins → Load → Install**.
7. Verify with `.yourcommand`, `Note`, logcat / error log.
8. Ship as a single XML or a folder; document the relative path under
   `BlowTorch/`. Tell users: **only install plugins they trust**.

---

## 12. Related docs

| Document | Role |
|----------|------|
| [`user-manual.md`](user-manual.md) | Player commands, `.trigger plugin:…`, built-in plugin commands |
| [`options-guide.md`](options-guide.md) | Every setting |
| [`architecture.md`](architecture.md) | Modules, processes, data flow |
| [`ORCHESTRATION.md`](ORCHESTRATION.md) | Working rules, PluginXCallS trap, Lua pitfalls |
| [`FDROID_README.md`](FDROID_README.md) | Trust / permissions wording |
| [`canvas-capabilities.md`](canvas-capabilities.md) | What the text buffer / canvas can draw (server-facing) |
| `BTLib/.../docs/DocumentsHolder.java` | Legacy Doxygen “Plugin Anatomy” (partially outdated — prefer this guide) |

**Not verified on device for this document:** end-to-end install of a fresh
external hello-world on the maintainer’s phone. API surface and limits were
read from source (`Plugin.java`, parsers, `ExtraTextSlotsStore`,
`Connection.UNDELETABLE_PLUGINS`, ORCHESTRATION).
