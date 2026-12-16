package dc.marcin0816.AiMcpPlugin.aiMcpPlugin;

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
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static dc.marcin0816.AiMcpPlugin.aiMcpPlugin.Plan.require;

public final class AiMcpPlugin extends JavaPlugin implements Listener {
    private UUID owner;
    private World world;
    private Studio studio;
    private Mailbox mailbox;
    private boolean studioMode;
    private volatile boolean forward;
    private volatile Player designer;
    private int clock;
    private long revision;
    private long lastNote;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        for (String file : new String[]{"mcp.mjs", "plans/aurora.json"}) {
            if (Files.notExists(getDataFolder().toPath().resolve(file))) saveResource(file, false);
        }
        var config = getConfig();
        if (config.getString("owner-uuid", "").isBlank()) {
            getLogger().info("Bridge disabled. Set owner-uuid and world in config.yml, then restart Paper.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        try {
            owner = UUID.fromString(config.getString("owner-uuid", ""));
            world = Bukkit.getWorld(config.getString("world", "studio"));
            require(world != null, "Ustaw w config.yml nazwę załadowanego świata.");
            require(Bukkit.getOnlineMode() || "127.0.0.1".equals(getServer().getIp()),
                    "Użyj online-mode=true. Testy offline tylko na 127.0.0.1.");
            studioMode = config.getBoolean("studio-mode", false);
            forward = config.getBoolean("forward-chat", false);
            studio = new Studio(world, config.getInt("center-x"), config.getInt("floor-y", 63),
                    config.getInt("center-z"), config.getInt("blocks-per-tick", 12), this::say);
            mailbox = new Mailbox(this);
        } catch (IllegalArgumentException | IOException e) {
            getLogger().severe("Sprawdź owner-uuid, world i pracownię w config.yml: " + e.getMessage());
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
        registerCommand("ai", "Prywatny czat z asystentem budowy", (source, args) -> {
            if (source.getSender() instanceof Player p && p == designer) handle(p, String.join(" ", args));
        });
        Player current = Bukkit.getPlayer(owner);
        if (current != null) enter(current);
        Bukkit.getScheduler().runTaskTimer(this, this::tick, 1L, 1L);
        snapshot();
        getLogger().info("Studio ready: " + world.getName() + "; centre " + studio.context(null).get("origin"));
    }

    @Override
    public void onDisable() {
        if (mailbox != null) {
            mailbox.state(new LinkedHashMap<>(), false);
            mailbox.close();
        }
    }

    private void snapshot() {
        var state = studio.context(designer);
        state.put("forwardChat", forward);
        state.put("revision", revision);
        mailbox.state(state, true);
    }

    private void tick() {
        Player p = designer;
        if (p != null && studio.running()) {
            try {
                studio.tick();
            } catch (RuntimeException e) {
                studio.pause();
                say("Pauza po błędzie: " + e.getMessage());
                getLogger().warning(e.toString());
            }
        }
        if (++clock % 10 == 0 && p != null && studio.busy())
            p.sendActionBar(Component.text(studio.progress(), NamedTextColor.AQUA));
        if (clock % (p == null ? 60 : 20) == 0) snapshot();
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

    private void exit(Player p) {
        if (p != designer) return;
        revision++;
        studio.pause();
        designer = null;
        snapshot();
    }

    private void enter(Player p) {
        if (!p.getUniqueId().equals(owner) || p.getWorld() != world) return;
        designer = p;
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (designer != p) return;
            if (studioMode && !p.hasPlayedBefore()) lookout(p);
            say("Cześć! " + (forward ? "Pisz uwagi na czacie." : "Pisz: /ai <uwaga>.")
                    + " Wskaż blok celownikiem, żeby pokazać mi miejsce.");
            say("/ai start – pokaz Aurora • /ai stop • /ai wznów • /ai cofnij" + (studioMode ? " • /ai widok" : ""));
            say(status());
            snapshot();
        }, 15L);
        snapshot();
    }

    private void lookout(Player p) {
        require(studioMode, "Punkt widokowy wymaga studio-mode.");
        p.setGameMode(GameMode.CREATIVE);
        p.setFlying(true);
        p.teleport(studio.lookout());
    }

    private void say(String text) {
        Player p = designer;
        if (p != null) p.sendMessage(Component.text("◆ Studio ", NamedTextColor.AQUA)
                .append(Component.text(text, NamedTextColor.WHITE)));
    }

    private String status() {
        return studio.progress() + " • " + (mailbox.listening() ? "OpenCode nasłuchuje" : "Brak aktywnego nasłuchu OpenCode")
                + " • czat: " + (forward ? "włączony" : "tylko /ai");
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
            switch (text.toLowerCase(Locale.ROOT)) {
                case "", "help", "pomoc" ->
                        say("/ai <uwaga> • start • stop • wznów • cofnij • anuluj • status • off/on" + (studioMode ? " • widok" : ""));
                case "status" -> say(status());
                case "off" -> {
                    forward = false;
                    say("Zwykły czat wyłączony dla AI. /ai on włącza go ponownie.");
                }
                case "on" -> {
                    forward = true;
                    say("Twoje wiadomości z tego świata będą trafiać do OpenCode.");
                }
                case "widok" -> lookout(p);
                case "stop", "pauza", "pause" -> {
                    revision++;
                    studio.control("pause");
                }
                case "wznów", "wznow", "resume" -> {
                    revision++;
                    studio.control("resume");
                }
                case "cofnij", "undo" -> {
                    revision++;
                    studio.control("undo");
                }
                case "anuluj", "cancel" -> {
                    revision++;
                    studio.control("cancel");
                }
                case "start" -> {
                    require(!studio.busy(), "Projekt już trwa. Użyj /ai wznów albo /ai anuluj.");
                    long ticket = ++revision;
                    mailbox.loadDemo(plan -> {
                        if (p != designer || revision != ticket) return;
                        try {
                            studio.start(plan, false, false);
                        } catch (RuntimeException e) {
                            say(Mailbox.error(e).get("error"));
                        }
                        snapshot();
                    }, this::say);
                }
                default -> {
                    require(text.length() <= 320, "Skróć uwagę do 320 znaków.");
                    require(System.currentTimeMillis() - lastNote >= 500, "Powtórz za chwilę.");
                    lastNote = System.currentTimeMillis();
                    revision++;
                    studio.pause();
                    var context = studio.context(p);
                    context.put("revision", revision);
                    mailbox.feedback(p.getName(), text, context);
                    say((mailbox.listening() ? "Do AI → " : "Brak nasłuchu, zapis lokalny → ") + text);
                    if (studio.busy()) say("Pauza na poprawkę. Kontynuuj przez /ai wznów.");
                }
            }
        } catch (RuntimeException e) {
            say(Mailbox.error(e).get("error"));
        }
        snapshot();
    }

    Map<String, Object> execute(Mailbox.Request request) {
        require(request.expires() > System.currentTimeMillis(), "Żądanie wygasło.");
        JsonObject args = request.args();
        require(designer != null, "Budowa czeka na gracza w pracowni.");
        if (request.name().equals("scan")) return studio.scan(args);
        require(request.revision() == revision, "Gracz zmienił stan pracowni. Sprawdź najnowszą uwagę i status.");
        switch (request.name()) {
            case "say" -> {
                String text = args.get("text").getAsString().strip();
                require(!text.isEmpty() && text.length() <= 320 && text.chars().noneMatch(Character::isISOControl),
                        "Wyślij jedną linię do 320 znaków.");
                designer.sendMessage(Component.text("✦ AI ", NamedTextColor.GOLD)
                        .append(Component.text(text, NamedTextColor.WHITE)));
            }
            case "control" -> studio.control(args.get("action").getAsString());
            case "place", "plan" -> {
                studio.start(request.plan(), args.has("replace") && args.get("replace").getAsBoolean(),
                        args.has("interrupt") && args.get("interrupt").getAsBoolean());
            }
            default -> throw new IllegalArgumentException("Nieznana operacja.");
        }
        if (!request.name().equals("say")) revision++;
        snapshot();
        return studio.context(designer);
    }
}
