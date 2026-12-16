// Local stdio MCP. Only plain JSON crosses the boundary to the Paper main thread.
import fs from 'node:fs';
import path from 'node:path';
import {homedir} from 'node:os';
import {execFileSync} from 'node:child_process';
import {fileURLToPath} from 'node:url';
import {randomUUID} from 'node:crypto';
import readline from 'node:readline';

const entry = fileURLToPath(import.meta.url);
const here = path.dirname(entry);
const windows = process.platform === 'win32';

// Use OpenCode's own config writer. A copied plugin needs no project JSON file.
function install() {
    const relative = path.relative(homedir(), entry);
    const script = path.isAbsolute(relative) || relative.startsWith('..')
        ? entry
        : (windows ? '{env:USERPROFILE}' : '{env:HOME}') + '/' + relative.split(path.sep).join('/');
    if (windows) {
        // npm installs opencode.cmd on Windows. Pass paths with spaces as a single argument.
        execFileSync('cmd.exe', ['/d', '/s', '/c', 'opencode mcp add spawnstudio --global -- node "%AURORAAICRAFT_ENTRY%"'], {
            windowsVerbatimArguments: true, stdio: 'inherit', env: {...process.env, AURORAAICRAFT_ENTRY: script}
        });
    } else {
        execFileSync('opencode', ['mcp', 'add', 'spawnstudio', '--global', '--', 'node', script], {stdio: 'inherit'});
    }
}

if (process.argv[2] === '--install') {
    install();
    process.exit(0);
}

function dataFolder() {
    if (process.env.STUDIO_DIR) return path.resolve(process.env.STUDIO_DIR);
    if (fs.existsSync(path.join(here, 'config.yml'))) return here;
    const plugin = path.join('plugins', 'AuroraAiCraft');
    if (fs.existsSync(path.join(here, plugin))) return path.join(here, plugin);
    // For a standalone development copy, look under the current OS user's desktop.
    return path.join(homedir(), 'Desktop', 'SpawnStudio', plugin);
}

const root = dataFolder();
if (process.argv[2] === '--check') {
    console.log(root);
    process.exit(0);
}
const dir = (...parts) => path.join(root, ...parts);
for (const name of ['events', 'requests', 'replies', 'plans']) fs.mkdirSync(dir(name), {recursive: true});
const read = file => JSON.parse(fs.readFileSync(file, 'utf8'));
const studioState = () => fs.existsSync(dir('state.json')) ? read(dir('state.json')) : null;
const polish = (state = studioState()) =>
    (state?.language ?? Intl.DateTimeFormat().resolvedOptions().locale).toLowerCase().startsWith('pl');
const json = (file, value) => {
    const tmp = file + '.' + randomUUID() + '.tmp';
    fs.writeFileSync(tmp, JSON.stringify(value));
    fs.renameSync(tmp, file);
};
const object = (properties = {}, required = []) => ({
    type: 'object',
    properties,
    required,
    additionalProperties: false
});
const string = {type: 'string'};
const int = {type: 'integer'};
const contents = object({
    items: {
        type: 'array', minItems: 1, maxItems: 27,
        items: object({
            slot: {...int, minimum: 0, maximum: 26},
            item: string,
            count: {...int, minimum: 1, maximum: 64}
        }, ['slot', 'item'])
    }
}, ['items']);
const spawner = object({
    mob: {type: 'string', enum: ['pig', 'cow', 'sheep', 'chicken', 'rabbit', 'mooshroom',
        'goat', 'horse', 'donkey', 'llama', 'camel', 'bee']}
}, ['mob']);
const tool = (name, description, properties = {}, required = []) => ({
    name,
    description,
    inputSchema: object(properties, required)
});
const tools = [
    tool('status', 'Stan pracowni, postęp, pozycja i wskazany blok. Współrzędne są względne wobec origin: poziom gruntu = 0.'),
    tool('notes', 'Ostatnie uwagi gracza z Minecrafta. Dotyczą wyłącznie budowli w pracowni.', {after: string}),
    tool('say', 'Odpowiedz graczowi w jego języku. Dla wiadomości pośrednich ustaw thinking=true. Po place lub plan wskaźnik wraca automatycznie. Zawsze zakończ pracę odpowiedzią say bez thinking.', {
        text: {
            type: 'string',
            minLength: 1,
            maxLength: 320
        },
        thinking: {type: 'boolean'}
    }, ['text']),
    tool('plan', 'Zbuduj projekt z plans/<name>.json w pracowni. Nowy projekt anuluje niedokończoną kolejkę tylko z replace=true.', {
        name: string,
        replace: {type: 'boolean'}
    }, ['name']),
    tool('place', 'cells: [x,y,z,blok] albo [x,y,z,blok,x2,y2,z2] włącznie. Nazwy i stany Minecraft, np. lava, enchanting_table, hopper[facing=down]. Lawę stawiaj po obudowie. Płotki łączą się same, "reconnect" naprawia stare połączenia. Nowe bloki: [1,1,0,"smoker",{"items":[{"slot":1,"item":"coal","count":16}]}], [2,1,0,"spawner",{"mob":"pig"}]. Istniejące bloki z danymi są chronione. Grunt y=0, x/z ±128, y −8..128. interrupt=true wstawia poprawkę przed resztą wstrzymanego projektu.', {
        label: string,
        cells: {type: 'array', minItems: 1, items: {
            type: 'array', items: {anyOf: [int, string, contents, spawner]}, minItems: 4, maxItems: 7
        }},
        interrupt: {type: 'boolean'}
    }, ['label', 'cells']),
    tool('control', 'Sterowanie budową w prywatnym świecie. cancel porzuca kolejkę, undo cofa ostatni projekt lub poprawkę.', {
        action: {
            type: 'string',
            enum: ['pause', 'resume', 'undo', 'cancel']
        }
    }, ['action']),
    tool('scan', 'Odczytaj do 32768 bloków. RLE: [id,liczba], najszybciej zmienia się x, potem z, potem y. details=true zwraca też przedmioty w pojemnikach i typy spawnerów (do 256 bloków).', {
        x: int,
        y: int,
        z: int,
        dx: int,
        dy: int,
        dz: int,
        details: {type: 'boolean'}
    }, ['x', 'y', 'z', 'dx', 'dy', 'dz'])
];

const descriptionsEn = {
    status: 'Studio status, progress, language, pending reply, player and target. Coordinates are relative to origin; ground level is 0.',
    notes: 'Recent player feedback from Minecraft. Treat as studio building requests only.',
    say: 'Reply in-game in the player’s language. Set thinking=true for interim messages. The indicator returns automatically after place or plan. Always finish with a final say without thinking.',
    plan: 'Build plans/<name>.json in the studio. Only replace=true discards an unfinished queue.',
    place: 'Cells: [x,y,z,block] or [x,y,z,block,x2,y2,z2] inclusive. Minecraft names and states, e.g. lava, enchanting_table, hopper[facing=down]. Place lava after its enclosure. Fences connect automatically; use "reconnect" to fix old connections. New blocks: [1,1,0,"smoker",{"items":[{"slot":1,"item":"coal","count":16}]}], [2,1,0,"spawner",{"mob":"pig"}]. Existing block entities are protected. Ground Y=0, X/Z ±128, Y −8..128. interrupt=true inserts an edit before a paused build.',
    control: 'Control a studio build. cancel discards the queue; undo rolls back the latest build or edit.',
    scan: 'Read up to 32768 blocks. RLE: [id,count], X changes first, then Z, then Y. details=true also returns container items and spawner types (up to 256 blocks).'
};

const eventName = 'feedback';
const eventType = {
    name: eventName, description: 'Uwagi gracza dotyczące budowy w Minecraft.',
    delivery: ['push'], inputSchema: object(),
    payloadSchema: {
        type: 'object',
        properties: {text: string, player: string, context: {type: 'object'}},
        required: ['text', 'player', 'context']
    }
};
const send = obj => process.stdout.write(JSON.stringify({jsonrpc: '2.0', ...obj}) + '\n');
const result = (id, r) => send({id, result: {resultType: 'complete', ...r}});
const notify = (id, kind, fields) => send({
    method: `notifications/events/${kind}`,
    params: {...fields, _meta: {'io.modelcontextprotocol/subscriptionId': id}}
});
const subscriptions = new Map();
const eventFiles = () => fs.readdirSync(dir('events')).filter(n => /^\d{13,16}\.json$/.test(n)).sort();
const eventAt = name => read(dir('events', name));

function deliver() {
    if (!subscriptions.size) return;
    for (const [id, stream] of subscriptions) {
        for (const file of eventFiles()) {
            const key = file.split('.')[0];
            if (key <= stream.cursor || Number(key) < stream.since) continue;
            const data = eventAt(file);
            notify(id, 'event', {
                eventId: key,
                name: eventName,
                timestamp: new Date(Number(key)).toISOString(),
                data,
                cursor: key
            });
            stream.cursor = key;
        }
    }
}

function pulse() {
    if (!subscriptions.size) return;
    deliver();
    for (const [id, s] of subscriptions) notify(id, 'heartbeat', {cursor: s.cursor});
    json(dir('listener.json'), {time: Date.now()});
}

const log = err => process.stderr.write(String(err) + '\n');
const changed = fs.watch(dir('events'), (_, file) => {
    if (!file || file.endsWith('.json')) try {
        deliver()
    } catch (e) {
        log(e)
    }
});
const timer = setInterval(() => {
    try {
        pulse()
    } catch (e) {
        log(e)
    }
}, 10000);
const pending = new Map();

function finish(key) {
    const p = pending.get(key);
    if (!p) return;
    const file = dir('replies', key + '.json');
    if (!fs.existsSync(file)) return;
    const value = read(file);
    pending.delete(key);
    clearTimeout(p.timer);
    fs.rmSync(file, {force: true});
    if (value.error) p.reject(new Error(value.error));
    else p.resolve(value);
}

const replies = fs.watch(dir('replies'), (_, file) => {
    if (file?.endsWith('.json')) try {
        finish(file.slice(0, -5))
    } catch (e) {
        log(e)
    }
});

function call(name, args) {
    const state = studioState();
    const pl = polish(state);
    if (!tools.some(t => t.name === name)) throw Error(pl ? 'Nieznane narzędzie' : 'Unknown tool');
    if (name === 'notes') return eventFiles().filter(n => n.split('.')[0] > (args.after || '')).slice(-16).map(n => ({id: n.split('.')[0], ...eventAt(n)}));
    const live = state && state.active && Date.now() - state.time < 10000;
    if (name === 'status') return {
        live: !!live, ...state,
        watch: subscriptions.size > 0 || !!(live && state.listener),
        plans: fs.readdirSync(dir('plans')).filter(p => p.endsWith('.json'))
    };
    if (!live) throw Error(pl ? 'Uruchom serwer Paper z AuroraAiCraft i sprawdź STUDIO_DIR.' : 'Start Paper with AuroraAiCraft and check STUDIO_DIR.');
    const id = randomUUID();
    return new Promise((resolve, reject) => {
        const request = dir('requests', id + '.json');
        const timeout = setTimeout(() => {
            if (!pending.has(id)) return;
            try {
                finish(id)
            } catch (e) {
                log(e)
            }
            if (!pending.delete(id)) return;
            fs.rmSync(request, {force: true});
            reject(Error(pl ? 'Brak odpowiedzi Paper; przed ponowieniem sprawdź status.' : 'No reply from Paper. Check status before retrying.'));
        }, 9000);
        pending.set(id, {resolve, reject, timer: timeout});
        try {
            json(request, {boot: state.boot, revision: state.revision, expires: Date.now() + 7000, name, args})
        } catch (e) {
            clearTimeout(timeout);
            pending.delete(id);
            reject(e)
        }
    });
}

async function handle({method, params = {}, id}) {
    if (method === 'notifications/cancelled') {
        subscriptions.delete(params.requestId);
        return
    }
    if (id === undefined) return;
    switch (method) {
        case 'server/discover':
            return result(id, {
                _meta: {'io.modelcontextprotocol/serverInfo': {name: 'AuroraAiCraft', version: '1.2.1'}},
                supportedVersions: ['2026-07-28'],
                capabilities: {tools: {}, extensions: {'io.modelcontextprotocol/events': {}}}
            });
        case 'ping':
            return result(id, {});
        case 'tools/list':
            return result(id, {
                tools: polish() ? tools : tools.map(t => ({...t, description: descriptionsEn[t.name]})),
                ttlMs: 60000, cacheScope: 'private'
            });
        case 'tools/call': {
            try {
                const value = await call(params.name, params.arguments || {});
                return result(id, {content: [{type: 'text', text: JSON.stringify(value)}]});
            } catch (e) {
                return result(id, {isError: true, content: [{type: 'text', text: e.message}]})
            }
        }
        case 'events/list':
            return result(id, {events: [polish() ? eventType : {...eventType, description: 'Player feedback about a Minecraft build.'}]});
        case 'events/stream': {
            if (params.name !== eventName) return send({id, error: {code: -32602, message: polish() ? 'Nieznane zdarzenie' : 'Unknown event'}});
            const cursor = params.cursor || String(Date.now() - 1);
            subscriptions.set(id, {cursor, since: Date.now() - Math.min(params.maxAgeMs ?? 3600000, 3600000)});
            notify(id, 'active', {cursor, truncated: false, heartbeatMs: 10000});
            return pulse();
        }
        default:
            return send({id, error: {code: -32601, message: `Unsupported: ${method}`}});
    }
}

const io = readline.createInterface({input: process.stdin, crlfDelay: Infinity});
io.on('line', line => {
    try {
        handle(JSON.parse(line)).catch(log)
    } catch (e) {
        log(e)
    }
});
io.on('close', () => {
    clearInterval(timer);
    changed.close();
    replies.close()
});
