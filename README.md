# Agent Highlight

A RuneLite plugin that lets an AI agent (Claude, ChatGPT, a local script, anything that can write a
file) **show you things in Old School RuneScape**. The agent writes one JSON file; the plugin:

- outlines **NPCs** and **objects** in the world,
- marks **tiles** in the world and on the minimap,
- outlines **ground items**, **bank items** and **inventory items**,
- sends a **route** to the [Shortest Path](https://runelite.net/plugin-hub/show/shortest-path) plugin.

Ask your agent "where's the gem shop?" and it can draw the route there; ask "what should I sell?"
and it can outline the items in your bank.

The plugin is **display only**. It never clicks, moves, types or plays for you, and it doesn't
connect to the internet: it only reads a file on your own computer.

## For players

1. Install **Agent Highlight** from the Plugin Hub. For routes, also install **Shortest Path**.
2. Point your agent at this README, or at the `AGENTS.md` the plugin writes next to the file.
3. The **Agent Highlight** sidebar panel lists everything highlighted. Use **×** to remove one entry,
   **Clear** for a whole list, or **Clear all**. Removing the route also clears it in Shortest Path.

Settings let you turn each kind of highlight on or off, choose the outline style for NPCs and
objects, set default colours, hide labels, and stop routes being sent.

## For agents

Write **`highlights.json`** to the plugin's data folder:

- macOS / Linux: `~/.runelite/plugin-data/agent-highlight/highlights.json`
- Windows: `%USERPROFILE%\.runelite\plugin-data\agent-highlight\highlights.json`

The plugin reads it about once a second. Full instructions are in
[`AGENTS.md`](src/main/resources/com/agenthighlight/AGENTS.md), which the plugin also writes into
that folder so it always matches the installed version. The short version:

```json
{
  "npcs": [{ "name": "Ankou", "label": "Slayer task", "color": "#FF4040" }],
  "objects": [{ "name": "Bank booth" }],
  "tiles": [{ "x": 1430, "y": 2975, "plane": 0, "label": "Toci's Gem Store" }],
  "groundItems": [{ "name": "Big bones" }],
  "bankItems": [{ "name": "Diamond", "label": "Sell these" }],
  "inventoryItems": [{ "id": 1755 }],
  "path": { "id": "toci-1", "target": { "x": 1430, "y": 2975, "plane": 0 } }
}
```

- Every key is optional. Entries match by `id` (exact) or `name` (ignoring capitals); `label` and
  `color` (`#RRGGBB` or `#AARRGGBB`) are optional.
- **Routes are sent only when `path.id` changes.** Use a new id each time you want a route shown.
  On client startup the current id is remembered but not sent, so old routes don't reappear.
  `"target": null` with a new id clears the route.
- Read the file before you change it: the player may have removed entries in the sidebar panel.
  Write to a temporary file and rename it over `highlights.json`.

## Building

```sh
./gradlew build   # compile and run the tests
./gradlew run     # start a development client with the plugin loaded
```

## License

BSD 2-Clause. See [LICENSE](LICENSE).
