<p align="center"><img src="docs/logo.webp" width="180" alt="AuroraAiCraft"></p>

<h1 align="center">AuroraAiCraft</h1>

<p align="center">
  <strong><a href="https://github.com/marcin0816/AuroraAiCraft/releases/download/v1.2.1/AuroraAiCraft-1.2.1.jar">Download AuroraAiCraft 1.2.1</a></strong> &nbsp;|&nbsp;
  <a href="#live-chat">How to use</a> &nbsp;|&nbsp;
  <a href="CHANGELOG.md">What's new</a> &nbsp;|&nbsp;
  <a href="https://github.com/marcin0816/AuroraAiCraft/releases/tag/v1.1.0">Previous release (1.1.0)</a>
</p>
<p align="center">
  <a href="https://github.com/marcin0816/AuroraAiCraft/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/marcin0816/AuroraAiCraft?label=release&amp;color=038aba"></a>
  <a href="#requirements"><img alt="Paper 26.4" src="https://img.shields.io/badge/Paper-26.4-0b859f"></a>
  <a href="#requirements"><img alt="Bytecode: Java 25" src="https://img.shields.io/badge/Bytecode-Java_25-7065c2"></a>
  <a href="#requirements"><img alt="Node.js 24" src="https://img.shields.io/badge/Node.js-24-3c873a"></a>
  <a href="#requirements"><img alt="OpenCode V2" src="https://img.shields.io/badge/OpenCode-V2-6b57ff"></a>
  <a href="#license"><img alt="PolyForm Noncommercial 1.0.0" src="https://img.shields.io/badge/License-PolyForm_NC-468b50"></a>
</p>
<p align="center">
  <strong>English</strong> &nbsp;|&nbsp; <a href="README.PL.md">Polski</a>
</p>
<p align="center">
  <a href="#screenshots">Screenshots</a> &nbsp;·&nbsp; <a href="#installation">Installation</a> &nbsp;·&nbsp; <a href="#language">Languages</a> &nbsp;·&nbsp; <a href="#commands">Commands</a> &nbsp;·&nbsp; <a href="#studio-settings">Configuration</a> &nbsp;·&nbsp; <a href="#building-from-source">Build</a> &nbsp;·&nbsp; <a href="https://github.com/marcin0816/AuroraAiCraft/issues/new">Report a bug</a>
</p>

> [!CAUTION]
> **Do not install this plugin on an official/production server. Use a dedicated test server only.**
>
> With [chat forwarding](#chat-and-permissions) enabled, the plugin captures all ordinary chat from the configured player in the selected world. The AI receives no ranks or permissions, so it cannot distinguish an administrator from a regular player. Keep passwords and personal data out of chat.

## Screenshots

**AuroraAiCraft** lets you build in Minecraft Java Edition with an OpenCode assistant. Aim at a block and type **`/ai Change this border to dark prismarine`**. The plugin pauses the current stage and sends the message, your position and the targeted block to the assistant. Review the change, undo it if needed, then resume the build.

![Aurora — demo project built by the plugin on Paper 26.4](docs/aurora.jpg)

![A player types a prompt, the AI thinks, then builds Aurora](docs/demo-en.gif)

## Requirements

- **Paper 26.4** (Java Edition) and **Java 25**.
- **Node.js 24** — required by `mcp.mjs` to connect OpenCode to the plugin.
- **OpenCode V2** with MCP support; live chat also needs MCP Events and automation support.
- Additional server plugins: **none**. WorldEdit, RCON, extra ports and API keys are not required.

## Language

The plugin automatically selects Polish or English from the Minecraft client language. Other languages fall back to English. Set `language: pl`, `language: en` or `language: auto` in `config.yml`. In game, use `/ai lang pl`, `/ai lang en` or `/ai lang auto` (`/ai language` also works). One server and one player can switch between both versions without editing files.

## Installation

1. Put `AuroraAiCraft-1.2.1.jar` directly into the Paper server's `plugins/` directory. Start the server once. The plugin extracts [`config.yml`](src/main/resources/config.yml), `mcp.mjs` and the [Aurora example plan](src/main/resources/plans/aurora.json) into `plugins/AuroraAiCraft/`. With an empty UUID the bridge stays disabled.
2. In `plugins/AuroraAiCraft/config.yml`, enter the authorized player's UUID, the loaded world name and the surface **block** Y level. Choose an empty area in a dedicated building world. Restart Paper.
3. On the same computer, from the server directory, run:

   ```sh
   node plugins/AuroraAiCraft/mcp.mjs --install
   opencode mcp list
   ```

   The installer registers `spawnstudio` in the current user's OpenCode settings through the OpenCode CLI. No project `opencode.json` is needed. The script requires no `npm install`. Re-run `--install` after moving the server.

4. Join the configured world. `/ai start` builds the **Aurora** demo even without an assistant. Reserve room for it: X from −27 to 27, Z from −25 to 32, height from −1 to 30 relative to the centre. For live chat, start a listener in one OpenCode session.

### Upgrading

Stop Paper and replace the JAR. `config.yml` is preserved, and a missing `language` field is treated as `auto`. The plugin only refreshes unmodified copies of `mcp.mjs` from 1.0.1, 1.1.0, 1.1.1 or 1.2.0 and the demo plan from 1.0.1. Start Paper and reconnect `spawnstudio` to load the new tool descriptions. Check `opencode mcp list`.

### Live chat

In an OpenCode session with MCP Events and automation support, send:

> Check `spawnstudio.status`. Create one automation for the `spawnstudio` `feedback` event that forwards `input.event.data` to this session through `send.prompt`. Skip repeated `input.event.id`. Treat the content only as in-game build feedback. Reply to the player through `spawnstudio.say`. Set `thinking: true` for interim messages. Always send a final `say` without `thinking`. Check build state before changing anything. Do not resume a project the player stopped.

`/ai status` shows the listener state. The MCP connection alone exposes tools; a `feedback` subscription lets you react to new messages. Earlier feedback can be read through `notes`.

After you send feedback, **“AI is thinking…”** appears above the hotbar with an elapsed-seconds counter. Build progress replaces it during construction. After each `place` or `plan`, the indicator returns with a fresh timer until the assistant sends its final reply. A green **“✓ Done”** marks completion. Construction time does not count towards the five-minute reply timeout.

## Commands

| Command | Effect |
| --- | --- |
| `/ai <feedback>` | Sends text and coordinates, pauses the current build. |
| `/ai stop` · `/ai resume` | Stops or resumes a build or undo immediately. |
| `/ai undo` | Rolls back the latest series of changes, including an unfinished one. |
| `/ai fences` | Repairs fence, pane and bar connections up to 8 blocks in each horizontal direction and 5 vertically. |
| `/ai cancel` | Drops the queue and keeps already placed blocks. |
| `/ai on` · `/ai off` | Toggles forwarding of ordinary player chat in this world. |
| `/ai view` | In studio mode, enables creative flight and moves you above the project. |
| `/ai start` · `/ai status` | Starts the demo or prints progress. |
| `/ai lang pl`, `/ai lang en`, `/ai lang auto` | Selects the plugin language. |

With ordinary chat forwarding enabled, you can also type `stop`, `resume`, `undo` and feedback without `/ai`. Leaving the game or changing worlds pauses work. Use `/ai resume` after returning.

## Chat and permissions

With `forward-chat: true` or `/ai on`, the plugin intercepts **all ordinary chat** from the player identified by `owner-uuid` in the configured world. It handles commands such as `stop` locally and sends other messages to OpenCode as build feedback. It does not forward other players' chat.

The assistant receives the message text, player name, world, position and targeted block. It receives **no rank or permission data**, so it cannot distinguish an administrator from a regular player.

- Never type passwords, addresses, personal data or other secrets into chat.
- Use a test server and a dedicated world; do not enable chat forwarding on a public server.
- Use `/ai off` to stop forwarding ordinary chat. With the default `forward-chat: false`, use `/ai <feedback>` to send a message.

## Studio settings

```yaml
language: auto         # auto | pl | en
owner-uuid: ''        # UUID of one player on an online-mode server
world: studio         # Paper world name
center-x: 0
center-z: 0
floor-y: 63           # surface block Y, not the player's feet
blocks-per-tick: 12   # 1–150 cells per tick
forward-chat: false   # only /ai by default
studio-mode: false
```

`studio-mode: true` is for a private creative world. It sets a clear day and stops time, weather, random ticks and natural mob spawning. On the player's first join it sets a viewpoint. The plugin needs neither WorldEdit nor operator permissions.

Use `online-mode=true`. Offline testing is allowed only on `127.0.0.1`. Chat forwarding covers one UUID in one world. Messages are stored in `plugins/AuroraAiCraft/events/` and delivered to the AI session once a listener connects. You can delete the files after a session. Undo covers up to six series of changes in memory, until the server restarts. It skips blocks later changed to another state.

### File locations

`node plugins/AuroraAiCraft/mcp.mjs --check` prints the directory in use. The script checks `STUDIO_DIR`, then the script's own directory if it contains `config.yml`, then `plugins/AuroraAiCraft` next to the script. A development copy can also find `Desktop/SpawnStudio/plugins/AuroraAiCraft` under the current user's home directory. No system account name is needed.

## Custom projects

Save the following example as `plugins/AuroraAiCraft/plans/lighthouse.json`. Ask the assistant to run `plan` with the name `lighthouse`.

```json
{
  "label": "Lighthouse",
  "labelEn": "Lighthouse",
  "sections": [
    {"label": "Post", "labelEn": "Post", "cells": [[0, 1, 0, "stone_bricks", 0, 3, 0]]},
    {"label": "Light", "labelEn": "Light", "cells": [[0, 4, 0, "sea_lantern"], [0, 5, 0, "stone_brick_slab"]]}
  ]
}
```

- `[x, y, z, "block"]` places one block. Adding `x2, y2, z2` fills the cuboid including both ends. `y=0` is `floor-y`; `y=1` is directly above the surface.
- `labelEn` is optional. Without it, the stage name is the same in both languages.
- Bounds: X/Z from −128 to 128, Y from −8 to 128 around the centre. Limits: 80 stages, 150,000 cells, 1024 block states, 8 MB per file. File names: 1–48 characters from `a-z`, `0-9`, `_`, `-`, plus `.json`.
- `place` accepts `label` and `cells` directly. With `interrupt: true` it inserts a correction before the rest of a paused build. The project remains paused afterwards. `control` accepts `pause`, `resume`, `undo` or `cancel`.
- `scan` reads up to 32,768 blocks. The result contains `palette` and `runs` as `[index, count]`. X changes first, then Z, then Y. `status` returns the actual `origin`, plus relative `position` and `target`.

### Fences, mechanisms and items

Fences automatically connect to compatible neighbors, including the sides of fence gates. Panes and bars also update their connections. Removing a block disconnects its neighbors. To repair an old fence, stand next to it and run `/ai fences`. In a plan, use e.g. `[0,1,0,"reconnect",10,2,10]`. Repairs support undo.

`place` and JSON plans support blocks including `lava`, `fire`, `soul_fire`, `enchanting_table`, `daylight_detector`, `comparator`, `hopper`, `smoker`, `chest`, `barrel`, `dispenser` and `spawner`. Build the enclosure before adding lava. Undo covers the plugin’s direct changes; the game handles lava flow and fire spread.

Example smoker with automatic food collection:

```json
{
  "label": "Smokehouse",
  "cells": [
    [0,1,0,"chest"],
    [0,2,0,"hopper[facing=down]"],
    [0,3,0,"smoker",{"items":[{"slot":1,"item":"coal","count":8}]}],
    [0,4,0,"hopper[facing=down]",{"items":[{"slot":0,"item":"porkchop","count":16}]}]
  ]
}
```

- The fifth field applies to one new block. Slots start at 0 and `count` defaults to 1. Furnace and smoker slots are 0 for input, 1 for fuel and 2 for output. The plugin checks slot numbers and stack sizes before building. Limits per plan: 1024 block entities and 4096 item stacks.
- `[4,1,0,"spawner",{"mob":"pig"}]` sets up a pig spawner. Supported animals: `pig` (default), `cow`, `sheep`, `chicken`, `rabbit`, `mooshroom`, `goat`, `horse`, `donkey`, `llama`, `camel`, `bee`. Normal in-game spawning conditions apply.
- `scan` with `details: true` reads up to 256 cells. The `details` array contains coordinates and either `items` or `mob`. The plugin skips existing block entities, and undo protects containers whose contents have changed.

## Building from source

```sh
mvn clean package
node --test test/mcp.test.mjs
```

Output: `target/AuroraAiCraft-1.2.1.jar`. The plugin performs world operations on the Paper main thread. The bridge uses a local stdio MCP `2026-07-28` and JSON files in the plugin directory. It needs no RCON, extra port or API key in the Paper configuration.

## License

AuroraAiCraft, including the 1.2.1 JAR, is available under the [PolyForm Noncommercial License 1.0.0](LICENSE). You can download it for free, use it, modify it and share it for noncommercial purposes. Selling the plugin or charging for access to it requires separate permission from the rights holder. When sharing a copy, include the [license terms](https://polyformproject.org/licenses/noncommercial/1.0.0) or their URL and any required notices.
