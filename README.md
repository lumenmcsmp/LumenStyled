LumenStyled
===========

![LumenStyled](docs/thumbnail.png)

**Report issues to:** https://github.com/lumenmcsmp/LumenStyled/issues

One small mod instead of four: styled chat, tab list, sidebar and nicknames. **Server-side only**, vanilla clients see everything. Depends only on Fabric API.

## What it does
- **Chat**: a template for every message (`{time}`, `{player}`, `{nick}`, `{message}`...), optional join, leave and death texts.
- **Tab list**: header and footer per player, and the name shown in the list (nickname, optional ping).
- **Sidebar**: lines with placeholders (online, time, your coordinates, ping, TPS...), different for each player. `/lumen sidebar` turns it on or off for you.
- **Nicknames**: `/lumen nick <text>` and `/lumen nick reset`. Saved by UUID, used in chat, tab, join, leave and death messages and the kill feed.

Messages of the mod itself (command answers) are in English or Spanish depending on the player's game language (any `es_*` is Spanish). The texts in the config are shown as you write them.

## Commands
| Command | Who | What |
|---|---|---|
| `/lumen nick` | `nick.permissionLevel` (default everybody) | Open the menu (change or remove your nickname, switch the sidebar) |
| `/lumen nick show` | same | Show your nickname |
| `/lumen nick <text>` | same | Set it (colors need `colorPermissionLevel`, default level 2) |
| `/lumen nick reset` | same | Remove it |
| `/lumen sidebar` | everybody | Open the menu |
| `/lumen sidebar [toggle\|on\|off]` | everybody | Switch your sidebar |
| `/lumen style reload` | level 2 | Re-read `config/lumenstyled.json` |
| `/lumen style nick <player> <text\|reset>` | level 2 | Set or remove somebody's nickname (colors allowed) |

## Text format
Deliberately simple: `&` codes and `{placeholders}`.
- `&0`-`&9`, `&a`-`&f` colors, `&l` bold, `&o` italic, `&n` underline, `&m` strikethrough, `&k` obfuscated, `&r` reset.
- `&#rrggbb` hex color.
- `&&` is a literal `&`. A `{...}` that is not a known placeholder stays as written.
- A color code clears the formats before it, like the game used to do.

## Placeholders
`{player}` display name (with nickname, hover, team color), `{name}` real name, `{nick}` nickname or name, `{online}`, `{max}`, `{time}`, `{date}`, `{x}` `{y}` `{z}`, `{dimension}`, `{ping}`, `{tps}`, `{mspt}`, `{health}`, `{biome}` (vanilla name in the player's language), `{clock}` in-game time HH:MM, `{daytime}` dawn/day/dusk/night, `{weather}`.
In chat also `{message}`. In join, leave and death texts only `{player}`, `{time}`, `{date}`, and `{message}` (the vanilla death text) are available.

## Config
`config/lumenstyled.json` (created with defaults, all keys written back). Every module has `enabled`, so you can switch one off when another mod does that job.

| Key | Default | Meaning |
|---|---|---|
| `timeZone`, `timeFormat`, `dateFormat` | server zone, `HH:mm`, `dd/MM/yyyy` | For `{time}` and `{date}` |
| `dimensionNames` | Superficie, Nether, End | Text for `{dimension}`, by dimension id |
| `chat.enabled`, `chat.format` | on | Message template. Chat is re-sent as a system message |
| `chat.playerColors` | off | Let players type `&` codes |
| `chat.join`, `chat.leave`, `chat.death` | set | Empty text keeps the vanilla message |
| `tab.enabled`, `tab.header`, `tab.footer`, `tab.nameFormat`, `tab.updateTicks` | on, 40 | `\n` is a new line. `nameFormat` default `{nick}`; add `{ping}` for ping |
| `sidebar.enabled`, `sidebar.defaultOn`, `sidebar.title`, `sidebar.lines`, `sidebar.updateTicks` | on, 20 | Up to 15 lines |
| `nick.enabled`, `nick.maxLength`, `nick.minLength`, `nick.permissionLevel`, `nick.colorPermissionLevel`, `nick.unique` | 16, 2, 0, 2, true | Levels: 0 everybody, 1-4 operator levels, 5 nobody |

Nicknames and each player's sidebar choice live in `config/lumenstyled-data.json`.

## Notes
- Chat messages are re-sent by the server as system messages (the only way to restyle them for vanilla clients), so they are not signed chat reports. If another mod owns chat, set `chat.enabled` to false.
- The sidebar is a private objective sent only in packets; the server scoreboard is not touched. Another sidebar (a datapack objective in the sidebar slot) can replace it until the next update.
- Because chat goes out as system messages, players' own client-side block list and chat reports do not apply to it. If you need reports (`enforce-secure-profile`), turn `chat.enabled` off. A mute or filter mod keeps working: our re-send runs after the other mods' checks.
- Nicknames must differ from every saved nickname, online and operator names, the whitelist and the server's `usercache.json` (spaces, case and lookalike forms ignored). A nickname replaces the whole name, so a team prefix or suffix is not shown for that player.
- Bots hidden by LumenBotVanish stay hidden: this mod only sends display-name updates, which never change who is listed. `{online}` still counts them.
- A broken `lumenstyled.json` is copied to `lumenstyled.json.broken` and never overwritten; `/lumen style reload` keeps the old settings if the file is invalid.
- `/lumen nick` is registered at startup; `nick.enabled` changes the command only after a restart (nicknames themselves switch on reload).

## Build
`./gradlew build`. Headless test with a real tick loop: `./gradlew runServerTest`.

License: MIT.
