package dc.marcin0816.auroraaicraft;

import dc.marcin0816.auroraaicraft.build.Holograms;
import dc.marcin0816.auroraaicraft.build.Preview;
import dc.marcin0816.auroraaicraft.build.Studio;
import dc.marcin0816.auroraaicraft.build.Timelapse;
import dc.marcin0816.auroraaicraft.build.Timeline;
import dc.marcin0816.auroraaicraft.config.WorldSettings;
import dc.marcin0816.auroraaicraft.feedback.FeedbackClaims;
import dc.marcin0816.auroraaicraft.feedback.Mailbox;
import dc.marcin0816.auroraaicraft.feedback.ReplyWait;
import dc.marcin0816.auroraaicraft.i18n.Messages;
import dc.marcin0816.auroraaicraft.model.BuildTarget;
import dc.marcin0816.auroraaicraft.model.Hologram;

import com.google.gson.JsonObject;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.GameRule;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLocaleChangeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.WorldLoadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.HashMap;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import static dc.marcin0816.auroraaicraft.model.Plan.require;

public final class AuroraAiCraft extends JavaPlugin implements Listener {
    private UUID owner;
    private Predicate<Player> loggedIn = player -> true;
    private World world;
    private Studio studio;
    private WorldSettings worlds;
    private final Map<UUID, Studio> studios = new HashMap<>();
    private final Map<UUID, Holograms> displays = new HashMap<>();
    private final Map<UUID, Boolean> forwarding = new HashMap<>();
    private Mailbox mailbox;
    private Messages messages;
    private final ReplyWait waiting = new ReplyWait();
    private final FeedbackClaims claims = new FeedbackClaims();
    private boolean studioMode;
    private boolean timelapseEnabled = true;
    private volatile boolean forward;
    private volatile Player designer;
    private int clock;
    private volatile long revision;
    private long lastNote;
    private long lastAnswer;
    private String probe;
    private long probeDeadline;
    private Preview preview;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        var config = getConfig();
        messages = new Messages(config.getString("language", "auto"));
        try {
            if (!WorldSettings.enabled(config)) {
                getLogger().info(messages.text("config.off"));
                getServer().getPluginManager().disablePlugin(this);
                return;
            }
            installDefault("mcp.mjs", "0321571e561f8b5be6399f213797822463353155c3e3d96465880f747b788c83",
                    "cd25f44b172868f2641e05d69f29823378978b794dec3e0676b3a10f632e12b8",
                    "fe71e75e7de9e02b1e0249061dd93cc422baaeef9f56205735c05f94eb4c1f29",
                    "e97c022c9bdff3f936e74792d6d944e37aa51532879494f121246213a84b3c93",
                    "eded8f369eb7c13e50867e1ca06364b79ee85b2f58bacf8c850617a549f955d7",
                    "e07c3660f188ffb8b95cc83cbbebf55fa2bd9f7cd268cf75d1d96ee338aa5840",
                    "832bcf6c559969d84f0939a7e132f874c96b53be21457682da339915bdac0ba6",
                    "8bcee775c102b8be0817741105e7f968f97ef8465a3dd7c402bee0a2263e0be4",
                    "9c5e536e23673ffef20dea75f14e9931a8307ef63a29f9755e25dce5c059d8fb",
                    "2acfb3e05d0d3a98db69113df0aa71824c35daab75a9d9ef3003a8bd624f1fed");
            installDefault("automation/feedback.js", "45ca8b790dbe1dfe610263ee0523884e8baf579dd53da3ecd58e81459026c4c2",
                    "90fbe6484e17d828e20d4af4f02b32f9fc82a20a58d0deb1a6c13e93d4a65625",
                    "e07d8fd4460e1bfa08400f33819471d29991f0fdf8bd75c93409569d9cdb7481");
            installDefault("plans/aurora.json", "ad12689573681b1ccf0694ab42fb84d6baed7bace8b699c864f0dd0363ee23e2");
            if (config.getString("owner-uuid", "").isBlank()) {
                getLogger().info(messages.text("config.disabled"));
                getServer().getPluginManager().disablePlugin(this);
                return;
            }
            owner = UUID.fromString(config.getString("owner-uuid", ""));
            if (WorldSettings.requireAuthMe(config, Bukkit.getOnlineMode(), getServer().getIp())) {
                var authMe = getServer().getPluginManager().getPlugin("AuthMe");
                require(authMe != null && authMe.isEnabled(), "config.authme");
                try {
                    loggedIn = new AuthMeLogin(this, authMe, owner, this::enter, this::exit);
                } catch (LinkageError e) {
                    throw new Messages.Problem("config.authme");
                }
                getLogger().info(messages.text("config.authmeReady"));
            }
            worlds = WorldSettings.read(config);
            timelapseEnabled = config.getBoolean("timelapse", true);
            studioMode = !worlds.auto() && config.getBoolean("studio-mode", false);
            if (!worlds.auto()) {
                world = Bukkit.getWorld(worlds.world());
                require(world != null && worlds.accepts(world.getName()), "config.world");
                studio = studioFor(world);
            }
            mailbox = new Mailbox(this, messages, worlds.limit(), this::execute);
        } catch (IllegalArgumentException | IOException e) {
            getLogger().severe(messages.text("config.check", e instanceof Messages.Problem ? messages.error(e) : e.getMessage()));
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        if (studioMode) {
            world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
            world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
            world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
            world.setGameRule(GameRule.RANDOM_TICK_SPEED, 0);
            world.setGameRule(GameRule.SPAWN_RADIUS, 0);
            world.setTime(2000);
            world.setStorm(false);
            world.setThundering(false);
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        for (World loaded : Bukkit.getWorlds()) loadDisplays(loaded);
        registerCommand("ai", messages.text("config.command"), (source, args) -> {
            if (!(source.getSender() instanceof Player p) || !authorized(p)) return;
            enter(p);
            if (p == designer) handle(p, String.join(" ", args));
            else p.sendMessage(Component.text(messages.text("chat.denied"), NamedTextColor.RED));
        });
        Player current = Bukkit.getPlayer(owner);
        if (current != null) enter(current);
        Bukkit.getScheduler().runTaskTimer(this, this::tick, 1L, 1L);
        snapshot();
        getLogger().info(messages.text("config.ready", worlds.world(), worlds.fallback().coordinates()));
    }

    private Holograms displaysFor(World w) {
        return displays.computeIfAbsent(w.getUID(), id -> new Holograms(w, worlds.origin(w.getName())));
    }

    private Studio studioFor(World w) {
        return studios.computeIfAbsent(w.getUID(), id -> new Studio(w, worlds.origin(w.getName()),
                getConfig().getInt("blocks-per-tick", 12), messages, this::say, displaysFor(w), worlds.limit(),
                new Timelapse(this, w, worlds.origin(w.getName()), messages, this::say, timelapseEnabled)));
    }

    private void loadDisplays(World w) {
        if (worlds.accepts(w.getName())) displaysFor(w).refresh();
    }

    @EventHandler
    public void loadWorld(WorldLoadEvent event) {
        loadDisplays(event.getWorld());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void unloadWorld(WorldUnloadEvent event) {
        World w = event.getWorld();
        if (world == w) {
            if (designer != null) exit(designer);
            world = null;
            studio = null;
        }
        Studio removed = studios.remove(w.getUID());
        if (removed != null) removed.timelapse().close();
        var labels = displays.remove(w.getUID());
        if (labels != null) labels.close();
    }

    @EventHandler
    public void loadEntities(EntitiesLoadEvent event) {
        var labels = displays.get(event.getWorld().getUID());
        if (labels == null) return;
        for (var entity : event.getEntities()) {
            if (entity instanceof TextDisplay text) labels.reconcile(text);
        }
    }

    @EventHandler
    public void loadChunk(ChunkLoadEvent event) {
        var labels = displays.get(event.getWorld().getUID());
        if (labels == null || labels.empty()) return;
        int x = event.getChunk().getX(), z = event.getChunk().getZ();
        UUID id = event.getWorld().getUID();
        Bukkit.getScheduler().runTask(this, () -> {
            if (displays.get(id) == labels) labels.chunk(x, z, true);
        });
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void unloadChunk(ChunkUnloadEvent event) {
        var labels = displays.get(event.getWorld().getUID());
        if (labels != null) labels.chunk(event.getChunk().getX(), event.getChunk().getZ(), false);
    }

    // Only upgrade unmodified defaults. Custom bridges and plans belong to the server.
    private void installDefault(String name, String... previousHashes) throws IOException {
        var path = getDataFolder().toPath().resolve(name);
        if (Files.notExists(path)) {
            saveResource(name, false);
        } else if (Files.isRegularFile(path) && !Files.isSymbolicLink(path) && Files.size(path) < 200_000) {
            try {
                byte[] digest = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path));
                if (Set.of(previousHashes).contains(HexFormat.of().formatHex(digest))) saveResource(name, true);
            } catch (NoSuchAlgorithmException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    @Override
    public void onDisable() {
        clearPreview();
        studios.values().forEach(s -> s.timelapse().close());
        displays.values().forEach(Holograms::close);
        if (mailbox != null) {
            mailbox.state(new LinkedHashMap<>(), false);
            mailbox.close();
        }
    }

    private Map<String, Object> context() {
        Map<String, Object> state = studio == null ? new LinkedHashMap<>() : studio.context(designer);
        if (studio == null) {
            state.put("language", messages.language());
            state.put("online", false);
            state.put("busy", false);
            state.put("paused", false);
            state.put("progress", messages.text("error.offline"));
        }
        if (designer != null) target().describe(state);
        state.put("worldMode", worlds.world());
        state.put("lastAnswer", lastAnswer);
        state.put("forwardChat", forward);
        state.put("revision", revision);
        state.put("thinking", waiting.thinking());
        if (waiting.thinking()) {
            long now = System.nanoTime();
            state.put("waitingSeconds", waiting.seconds(now));
            if (!studio.busy()) state.put("progress", waiting.display(now, messages));
        }
        return state;
    }

    private BuildTarget target() {
        return new BuildTarget(mailbox.serverId(), mailbox.boot(), revision, designer.getName(),
                designer.getUniqueId().toString(), designer.getWorld().getUID().toString(), studio.origin().coordinates());
    }

    private void snapshot() {
        if (preview != null && (designer == null || !preview.current(target()))) clearPreview();
        var state = context();
        state.put("pluginVersion", getPluginMeta().getVersion());
        mailbox.state(state, true);
    }

    private void clearPreview() {
        if (preview == null) return;
        preview.close();
        preview = null;
    }

    private void beginWait() {
        beginWait(false);
    }

    private void beginWait(boolean fromBridge) {
        // An MCP say(thinking=true) already proves the bridge is delivering messages.
        if (!fromBridge && !mailbox.listening()) return;
        waiting.begin(System.nanoTime(), studio.running());
        showActivity();
    }

    private void finishWait() {
        if (waiting.thinking() && designer != null) designer.sendActionBar(Component.empty());
        waiting.finish();
    }

    private void showActivity() {
        if (waiting.thinking())
            designer.sendActionBar(Component.text(waiting.display(System.nanoTime(), messages), NamedTextColor.GOLD));
        else if (studio.busy())
            designer.sendActionBar(Component.text(studio.progress(), NamedTextColor.AQUA));
        else
            designer.sendActionBar(Component.text("✓ " + messages.text("status.done"), NamedTextColor.GREEN));
    }

    private void tick() {
        Player p = designer;
        if (p != null && !authorized(p)) {
            exit(p);
            return;
        }
        if (p != null && p.getWorld() != world) {
            enter(p);
            return;
        }
        if (probe != null && System.currentTimeMillis() > probeDeadline) {
            probe = null;
            say(messages.text("doctor.timeout"));
        }
        if (preview != null && clock % 20 == 0) {
            if (p != null && preview.current(target())) preview.draw();
            else clearPreview();
        }
        boolean finished = false;
        if (p != null && studio.running()) {
            try {
                studio.tick(waiting.pending());
                // A correction can end with the original project still paused and busy.
                finished = !studio.running();
                if (finished) waiting.buildFinished(System.nanoTime());
            } catch (RuntimeException e) {
                studio.pause();
                finishWait();
                say(messages.text("build.failure", e.getMessage()));
                getLogger().warning(e.toString());
            }
        }
        clock++;
        if (waiting.pending() && (finished || clock % 4 == 0)) {
            String expired = waiting.expiration(System.nanoTime(), mailbox.listening());
            if (expired != null) {
                finishWait();
                say(messages.text(expired));
            }
        }
        boolean refresh = waiting.thinking() ? clock % 4 == 0 : studio != null && studio.busy() && clock % 10 == 0;
        if (p != null && (finished || refresh)) showActivity();
        if (finished || clock % (p == null ? 60 : 20) == 0) snapshot();
        if (p != null && studio != null) studio.timelapse().tick();
    }

    @EventHandler
    public void join(PlayerJoinEvent e) {
        enter(e.getPlayer());
    }

    @EventHandler
    public void leave(PlayerQuitEvent e) {
        exit(e.getPlayer());
    }

    @EventHandler
    public void change(PlayerChangedWorldEvent e) {
        enter(e.getPlayer());
    }

    @EventHandler
    public void locale(PlayerLocaleChangeEvent e) {
        if (e.getPlayer() != designer) return;
        messages.updateLocale(e.locale());
        snapshot();
    }

    private void exit(Player p) {
        if (p != designer) return;
        revision++;
        studio.pause();
        studio.timelapse().stopPlayback(false);
        forwarding.put(world.getUID(), forward);
        finishWait();
        probe = null;
        lastAnswer = 0;
        designer = null;
        forward = false;
        if (worlds.auto()) {
            world = null;
            studio = null;
        }
        snapshot();
    }

    private boolean authorized(Player p) {
        return p != null && owner.equals(p.getUniqueId()) && p.isOnline() && loggedIn.test(p);
    }

    private void enter(Player p) {
        if (!authorized(p)) return;
        World destination = p.getWorld();
        if (p == designer && destination == world) return;
        if (designer != null) exit(designer);
        messages.updateLocale(p.locale());
        if (!worlds.accepts(destination.getName())) return;
        try {
            studio = studioFor(destination);
        } catch (IllegalArgumentException ex) {
            p.sendMessage(Component.text(messages.error(ex), NamedTextColor.RED));
            return;
        }
        world = destination;
        revision++;
        forward = forwarding.getOrDefault(world.getUID(), getConfig().getBoolean("forward-chat", false));
        designer = p;
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (designer != p || world != destination || p.getWorld() != destination || !authorized(p)) return;
            if (studioMode && !p.hasPlayedBefore()) lookout(p);
            say(messages.text("chat.welcome", messages.text(forward ? "chat.normal" : "chat.command")));
            say(messages.text("chat.shortcuts") + viewHint());
            say(status());
            snapshot();
        }, 15L);
        snapshot();
    }

    private void lookout(Player p) {
        require(studioMode, "chat.lookout");
        p.setGameMode(GameMode.CREATIVE);
        p.setFlying(true);
        p.teleport(studio.lookout());
    }

    private void say(String text) {
        Player p = designer;
        if (p != null) p.sendMessage(Component.text("◆ " + getName() + " ", NamedTextColor.AQUA)
                .append(Component.text(text, NamedTextColor.WHITE)));
    }

    private String status() {
        String activity = waiting.thinking() ? waiting.display(System.nanoTime(), messages) : studio.progress();
        return activity + " • " + messages.text(mailbox.listening() ? "status.listening" : "status.offline")
                + " • " + messages.text(forward ? "status.chat" : "status.command");
    }

    private String viewHint() {
        return studioMode ? " • " + messages.text("chat.view") : "";
    }

    private void control(String action) {
        revision++;
        finishWait();
        studio.control(action);
    }

    private void doctor(Player player) {
        var signal = mailbox.signal();
        say(messages.text("doctor.info", signal.profile(), mailbox.serverId(), getPluginMeta().getVersion(),
                signal.version(), world.getName(), studio.origin().coordinates()));
        say(messages.text("doctor.status", messages.text(signal.connected() ? "doctor.yes" : "doctor.no"),
                signal.age() < 0 ? "—" : signal.age() + " s", messages.text(mailbox.listening() ? "doctor.yes" : "doctor.no"),
                lastAnswer == 0 ? "—" : (System.currentTimeMillis() - lastAnswer) / 1000 + " s"));
        if (!mailbox.listening() || probe != null) return;
        probe = UUID.randomUUID().toString();
        probeDeadline = System.currentTimeMillis() + 60_000;
        say(messages.text("doctor.sent"));
        claims.doctor(mailbox.probe(player.getName(), probe, context()), revision);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void chat(AsyncChatEvent event) {
        Player p = event.getPlayer();
        if (!forward || p != designer) return;
        long ticket = revision;
        event.setCancelled(true);
        String text = PlainTextComponentSerializer.plainText().serialize(event.originalMessage());
        Bukkit.getScheduler().runTask(this, () -> {
            if (forward && p == designer && ticket == revision && p.getWorld() == world && authorized(p)) handle(p, text);
        });
    }

    private void handle(Player p, String message) {
        String text = message.strip();
        try {
            String command = text.toLowerCase(Locale.ROOT);
            switch (command) {
                case "", "help", "pomoc", "lang", "language", "język", "jezyk" ->
                        say(messages.text("chat.help") + viewHint());
                case "lang en", "lang pl", "lang auto", "language en", "language pl", "language auto",
                     "język en", "język pl", "język auto", "jezyk en", "jezyk pl", "jezyk auto" -> {
                    messages.select(command.substring(command.indexOf(' ') + 1), p.locale());
                    say(messages.text("chat.language"));
                }
                case "status" -> {
                    say(status());
                    say(studio.areaInfo());
                }
                case "size", "area", "obszar", "rozmiar" -> say(studio.areaInfo());
                case "doctor", "diagnostyka" -> doctor(p);
                case "approve", "zatwierdź", "zatwierdz" -> {
                    require(preview != null && preview.current(target()), "preview.none");
                    studio.start(preview.plan(), false, false);
                    revision++;
                    finishWait();
                    showActivity();
                }
                case "reject", "odrzuć", "odrzuc" -> {
                    require(preview != null, "preview.none");
                    clearPreview();
                    revision++;
                    finishWait();
                    say(messages.text("preview.rejected"));
                }
                case "off" -> {
                    forward = false;
                    say(messages.text("chat.off"));
                }
                case "on" -> {
                    forward = true;
                    say(messages.text("chat.on"));
                }
                case "widok", "view" -> lookout(p);
                case "stop", "pauza", "pause" -> control("pause");
                case "wznów", "wznow", "resume" -> control("resume");
                case "cofnij", "undo" -> control("undo");
                case "anuluj", "cancel" -> control("cancel");
                case "płotki", "plotki", "fences" -> {
                    require(!studio.busy(), "chat.busy");
                    studio.reconnect(p);
                    revision++;
                    finishWait();
                    showActivity();
                }
                case "timelapse", "timelaps", "tl" -> timelapseCommand(p, "");
                case "start" -> {
                    require(!studio.busy(), "chat.busy");
                    finishWait();
                    long ticket = ++revision;
                    mailbox.loadDemo(plan -> {
                        if (p != designer || revision != ticket || !authorized(p)) return;
                        try {
                            studio.start(plan, false, false);
                        } catch (RuntimeException e) {
                            say(messages.error(e));
                        }
                        snapshot();
                    }, this::say);
                }
                default -> {
                    if (command.startsWith("timelapse ") || command.startsWith("timelaps ")) {
                        timelapseCommand(p, text.substring(text.indexOf(' ') + 1));
                        break;
                    }
                    if (command.startsWith("size ") || command.startsWith("area ")
                            || command.startsWith("obszar ") || command.startsWith("rozmiar ")) {
                        studio.resize(command.substring(command.indexOf(' ') + 1).strip());
                        revision++;
                        finishWait();
                        say(studio.areaInfo());
                        break;
                    }
                    require(text.length() <= 320, "chat.long");
                    require(System.currentTimeMillis() - lastNote >= 500, "chat.wait");
                    lastNote = System.currentTimeMillis();
                    revision++;
                    studio.pause();
                    finishWait();
                    beginWait();
                    // The listener may send a reply immediately. Publish the new revision first.
                    snapshot();
                    claims.build(mailbox.feedback(p.getName(), text, context()), revision);
                    say(messages.text(waiting.pending() ? "chat.sent" : "chat.saved", text));
                    if (studio.busy()) say(messages.text("chat.paused"));
                    return;
                }
            }
        } catch (RuntimeException e) {
            say(messages.error(e));
        }
        snapshot();
    }

    private void timelapseCommand(Player p, String args) {
        String raw = args.strip();
        Timelapse tl = studio.timelapse();
        if (raw.isEmpty()) {
            say(messages.text("timelapse.info", messages.text(tl.enabled() ? "timelapse.recOn" : "timelapse.recOff"),
                    tl.list().size()));
            say(messages.text("timelapse.hint"));
            return;
        }
        switch (raw.toLowerCase(Locale.ROOT)) {
            case "on" -> {
                timelapseEnabled = true;
                for (Studio s : studios.values()) s.timelapse().setEnabled(true);
                say(messages.text("timelapse.toggledOn"));
            }
            case "off" -> {
                timelapseEnabled = false;
                for (Studio s : studios.values()) s.timelapse().setEnabled(false);
                say(messages.text("timelapse.toggledOff"));
            }
            case "stop" -> {
                if (tl.playing()) tl.stopPlayback(true);
                else say(messages.text("timelapse.notPlaying"));
            }
            case "list" -> {
                List<Timeline.Snapshot> items = tl.list();
                if (items.isEmpty()) say(messages.text("timelapse.none"));
                else for (int i = 0; i < items.size(); i++) say(tl.labelLine(items.get(i), i + 1));
            }
            default -> {
                boolean orbit = false;
                Integer index = null, seconds = null;
                for (String token : raw.split("\\s+")) {
                    String lower = token.toLowerCase(Locale.ROOT);
                    try {
                        if (lower.equals("play") || lower.equals("odtworz") || lower.equals("odtwórz")) continue;
                        if (lower.equals("orbit")) { orbit = true; continue; }
                        if (token.startsWith("#")) { index = Integer.valueOf(token.substring(1)); continue; }
                        if (seconds == null) { seconds = Integer.valueOf(token); continue; }
                    } catch (NumberFormatException ignored) {
                        throw new Messages.Problem("timelapse.args");
                    }
                    throw new Messages.Problem("timelapse.args");
                }
                require(!studio.busy(), "timelapse.busy");
                tl.start(p, index, seconds == null ? 20 : seconds, orbit);
            }
        }
    }

    private Map<String, Object> execute(Mailbox.Request request) {
        require(request.expires() > System.currentTimeMillis(), "error.expired");
        if (request.name().equals("check"))
            return Map.of("boot", mailbox.boot(), "serverId", mailbox.serverId(), "pluginVersion", getPluginMeta().getVersion());
        JsonObject args = request.args();
        require(authorized(designer), "error.offline");
        BuildTarget current = target(), incoming = request.target();
        boolean sameSession = current.serverId().equals(incoming.serverId()) && current.boot().equals(incoming.boot())
                && current.player().equals(incoming.player()) && current.playerUuid().equals(incoming.playerUuid())
                && current.worldUuid().equals(incoming.worldUuid()) && current.origin().equals(incoming.origin())
                && designer.getWorld() == world && worlds.accepts(world.getName());
        boolean mutating = switch (request.name()) {
            case "place", "plan", "preview", "control", "claim", "doctor" -> true;
            case "holo" -> !"list".equals(args.get("action").getAsString());
            default -> false;
        };
        require(sameSession && (!mutating || current.revision() == incoming.revision()), "error.revision");
        if (!request.name().equals("claim")) waiting.pulse(System.nanoTime());
        if (request.name().equals("claim")) {
            return claims.claim(args.get("eventId").getAsString(), args.get("listener").getAsString(), revision,
                    System.currentTimeMillis());
        }
        if (request.name().equals("scan")) return studio.scan(args);
        if (request.name().equals("preview")) {
            var next = studio.preview(designer, request.target(), request.plan(),
                    args.has("suggest") && args.get("suggest").getAsBoolean());
            clearPreview();
            try {
                var info = next.show(this, messages);
                preview = next;
                return info;
            } catch (RuntimeException e) {
                next.close();
                throw e;
            }
        }
        if (request.name().equals("doctor")) {
            require(probe != null && probe.equals(args.get("probe").getAsString())
                    && System.currentTimeMillis() <= probeDeadline, "error.expired");
            probe = null;
            lastAnswer = System.currentTimeMillis();
            say(messages.text("doctor.ok"));
            snapshot();
            return Map.of("answered", true);
        }
        switch (request.name()) {
            case "holo" -> {
                if (args.get("action").getAsString().equals("list"))
                    return Map.of("holograms", studio.labels());
                studio.edit(Hologram.Edit.parse(args, studio.area()));
            }
            case "say" -> {
                String text = args.get("text").getAsString().strip();
                require(!text.isEmpty() && text.length() <= 320 && text.chars().noneMatch(Character::isISOControl),
                        "error.reply");
                designer.sendMessage(Component.text("✦ AI ", NamedTextColor.GOLD)
                        .append(Component.text(text, NamedTextColor.WHITE)));
                lastAnswer = System.currentTimeMillis();
                if (incoming.revision() != current.revision()) {
                    // Late reply to an older message: show it without clearing a newer pending wait.
                } else if (args.has("thinking") && args.get("thinking").getAsBoolean()) beginWait(true);
                else if (waiting.afterBuild()) {
                    waiting.finish();
                    showActivity();
                } else finishWait();
            }
            case "control" -> {
                studio.control(args.get("action").getAsString());
                finishWait();
            }
            case "place", "plan" -> {
                studio.start(request.plan(), args.has("replace") && args.get("replace").getAsBoolean(),
                        args.has("interrupt") && args.get("interrupt").getAsBoolean());
                waiting.buildStarted();
                showActivity();
            }
            default -> throw new Messages.Problem("error.operation");
        }
        if (!request.name().equals("say")) revision++;
        snapshot();
        return context();
    }
}
