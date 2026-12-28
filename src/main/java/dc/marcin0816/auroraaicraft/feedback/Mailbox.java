package dc.marcin0816.auroraaicraft.feedback;

import dc.marcin0816.auroraaicraft.i18n.Messages;
import dc.marcin0816.auroraaicraft.model.BuildArea;
import dc.marcin0816.auroraaicraft.model.BuildTarget;
import dc.marcin0816.auroraaicraft.model.Plan;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.io.IOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;

import static dc.marcin0816.auroraaicraft.model.Plan.require;

/**
 * Private file mailbox: no remote console, HTTP listener or player-controlled file paths.
 */
public final class Mailbox implements AutoCloseable {
    public record Request(String name, JsonObject args, Plan plan, long expires, BuildTarget target) {
    }

    public record Signal(String profile, String version, long time, boolean subscribed) {
        public long age() {
            return time == 0 ? -1 : Math.max(0, System.currentTimeMillis() - time) / 1000;
        }

        public boolean connected() {
            return time != 0 && age() < 25;
        }
    }

    private final String boot = UUID.randomUUID().toString();
    private final String serverId;
    private final ScheduledExecutorService io = Executors.newSingleThreadScheduledExecutor();
    private final Path root;
    private final Plugin plugin;
    private final Function<Request, Map<String, Object>> execute;
    private final Messages messages;
    private final BuildArea limit;
    private final Gson gson = new Gson();
    private long lastEvent;
    private volatile Signal signal = new Signal("—", "—", 0, false);
    private long lastListenerPulse;

    public Mailbox(Plugin plugin, Messages messages, BuildArea limit,
                   Function<Request, Map<String, Object>> execute) throws IOException {
        this.plugin = plugin;
        this.execute = execute;
        this.messages = messages;
        this.limit = limit;
        root = plugin.getDataFolder().toPath();
        for (String name : new String[]{"events", "requests", "replies", "plans"})
            Files.createDirectories(root.resolve(name));
        Path identity = root.resolve("server-id");
        if (Files.notExists(identity)) write(identity, UUID.randomUUID().toString());
        serverId = UUID.fromString(Files.readString(identity).strip()).toString();
        try (var files = Files.newDirectoryStream(root.resolve("events"), "*.json")) {
            for (Path file : files) {
                String name = file.getFileName().toString();
                if (name.matches("\\d{13,16}\\.json"))
                    lastEvent = Math.max(lastEvent, Long.parseLong(name.substring(0, name.length() - 5)));
            }
        }
        io.scheduleWithFixedDelay(this::receive, 0, 150, TimeUnit.MILLISECONDS);
    }

    public String serverId() { return serverId; }
    public String boot() { return boot; }
    public Signal signal() { return signal; }

    static void write(Path target, String json) throws IOException {
        Path temp = Files.createTempFile(target.getParent(), ".new-", ".tmp");
        try {
            Files.writeString(temp, json);
            replace(temp, target);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    // On Windows an open destination can deny replacement; a locked source can
    // produce a plain FileSystemException. Stay on the mailbox worker to keep
    // revisions in order and the old JSON readable throughout the retry window.
    @SuppressWarnings("BusyWait") // bounded blocking backoff, not a spin loop
    private static void replace(Path temp, Path target) throws IOException {
        for (int delay = 10; ; delay *= 2) {
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                return;
            } catch (FileSystemException e) {
                boolean possibleLock = e instanceof AccessDeniedException || e.getClass() == FileSystemException.class;
                if (!possibleLock || delay > 160) throw e;
                try {
                    Thread.sleep(delay);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw e;
                }
            }
        }
    }

    private void publish(String file, Object data) {
        io.execute(() -> {
            try {
                write(root.resolve(file), gson.toJson(data));
            } catch (IOException e) {
                plugin.getLogger().warning(messages.text("mail.write", file, e));
            }
        });
    }

    public void state(Map<String, Object> info, boolean active) {
        info.put("active", active);
        info.put("serverId", serverId);
        info.put("boot", boot);
        info.put("time", System.currentTimeMillis());
        info.put("connected", signal.connected());
        info.put("bridgeVersion", signal.version());
        info.put("profile", signal.profile());
        info.put("signalAge", signal.age());
        info.put("listener", listening());
        publish("state.json", info);
    }

    public boolean listening() {
        Signal s = signal;
        return s.connected() && s.subscribed();
    }

    public long feedback(String player, String text, Map<String, Object> context) {
        return event(Map.of("kind", "build", "text", text, "player", player, "context", context));
    }

    public long probe(String player, String nonce, Map<String, Object> context) {
        return event(Map.of("kind", "doctor", "text", "/ai doctor", "probe", nonce, "player", player, "context", context));
    }

    private long event(Map<String, Object> data) {
        lastEvent = Math.max(lastEvent + 1, System.currentTimeMillis());
        publish("events/" + lastEvent + ".json", data);
        return lastEvent;
    }

    private JsonObject read(Path file) throws IOException {
        require(Files.isRegularFile(file) && !Files.isSymbolicLink(file) && Files.size(file) <= 8_000_000, "error.file");
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    private Plan plan(String name) throws IOException {
        require(name.matches("[a-z0-9_-]{1,48}"), "error.name");
        return Plan.parse(read(root.resolve("plans").resolve(name + ".json")), limit);
    }

    public void loadDemo(Consumer<Plan> ready, Consumer<String> failed) {
        io.execute(() -> {
            try {
                Plan demo = plan("aurora");
                sync(() -> ready.accept(demo));
            } catch (Messages.Problem e) {
                sync(() -> failed.accept(messages.error(e)));
            } catch (Exception e) {
                sync(() -> failed.accept(messages.text("error.demo")));
            }
        });
    }

    private void sync(Runnable fn) {
        if (plugin.isEnabled()) Bukkit.getScheduler().runTask(plugin, fn);
    }

    void heartbeat() {
        long now = System.currentTimeMillis();
        JsonObject listener = readHeartbeat("listener.json", now);
        JsonObject bridge = readHeartbeat("bridge.json", now);
        if (listener != null && listener.get("subscribed").getAsBoolean()) {
            lastListenerPulse = now;
            signal = new Signal(profile(listener), version(listener), listener.get("time").getAsLong(), true);
            return;
        }
        // A brief event-stream resubscribe must not clear the subscription immediately.
        // bridge.json proves the bridge process is still alive while listener.json refreshes.
        JsonObject source = bridge != null ? bridge : listener;
        if (source != null) {
            boolean subscribed = lastListenerPulse != 0 && now - lastListenerPulse < 25_000;
            signal = new Signal(profile(source), version(source), source.get("time").getAsLong(), subscribed);
            return;
        }
        if (signal.subscribed()) signal = new Signal(signal.profile(), signal.version(), signal.time(), false);
    }

    private JsonObject readHeartbeat(String file, long now) {
        try {
            Path path = root.resolve(file);
            if (!Files.isRegularFile(path) || Files.size(path) > 1024) return null;
            JsonObject pulse = read(path);
            if (!pulse.has("boot") || !boot.equals(pulse.get("boot").getAsString())) return null;
            if (!pulse.has("subscribed") || !pulse.has("time")) return null;
            long time = pulse.get("time").getAsLong();
            if (time > now + 1000 || now - time >= 25_000) return null;
            String version = version(pulse), profile = profile(pulse);
            if (!version.matches("[0-9A-Za-z._-]{1,32}") || !profile.matches("[0-9A-Za-z._-]{1,48}")) return null;
            return pulse;
        } catch (Exception ignored) {
            // A bridge can disconnect between stat and read; last known signal still expires.
            return null;
        }
    }

    private static String profile(JsonObject pulse) {
        return pulse.get("profile").getAsString();
    }

    private static String version(JsonObject pulse) {
        return pulse.get("version").getAsString();
    }

    private void receive() {
        heartbeat();
        try {
            try (var files = Files.newDirectoryStream(root.resolve("requests"), "*.json")) {
                for (Path f : files) {
                    if (!f.getFileName().toString().matches("[0-9a-f-]{36}\\.json")) continue;
                    receiveOne(f);
                    break;
                }
            }
        } catch (Exception e) {
            plugin.getLogger().warning(messages.text("mail.error", e.getMessage()));
        }
    }

    private void receiveOne(Path f) throws IOException {
        String reply = "replies/" + f.getFileName();
        Request request;
        try {
            JsonObject message = read(f);
            long expires = message.get("expires").getAsLong();
            require(boot.equals(message.get("boot").getAsString()) && expires > System.currentTimeMillis(),
                    "error.expired");
            String name = message.get("name").getAsString();
            JsonObject args = message.getAsJsonObject("args");
            BuildTarget target = name.equals("check") ? null : BuildTarget.parse(message.getAsJsonObject("target"));
            Plan plan = switch (name) {
                case "plan" -> plan(args.get("name").getAsString());
                case "preview" -> args.has("name") ? plan(args.get("name").getAsString()) : Plan.parse(args, limit);
                case "place" -> Plan.parse(args, limit);
                default -> null;
            };
            request = new Request(name, args, plan, expires, target);
        } catch (Exception e) {
            publish(reply, error(e));
            return;
        } finally {
            Files.deleteIfExists(f);
        }
        // A request must be consumed successfully before it can modify the world.
        sync(() -> {
            try {
                publish(reply, execute.apply(request));
            } catch (RuntimeException e) {
                publish(reply, error(e));
            }
        });
    }

    private Map<String, String> error(Exception e) {
        return Map.of("error", messages.error(e));
    }

    @Override
    public void close() {
        io.shutdown();
        try {
            if (!io.awaitTermination(2, TimeUnit.SECONDS)) io.shutdownNow();
        } catch (InterruptedException e) {
            io.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
