package dc.marcin0816.AiMcpPlugin.aiMcpPlugin;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Bukkit;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import static dc.marcin0816.AiMcpPlugin.aiMcpPlugin.Plan.require;

/**
 * Private file mailbox: no remote console, HTTP listener or player-controlled file paths.
 */
final class Mailbox implements AutoCloseable {
    record Request(String name, JsonObject args, Plan plan, long expires, long revision) {
    }

    private final String boot = UUID.randomUUID().toString();
    private final ScheduledExecutorService io = Executors.newSingleThreadScheduledExecutor();
    private final Path root;
    private final AiMcpPlugin plugin;
    private final Gson gson = new Gson();
    private long lastEvent;
    private volatile long listener;

    Mailbox(AiMcpPlugin plugin) throws IOException {
        this.plugin = plugin;
        root = plugin.getDataFolder().toPath();
        for (String name : new String[]{"events", "requests", "replies", "plans"})
            Files.createDirectories(root.resolve(name));
        io.scheduleWithFixedDelay(this::receive, 0, 150, TimeUnit.MILLISECONDS);
    }

    private void write(String name, Object data) throws IOException {
        Path target = root.resolve(name);
        Path temp = Files.createTempFile(target.getParent(), ".new-", ".tmp");
        try {
            Files.writeString(temp, gson.toJson(data));
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private void publish(String file, Object data) {
        io.execute(() -> {
            try {
                write(file, data);
            } catch (IOException e) {
                plugin.getLogger().warning("Cannot write " + file + ": " + e.getMessage());
            }
        });
    }

    void state(Map<String, Object> info, boolean active) {
        info.put("active", active);
        info.put("boot", boot);
        info.put("time", System.currentTimeMillis());
        info.put("listener", listening());
        publish("state.json", info);
    }

    boolean listening() {
        return System.currentTimeMillis() - listener < 25_000;
    }

    void feedback(String player, String text, Map<String, Object> context) {
        lastEvent = Math.max(lastEvent + 1, System.currentTimeMillis());
        publish("events/" + lastEvent + ".json", Map.of("text", text, "player", player, "context", context));
    }

    private JsonObject read(Path file) throws IOException {
        require(Files.isRegularFile(file) && !Files.isSymbolicLink(file) && Files.size(file) <= 8_000_000,
                "Nie znaleziono pliku lub przekroczono 8 MB.");
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    private Plan plan(String name) throws IOException {
        require(name.matches("[a-z0-9_-]{1,48}"), "Niepoprawna nazwa planu.");
        return Plan.parse(read(root.resolve("plans").resolve(name + ".json")));
    }

    void loadDemo(Consumer<Plan> ready, Consumer<String> failed) {
        io.execute(() -> {
            try {
                Plan demo = plan("aurora");
                sync(() -> ready.accept(demo));
            } catch (Exception e) {
                sync(() -> failed.accept("Brak poprawnego planu plans/aurora.json."));
            }
        });
    }

    private void sync(Runnable fn) {
        if (plugin.isEnabled()) Bukkit.getScheduler().runTask(plugin, fn);
    }

    private void receive() {
        try {
            Path heartbeat = root.resolve("listener.json");
            if (Files.exists(heartbeat)) listener = Files.getLastModifiedTime(heartbeat).toMillis();
            try (var files = Files.newDirectoryStream(root.resolve("requests"), "*.json")) {
                for (Path f : files) {
                    if (!f.getFileName().toString().matches("[0-9a-f-]{36}\\.json")) continue;
                    receiveOne(f);
                    break;
                }
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Mailbox: " + e.getMessage());
        }
    }

    private void receiveOne(Path f) throws IOException {
        String reply = "replies/" + f.getFileName();
        Request request;
        try {
            JsonObject message = read(f);
            long expires = message.get("expires").getAsLong();
            if (!boot.equals(message.get("boot").getAsString()) || expires < System.currentTimeMillis()) return;
            String name = message.get("name").getAsString();
            JsonObject args = message.getAsJsonObject("args");
            Plan plan = switch (name) {
                case "plan" -> plan(args.get("name").getAsString());
                case "place" -> Plan.parse(args);
                default -> null;
            };
            request = new Request(name, args, plan, expires, message.get("revision").getAsLong());
        } catch (Exception e) {
            publish(reply, error(e));
            return;
        } finally {
            Files.deleteIfExists(f);
        }
        // A request must be consumed successfully before it can modify the world.
        sync(() -> {
            try {
                publish(reply, plugin.execute(request));
            } catch (RuntimeException e) {
                publish(reply, error(e));
            }
        });
    }

    static Map<String, String> error(Exception e) {
        return Map.of("error", e instanceof IllegalArgumentException && e.getMessage() != null
                ? e.getMessage() : "Niepoprawne dane żądania: " + e.getClass().getSimpleName());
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
