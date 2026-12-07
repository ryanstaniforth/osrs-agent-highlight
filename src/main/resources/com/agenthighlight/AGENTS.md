# Agent Highlight: instructions for AI agents

This folder belongs to the **Agent Highlight** RuneLite plugin. You can show things to the player
in Old School RuneScape by writing **`highlights.json`** in this folder. The plugin reads it about
once a second and:

- outlines matching **NPCs**, **objects**, **ground items**, and **bank** and **inventory** items,
- marks **tiles** in the world and on the minimap,
- sends a **route** to the Shortest Path plugin (if the player has it installed).

The plugin only draws on the player's screen. It never clicks, moves or plays for them.

This file is rewritten by the plugin on startup, so it always matches the installed version.
Don't edit it.

## Where the file is

`highlights.json` goes in the same folder as this `AGENTS.md`:

- macOS / Linux: `~/.runelite/plugin-data/agent-highlight/highlights.json`
- Windows: `%USERPROFILE%\.runelite\plugin-data\agent-highlight\highlights.json`

## How to write it

1. **Read the current file first** (if it exists) and change only what you mean to. The player can
   remove entries from the plugin's sidebar panel, and the plugin then rewrites the file. Don't
   put back entries the player removed unless they ask.
2. **Write the whole file in one step**: write to a temporary file in this folder, then rename it
   over `highlights.json`. A half-written file is ignored until it parses, but an atomic rename
   avoids the flicker.
3. Keys the plugin doesn't know are kept and ignored, so you can store your own notes in it.
4. To remove everything, write `{}`.

## Format

```json
{
  "npcs": [
    { "name": "Ankou", "label": "Slayer task: 63 left", "color": "#FF4040" }
  ],
  "objects": [
    { "name": "Bank booth" },
    { "id": 10355, "label": "This one" }
  ],
  "tiles": [
    { "x": 1430, "y": 2975, "plane": 0, "label": "Toci's Gem Store" }
  ],
  "groundItems": [
    { "name": "Big bones" }
  ],
  "bankItems": [
    { "name": "Diamond", "label": "Sell these" },
    { "id": 1617 }
  ],
  "inventoryItems": [
    { "name": "Chisel" }
  ],
  "path": {
    "id": "toci-2026-12-07-1",
    "target": { "x": 1430, "y": 2975, "plane": 0 }
  }
}
```

Every key is optional.

### NPCs, objects, ground items, bank items, inventory items

Each list holds entries with:

| Field   | Required            | Meaning |
|---------|---------------------|---------|
| `id`    | `id` or `name`      | Exact game id. When given, only the id is matched. |
| `name`  | `id` or `name`      | Name as shown in game, matched ignoring capital letters. Matches every variant with that name. |
| `label` | no                  | Text shown next to the highlight (not shown on bank and inventory items, which are too small). |
| `color` | no                  | `#RRGGBB` or `#AARRGGBB`. Without it the player's default colour for that list is used. |

- Prefer `name` unless you need one specific variant; ids differ between variants of the same thing.
- Items: noted items and bank placeholders match their normal item, so `"Diamond"` also outlines
  noted diamonds and an empty diamond placeholder in the bank.
- Bank items are only visible while the bank is open, and ground items, NPCs and objects only
  while they're near the player (in the loaded scene, about 50 tiles).
- Ids are on the OSRS Wiki (the infobox "Item ID", "NPC ID" or "Object ID").

### Tiles

| Field   | Required | Meaning |
|---------|----------|---------|
| `x`, `y`| yes      | World coordinates. |
| `plane` | no       | Floor, 0 to 3. Default 0. |
| `label` | no       | Text drawn on the tile. |
| `color` | no       | As above. |

Tiles are drawn when they are in the loaded scene and also marked on the minimap. Coordinates
come from the OSRS Wiki's map (links contain `/x/y` values) or from the player's location in other
tools.

### Path (Shortest Path routes)

```json
"path": { "id": "any-new-text", "target": { "x": 1430, "y": 2975, "plane": 0 } }
```

**The route is only sent when `id` changes.** Each time you want to show a new route, use an `id`
you haven't used before (for example the destination plus a timestamp). Rewriting the file with
the same `id`, even with a different target, does nothing.

- `"target": null` with a new `id` clears the route.
- Removing the `path` block does nothing; the route stays until cleared.
- When the RuneLite client starts, the existing `id` is remembered but **not** sent, so an old
  route doesn't reappear every time the player logs in. Use a new `id` to show it again.
- If the player isn't logged in, the route is sent as soon as they are.
- The player needs the **Shortest Path** plugin installed and turned on. It picks the route,
  including teleports the player has.

## Feedback

The plugin doesn't report back to you. Mistakes in the file (a bad colour, an entry without an id
or name, an unparsable file) are shown to the player in the plugin's sidebar panel; the rest of the
file still applies. If the whole file can't be parsed, the last good version stays on screen.
