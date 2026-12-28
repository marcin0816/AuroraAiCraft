<p align="center"><img src="docs/logo.webp" width="180" alt="AuroraAiCraft"></p>

<h1 align="center">AuroraAiCraft</h1>

<p align="center">
  <strong><a href="https://github.com/marcin0816/AuroraAiCraft/releases/download/v1.3.3/AuroraAiCraft-1.3.3.jar">Download JAR 1.3.3</a></strong> &nbsp;|&nbsp;
  <a href="https://github.com/marcin0816/AuroraAiCraft/releases/download/v1.3.3/AuroraAiCraft-1.3.3.zip">ZIP package</a> &nbsp;|&nbsp;
  <a href="#installation">How to use</a> &nbsp;|&nbsp;
  <a href="CHANGELOG.md">What's new</a> &nbsp;|&nbsp;
  <a href="https://github.com/marcin0816/AuroraAiCraft/releases/download/v1.2.1/AuroraAiCraft-1.2.1.jar">Older JAR (1.2.1)</a>
</p>
<p align="center">
  <a href="https://github.com/marcin0816/AuroraAiCraft/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/marcin0816/AuroraAiCraft?label=release&amp;color=038aba"></a>
  <a href="#requirements"><img alt="Paper 1.21.4–26.x" src="https://img.shields.io/badge/Paper-1.21.4%20%E2%80%93%2026.x-0b859f"></a>
  <a href="#requirements"><img alt="Bytecode: Java 21" src="https://img.shields.io/badge/Bytecode-Java_21-7065c2"></a>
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

For the server, install **JAR 1.3.3**. The ZIP package also includes `mcp.mjs`, `automation/feedback.js`, a sample configuration and setup guides in English and Polish. [Release notes and SHA-256 checksums](https://github.com/marcin0816/AuroraAiCraft/releases/tag/v1.3.3).

## Requirements

- **Paper for Minecraft Java Edition**: **1.21.4–1.21.11** with Java **21**, or **26.x** with Java **25**. One JAR for both series. Tested with 1.21.4, 1.21.11, 26.1.2, 26.2, 26.3 and 26.4.1. The [Paper catalog](https://fill.papermc.io/v3/projects/paper) goes from 1.21 to 26.1; there is no 1.24.x series.
- **Node.js 22.22.1 or 24** for `mcp.mjs`. No npm packages needed.
- **OpenCode V2** with MCP support; live chat also needs MCP Events and automation support.
- Online mode requires no additional plugins. Outside `127.0.0.1`, `online-mode=false` requires AuthMe with API v3 and `require-authme: true`.

## Language

The plugin automatically selects Polish or English from the Minecraft client language. Other languages fall back to English. Set `language: pl`, `language: en` or `language: auto` in `config.yml`. In game, use `/ai lang pl`, `/ai lang en` or `/ai lang auto` (`/ai language` also works). One server and one player can switch between both versions without editing files.

## Installation

1. Stop Paper, put `AuroraAiCraft-1.3.3.jar` in `plugins/` and start the server. Paper extracts [`config.yml`](src/main/resources/config.yml), `mcp.mjs`, `automation/feedback.js` and the [demo](src/main/resources/plans/aurora.json) to `plugins/AuroraAiCraft/`. A blank `owner-uuid` disables the plugin on first start. This is expected.
2. Join with `online-mode=true` or configure AuthMe as described below. Look up your player name in Paper's `usercache.json`. Stop the server and enter the corresponding UUID in `owner-uuid`. Set `world` to the name of a test world, or use `auto` with a restricted `allowed-worlds` list. Set `floor-y` to the Y of the ground **block**. See [studio settings](#studio-settings).
3. Start Paper again. Look for `Studio ready` or `Pracownia gotowa` in the console. Try `/ai status` in game. Optional: `/ai start` builds the Aurora demo even without an assistant. Reserve X −27…27, Z −25…32 and Y −1…30 relative to the centre.
4. Choose [local setup](#local-setup) or [SSH](#over-ssh). Run the following `node` commands **on the OpenCode machine**. Then enable [live chat](#live-chat).

### Local setup

From the server directory, using an account with access to Paper's files:

```sh
node plugins/AuroraAiCraft/mcp.mjs --install --local --dir .
node plugins/AuroraAiCraft/mcp.mjs --check
opencode mcp list
```

`--dir` accepts the server or plugin directory, including quoted paths such as `"D:\Games\Test server"`. Run `--install` by itself for the wizard, or `--help` to see the options.

### Over SSH

1. Check `node --version` on the server. The bridge needs read and write access to the same mailbox as Paper. If Paper runs as a `minecraft` service account, run Node as that account, for example via an existing service with a private Unix socket. Keep interactive login disabled for the service account.
2. Copy `mcp.mjs` and `automation/feedback.js` from the same version into a permanent directory on the OpenCode computer. Keep the `automation` subdirectory. Use a source checkout or a file transfer account. An MCP-only key cannot run `scp`.
3. Add an alias in `~/.ssh/config` (Windows: `%USERPROFILE%\.ssh\config`). Substitute your own values. Verify the host fingerprint with the administrator and add it to `known_hosts` before installing.

   ```sshconfig
   Host paper-nas
       HostName nas.example.org
       User studio
       IdentityFile ~/.ssh/aurora-studio-ed25519
       IdentitiesOnly yes
   ```

4. **Forced SSH command**: the alias must accept `aurora-mcp` and start the bridge for the specified directory. From the directory of your local copy:

   ```sh
   node mcp.mjs --install --ssh paper-nas --dir /srv/paper/plugins/AuroraAiCraft
   node mcp.mjs --check
   opencode mcp list
   ```

   **Regular SSH** with shell and mailbox access: replace the first command with `node mcp.mjs --install --mode ssh --host paper-nas --dir /srv/paper/plugins/AuroraAiCraft --node /usr/bin/node`. Answer `no` to the forced command question. See [connection profiles](#connection-profiles).

**Expected in both modes:** `--check` reports `live: true`, matching `bridge` and `plugin` versions (`1.3.3`) and the intended `serverId`. `opencode mcp list` shows `spawnstudio` connected. `listener: false` is normal before enabling live chat. With `world: auto`, coordinates appear when the owner joins. On failure check `plugin: on`, UUID, Paper logs, paths and permissions. Add `--dry-run` to preview installation without connecting or writing.

<details>
<summary>Setting up a dedicated MCP-only key on Linux</summary>

On the OpenCode machine, generate a separate key with `ssh-keygen -t ed25519 -f ~/.ssh/aurora-studio-ed25519`. Choose a new name if the file exists. Load a passphrase-protected key into `ssh-agent`. Send only the `.pub` contents to the administrator.

Example for an unprivileged SSH account `studio` that also runs Paper. The administrator appends **one line** to `~studio/.ssh/authorized_keys`, substituting the client IP address, paths, UUID from `server-id` and public key:

```text
from="192.0.2.10",restrict,command="/usr/bin/env STUDIO_DIR=/srv/paper/plugins/AuroraAiCraft /usr/bin/node /srv/paper/plugins/AuroraAiCraft/mcp.mjs --profile ssh --server-id SERVER_UUID" ssh-ed25519 PUBLIC_KEY
```

Use mode `0700` for `.ssh` and `0600` for `authorized_keys`. For a separate `minecraft` account with login disabled, keep the forced command on the SSH account, e.g. `command="/usr/bin/nc -U /run/aurora-mcp.sock"` for an existing private systemd socket. The service launching Node sets `STUDIO_DIR`, `--profile ssh` and `--server-id`. Restrict access to that socket and keep the service definition out of the SSH account's write access.

</details>

### Upgrading

1. Finish or cancel pending work, pause the existing automation, stop Paper and back up the worlds, JAR, plugin folder and separate SSH script. Keep only the new JAR in `plugins/`.
2. Keep `config.yml`, `plans/`, `server-id` and `feedback-cursor.json`. Existing settings are preserved. Missing keys mean `plugin: on` and a 257×257 area. Add `build-size: 200` for a permanent 200×200 limit. The plugin refreshes recognized, unmodified `mcp.mjs` versions through 1.3.1 on startup. Merge custom changes manually.
3. Update **every standalone copy** of `mcp.mjs`, including the one invoked by the NAS forced command. Replace read-only files as an administrator, preserving ownership, group and SSH restrictions. Start Paper. Run `--install` and `--check` with the new bridge, then reconnect `spawnstudio`. Both versions must be `1.3.3`.
4. Replace the old action in the same subscription using the template below. Resume it and run `/ai doctor`. On rollback, stop Paper and restore the matching JAR, scripts, profile and automation together.

### Live chat

Optional forced SSH reconnect recovery: next to the local `spawnstudio.json`, create `feedback-recovery.json` with `cli` (absolute OpenCode executable path), `directory` (project directory), `automation` (automation ID), `session` (session ID) and `serverId`. Five seconds after relay startup, the relay checks OpenCode's experimental API and resumes this listener only if paused with `The MCP server was removed or disabled.` and `spawnstudio` is connected. Run `node mcp.mjs --recover-feedback` for the same check manually. Remove the recovery file to opt out.

In an OpenCode session with MCP Events and automation support, send:

> Check `spawnstudio.status`. Use exactly one event automation for server `spawnstudio`, event `feedback`, with no expiration. Use the contents of [`automation/feedback.js`](automation/feedback.js) as the `code` action body, targeting this session. Update the existing action if present. Keep the last processed ID for this server. Remove any hardcoded world or origin filter.

Version 1.3.3 requires the action with `claim`. Update or pause legacy actions stored in other OpenCode projects too. On the first shared, current event, Paper lets one watch handle it. A competing 1.3.3 watch automatically stops (`done: true`), keeping its history. A replay on the same watch, a stale message or `--check` leaves the active subscription running.

`/ai doctor` reports the profile, server ID, both versions, world, origin, heartbeat age, listener and last reply. With a subscription it sends a single-use test to the assistant. Only a matching `doctor` response within 60 seconds confirms the round trip. The test leaves blocks, jobs and undo untouched. A connection can exist without an active listener. Heartbeats expire after 25 seconds.

On reconnect the client's cursor takes precedence over `feedback-cursor.json`. The action checks `status`, position and `notes`, skips duplicates and requests older than five minutes, and compares server, player, world UUID, origin, boot and revision. Pass the verified `guard` to all tools except `status`, `notes` and `check`. After an edit, use its returned guard for the next step. `scan` and `say` also accept an older `revision` from the same `boot`, so a new player message never discards an answer. A mismatch or timeout calls for a fresh inspection. Never replay a build automatically.

After you send feedback, **“AI is thinking…”** appears above the hotbar with an elapsed-seconds counter. Build progress replaces it during construction. After each `place` or `plan`, the indicator returns with a fresh timer until the assistant sends its final reply. Interim messages and active tool calls from the assistant keep the wait alive, and brief listener subscription blips are tolerated (60-second grace), so the indicator no longer disappears mid-work. The no-reply timeout is 10 minutes of uninterrupted silence from the last sign of AI activity. A green **“✓ Done”** marks completion.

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
| `/ai size` · `/ai size 200` · `/ai size 120x80` | Shows bounds or chooses a square or rectangle for this world. |
| `/ai size reset` | Restores the configured size. |
| `/ai doctor` | Tests the connection, subscription and assistant response. |
| `/ai approve` · `/ai reject` | Accepts or discards the current private preview. |
| `/ai lang pl`, `/ai lang en`, `/ai lang auto` | Selects the plugin language. |
| `/ai timelapse` · `/ai timelaps` | Plays the latest timelapse (20 s by default). Only you see it — the world is unchanged. |
| `/ai timelapse 30` · `/ai timelapse orbit` · `/ai timelapse #2 15 orbit` | Plays in a chosen duration (2–120 s), with an orbiting camera, or recording `#2`. |
| `/ai timelapse list` · `/ai timelapse stop` · `/ai timelapse on` · `/ai timelapse off` | Lists saved recordings, stops playback and toggles automatic recording. |

### Build timelapses

Aurora automatically records the build timeline while placing blocks for you (`timelapse: true` in `config.yml`). Recordings are stored in `plugins/AuroraAiCraft/timelapses/<world>/` as compressed GZIP JSON files, keeping the 12 latest per world. AI thinking pauses longer than 2 seconds are compressed to 0.25 s in the recording so the clip has no dead air.

Once a build finishes, run **`/ai timelapse`**. The plugin briefly hides the built positions only on your client and replays the build step by step using block-change packets. The server world, containers, undo history and other players are never modified. When playback ends, on `/ai timelapse stop`, on leaving or on plugin disable, your normal view is restored. Add `orbit` for an aerial orbiting camera that returns you to your starting position. Recordings survive a server restart, and the GZIP JSON files can also be processed externally.

With ordinary chat forwarding enabled, you can also type `stop`, `resume`, `undo` and feedback without `/ai`. Leaving the game or changing worlds pauses work. Use `/ai resume` after returning.

## Chat and permissions

With `forward-chat: true` or `/ai on`, the plugin intercepts **all ordinary chat** from the player identified by `owner-uuid` in the configured world. It handles commands such as `stop` locally and sends other messages to OpenCode as build feedback. It does not forward other players' chat.

The assistant receives the message text, player name and UUID, world name and UUID, position, targeted block and request context. It receives **no rank or permission data**, so it cannot distinguish an administrator from a regular player.

- Never type passwords, addresses, personal data or other secrets into chat.
- Use a test server and a dedicated world; do not enable chat forwarding on a public server.
- Use `/ai off` to stop forwarding ordinary chat. With the default `forward-chat: false`, use `/ai <feedback>` to send a message.

## Studio settings

```yaml
plugin: on            # off disables the entire plugin after restart
build-size: 200       # 1–401 per side, e.g. 160x80
language: auto         # auto | pl | en
owner-uuid: ''        # owner's UUID on this server
require-authme: false # true also requires AuthMe login
world: auto           # or a fixed world name
allowed-worlds: []    # empty permits all worlds selected by world
world-origins: {}     # example: {island: [120, 71, -40]}
center-x: 0
center-z: 0
floor-y: 63           # surface block Y, not the player's feet
blocks-per-tick: 12   # 1–150 cells per tick
timelapse: true       # record build timelapses for /ai timelapse
forward-chat: false   # only /ai by default
studio-mode: false
```

**Disable:** set `plugin: off` on the first line and restart Paper. Keep the JAR and plans in place. The plugin skips `/ai`, chat and task registration and does not process MCP requests. An external Node process may stay connected. Set `plugin: on` and restart Paper to re-enable it. `/ai off` only controls ordinary chat forwarding.

**Area:** `build-size` sets both the initial size and the limit. `200` means −100…99 inclusive on X and Z. `160x80` means X −80…79 and Z −40…39. The owner can shrink or expand up to the limit while idle. `/ai size` changes invalidate an earlier preview and last until world unload or restart. If undo requires a larger area, use `/ai size reset`. The area restricts direct plugin edits; water, lava and fire follow game physics.

`auto` checks the owner's actual world on join, world change and `/ai`. Each loaded world has its own origin, queue and six undo entries in memory. Leaving pauses construction and undo. Returning requires `/ai resume`. Unloading a world or restarting clears its queue and undo. `center-x`, `floor-y`, `center-z` apply unless overridden in `world-origins`. Old plans keep their relative coordinates.

**AuthMe (source build):** register and secure the owner's account in AuthMe first. Use the UUID from this server and set `require-authme: true`. The plugin requires both a login event for the owner's current connection and confirmation from the AuthMe API. Logging out pauses building. After logging in again, use `/ai resume`. Aurora disables itself if AuthMe is unavailable in this mode. Offline tests without AuthMe still require `127.0.0.1`.

`studio-mode: true` only affects a fixed creative world: clear day, stopped time, weather, random ticks and natural mob spawning, with a viewpoint on first join. Auto mode ignores it. Keep `events/`, `server-id` and `feedback-cursor.json` private. When cloning a server, give the clone a fresh identity and empty mailbox before connecting it.

### Connection profiles

```sh
node mcp.mjs --install --local --dir /srv/paper
node mcp.mjs --install --ssh paper-nas --dir /srv/paper/plugins/AuroraAiCraft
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

`preview` accepts a saved `name` or inline `label` with `cells` and/or `holograms`. Only the owner sees the outline and temporary labels. It reports up to 40,000 block operations in loaded chunks, occupied count and the first 20 collisions. `suggest: true` proposes labels for individual enchanting tables and barrels. Only `/ai approve` builds the preview within 60 seconds. Check commands as a regular player before publishing a hint. Wool boundaries alone do not establish PvP protection.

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
- Bounds: X/Z from `status.buildArea`, Y from −8 to 128 around the centre. Limits: 80 stages, 150,000 cells, 1024 block states, 8 MB per file. File names: 1–48 characters from `a-z`, `0-9`, `_`, `-`, plus `.json`.
- `place` accepts `label` and `cells` directly. With `interrupt: true` it inserts a correction before the rest of a paused build. The project remains paused afterwards. `control` accepts `pause`, `resume`, `undo` or `cancel`.
- `scan` reads up to 40,000 blocks (one 200×200 layer). Split larger reads into parts. The result contains `palette` and `runs` as `[index, count]`. X changes first, then Z, then Y. `status` returns the actual `origin`, plus relative `position` and `target`.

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

Requires Maven and JDK 21 or newer. Output: `target/AuroraAiCraft-1.3.3.jar`. All world operations run on the Paper main thread.

## License

AuroraAiCraft is available under the [PolyForm Noncommercial License 1.0.0](LICENSE). You can download it for free, use it, modify it and share it for noncommercial purposes. Selling the plugin or charging for access to it requires separate permission from the rights holder. When sharing a copy, include the [license terms](https://polyformproject.org/licenses/noncommercial/1.0.0) or their URL and any required notices.
