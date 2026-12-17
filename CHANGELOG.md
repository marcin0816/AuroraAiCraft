# Changelog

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
