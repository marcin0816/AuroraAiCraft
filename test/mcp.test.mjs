import test from 'node:test';
import assert from 'node:assert/strict';
import {execFileSync, spawn, spawnSync} from 'node:child_process';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import {createInterface} from 'node:readline';
import {fileURLToPath} from 'node:url';
import {createHash} from 'node:crypto';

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
    const check = () => JSON.parse(execFileSync(process.execPath, [copy, '--check', '--dry-run'], {
        cwd: root, encoding: 'utf8', env: {...process.env, STUDIO_DIR: '', XDG_CONFIG_HOME:root}, stdio:'pipe'
    }));
    assert.throws(check, /Missing config/);
    fs.writeFileSync(path.join(plugin, 'config.yml'), 'world: test');
    assert.equal(check().profile.dir, fs.realpathSync(plugin));
    assert.equal(check().command[1], fs.realpathSync(copy));
});

function cli(root, ...params) {
    return spawnSync(process.execPath, [source, ...params], {
        cwd:root, encoding:'utf8', env:{...process.env, STUDIO_DIR:'', XDG_CONFIG_HOME:root}, timeout:5000
    });
}

test('resume pinned feedback only after MCP removal', t => {
    const root = sandbox(t);
    const dir = path.join(root,'auroraaicraft');
    fs.mkdirSync(dir);
    const p = {serverId:'server',cli:process.execPath,directory:root,automation:'aut_A',session:'ses_B'};
    for (const name of ['spawnstudio','feedback-recovery'])
        fs.writeFileSync(path.join(dir,name+'.json'),JSON.stringify(p));
    fs.writeFileSync(path.join(root,'api'),`
        const fs = require('node:fs');
        const [method,url] = process.argv.slice(2);
        const a = JSON.parse(fs.readFileSync('fixture'));
        if (method === 'post') fs.writeFileSync('posted',url);
        console.log(JSON.stringify({data:url.startsWith('/api/mcp?') ?
            [{name:'spawnstudio',status:{status:a.connection}}] : a}));
    `);
    const run = changes => {
        fs.writeFileSync(path.join(root,'fixture'),JSON.stringify({
            id:'aut_A',sessionID:'ses_B',directory:root,connection:'connected',
            trigger:{type:'event',server:'spawnstudio',event:'feedback'},action:{type:'code'},
            state:{serverId:'server'},status:'paused',lastOutcome:'failed',
            lastOutput:'The MCP server was removed or disabled.',...changes
        }));
        const result = cli(root,'--recover-feedback');
        assert.equal(result.status,0,result.stderr);
        return result.stdout.trim();
    };
    for (const change of [{status:'active'},{lastOutcome:'fired'},{lastOutput:'timeout'},
        {state:{serverId:'other'}},{sessionID:'ses_other'}]) assert.equal(run(change),'unchanged');
    assert.equal(run({connection:'disabled'}),'offline');
    assert.ok(!fs.existsSync(path.join(root,'posted')));
    assert.equal(run({}),'resumed');
    assert.equal(fs.readFileSync(path.join(root,'posted'),'utf8'),
        '/api/experimental/automation/aut_A/resume?directory='+encodeURIComponent(root));
});

test('shortcuts resolve the local server root or a forced SSH alias without writing', t => {
    const root = sandbox(t);
    const dir = path.join(root,'plugins','AuroraAiCraft');
    fs.mkdirSync(dir,{recursive:true});
    fs.copyFileSync(source,path.join(dir,'mcp.mjs'));
    fs.writeFileSync(path.join(dir,'config.yml'),'plugin: on');
    const args = ['--install','--dry-run'];
    const local = JSON.parse(cli(root,...args,'--local','--dir',root).stdout);
    assert.deepEqual(local.profile,{mode:'local',dir:fs.realpathSync(dir)});
    const remote = JSON.parse(cli(root,...args,'--ssh','builder','--dir','/srv/studio').stdout);
    assert.equal(remote.profile.forced,true);
    assert.equal(remote.profile.key,'config');
    assert.deepEqual(remote.command.slice(-2),['builder','aurora-mcp']);
    assert.ok(remote.command.includes('StrictHostKeyChecking=yes'));
    assert.match(cli(root,'--help').stdout,/--ssh <alias>/);
    for (const extra of [['--local'],['--host','other'],['--mode','local'],['--node','/bin/foo']])
        assert.equal(cli(root,...args,'--ssh','test','--dir','/srv/studio',...extra).status,1);
    for (const extra of [['--ssh'],['--loacl'],['--dir','one','--dir','two'],['--check']])
        assert.equal(cli(root,...args,...extra).status,1);
    assert.deepEqual(fs.readdirSync(root),['plugins']);
});

test('installer requires explicit choice among local servers and check never switches a saved profile', t => {
    const root = sandbox(t);
    const dirs = ['alpha', 'beta'].map(name => {
        const dir=path.join(root,name,'plugins','AuroraAiCraft');
        fs.mkdirSync(dir,{recursive:true});
        fs.copyFileSync(source,path.join(dir,'mcp.mjs'));
        fs.writeFileSync(path.join(dir,'config.yml'),'world: auto');
        return dir;
    });
    const ambiguous = cli(root,'--install','--dry-run');
    assert.equal(ambiguous.status,1);
    assert.match(ambiguous.stdout,/alpha/);
    assert.match(ambiguous.stdout,/beta/);
    assert.match(ambiguous.stderr,/--dir/);
    const {profile} = JSON.parse(cli(root,'--install','--dry-run','--dir',dirs[0]).stdout);
    fs.mkdirSync(path.join(root,'auroraaicraft'));
    fs.writeFileSync(path.join(root,'auroraaicraft','spawnstudio.json'), JSON.stringify({...profile,serverId:'bound'}));
    fs.writeFileSync(path.join(dirs[0],'server-id'),'another');
    assert.equal(cli(root,'--check').status,1);
    fs.rmSync(dirs[0],{recursive:true});
    const missing = cli(root,'--check');
    assert.equal(missing.status,1);
    assert.doesNotMatch(missing.stdout + missing.stderr,/beta/);
    assert.ok(!fs.existsSync(path.join(dirs[1],'requests')));
});

for (const mode of ['docker','podman','ssh']) {
    test(`${mode} uses stdio without a terminal, with explicit destination and script`, t => {
        const root = sandbox(t);
        const args = ['--install','--dry-run','--mode',mode,'--dir',"/srv/a b's/plugins/AuroraAiCraft",
            '--node','/usr/bin/node','--script','/srv/bin/mcp.mjs'];
        const target = mode==='ssh' ? '--host' : '--container';
        const {command} = JSON.parse(cli(root,...args,target,'test-box').stdout);
        if (mode==='ssh') {
            for (const setting of ['-T','BatchMode=yes','IdentitiesOnly=yes','StrictHostKeyChecking=yes',
                'ClearAllForwardings=yes','ServerAliveInterval=10']) assert.ok(command.includes(setting));
            assert.ok(command.at(-1).includes("a b'\\''s"));
            assert.equal(JSON.parse(cli(root,...args,target,'test-box','--forced').stdout).command.at(-1),'aurora-mcp');
        } else {
            assert.deepEqual(command.slice(0,4),[mode,'exec','-i','-e']);
            assert.ok(!command.includes('-t'));
            assert.equal(command[5],'test-box');
        }
        assert.ok(command.join(' ').includes('/srv/bin/mcp.mjs'));
        assert.equal(cli(root,...args,target,'-bad').status,1);
        assert.equal(cli(root,...args,target,'name;other').status,1);
        assert.ok(!fs.existsSync(path.join(root,'opencode')));
    });
}

test('reconnect replays only newer chat events, preserving Polish text and coordinates', {timeout: 6000}, async t => {
    const root = sandbox(t);
    live(root);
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

function bridge(t, root) {
    const child = spawn(process.execPath, [source], {env:{...process.env,STUDIO_DIR:root}});
    const lines = createInterface({input:child.stdout})[Symbol.asyncIterator]();
    const send = (id, method, params) => child.stdin.write(JSON.stringify({jsonrpc:'2.0', id, method, params}) + '\n');
    const read = async () => JSON.parse((await lines.next()).value);
    const call = async (name, args, expectError=false) => {
        send(1, 'tools/call', {name,arguments:args});
        const {result} = await read();
        const text = result.content[0].text;
        assert.equal(!!result.isError, expectError, text);
        return expectError ? text : JSON.parse(text);
    };
    const close = () => {
        if (child.exitCode !== null || child.signalCode !== null) return;
        child.stdin.end();
        return new Promise(resolve => child.once('close', resolve));
    };
    t.after(close);
    return {read, send, call, close};
}

function live(root) {
    const state = {active:true, online:true, player:'Builder', playerUuid:'owner', origin:[27,61,-4], position:[1,2,3],
        worldUuid:'dimension', serverId:'server', boot:'boot', revision:42, guard:'boot:42', time:Date.now(),language:'en'};
    fs.writeFileSync(path.join(root,'state.json'),JSON.stringify(state));
    return state;
}

test('bridge persists last ID, handles a BOM and keeps listener separate from discovery', {timeout:6000}, async t => {
    const root = sandbox(t);
    const state = live(root);
    const first = bridge(t,root);
    first.send(1,'server/discover');
    await first.read();
    const pulse = () => JSON.parse(fs.readFileSync(path.join(root,'bridge.json'),'utf8'));
    assert.equal(pulse().subscribed,false);
    const initial = Date.now()-5000;
    const write = n => fs.writeFileSync(path.join(root,'events',`${n}.json`),'\uFEFF'+JSON.stringify({
        kind:'build',player:state.player,context:state,text:'Łódź'
    }));
    write(initial+1);
    first.send(2,'events/stream',{name:'feedback',cursor:String(initial)});
    assert.equal((await first.read()).method,'notifications/events/active');
    assert.equal((await first.read()).params.data.text,'Łódź');
    assert.equal((await first.read()).method,'notifications/events/heartbeat');
    assert.equal(pulse().subscribed,true);
    await first.close();
    assert.equal(pulse().subscribed,false);
    write(initial+2);
    const second = bridge(t,root);
    second.send(3,'events/stream',{name:'feedback'});
    assert.equal((await second.read()).params.cursor,String(initial+1));
    assert.equal((await second.read()).params.eventId,String(initial+2));
    assert.equal((await second.read()).method,'notifications/events/heartbeat');
    assert.equal((await second.call('notes',{})).length,2);
});

test('guarded tools reject stale or absent guards and expose the same toolset in both languages', {timeout:6000}, async t => {
    const root = sandbox(t);
    const state = live(root);
    const client = bridge(t,root);
    const names = new Set();
    for (const language of ['en','pl']) {
        fs.writeFileSync(path.join(root,'state.json'),JSON.stringify({...state, language}));
        client.send(1,'tools/list');
        const {result:{tools}} = await client.read();
        for (const tool of tools) {
            assert.ok(tool.description.length>0);
            names.add(tool.name);
            if (['status','check','notes'].includes(tool.name)) continue;
            assert.ok(tool.inputSchema.required.includes('guard'));
            await client.call(tool.name,{},true);
            if (tool.name === 'say' || tool.name === 'scan') {
                await client.call(tool.name,{guard:'other:41'},true);
                await client.call(tool.name,{guard:'boot:99'},true);
            } else await client.call(tool.name,{guard:'boot:41'},true);
        }
    }
    for (const name of ['claim','doctor','holo','place','plan','preview','upload','say','scan','control']) assert.ok(names.has(name));
    assert.deepEqual(fs.readdirSync(path.join(root,'requests')),[]);
});

test('a stopped plugin has no live listener and accepts no work or replay', {timeout:6000}, async t => {
    const root = sandbox(t);
    const state = {...live(root),active:false,listener:true};
    fs.writeFileSync(path.join(root,'state.json'),JSON.stringify(state));
    const client = bridge(t,root);
    const status = await client.call('status',{});
    assert.equal(status.live,false);
    assert.equal(status.listener,false);
    assert.equal(status.watch,false);
    const id = Date.now()-1500;
    fs.writeFileSync(path.join(root,'events',`${id}.json`), JSON.stringify({text:'old'}));
    assert.deepEqual(await client.call('notes',{}),[]);
    client.send(2,'events/stream',{name:'feedback',cursor:String(id-1)});
    assert.equal((await client.read()).method,'notifications/events/active');
    assert.equal((await client.read()).method,'notifications/events/heartbeat');
    assert.equal((await client.call('status',{})).watch,false);
    for (const name of ['claim','check','place','say','upload'])
        assert.match(await client.call(name,{guard:state.guard},true),/plugin: on/);
    assert.deepEqual(fs.readdirSync(path.join(root,'requests')),[]);
});

test('chunk upload is bound to the session, byte offset, size, guard, hash and an unused safe plan name', {timeout:6000}, async t => {
    const root = sandbox(t);
    const {guard} = live(root);
    const client = bridge(t,root);
    const upload = (values,error=true) => client.call('upload',{guard, name:'lamp',offset:0,...values},error);
    const parts = ['{"label":"Łódź",','"cells":[[1,2,3,"stone"]]}'];
    const sha256 = createHash('sha256').update(parts.join('')).digest('hex');
    await upload({name:'../plan',data:'a'});
    await upload({data:'x'.repeat(65537)});
    await upload({data:parts.join(''),sha256:'0'.repeat(64)});
    assert.deepEqual(fs.readdirSync(path.join(root,'plans')),[]);
    const first = await upload({data:parts[0]},false);
    assert.equal(first.offset,Buffer.byteLength(parts[0]));
    assert.equal(first.saved,false);
    await upload({offset:parts[0].length,data:parts[1],sha256});
    await upload({offset:first.offset,data:parts[1],guard:'boot:43',sha256});
    assert.deepEqual(fs.readdirSync(path.join(root,'plans')),[]);
    const last = await upload({offset:first.offset,data:parts[1],sha256},false);
    assert.equal(last.saved,true);
    await upload({data:parts.join(''),sha256});
    assert.equal(fs.readFileSync(path.join(root,'plans','lamp.json'),'utf8'),parts.join(''));
    assert.deepEqual(fs.readdirSync(path.join(root,'plans')),['lamp.json']);
});

test('OpenCode action compares live identity, handles probes, and filters superseded or duplicate events', async t => {
    const context = live(sandbox(t));
    const source = fs.readFileSync(new URL('../automation/feedback.js',import.meta.url),'utf8');
    const AsyncFunction = Object.getPrototypeOf(async () => {}).constructor;
    const code = new AsyncFunction('input','tools',source);
    const id = String(Date.now());
    const data = {kind:'build', player:context.player, text:'lampa', context};
    const input = {now:Date.now(),event:{id,data}};
    const status = {...context,live:true};
    const run = (change={}, live=status, notes=[{id,...data}]) => code({...input,...change},{
        spawnstudio:{status:async()=>live,notes:async()=>notes,claim:async args=>{
            assert.equal(args.guard,context.guard);
            assert.equal(args.eventId,id);
            assert.match(args.listener,/^watch_[a-z0-9]+$/);
            return {accepted:true,duplicateListener:false};
        }}
    });
    const ok = await run();
    assert.ok(ok.send.prompt.includes(context.guard));
    assert.equal(await run({state:ok.state}),undefined);
    assert.ok((await run({now:input.now+121000})).send);
    assert.equal((await run({now:input.now+301001})).send,undefined);
    for (const field of ['player','worldUuid','playerUuid','boot','serverId','guard','revision','origin','online','live'])
        assert.equal((await run({}, {...status,[field]:null})).send,undefined,field);
    assert.equal((await run({}, status, [{id,...data},{id:String(+id+1),...data}])).send,undefined);
    const probe = {...data,kind:'doctor',probe:'nonce'};
    const doctor = await run({event:{id,data:probe}},status,[{id,...probe}]);
    assert.match(doctor.send.prompt,/Diagnostic only/);
    assert.doesNotMatch(doctor.send.prompt,/interrupt:true/);
});

test('two projects receive one prompt and only the competing feedback action retires', async t => {
    const context = live(sandbox(t));
    const source = fs.readFileSync(new URL('../automation/feedback.js',import.meta.url),'utf8');
    const code = new (Object.getPrototypeOf(async () => {}).constructor)('input','tools',source);
    const id = String(Date.now());
    const data = {kind:'build',player:context.player,text:'lampa',context};
    const event = {id,data};
    let winner;
    const spawnstudio = {
        status:async()=>({...context,live:true}),notes:async()=>[{id,...data}],
        claim:async({listener})=>{
            if (winner) return {accepted:false,duplicateListener:winner!==listener};
            winner=listener;
            return {accepted:true,duplicateListener:false};
        }
    };
    const run = state=>code({event,now:+id,state},{spawnstudio});
    const results = await Promise.all([run(null),run(null)]);
    assert.equal(results.filter(r=>r.send).length,1);
    assert.equal(results.filter(r=>r.done).length,1);
    assert.ok(!results.find(r=>r.done).send);
    const replay = await run({listener:winner});
    assert.ok(!replay.done && !replay.send);
    spawnstudio.claim = async()=>({accepted:false});
    const stale = await run(null);
    assert.ok(!stale.done && !stale.send);
    spawnstudio.claim = async()=>{ throw Error('offline') };
    await assert.rejects(run(null),/offline/);
});

test('say and scan tolerate a superseded revision while world edits stay strict', {timeout:6000}, async t => {
    const root = sandbox(t);
    live(root);
    const client = bridge(t,root);
    const requests = path.join(root,'requests'), replies = path.join(root,'replies');
    fs.mkdirSync(requests,{recursive:true});
    fs.mkdirSync(replies,{recursive:true});
    const respond = async () => {
        for (let i=0;i<100;i++) {
            const files = fs.readdirSync(requests).filter(f=>f.endsWith('.json'));
            if (files.length) {
                const file = path.join(requests, files[0]);
                const body = JSON.parse(fs.readFileSync(file,'utf8'));
                fs.rmSync(file,{force:true});
                fs.writeFileSync(path.join(replies,files[0]), JSON.stringify({target:body.target}));
                return body;
            }
            await new Promise(r=>setTimeout(r,20));
        }
        throw Error('No request written');
    };
    try {
        const pendingSay = client.call('say',{guard:'boot:40',text:'Spóźniona odpowiedź'});
        const req = await respond();
        assert.equal(req.target.revision,40);
        assert.equal(req.expires - Date.now() > 10000,true);
        assert.equal((await pendingSay).target.revision,40);
        const pendingScan = client.call('scan',{guard:'boot:41',x:0,y:0,z:0,dx:1,dy:1,dz:1});
        assert.equal((await respond()).target.revision,41);
        await pendingScan;
        assert.match(await client.call('place',{guard:'boot:40',label:'x',cells:[[0,0,0,'stone']]},true),/Stale context/);
        assert.match(await client.call('say',{guard:'boot:43',text:'x'},true),/Stale context/);
        assert.match(await client.call('say',{guard:'other:40',text:'x'},true),/Stale context/);
        assert.match(await client.call('holo',{guard:'boot:40',action:'remove',id:'a'},true),/Stale context/);
        assert.deepEqual(fs.readdirSync(requests),[]);
    } finally {
        await client.close();
    }
});

test('listener.json survives a brief unsubscribe and clears on stdio close', {timeout:6000}, async t => {
    const root = sandbox(t);
    live(root);
    const child = spawn(process.execPath, [source], {env:{...process.env,STUDIO_DIR:root}});
    const lines = createInterface({input:child.stdout})[Symbol.asyncIterator]();
    const send = (id, method, params) => child.stdin.write(JSON.stringify({jsonrpc:'2.0', ...(id===undefined?{}:{id}), method, params}) + '\n');
    const read = async () => JSON.parse((await lines.next()).value);
    try {
        send(1,'events/stream',{name:'feedback'});
        const active = await read();
        assert.equal(active.method,'notifications/events/active');
        assert.equal(active.params.heartbeatMs,15000);
        await read();
        const readListener = () => JSON.parse(fs.readFileSync(path.join(root,'listener.json'),'utf8'));
        assert.equal(readListener().subscribed,true);
        send(undefined,'notifications/cancelled',{requestId:1});
        await new Promise(r=>setTimeout(r,150));
        assert.equal(readListener().subscribed,true);
        child.stdin.end();
        await new Promise(r=>child.once('close',r));
        assert.equal(readListener().subscribed,false);
    } finally {
        if (child.exitCode === null && child.signalCode === null) child.kill();
    }
});
