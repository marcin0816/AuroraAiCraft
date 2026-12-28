# Changelog

## [1.3.3](https://github.com/marcin0816/AuroraAiCraft/releases/tag/v1.3.3) - 2026-12-28

- **Build timelapses (`/ai timelapse`):** Aurora records block placements automatically during builds and corrections, compresses AI thinking pauses, and saves the last 12 clips per world as GZIP JSON in `timelapses/<world>/`. `/ai timelapse` replays a clip using packets visible only to you (with optional `orbit` camera, custom duration 2–120 s and `list`/`stop`/`on`/`off`), restoring your real view afterwards without ever modifying the world or touching `undo`. Toggle recording with `timelapse: true` in `config.yml`.
- **Reliable thinking indicator and connection handling:** Interim `say(thinking: true)`, tool calls and `scan`/`preview` now count as AI activity, with a 10-minute silence limit instead of a 5-minute total cap. `wait.lost` requires 60 seconds of continuous listener loss instead of one tick, and an incoming `say(thinking: true)` always reactivates the indicator. The bridge keeps `listener.json` subscription through stream-restart gaps up to 4 s (Paper also keeps subscription state for 25 s while `bridge.json` stays alive) and sends event-stream heartbeats every 5 s with `heartbeatMs: 15000`.
- **Resilient replies and longer bridge timeouts:** `say`, `scan` and `holo list` accept an older revision from the same `boot`, so a new player message cannot discard an in-flight answer or interrupt read-only checks. Late answers do not clear a newer pending indicator. Bridge request timeout increased to 25 s (`expires` 20 s) with late-reply cleanup, and feedback claims and queued-event max age increased from 120 s to 300 s. Standalone `mcp.mjs` 1.3.2 relay compatibility is preserved during staged upgrades.
- **AuthMe and offline-mode servers:** Optional AuthMe API v3 integration (`require-authme: true`). When enabled, access requires the owner UUID plus an active AuthMe login on that exact connection; logging out, quitting or disabling AuthMe stops the session and build. Offline-mode servers bound outside `127.0.0.1` must use AuthMe. Soft dependency declared in `paper-plugin.yml`.
- Verified with 73 Java tests and 16 Node tests.

## [1.3.2](https://github.com/marcin0816/AuroraAiCraft/releases/tag/v1.3.2) - 2026-12-26

- Group Java classes and tests by responsibility: build, config, feedback, i18n and model. The Paper entry point is unchanged.
- Optional forced SSH reconnect recovery resumes the configured OpenCode feedback listener after MCP removal or disablement. See the live chat section in the README for `feedback-recovery.json` and `--recover-feedback`. `/ai doctor` remains diagnostic.
- Keep saved 1.3.1 SSH relays working during upgrades. Back up your installation, replace the JAR, update standalone `mcp.mjs` copies and rerun `--install` and `--check`. Keep existing configuration, plans and server identity.

## [1.3.1](https://github.com/marcin0816/AuroraAiCraft/releases/tag/v1.3.1) - 2026-12-26

- One Java 21 JAR targets Paper 1.21.4–1.21.11 (Java 21) and Paper 26.x (Java 25).
- `plugin: off` disables the plugin at startup. Existing configurations default to on. `/ai off` still controls chat forwarding only.
- New installations use `build-size: 200`. Choose a square or a rectangle from 1 to 401 blocks per side. Existing configurations without the setting keep 257×257. `/ai size`, `/ai size 120x80` and `/ai size reset` (Polish: `/ai obszar`) apply per loaded world. The server validates edits, repairs, undo, holograms, scans and previews against the active area. MCP `status` reports `buildArea`.
- `scan` and `preview` now fit one 200×200 layer (40,000 blocks). Plans retain the 150,000 block limit.
- The bundled `automation/feedback.js` action claims current feedback and `/ai doctor` probes on Paper. Competing 1.3.1 watches stop automatically after a confirmed duplicate, preserving history. Replays on the same watch and diagnostic connections do not retire it.
- `node mcp.mjs --help`, `--install --local --dir <server>` and `--install --ssh <alias> --dir <remote-plugin-directory>` simplify setup. Updated Polish and English guides cover regular SSH, restricted keys and private sockets.

**Upgrade:** Back up the server and profile, replace the JAR, update standalone scripts and the saved OpenCode action, then reconnect and check both versions. Known unmodified bridge copies through 1.3.0 upgrade automatically when writable. Keep `config.yml`, `plans/`, server identity and feedback cursor. Pause any legacy watches that do not use `claim`.

Verified with 66 Java tests and 13 Node tests, plus isolated player sessions on Paper 1.21.4, 1.21.11, 26.1.2, 26.2, 26.3 and 26.4.1. Paper 26.4.1 also covered two concurrent SSH connections, reconnect, 40,000-block scan and preview, world changes, guarded undo, uploads and restart.

## [1.3.0](https://github.com/marcin0816/AuroraAiCraft/releases/tag/v1.3.0) - 2026-12-25

### Worlds and guarded actions

- `world: auto` follows the authorized player, waits offline, and honors `allowed-worlds`. A named world remains fixed mode; `world-origins` can override `center-x`/`floor-y`/`center-z` per world. Each world keeps its own queue and undo; leaving pauses work without transferring or resuming it.
- Requests carry `serverId`, player and world UUIDs, `origin`, `boot` and `revision` (exposed as `guard`). Paper rechecks live state on execution, so delayed requests after a world or identity change are rejected.
- `/ai doctor` distinguishes MCP connection, active listener, signal age and a nonce-confirmed AI reply, without changing blocks. Reconnect resumes from the last event ID without replaying builds.

### Connection profiles

- `mcp.mjs --install` / `--check` support local, SSH (including forced-command relay), Docker and Podman profiles, installation discovery with explicit choice, saved profiles and server-ID pinning. A failed check never silently falls back to another server.
- Forced SSH profiles verify the remote server identity and directory before forwarding MCP stdio.

### Holograms, preview and uploads

- Native Paper `TextDisplay` holograms via MCP `holo` (`upsert`/`list`/`remove`) and optional plan `holograms`: fractional relative coordinates, multiline plain text, color, scale, shadow, background, billboard and range. World PDC restores labels after restart and chunk reload; upserts are idempotent and undoable.
- Owner-only `preview` with outline, block count, collisions and suggested labels; only `/ai approve` builds it within 60 seconds.
- `upload` transfers new plans in checkpointed UTF-8 chunks with byte offsets, SHA-256, size limits and atomic publication; existing plan names are protected.

### Updating from 1.2.1

Stop Paper, back up worlds/JAR/plugin folder and every standalone `mcp.mjs` (including the NAS forced-command copy), replace the JAR, keep `config.yml`/`plans/`, rerun `--install`/`--check`, and replace the automation action with `automation/feedback.js` in the same subscription. Roll back JAR, scripts, profile and automation together.

**Supported versions: Paper 26.4.1, Java 25, Node.js 22.22.1 or 24, OpenCode V2.**

Tested with 61 Java tests, 10 Node bridge tests, and isolated Paper 26.4.1 integration checks covering world changes during builds, SSH disconnect/reconnect, duplicate events, stale guards, repeated `upsert`, chunk reload, restart, preview approval and hologram undo.

## [1.2.1](https://github.com/marcin0816/AuroraAiCraft/releases/tag/v1.2.1) - 2026-12-17

### Blocks, mechanisms and items

- `place` and JSON plans support `lava`, `fire`, `soul_fire`, `enchanting_table`, `daylight_detector`, `comparator`, `hopper`, `smoker`, `chest`, `barrel`, `dispenser` and `spawner`.
- Optional container inventories (`items`) and spawner animals (`mob`) are validated before building. Slots, stack sizes, fuel and per-plan limits apply.
- Existing block entities are preserved. Undo protects containers whose contents changed.
- Fences, panes and bars connect automatically. `/ai fences` (PL: `/ai plotki`, `/ai płotki`) repairs existing connections; `reconnect` works in plans and supports undo.
- `scan({details: true})` returns container items and spawner types for up to 256 blocks.

### Reliability and interface

- The thinking indicator returns after each `place` or `plan`, shows **✓ Done** / **✓ Gotowe** on completion, and construction time does not count toward the five-minute reply timeout.
- `state.json` writes retry transient Windows file locks with bounded backoff on the mailbox I/O thread. Atomic replacement and the previous valid snapshot are preserved; persistent failures log the exception class.
- Plugin and bridge version 1.2.1. Untouched `mcp.mjs` copies from 1.0.1, 1.1.0, 1.1.1 and 1.2.0 are refreshed automatically.

### Updating from 1.2.0 or 1.1.x

Stop Paper, replace the JAR in `plugins/` and start Paper. `config.yml` is preserved. Reconnect `spawnstudio` in OpenCode to load the new tool descriptions.

**Supported versions: Paper 26.4, Java 25, Node.js 24, OpenCode V2.** No additional server plugins, WorldEdit, RCON, extra ports or API keys are required.

Tested on Paper 26.4 build 67 with Java 25. 36 Java tests and 2 Node bridge tests pass, plus isolated Paper/Minecraft checks for validation, fences, undo, protected inventories, cooked-food transport and flowing lava.

## [1.1.0](https://github.com/marcin0816/AuroraAiCraft/releases/tag/v1.1.0) - 2026-12-16

- Bilingual Polish and English plugin messages, command aliases, validation errors and plan stage names (`labelEn`). `language: auto` follows the Minecraft client language.
- Animated **“AI is thinking…” / “AI myśli…”** indicator with an elapsed-seconds counter after in-game feedback; build progress replaces it during construction. The MCP `say` tool accepts `thinking: true` for an interim reply.
- English documentation, Polish and English demo GIFs, logo and refreshed screenshots.
- Localized MCP tool descriptions and server metadata at 1.1.0.
- Upgrading keeps `config.yml`; bundled `mcp.mjs` and the demo plan are refreshed only when they are untouched copies from 1.0.1.

## [1.0.1](https://github.com/marcin0816/AuroraAiCraft/releases/tag/v1.0.1) - 2026-12-16

- Renamed the plugin, JAR and data directory to **AuroraAiCraft** (`plugins/AuroraAiCraft/`).
- Kept the `spawnstudio` MCP connection and the `/ai` command. Migration steps cover moving the old data directory and re-running `mcp.mjs --install`.
- Included live building, assistant chat, pause/correction/undo and the Aurora demo project.

## [1.0](https://github.com/marcin0816/AuroraAiCraft/releases/tag/v1.0) - 2026-12-16

- Initial release: live building on Paper 26.4, in-game feedback with player position and targeted block, pause, corrections and undo.
- Eight-stage **Aurora** demo project and a local stdio MCP bridge for OpenCode.
- Tested on Paper 26.4 build 67 with Java 25; 12 Java tests and 2 Node.js tests.
