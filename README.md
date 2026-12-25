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
  <a href="#requirements"><img alt="Paper 26.4.1" src="https://img.shields.io/badge/Paper-26.4.1-0b859f"></a>
  <a href="#requirements"><img alt="Bytecode: Java 25" src="https://img.shields.io/badge/Bytecode-Java_25-7065c2"></a>
  <a href="#requirements"><img alt="Node.js 22.22.1 / 24" src="https://img.shields.io/badge/Node.js-22.22.1%20%2F%2024-3c873a"></a>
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

The instructions below cover **1.3.0 from source**. The download above is [1.2.1, with its own setup instructions](https://github.com/marcin0816/AuroraAiCraft/blob/v1.2.1/README.md).

## Requirements

- **Paper 26.4.1** (Java Edition) and **Java 25**.
- **Node.js 22.22.1 or 24** for `mcp.mjs`. No npm packages needed.
- **OpenCode V2** with MCP support; live chat also needs MCP Events and automation support.
- Additional server plugins: **none**. WorldEdit, RCON, extra ports and API keys are not required.

## Language

The plugin automatically selects Polish or English from the Minecraft client language. Other languages fall back to English. Set `language: pl`, `language: en` or `language: auto` in `config.yml`. In game, use `/ai lang pl`, `/ai lang en` or `/ai lang auto` (`/ai language` also works). One server and one player can switch between both versions without editing files.

## Installation

1. Put `AuroraAiCraft-1.3.0.jar` directly in `plugins/`. Start Paper once to extract [`config.yml`](src/main/resources/config.yml), `mcp.mjs` and the [demo](src/main/resources/plans/aurora.json) to `plugins/AuroraAiCraft/`. A blank `owner-uuid` disables the plugin.
2. Set the owner's UUID, restrict `allowed-worlds` to the test worlds you intend to use and set the surface **block** Y. Restart Paper. `world: auto` waits for the owner. A world name locks the studio to that world.
3. Run the wizard on the OpenCode machine. For a local server, run this from its directory:

   ```sh
   node plugins/AuroraAiCraft/mcp.mjs --install
   node plugins/AuroraAiCraft/mcp.mjs --check
   opencode mcp list
   ```

   The wizard verifies the actual connection to Paper before saving the profile. For remote servers, copy `mcp.mjs` to a stable location on the OpenCode machine and see [connection profiles](#connection-profiles).

4. Join the configured world. `/ai start` builds the **Aurora** demo even without an assistant. Reserve room for it: X from −27 to 27, Z from −25 to 32, height from −1 to 30 relative to the centre. For live chat, start a listener in one OpenCode session.

### Upgrading

1. Finish or cancel pending work, pause the existing automation, stop Paper and back up the worlds, JAR, plugin folder and separate SSH script. Keep only the new JAR in `plugins/`.
2. Keep `config.yml` and `plans/`. A named world keeps its original coordinates and fixed mode. Switch to `auto` explicitly if desired. Paper refreshes known, unmodified `mcp.mjs` versions through 1.2.1. Merge any custom bridge changes manually.
3. Update **every standalone copy** of `mcp.mjs`, including the one invoked by the NAS forced command. Preserve SSH restrictions. Start Paper. Run `--install` and `--check` with the new bridge, then reconnect `spawnstudio`. Both versions must be `1.3.0`.
4. Replace the old action in the same subscription using the template below. Resume it and run `/ai doctor`. On rollback, stop Paper and restore the matching JAR, scripts, profile and automation together.

### Live chat

In an OpenCode session with MCP Events and automation support, send:

> Check `spawnstudio.status`. Use exactly one event automation for server `spawnstudio`, event `feedback`, with no expiration. Use the contents of [`automation/feedback.js`](automation/feedback.js) as the `code` action body, targeting this session. Update the existing action if present. Keep the last processed ID for this server. Remove any hardcoded world or origin filter.

`/ai doctor` reports the profile, server ID, both versions, world, origin, heartbeat age, listener and last reply. With a subscription it sends a single-use test to the assistant. Only a matching `doctor` response within 60 seconds confirms the round trip. The test leaves blocks, jobs and undo untouched. A connection can exist without an active listener. Heartbeats expire after 25 seconds.

On reconnect the client's cursor takes precedence over `feedback-cursor.json`. The action checks `status`, position and `notes`, skips duplicates and requests older than two minutes, and compares server, player, world UUID, origin, boot and revision. Pass the verified `guard` to all tools except `status`, `notes` and `check`. After an edit, use its returned guard for the next step. A mismatch or timeout calls for a fresh inspection. Never replay a build automatically.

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
| `/ai doctor` | Tests the connection, subscription and assistant response. |
| `/ai approve` · `/ai reject` | Accepts or discards the current private preview. |
| `/ai lang pl`, `/ai lang en`, `/ai lang auto` | Selects the plugin language. |

With ordinary chat forwarding enabled, you can also type `stop`, `resume`, `undo` and feedback without `/ai`. Leaving the game or changing worlds pauses work. Use `/ai resume` after returning.

## Chat and permissions

With `forward-chat: true` or `/ai on`, the plugin intercepts **all ordinary chat** from the player identified by `owner-uuid` in the configured world. It handles commands such as `stop` locally and sends other messages to OpenCode as build feedback. It does not forward other players' chat.

The assistant receives the message text, player name and UUID, world name and UUID, position, targeted block and request context. It receives **no rank or permission data**, so it cannot distinguish an administrator from a regular player.

- Never type passwords, addresses, personal data or other secrets into chat.
- Use a test server and a dedicated world; do not enable chat forwarding on a public server.
- Use `/ai off` to stop forwarding ordinary chat. With the default `forward-chat: false`, use `/ai <feedback>` to send a message.

## Studio settings

```yaml
language: auto         # auto | pl | en
owner-uuid: ''        # UUID of one player on an online-mode server
world: auto           # or a fixed world name
allowed-worlds: []    # empty permits all worlds selected by world
world-origins: {}     # example: {island: [120, 71, -40]}
center-x: 0
center-z: 0
floor-y: 63           # surface block Y, not the player's feet
blocks-per-tick: 12   # 1–150 cells per tick
forward-chat: false   # only /ai by default
studio-mode: false
```

`auto` checks the owner's actual world on join, world change and `/ai`. Each loaded world has its own origin, queue and six undo entries in memory. Leaving pauses construction and undo. Returning requires `/ai resume`. Unloading a world or restarting clears its queue and undo. `center-x`, `floor-y`, `center-z` apply unless overridden in `world-origins`. Old plans keep their relative coordinates.

`studio-mode: true` only affects a fixed creative world: clear day, stopped time, weather, random ticks and natural mob spawning, with a viewpoint on first join. Auto mode ignores it. Use `online-mode=true`; offline tests require `127.0.0.1`. Keep `events/`, `server-id` and `feedback-cursor.json` private. When cloning a server, give the clone a fresh identity and empty mailbox before connecting it.

### Connection profiles

```sh
node mcp.mjs --install --mode local --dir /srv/paper/plugins/AuroraAiCraft
node mcp.mjs --install --mode ssh --host paper-nas --dir /srv/paper/plugins/AuroraAiCraft --node /usr/bin/node --script /opt/aurora/mcp.mjs --forced
node mcp.mjs --install --mode docker --container paper --dir /data/plugins/AuroraAiCraft
node mcp.mjs --check
```

Choose **one** installation. `--dry-run` prints the selection without connecting or writing. Local discovery checks the script directory, working directory and nearby server directories. Multiple matches require a selection. `--dir` overrides discovery. `--check` reuses the saved profile and verifies the server ID and Paper response. A missing server or conflicting `STUDIO_DIR` stops the check. Run `--install` again to move or change servers.

The profile is in `$XDG_CONFIG_HOME/auroraaicraft/spawnstudio.json` (default `~/.config/auroraaicraft/`). The installer backs up the user OpenCode JSON and sets `mcp.servers.spawnstudio` to `type: local`, a fixed `cwd`, `pool: true` and protocol `2026-07-28`. For commented JSONC or multiple config files, merge the printed entry manually. Keep profiles and credentials outside the repository.

SSH uses an OpenSSH alias, `-T`, strict host verification, key-only batch mode, disabled forwarding and keepalive. Verify the host fingerprint first. Use `IdentityFile` or `--key` with a **path**; `--ssh-config` selects a separate OpenSSH configuration. Keep `from=`, `restrict` and the forced command on the server. With `--forced`, SSH sends `aurora-mcp`; the server sets `STUDIO_DIR` and starts its own Node script. The local script checks the remote identity before forwarding MCP. SSH also works over VPN. Use `docker` or `podman` for `exec -i` without TTY. Run the bridge next to the mailbox with file access shared with Paper. Avoid SMB for live JSON. No RCON, HTTP endpoint or extra port is required.

### Holograms, previews and uploads

```json
{"label":"Workshop","holograms":[{"id":"workshop","x":0.5,"y":3.2,"z":-2.5,"lines":["Workshop","Tools"],"color":"#FFD970","scale":1.2,"shadow":true,"background":"#40000000","billboard":"center","range":48}]}
```

Use top-level `holograms` alone or alongside `cells` or `sections`. MCP `holo` accepts `action: upsert` with the fields above, `list` or `remove` with `id`. IDs use 1–48 lowercase letters, digits, `_` or `-`. Each world and plan allows 64 labels; each label allows 1–8 plain text lines of up to 96 UTF-16 units. Coordinates are relative and may be fractional. Scale: 0.25–4; range: 1–128 blocks; billboard: `center`, `vertical`, `horizontal` or `fixed`. Colors: `#RRGGBB`, background: `#AARRGGBB`. Adventure renders text literally. Native `TextDisplay` entities use the world UUID and label ID; the world PDC restores them after restart or chunk reload. Repeating an identical upsert adds no undo entry. A mixed plan shares one undo step.

`preview` accepts a saved `name` or inline `label` with `cells` and/or `holograms`. Only the owner sees the outline and temporary labels. It reports up to 32,768 block operations in loaded chunks, occupied count and the first 20 collisions. `suggest: true` proposes labels for individual enchanting tables and barrels. Only `/ai approve` builds the preview within 60 seconds. Check commands as a regular player before publishing a hint. Wool boundaries alone do not establish PvP protection.

`upload` takes a new plan `name`, UTF-8 `data` and byte `offset` (start at zero, then use the returned offset). Include lowercase SHA-256 of the entire file as `sha256` on the final chunk. Limit: 65,536 bytes per chunk, 2,048 chunks, 8,000,000 bytes total. Stay in the same connection and guard. A verified JSON file is published atomically in `plans/` on a filesystem supporting hard links. Existing plans are protected. Paper validates plan contents before `preview` or `plan`.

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

Output: `target/AuroraAiCraft-1.3.0.jar`. All world operations run on the Paper main thread.

## License

AuroraAiCraft, including the 1.2.1 JAR, is available under the [PolyForm Noncommercial License 1.0.0](LICENSE). You can download it for free, use it, modify it and share it for noncommercial purposes. Selling the plugin or charging for access to it requires separate permission from the rights holder. When sharing a copy, include the [license terms](https://polyformproject.org/licenses/noncommercial/1.0.0) or their URL and any required notices.
