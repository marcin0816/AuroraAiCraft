import test from 'node:test';
import assert from 'node:assert/strict';
import {execFileSync, spawn} from 'node:child_process';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import {createInterface} from 'node:readline';
import {fileURLToPath} from 'node:url';

const source = fileURLToPath(new URL('../mcp.mjs', import.meta.url));

function sandbox(t) {
    const root = fs.mkdtempSync(path.join(os.tmpdir(), 'MCP studio '));
    t.after(() => fs.rmSync(root, {recursive: true, force: true, maxRetries: 3}));
    return root;
}

test('a relocated bridge uses its own plugin directory regardless of OpenCode cwd', t => {
    const root = sandbox(t);
    const plugin = path.join(root, 'Serwer testowy', 'plugins', 'AuroraAiCraft');
    fs.mkdirSync(plugin, {recursive: true});
    const copy = path.join(plugin, 'mcp.mjs');
    fs.copyFileSync(source, copy);
    const check = () => execFileSync(process.execPath, [copy, '--check'], {
        cwd: root, encoding: 'utf8', env: {...process.env, STUDIO_DIR: ''}
    }).trim();
    assert.equal(check(), path.join(os.homedir(), 'Desktop', 'SpawnStudio', 'plugins', 'AuroraAiCraft'));
    fs.writeFileSync(path.join(plugin, 'config.yml'), 'world: test');
    assert.equal(check(), plugin);
});

test('reconnect replays only newer chat events, preserving Polish text and coordinates', {timeout: 6000}, async t => {
    const root = sandbox(t);
    const events = path.join(root, 'events');
    fs.mkdirSync(events);
    const previous = Date.now() - 3000;
    const message = {player: 'Builder', text: 'Więcej światła', context: {target: [5, 2, -3]}};
    for (const id of [previous, previous + 1]) {
        fs.writeFileSync(path.join(events, `${id}.json`), JSON.stringify(message));
    }
    const child = spawn(process.execPath, [source], {env: {...process.env, STUDIO_DIR: root}});
    const lines = createInterface({input: child.stdout})[Symbol.asyncIterator]();
    const send = (id, method, params) => child.stdin.write(JSON.stringify({jsonrpc:'2.0', id, method, params}) + '\n');
    const read = async () => JSON.parse((await lines.next()).value);
    try {
        send(1, 'events/stream', {name:'feedback', cursor:String(previous)});
        assert.equal((await read()).method, 'notifications/events/active');
        const event = await read();
        assert.equal(event.params.eventId, String(previous + 1));
        assert.deepEqual(event.params.data, message);
        assert.equal((await read()).method, 'notifications/events/heartbeat');
        send(2, 'tools/call', {name:'place', arguments:{label:'test', cells:[[0, 0, 0, 'stone']]}});
        assert.equal((await read()).result.isError, true);
        assert.deepEqual(fs.readdirSync(path.join(root, 'requests')), []);
    } finally {
        child.stdin.end();
        child.kill();
    }
});
