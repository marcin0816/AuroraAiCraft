package dc.marcin0816.auroraaicraft;

import com.google.gson.JsonObject;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.GameRules;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLocaleChangeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static dc.marcin0816.auroraaicraft.Plan.require;

public final class AuroraAiCraft extends JavaPlugin implements Listener {
    private UUID owner;
    private World world;
    private Studio studio;
    private Mailbox mailbox;
    private Messages messages;
    private final ReplyWait waiting = new ReplyWait();
    private boolean studioMode;
    private volatile boolean forward;
    private volatile Player designer;
    private int clock;
    private long revision;
    private long lastNote;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        var config = getConfig();
        messages = new Messages(config.getString("language", "auto"));
        try {
            installDefault("mcp.mjs", "0321571e561f8b5be6399f213797822463353155c3e3d96465880f747b788c83",
                    "cd25f44b172868f2641e05d69f29823378978b794dec3e0676b3a10f632e12b8",
                    "fe71e75e7de9e02b1e0249061dd93cc422baaeef9f56205735c05f94eb4c1f29",
                    "e97c022c9bdff3f936e74792d6d944e37aa51532879494f121246213a84b3c93");
            installDefault("plans/aurora.json", "ad12689573681b1ccf0694ab42fb84d6baed7bace8b699c864f0dd0363ee23e2");
            if (config.getString("owner-uuid", "").isBlank()) {
                getLogger().info(messages.text("config.disabled"));
                getServer().getPluginManager().disablePlugin(this);
                return;
            }
            owner = UUID.fromString(config.getString("owner-uuid", ""));
            world = Bukkit.getWorld(config.getString("world", "studio"));
            require(world != null, "config.world");
            require(Bukkit.getOnlineMode() || "127.0.0.1".equals(getServer().getIp()), "config.online");
            studioMode = config.getBoolean("studio-mode", false);
            forward = config.getBoolean("forward-chat", false);
            studio = new Studio(world, config.getInt("center-x"), config.getInt("floor-y", 63),
                    config.getInt("center-z"), config.getInt("blocks-per-tick", 12), messages, this::say);
            mailbox = new Mailbox(this, messages);
        } catch (IllegalArgumentException | IOException e) {
            getLogger().severe(messages.text("config.check", e instanceof Messages.Problem ? messages.error(e) : e.getMessage()));
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        if (studioMode) {
            world.setGameRule(GameRules.ADVANCE_TIME, false);
            world.setGameRule(GameRules.ADVANCE_WEATHER, false);
            world.setGameRule(GameRules.SPAWN_MOBS, false);
            world.setGameRule(GameRules.RANDOM_TICK_SPEED, 0);
            world.setGameRule(GameRules.RESPAWN_RADIUS, 0);
            world.setTime(2000);
            world.setStorm(false);
            world.setThundering(false);
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        registerCommand("ai", messages.text("config.command"), (source, args) -> {
            if (source.getSender() instanceof Player p && p == designer) handle(p, String.join(" ", args));
        });
        Player current = Bukkit.getPlayer(owner);
        if (current != null) enter(current);
        Bukkit.getScheduler().runTaskTimer(this, this::tick, 1L, 1L);
        snapshot();
        getLogger().info(messages.text("config.ready", world.getName(), studio.context(null).get("origin")));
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
        if (mailbox != null) {
            mailbox.state(new LinkedHashMap<>(), false);
            mailbox.close();
        }
    }

    private Map<String, Object> context() {
        var state = studio.context(designer);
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

    private void snapshot() {
        var state = context();
        state.put("pluginVersion", getPluginMeta().getVersion());
        mailbox.state(state, true);
    }

    private void beginWait() {
        if (!mailbox.listening()) return;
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
        boolean refresh = waiting.thinking() ? clock % 4 == 0 : studio.busy() && clock % 10 == 0;
        if (p != null && (finished || refresh)) showActivity();
        if (finished || clock % (p == null ? 60 : 20) == 0) snapshot();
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
        if (e.getPlayer().getWorld() == world) enter(e.getPlayer());
        else exit(e.getPlayer());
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
        designer = null;
        finishWait();
        snapshot();
    }

    private void enter(Player p) {
        if (!p.getUniqueId().equals(owner) || p.getWorld() != world) return;
        designer = p;
        messages.updateLocale(p.locale());
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (designer != p) return;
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

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void chat(AsyncChatEvent event) {
        Player p = event.getPlayer();
        if (!forward || p != designer) return;
        event.setCancelled(true);
        String text = PlainTextComponentSerializer.plainText().serialize(event.originalMessage());
        Bukkit.getScheduler().runTask(this, () -> {
            if (forward && p == designer) handle(p, text);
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
                case "status" -> say(status());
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
                case "start" -> {
                    require(!studio.busy(), "chat.busy");
                    finishWait();
                    long ticket = ++revision;
                    mailbox.loadDemo(plan -> {
                        if (p != designer || revision != ticket) return;
                        try {
                            studio.start(plan, false, false);
                        } catch (RuntimeException e) {
                            say(messages.error(e));
                        }
                        snapshot();
                    }, this::say);
                }
                default -> {
                    require(text.length() <= 320, "chat.long");
                    require(System.currentTimeMillis() - lastNote >= 500, "chat.wait");
                    lastNote = System.currentTimeMillis();
                    revision++;
                    studio.pause();
                    finishWait();
                    beginWait();
                    // The listener may send a reply immediately. Publish the new revision first.
                    snapshot();
                    mailbox.feedback(p.getName(), text, context());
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

    Map<String, Object> execute(Mailbox.Request request) {
        require(request.expires() > System.currentTimeMillis(), "error.expired");
        JsonObject args = request.args();
        require(designer != null, "error.offline");
        if (request.name().equals("scan")) return studio.scan(args);
        require(request.revision() == revision, "error.revision");
        switch (request.name()) {
            case "say" -> {
                String text = args.get("text").getAsString().strip();
                require(!text.isEmpty() && text.length() <= 320 && text.chars().noneMatch(Character::isISOControl),
                        "error.reply");
                designer.sendMessage(Component.text("✦ AI ", NamedTextColor.GOLD)
                        .append(Component.text(text, NamedTextColor.WHITE)));
                if (args.has("thinking") && args.get("thinking").getAsBoolean()) beginWait();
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
