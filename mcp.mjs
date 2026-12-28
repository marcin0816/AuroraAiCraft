// Local stdio MCP. Only plain JSON crosses the boundary to the Paper main thread.
import fs from 'node:fs';
import path from 'node:path';
import {homedir} from 'node:os';
import {execFile, spawn} from 'node:child_process';
import {promisify} from 'node:util';
import {fileURLToPath} from 'node:url';
import {createHash, randomUUID} from 'node:crypto';
import readline from 'node:readline';

const entry = fileURLToPath(import.meta.url);
const here = path.dirname(entry);
const windows = process.platform === 'win32';
const version = '1.3.3';
const read = file => JSON.parse(fs.readFileSync(file, 'utf8').replace(/^\uFEFF/, ''));
const json = (file, value) => {
    const tmp = file + '.' + randomUUID() + '.tmp';
    try {
        fs.writeFileSync(tmp, JSON.stringify(value, null, 2) + '\n', {mode: 0o600, flag: 'wx'});
        fs.renameSync(tmp, file);
    } finally {
        fs.rmSync(tmp, {force: true});
    }
};
const configHome = process.env.XDG_CONFIG_HOME || path.join(homedir(), '.config');
const profilePath = path.join(configHome, 'auroraaicraft', 'spawnstudio.json');
const args = process.argv.slice(2);
if (args.includes('--help') || args.includes('-h')) {
    console.log(`AuroraAiCraft ${version} — konfiguracja / setup
  node mcp.mjs --install                       kreator / wizard
  node mcp.mjs --install --local [--dir <server-or-plugin-directory>]
  node mcp.mjs --install --ssh <alias> --dir <remote-plugin-directory> [--key <path>]
  node mcp.mjs --check                         test zapisanego profilu / test saved profile
  --dry-run                                    bez zapisu i połączenia / no writes or connection
--ssh: wymuszona komenda SSH / forced command. Zwykłe SSH / regular SSH:
  node mcp.mjs --install --mode ssh --host <alias> --dir <path> --node /usr/bin/node
  node mcp.mjs --install --mode docker --container <name> --dir <path>
Nasłuch / listener: automation/feedback.js • /ai doctor`);
    process.exit(0);
}
const option = key => {
    const i = args.indexOf('--' + key);
    if (i < 0) return undefined;
    if (!args[i + 1] || args[i + 1].startsWith('--')) throw Error('Missing value / Brak wartości: --' + key);
    return args[i + 1];
};
const plugin = path.join('plugins', 'AuroraAiCraft');
const configured = dir => fs.existsSync(path.join(dir, 'config.yml')) && fs.existsSync(path.join(dir, 'mcp.mjs'));
const explicitDir = () => option('dir') || process.env.STUDIO_DIR;

function candidates() {
    if (explicitDir()) {
        const selected = path.resolve(explicitDir());
        const nested = path.join(selected, plugin);
        return [!configured(selected) && configured(nested) ? nested : selected];
    }
    if (path.basename(here).toLowerCase() === 'auroraaicraft' && path.basename(path.dirname(here)) === 'plugins'
        && !configured(here)) throw Error('Missing config.yml / Brak config.yml: ' + here);
    const roots = [here, path.join(here, plugin)];
    const cwd = process.cwd();
    roots.push(cwd, path.join(cwd, plugin));
    for (const dir of fs.readdirSync(cwd, {withFileTypes: true})) {
        if (dir.isDirectory() && !dir.name.startsWith('.')) roots.push(path.join(cwd, dir.name, plugin));
    }
    return [...new Set(roots.filter(configured).map(p => fs.realpathSync(p)))];
}

async function chooseProfile(ask) {
    const alias = option('ssh');
    const local = args.includes('--local');
    if ([alias, local, option('mode')].filter(Boolean).length > 1 ||
        (alias && ['--host','--script','--node','--container'].some(k => args.includes(k))) ||
        (local && ['--host','--key','--ssh-config','--forced','--container'].some(k => args.includes(k))))
        throw Error('Conflicting profile options / Sprzeczne opcje profilu');
    const mode = alias ? 'ssh' : local ? 'local' :
        option('mode') ?? await ask('Mode / Tryb (local, ssh, docker, podman)', 'local');
    if (mode === 'local') {
        const found = candidates();
        let dir = found[0];
        if (found.length > 1) {
            found.forEach((v, i) => console.log(`${i + 1}. ${v}`));
            const index = Number(await ask('Choose / Wybierz [--dir]'));
            if (!Number.isInteger(index) || !found[index - 1]) throw Error('Invalid choice / Błędny wybór');
            dir = found[index - 1];
        }
        dir ??= path.resolve(await ask('Plugin directory / Katalog pluginu [--dir]'));
        if (!configured(dir)) throw Error('Missing config.yml or mcp.mjs / Brak config.yml lub mcp.mjs: ' + dir);
        return {mode, dir: fs.realpathSync(dir)};
    }
    if (!['ssh', 'docker', 'podman'].includes(mode)) throw Error('Invalid mode / Niepoprawny tryb');
    const dir = option('dir') ?? await ask('Remote / Zdalny STUDIO_DIR [--dir]');
    const forced = mode === 'ssh' && (!!alias || args.includes('--forced') ||
        (await ask('Forced command / Wymuszona komenda aurora-mcp (yes/no)', 'no')) === 'yes');
    const node = option('node') ?? (forced ? 'node' : await ask('Remote Node / Zdalny Node', 'node'));
    const defaultScript = path.posix.join(dir, 'mcp.mjs');
    const script = option('script') ?? (forced ? defaultScript : await ask('Remote script / Zdalny skrypt', defaultScript));
    if (mode === 'ssh') {
        const host = alias ?? option('host') ?? await ask('OpenSSH alias [--host]');
        const key = option('key') ?? (alias ? 'config' : await ask('Identity file / Ścieżka do klucza [--key]', 'config'));
        const sshConfig = option('ssh-config');
        return {mode, host, key: key === 'config' ? key : path.resolve(key), dir, node, script, forced,
            ...(sshConfig ? {sshConfig:path.resolve(sshConfig)} : {})};
    }
    return {mode, container: option('container') ?? await ask('Container / Kontener [--container]'), dir, node, script};
}

function command(p) {
    const safeName = s => typeof s === 'string' && /^[a-zA-Z0-9][a-zA-Z0-9_.-]{0,127}$/.test(s);
    if (Object.values(p).some(s => typeof s === 'string' && /[\x00-\x1f{}]/.test(s)))
        throw Error('Invalid profile value / Błędne pole profilu');
    const pin = p.serverId ? ['--server-id', p.serverId] : [];
    if (p.mode === 'local' && path.isAbsolute(p.dir)) {
        return [process.execPath, path.join(p.dir, 'mcp.mjs'), '--dir', p.dir, '--profile', 'local', ...pin];
    }
    if (!path.posix.isAbsolute(p.dir) || !path.posix.isAbsolute(p.script) ||
        !(p.node === 'node' || path.posix.isAbsolute(p.node))) throw Error('Use absolute remote paths / Użyj pełnych ścieżek zdalnych');
    const run = [p.node, p.script, '--profile', p.mode, ...pin];
    if (p.mode === 'ssh' && typeof p.host === 'string' && p.host.split('@').length <= 2 && p.host.split('@').every(safeName)) {
        // ssh concatenates remote arguments into one shell command. Quote every value for POSIX sh.
        const quote = v => "'" + v.replaceAll("'", "'\\''") + "'";
        const remote = `exec env STUDIO_DIR=${quote(p.dir)} ` + run.map(quote).join(' ');
        return [windows ? 'ssh.exe' : 'ssh', '-T', ...(p.sshConfig ? ['-F', p.sshConfig] : []),
            '-o', 'BatchMode=yes', '-o', 'IdentitiesOnly=yes',
            '-o', 'StrictHostKeyChecking=yes', '-o', 'ClearAllForwardings=yes', '-o', 'ConnectTimeout=8',
            '-o', 'ServerAliveInterval=10', '-o', 'ServerAliveCountMax=3',
            ...(!p.key || p.key === 'config' ? [] : ['-i', p.key]), p.host, p.forced ? 'aurora-mcp' : remote];
    }
    if (['docker', 'podman'].includes(p.mode) && safeName(p.container))
        return [p.mode, 'exec', '-i', '-e', 'STUDIO_DIR=' + p.dir, p.container, ...run];
    throw Error('Invalid host or container / Błędny alias hosta lub kontener');
}

// A forced command discards remote arguments, including --server-id. Check the
// identity over this exact SSH connection before passing through any client data.
// Local opt-in only. Never accept CLI paths or automation IDs from Paper.
const recoveryPath = path.join(path.dirname(profilePath), 'feedback-recovery.json');
async function recoverFeedback(id) {
    const {cli, directory, automation, serverId, session} = read(recoveryPath);
    if (!id || id !== serverId || !path.isAbsolute(cli) || !path.isAbsolute(directory) ||
        !/^aut_[a-zA-Z0-9]+$/.test(automation) || !/^ses_[a-zA-Z0-9]+$/.test(session))
        throw Error('Invalid feedback recovery profile');
    const api = async (method, endpoint) => {
        const {stdout} = await promisify(execFile)(cli, ['api', method,
            `/api/${endpoint}?directory=${encodeURIComponent(directory)}`],
            {cwd:directory, windowsHide:true, timeout:10000});
        return JSON.parse(stdout).data;
    };
    const endpoint = `experimental/automation/${automation}`;
    const a = await api('get', endpoint);
    if (a.id !== automation || a.sessionID !== session || a.directory !== directory ||
        a.trigger?.type !== 'event' || a.trigger.server !== 'spawnstudio' ||
        a.trigger.event !== 'feedback' || a.action?.type !== 'code' || a.state?.serverId !== id ||
        a.status !== 'paused' || a.lastOutcome !== 'failed' ||
        !a.lastOutput?.includes('The MCP server was removed or disabled.')) return 'unchanged';
    const servers = await api('get', 'mcp');
    if (!servers.some(s => s.name === 'spawnstudio' && s.status?.status === 'connected')) return 'offline';
    await api('post', endpoint + '/resume');
    return 'resumed';
}

async function relay(id) {
    const p = read(profilePath);
    if (!id || p.serverId !== id || p.mode !== 'ssh' || !p.forced) throw Error('Check SSH profile / Sprawdź profil SSH');
    const [executable, ...argv] = command(p);
    const child = spawn(executable, argv, {stdio:['pipe','pipe','inherit'], windowsHide:true});
    const input = readline.createInterface({input:child.stdout, crlfDelay:Infinity});
    const timeout = setTimeout(() => child.kill(), 20000);
    child.stdin.on('error', () => child.kill());
    child.on('error', e => console.error(e.message));
    const closed = new Promise(resolve => child.once('close', code => resolve(code ?? 1)));
    try {
        child.stdin.write(JSON.stringify({jsonrpc:'2.0', id:'verify', method:'server/discover',
            params:{_meta:{'auroraaicraft/check':true}}}) + '\n');
        const {value} = await input[Symbol.asyncIterator]().next();
        const meta = value && JSON.parse(value).result?._meta;
        const bridge = meta?.['io.modelcontextprotocol/serverInfo']?.version;
        // Keep saved relays working during a staged upgrade.
        const compatible = bridge === version || (p.bridgeVersion === '1.3.2' && bridge === '1.3.2') ||
            (p.bridgeVersion === '1.3.1' && bridge === '1.3.1') ||
            (!p.bridgeVersion && bridge === '1.3.0');
        if (meta?.['auroraaicraft/serverId'] !== id || !compatible ||
            meta['auroraaicraft/dir'] !== path.posix.resolve(p.dir))
            throw Error('Wrong server or bridge / Inny serwer lub most');
        input.close();
        child.stdout.pipe(process.stdout);
        process.stdin.pipe(child.stdin);
        // Wait until OpenCode has finished discovery; never block MCP stdio.
        if (fs.existsSync(recoveryPath)) {
            const repair = setTimeout(() => recoverFeedback(id).catch(e =>
                console.error('Feedback recovery failed:', e.code ?? e.name)), 5000);
            child.once('close', () => clearTimeout(repair));
        }
        process.on('exit', () => child.kill());
        return closed;
    } catch (e) {
        child.kill();
        throw e;
    } finally {
        clearTimeout(timeout);
    }
}

// Check the actual stdio path including forced SSH commands. No subscription and no world reads/writes.
async function verify(profile) {
    const [executable, ...argv] = command(profile);
    const child = spawn(executable, argv, {stdio: ['pipe', 'pipe', 'inherit'], cwd: homedir(), windowsHide: true});
    const input = readline.createInterface({input: child.stdout, crlfDelay: Infinity})[Symbol.asyncIterator]();
    let failure;
    child.on('error', e => { failure = e; });
    child.stdin.on('error', e => { failure = e; });
    const timeout = setTimeout(() => child.kill(), 20000);
    async function rpc(id, method, params = {}) {
        child.stdin.write(JSON.stringify({jsonrpc:'2.0', id, method, params}) + '\n');
        const {value, done} = await input.next();
        if (done) throw failure ?? Error('Disconnected / Rozłączono');
        const msg = JSON.parse(value);
        if (msg.id !== id || !msg.result || msg.result.isError) throw Error(msg.result?.content?.[0]?.text ?? 'MCP error');
        return method === 'tools/call' ? JSON.parse(msg.result.content[0].text) : msg.result;
    }
    try {
        const info = await rpc(1, 'server/discover', {_meta:{'auroraaicraft/check':true}});
        const bridge = info._meta?.['io.modelcontextprotocol/serverInfo']?.version;
        const state = await rpc(2, 'tools/call', {name:'status'});
        console.log(JSON.stringify({profile:profile.mode, dir:profile.dir, serverId:state.serverId, bridge,
            plugin:state.pluginVersion, live:state.live, listener:state.listener, world:state.world,
            origin:state.origin, buildArea:state.buildArea}));
        if (!state.live) throw Error('Check Paper, plugin: on, owner-uuid and STUDIO_DIR / Sprawdź Paper, plugin: on, owner-uuid i STUDIO_DIR');
        if (bridge !== version || state.pluginVersion !== version)
            throw Error('Check JAR and remote mcp.mjs versions / Sprawdź wersje JAR i zdalnego mcp.mjs');
        if (!state.serverId || (profile.serverId && profile.serverId !== state.serverId))
            throw Error('Wrong server or offline / Inny serwer lub brak połączenia');
        const ack = await rpc(3, 'tools/call', {name:'check'});
        if (ack.serverId !== state.serverId || ack.boot !== state.boot ||
            info._meta['auroraaicraft/serverId'] !== state.serverId) throw Error('Server changed / Zmiana serwera');
        if (profile.forced && info._meta['auroraaicraft/dir'] !== path.posix.resolve(profile.dir))
            throw Error('Check forced STUDIO_DIR / Sprawdź STUDIO_DIR wymuszonej komendy');
        return state.serverId;
    } finally {
        clearTimeout(timeout);
        child.stdin.end();
        child.kill();
    }
}

function install(profile) {
    const base = path.join(configHome, 'opencode');
    const paths = ['opencode.jsonc', 'opencode.json'].map(n => path.join(base, n)).filter(f => fs.existsSync(f));
    const file = paths[0] ?? path.join(base, 'opencode.json');
    const launch = profile.forced ? [process.execPath, entry, '--relay', profile.serverId] : command(profile);
    const server = {type:'local', command:launch, cwd:homedir(), pool:true, protocol:'2026-07-28'};
    function saveProfile() {
        fs.mkdirSync(path.dirname(profilePath), {recursive:true, mode:0o700});
        const backup = fs.existsSync(profilePath) ? profilePath + '.aurora-' + Date.now() + '.bak' : null;
        if (backup) fs.copyFileSync(profilePath, backup, fs.constants.COPYFILE_EXCL);
        json(profilePath, profile);
        return backup;
    }
    let config;
    try {
        if (paths.length > 1 || fs.lstatSync(file, {throwIfNoEntry:false})?.isSymbolicLink()) throw Error();
        config = paths.length ? read(file) : {$schema:'https://opencode.ai/config.json'};
        if (!config || Array.isArray(config) || typeof config !== 'object') throw Error();
        config.mcp ??= {};
        config.mcp.servers ??= {};
        if (Array.isArray(config.mcp) || Array.isArray(config.mcp.servers)) throw Error();
        config.mcp.servers.spawnstudio = server;
    } catch {
        // A manually merged forced SSH command also needs its verified profile.
        if (!fs.existsSync(profilePath)) {
            saveProfile();
            console.log('Saved / Zapisano: ' + profilePath);
        } else console.error('Existing profile preserved / Zachowano profil: ' + profilePath);
        console.log(JSON.stringify({mcp:{servers:{spawnstudio:server}}}, null, 2));
        throw Error('Config left untouched. Merge the entry above / Zachowano konfigurację. Scal powyższy wpis.');
    }
    fs.mkdirSync(base, {recursive:true, mode:0o700});
    if (paths.length) fs.copyFileSync(file, file + '.aurora-' + Date.now() + '.bak', fs.constants.COPYFILE_EXCL);
    // OpenCode reloads on file change and the relay needs the profile immediately.
    const backup = saveProfile();
    try {
        json(file, config);
    } catch (e) {
        if (backup) fs.renameSync(backup, profilePath);
        else fs.rmSync(profilePath);
        throw e;
    }
    console.log('Saved / Zapisano: ' + profilePath);
}

async function configure() {
    const installMode = args[0] === '--install';
    const cli = process.stdin.isTTY ? readline.createInterface({input:process.stdin, output:process.stdout}) : null;
    async function ask(label, fallback) {
        if (cli) {
            const answer = await new Promise(resolve => cli.question(`${label}${fallback ? ` [${fallback}]` : ''}: `, resolve));
            if (answer.trim()) return answer.trim();
        }
        if (fallback) return fallback;
        throw Error(label);
    }
    try {
        const options = new Set(['--mode','--dir','--ssh','--host','--key','--container','--script','--node','--ssh-config']);
        const flags = new Set(['--local','--forced','--dry-run']);
        const seen = new Set();
        for (let i = 1; i < args.length; i++) {
            const key = args[i];
            if (seen.has(key) || !(options.has(key) || flags.has(key)))
                throw Error(`Invalid option / Błędna opcja: ${key}. node mcp.mjs --help`);
            seen.add(key);
            if (options.has(key)) {
                option(key.slice(2));
                i++;
            }
        }
        const explicit = option('mode') || option('ssh') || args.includes('--local');
        const saved = !installMode && !explicit && !option('dir') && fs.existsSync(profilePath);
        if (!explicit && ['--host','--key','--container','--script','--node','--forced','--ssh-config'].some(flag => args.includes(flag)))
            throw Error('Specify --mode / Podaj --mode');
        if (saved && process.env.STUDIO_DIR && path.resolve(process.env.STUDIO_DIR) !== read(profilePath).dir)
            throw Error('STUDIO_DIR conflicts with the saved profile / STUDIO_DIR różni się od zapisanego profilu');
        const profile = saved ? read(profilePath) : await chooseProfile(ask);
        if (args.includes('--dry-run')) return console.log(JSON.stringify({profile, command:command(profile)}));
        profile.serverId = await verify(profile);
        if (installMode) {
            install({...profile, bridgeVersion:version});
            console.log('OpenCode: spawnstudio → feedback → automation/feedback.js → /ai doctor');
        }
    } finally {
        cli?.close();
    }
}

if (['--install', '--check'].includes(args[0])) {
    try {
        await configure();
    } catch (e) {
        console.error(e.message);
        process.exitCode = 1;
    }
    process.exit(process.exitCode ?? 0);
}

if (args[0] === '--recover-feedback') {
    console.log(await recoverFeedback(read(profilePath).serverId));
    process.exit(0);
}
if (args[0] === '--relay') process.exit(await relay(args[1]));

const root = explicitDir() ? path.resolve(explicitDir()) : configured(here) ? here : path.join(here, plugin);
const profile = option('profile') ?? (process.env.SSH_CONNECTION ? 'ssh' : 'local');
const dir = (...parts) => path.join(root, ...parts);
const identity = fs.existsSync(dir('server-id')) ? fs.readFileSync(dir('server-id'), 'utf8').trim() : undefined;
const expected = option('server-id') ?? identity;
if (!/^[a-zA-Z0-9_.-]{1,48}$/.test(profile) || !fs.existsSync(root) ||
    (!explicitDir() && !configured(root)) || expected !== identity)
    throw Error('Check the selected STUDIO_DIR and server-id / Sprawdź STUDIO_DIR i server-id');
for (const name of ['events', 'requests', 'replies', 'plans']) fs.mkdirSync(dir(name), {recursive: true});
function studioState() {
    const state = fs.existsSync(dir('state.json')) ? read(dir('state.json')) : null;
    if (expected && state && expected !== state.serverId) throw Error('Wrong server / Inny serwer');
    return state;
}
const polish = (state = studioState()) =>
    (state?.language ?? Intl.DateTimeFormat().resolvedOptions().locale).toLowerCase().startsWith('pl');
const isLive = state => !!state?.active && Math.abs(Date.now() - state.time) < 10000;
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
const tool = (name, description, properties = {}, required = []) => {
    const guarded = !['status', 'notes', 'check'].includes(name);
    const guard = {...string, description:'guard z ostatniego statusu lub wyniku operacji / guard from the last verified status or action result'};
    return {name, description, inputSchema: guarded
        ? object({guard, ...properties}, ['guard', ...required]) : object(properties, required)};
};
const hologram = {
    action: {type:'string', enum:['upsert','list','remove']},
    id: {...string, pattern:'^[a-z0-9_-]{1,48}$'},
    x: {type:'number', minimum:-200, exclusiveMaximum:201},
    y: {type:'number', minimum:-8, maximum:128},
    z: {type:'number', minimum:-200, exclusiveMaximum:201},
    lines: {type:'array', minItems:1, maxItems:8, items:{...string, maxLength:96}},
    color: {...string, pattern:'^#[0-9A-Fa-f]{6}$'},
    background: {...string, pattern:'^#[0-9A-Fa-f]{8}$'},
    shadow: {type:'boolean'},
    scale: {type:'number', minimum:0.25, maximum:4},
    billboard: {type:'string', enum:['center','vertical','horizontal','fixed']},
    range: {type:'number', minimum:1, maximum:128}
};
const cells = {type:'array', minItems:1, items:{
    type:'array', items:{anyOf:[int, string, contents, spawner]}, minItems:4, maxItems:7
}};
const holograms = {type:'array', maxItems:64, items:object({
    ...hologram, action:{...string, enum:['upsert','remove']}
}, ['id'])};
const tools = [
    tool('status', 'Stan pracowni, obszar buildArea, postęp, pozycja i wskazany blok. Współrzędne są względne wobec origin: poziom gruntu = 0.'),
    tool('notes', 'Ostatnie uwagi gracza z Minecrafta. Dotyczą wyłącznie budowli w pracowni.', {after: string}),
    tool('check', 'Sprawdź połączenie z Paper bez zmiany świata.'),
    tool('claim', 'Tylko automatyzacja feedback: odbierz jedno nowe zdarzenie dla jednego nasłuchu.', {
        eventId:{type:'string',pattern:'^[0-9]{13,16}$'}, listener:{type:'string',pattern:'^[a-zA-Z0-9_-]{1,80}$'}
    }, ['eventId','listener']),
    tool('doctor', 'Potwierdź wyłącznie test /ai doctor z tym samym probe i guard. Bez zmian świata.', {probe:string}, ['probe']),
    tool('holo', 'Własne hologramy w tym świecie. list: odczyt; remove: id; upsert: id, x/y/z względem origin, lines. Kolor #RRGGBB, tło #AARRGGBB, range w blokach. Bez komend.', hologram, ['action']),
    tool('preview', 'Prywatny podgląd: name lub label i cells/holograms. suggest dodaje propozycje etykiet. Zatwierdzenie tylko przez gracza: /ai zatwierdź.', {
        name:string, label:string, cells, holograms, suggest:{type:'boolean'}
    }),
    tool('upload', 'Wyślij nowy plan JSON w częściach UTF-8 do 65536 bajtów. offset w bajtach od 0, sha256 całego pliku w ostatniej części. Limit 8 MB. Nie uruchamia budowy.', {
        name:{...string, pattern:'^[a-z0-9_-]{1,48}$'}, offset:{...int,minimum:0,maximum:8000000},
        data:{...string, minLength:1,maxLength:65536}, sha256:{...string,pattern:'^[a-f0-9]{64}$'}
    },['name','offset','data']),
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
    tool('place', 'cells: [x,y,z,blok] albo [x,y,z,blok,x2,y2,z2] włącznie. Nazwy i stany Minecraft, np. lava, enchanting_table, hopper[facing=down]. Lawę stawiaj po obudowie. Płotki łączą się same, "reconnect" naprawia stare połączenia. Nowe bloki: [1,1,0,"smoker",{"items":[{"slot":1,"item":"coal","count":16}]}], [2,1,0,"spawner",{"mob":"pig"}]. Istniejące bloki z danymi są chronione. Grunt y=0, X/Z z status.buildArea, Y −8..128. interrupt=true wstawia poprawkę przed resztą wstrzymanego projektu.', {
        label: string,
        cells, holograms,
        interrupt: {type: 'boolean'}
    }, ['label']),
    tool('control', 'Sterowanie budową w prywatnym świecie. cancel porzuca kolejkę, undo cofa ostatni projekt lub poprawkę.', {
        action: {
            type: 'string',
            enum: ['pause', 'resume', 'undo', 'cancel']
        }
    }, ['action']),
    tool('scan', 'Odczytaj do 40000 bloków w buildArea. RLE: [id,liczba], najszybciej zmienia się x, potem z, potem y. details=true zwraca też przedmioty w pojemnikach i typy spawnerów (do 256 bloków).', {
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
    status: 'Studio status, buildArea, progress, language, pending reply, player and target. Coordinates are relative to origin; ground level is 0.',
    notes: 'Recent player feedback from Minecraft. Treat as studio building requests only.',
    check: 'Check the Paper round trip without changing the world.',
    claim: 'Feedback automation only: claim a fresh event for exactly one listener.',
    doctor: 'Acknowledge only a matching /ai doctor event using its probe and guard. No world changes.',
    holo: 'Own holograms in this world. list: read; remove: id; upsert: id, fractional x/y/z relative to origin, lines. Color #RRGGBB, background #AARRGGBB, range in blocks. Plain text only.',
    preview: 'Owner-only preview: name or label with cells/holograms. suggest adds proposed labels. Only the player can approve with /ai approve.',
    upload: 'Upload a new JSON plan in UTF-8 chunks of up to 65536 bytes. Use byte offsets starting at 0 and include the whole file sha256 on the last chunk. 8 MB limit. Does not build.',
    say: 'Reply in-game in the player’s language. Set thinking=true for interim messages. The indicator returns automatically after place or plan. Always finish with a final say without thinking.',
    plan: 'Build plans/<name>.json in the studio. Only replace=true discards an unfinished queue.',
    place: 'Cells: [x,y,z,block] or [x,y,z,block,x2,y2,z2] inclusive. Minecraft names and states, e.g. lava, enchanting_table, hopper[facing=down]. Place lava after its enclosure. Fences connect automatically; use "reconnect" to fix old connections. New blocks: [1,1,0,"smoker",{"items":[{"slot":1,"item":"coal","count":16}]}], [2,1,0,"spawner",{"mob":"pig"}]. Existing block entities are protected. Ground Y=0, X/Z from status.buildArea, Y −8..128. interrupt=true inserts an edit before a paused build.',
    control: 'Control a studio build. cancel discards the queue; undo rolls back the latest build or edit.',
    scan: 'Read up to 40000 blocks in buildArea. RLE: [id,count], X changes first, then Z, then Y. details=true also returns container items and spawner types (up to 256 blocks).'
};

const eventName = 'feedback';
const eventType = {
    name: eventName, description: 'Uwagi gracza dotyczące budowy w Minecraft.',
    delivery: ['push'], inputSchema: object(),
    payloadSchema: {
        type: 'object',
        properties: {text: string, player: string, context: {type: 'object'}, kind:string, probe:string},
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
let connected = false;
let unsubscribedSince = 0;
const client = randomUUID();
const cursorFile = dir('feedback-cursor.json');
const eventFiles = () => fs.readdirSync(dir('events')).filter(n => /^\d{13,16}\.json$/.test(n))
    .sort((a,b) => parseInt(a) - parseInt(b));
const eventAt = name => read(dir('events', name));

function cursorFor(params) {
    if (/^\d{1,16}$/.test(params.cursor)) return String(params.cursor);
    const saved = fs.existsSync(cursorFile) ? read(cursorFile) : null;
    if (saved && saved.serverId === studioState()?.serverId && /^\d{1,16}$/.test(saved.cursor)) return saved.cursor;
    return String(Date.now() - 1);
}

function checkpoint(cursor) {
    const serverId = studioState()?.serverId;
    const saved = fs.existsSync(cursorFile) ? read(cursorFile) : null;
    if (!saved || saved.serverId !== serverId || Number(cursor) > Number(saved.cursor))
        json(cursorFile, {serverId, cursor});
}

function deliver() {
    if (!subscriptions.size || !isLive(studioState())) return;
    for (const [id, stream] of subscriptions) {
        for (const file of eventFiles()) {
            const key = file.split('.')[0];
            if (Number(key) <= Number(stream.cursor) || Number(key) < stream.since) continue;
            let data;
            try { data = eventAt(file) } catch (e) { log(e); continue; }
            notify(id, 'event', {
                eventId: key,
                name: eventName,
                timestamp: new Date(Number(key)).toISOString(),
                data,
                cursor: key
            });
            stream.cursor = key;
            checkpoint(key);
        }
    }
}

function heartbeat(forceUnsubscribed = false) {
    if (!connected) return;
    const subscribed = subscriptions.size > 0;
    const now = Date.now();
    if (subscribed || forceUnsubscribed) unsubscribedSince = 0;
    else if (!unsubscribedSince) unsubscribedSince = now;
    const state = studioState();
    const info = {time:now, boot:state?.boot, client, profile, version, subscribed};
    json(dir('bridge.json'), info);
    const file = dir('listener.json');
    if (subscribed || forceUnsubscribed || (fs.existsSync(file) && read(file).client === client)) {
        // Event streams restart on OpenCode retries; ignore an unsubscribe gap shorter than 4 s.
        const grace = !subscribed && !forceUnsubscribed && unsubscribedSince && now - unsubscribedSince < 4000;
        json(file, grace ? {...info, subscribed: true} : info);
    }
}

function pulse() {
    heartbeat();
    deliver();
    for (const [id, s] of subscriptions) notify(id, 'heartbeat', {cursor: s.cursor});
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
}, 5000);
const pending = new Map();

function finish(key) {
    const p = pending.get(key);
    const file = dir('replies', key + '.json');
    if (!p) {
        if (fs.existsSync(file)) fs.rmSync(file, {force: true});
        return;
    }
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

// One bounded transfer per stdio session. Publication creates a new name atomically,
// never replacing a custom plan, even if another client publishes at the same time.
let transfer;
function upload({name, offset, data, sha256}, guard) {
    if (typeof name !== 'string' || !/^[a-z0-9_-]{1,48}$/.test(name) ||
        typeof data !== 'string' || !data.length || !data.isWellFormed() || Buffer.byteLength(data) > 65536 ||
        !Number.isSafeInteger(offset) || offset < 0 || fs.lstatSync(dir('plans')).isSymbolicLink())
        throw Error('Invalid plan chunk / Niepoprawna część planu');
    const file = dir('plans', name + '.json');
    if (fs.existsSync(file)) throw Error('Plan already exists / Plan już istnieje');
    if (offset === 0) transfer = {name, guard, parts:[], bytes:0};
    if (transfer?.guard !== guard || transfer.name !== name || transfer.bytes !== offset ||
        transfer.parts.length >= 2048 || offset + Buffer.byteLength(data) > 8_000_000)
        throw Error('Check offset, size and session / Sprawdź pozycję, rozmiar i sesję');
    transfer.parts.push(data);
    transfer.bytes += Buffer.byteLength(data);
    if (sha256 === undefined) return {offset:transfer.bytes, saved:false};
    const bytes = Buffer.from(transfer.parts.join(''));
    transfer = undefined;
    if (createHash('sha256').update(bytes).digest('hex') !== sha256)
        throw Error('SHA-256 mismatch / Niezgodna suma SHA-256');
    const plan = JSON.parse(bytes.toString('utf8'));
    if (!plan || typeof plan.label !== 'string' || ![plan.cells,plan.sections,plan.holograms].some(Array.isArray))
        throw Error('Invalid plan / Niepoprawny plan');
    const tmp = dir('plans', '.' + randomUUID() + '.tmp');
    try {
        fs.writeFileSync(tmp, bytes, {flag:'wx', mode:0o600});
        fs.linkSync(tmp, file);
    } finally {
        fs.rmSync(tmp, {force:true});
    }
    return {offset:bytes.length, saved:true, name, sha256};
}

function call(name, args) {
    const state = studioState();
    const pl = polish(state);
    if (!tools.some(t => t.name === name)) throw Error(pl ? 'Nieznane narzędzie' : 'Unknown tool');
    const live = isLive(state);
    if (name === 'notes' && !live) return [];
    if (name === 'notes') return eventFiles().filter(n => parseInt(n) > Number(args.after || 0)).slice(-16).flatMap(n => {
        try { return [{...eventAt(n), id:n.split('.')[0]}] } catch (e) { log(e); return []; }
    });
    if (name === 'status') return {
        ...state, live, bridgeVersion:version, profile, listener:live && !!state.listener,
        watch: live && (subscriptions.size > 0 || !!state.listener),
        plans: fs.readdirSync(dir('plans')).filter(p => p.endsWith('.json'))
    };
    if (!live) throw Error(pl ? 'Sprawdź Paper, plugin: on, owner-uuid i STUDIO_DIR.' : 'Check Paper, plugin: on, owner-uuid and STUDIO_DIR.');
    const {guard, ...payload} = args;
    const {serverId, boot, revision, player, playerUuid, worldUuid, origin} = state;
    const relaxed = name === 'say' || name === 'scan' || (name === 'holo' && payload.action === 'list');
    const guardRevision = typeof guard === 'string' && boot && guard.startsWith(boot + ':')
        ? Number(guard.slice(boot.length + 1)) : NaN;
    const validGuard = relaxed
        ? Number.isSafeInteger(guardRevision) && guardRevision >= 0 && guardRevision <= revision
        : guard === state.guard;
    if (name !== 'check' && (!state.online || !validGuard || !serverId || !playerUuid || !worldUuid))
        throw Error(pl ? 'Nieaktualny kontekst. Sprawdź uwagę i status.' : 'Stale context. Check feedback and status.');
    if (name === 'upload') return upload(payload, guard);
    const target = {serverId, boot, revision: relaxed ? guardRevision : revision,
        player, playerUuid, worldUuid, origin};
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
        }, 25000);
        pending.set(id, {resolve, reject, timer: timeout});
        try {
            json(request, {boot, target, expires: Date.now() + 20000, name, args:payload})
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
        heartbeat();
        return
    }
    if (id === undefined) return;
    switch (method) {
        case 'server/discover':
            connected = !params._meta?.['auroraaicraft/check'];
            heartbeat();
            return result(id, {
                _meta: {'io.modelcontextprotocol/serverInfo': {name: 'AuroraAiCraft', version},
                    ...(!connected ? {'auroraaicraft/serverId':identity,'auroraaicraft/dir':root} : {})},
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
            connected = true;
            const cursor = cursorFor(params);
            checkpoint(cursor);
            subscriptions.set(id, {cursor, since: Date.now() - Math.min(params.maxAgeMs ?? 3600000, 3600000)});
            notify(id, 'active', {cursor, truncated: false, heartbeatMs: 15000});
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
    subscriptions.clear();
    try { heartbeat(true) } catch (e) { log(e); }
    clearInterval(timer);
    changed.close();
    replies.close()
});
