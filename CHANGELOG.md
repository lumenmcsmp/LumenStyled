# Changelog

## 0.4.0
- Commands: everything the mod offers now hangs from the single `/lumen` root (see the table in LumenMC `docs/COMANDOS.md`). The old `/lumen*` roots are gone, with no aliases.

## 0.3.0
- `/lumennick` and `/lumensidebar` now open a chest menu (works without any client mod): change or remove your nickname, switch the sidebar. `/lumennick show` prints the nickname and `/lumensidebar toggle` switches the sidebar as the bare commands did before.

## 0.2.0
- New placeholders `{biome}`, `{clock}` (in-game time), `{daytime}` and `{weather}` for the sidebar, tab and chat. The default sidebar of a new config shows biome, in-game time and weather; an existing config keeps its own lines (add them to `sidebar.lines`).
- Every command now starts with `/lumen` (see the README); the old short names and aliases were removed.

## 0.1.2
- `{dimension}` names are configurable (`dimensionNames`) and default to Spanish (Superficie, Nether, End).
- Default tab and sidebar texts are in Spanish. Existing config files keep their own texts.

## 0.1.1
Bug pass.
- Nicknames: refuse invisible and lookalike characters (zero width, right-to-left override, no-break space); uniqueness now ignores case, spaces and fullwidth forms, and also covers operators, whitelisted players and every name in `usercache.json` (offline players too), so nobody can wear "Notch" or an op's name. The cache is read from the file, never through the Mojang lookup.
- `/nick` (show) printed the nickname after the whole sentence; it now sits where the language puts it. `/lumenstyled nick` feedback reworded the same way.
- Chat is re-sent in a late event phase, so a mute or filter mod that vetoes a message is respected no matter the load order. If formatting ever fails, the vanilla message is sent instead of losing it.
- A broken `lumenstyled.json` is no longer overwritten with defaults: a copy is kept as `.broken` and `/lumenstyled reload` keeps the current settings and says so. Same `.broken` copy for `lumenstyled-data.json`; bad entries (wrong UUID, null) in it are skipped instead of crashing `/nick`.
- Time and date patterns are checked by formatting them, not only parsing.
- An error in the tab or sidebar update is logged once and no longer crashes the server.
- Tab: no packet storm of display names when the tab module is off and a nickname changes.
- Server test uses its own port (25833) and a clean user cache.
- Config comment for join, leave and death texts lists the placeholders that really work.

## 0.1.0
- First release: configurable chat format with optional join, leave and death messages, tab list header, footer and names, per-player sidebar, and persistent nicknames (`/nick`). Server-side only, no dependencies besides Fabric API.
- English and Spanish (es_ar) messages, chosen from the player's client language.
