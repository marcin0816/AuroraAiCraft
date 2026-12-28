package dc.marcin0816.auroraaicraft.build;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import dc.marcin0816.auroraaicraft.model.Plan;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Pure block-change timeline for build timelapses. Coordinates are relative to origin; no world access. */
public final class Timeline {
    public static final int MAX_EVENTS = 200_000;
    public static final int MAX_PALETTE = 1024;
    static final long PAUSE_GAP_MS = 2_000;
    static final long PAUSE_SHORT_MS = 250;
    private static final int FORMAT = 1;

    public record Event(int timeMs, int palette, int x, int y, int z) {}
    public record Bounds(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {}

    public record Snapshot(String world, String label, long created, int cx, int floor, int cz,
                           List<String> palette, List<Event> events, int durationMs, int startOffsetMs, Bounds bounds) {
        public Snapshot(String world, String label, long created, int cx, int floor, int cz,
                        List<String> palette, List<Event> events) {
            this(world, label, created, cx, floor, cz, palette, events,
                    duration(events), offset(events), boundsOf(events));
        }

        public Snapshot {
            palette = List.copyOf(palette);
            events = List.copyOf(events);
        }

        private static int offset(List<Event> events) { return events.isEmpty() ? 0 : events.getFirst().timeMs(); }

        private static int duration(List<Event> events) {
            int last = events.isEmpty() ? 0 : events.getLast().timeMs();
            return Math.max(50, last - offset(events) + 50);
        }

        private static Bounds boundsOf(List<Event> events) {
            if (events.isEmpty()) return new Bounds(0, 0, 0, 0, 0, 0);
            int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE;
            int x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
            for (Event e : events) {
                x0 = Math.min(x0, e.x()); y0 = Math.min(y0, e.y()); z0 = Math.min(z0, e.z());
                x1 = Math.max(x1, e.x()); y1 = Math.max(y1, e.y()); z1 = Math.max(z1, e.z());
            }
            return new Bounds(x0, y0, z0, x1, y1, z1);
        }

        /** Exclusive end index of events due at timelineNow (absolute ms from session start). */
        public int indexAt(long timelineNow) {
            int lo = 0, hi = events.size();
            while (lo < hi) {
                int mid = (lo + hi) >>> 1;
                if (events.get(mid).timeMs() <= timelineNow) lo = mid + 1;
                else hi = mid;
            }
            return lo;
        }

        public byte[] toBytes() throws IOException {
            ByteArrayOutputStream raw = new ByteArrayOutputStream();
            try (JsonWriter w = new JsonWriter(new OutputStreamWriter(new GZIPOutputStream(raw), StandardCharsets.UTF_8))) {
                w.beginObject();
                w.name("format").value(FORMAT);
                w.name("world").value(world);
                w.name("label").value(label);
                w.name("created").value(created);
                w.name("origin").beginArray().value(cx).value(floor).value(cz).endArray();
                w.name("palette").beginArray();
                for (String p : palette) w.value(p);
                w.endArray();
                w.name("events").beginArray();
                for (Event e : events) w.beginArray().value(e.timeMs()).value(e.palette())
                        .value(e.x()).value(e.y()).value(e.z()).endArray();
                w.endArray();
                w.endObject();
            }
            return raw.toByteArray();
        }
    }

    private final String world;
    private final int cx, floor, cz;
    private String label;
    private final long created = System.currentTimeMillis();
    private final List<String> palette = new ArrayList<>();
    private final Map<String, Integer> paletteIndex = new HashMap<>();
    private final List<Event> events = new ArrayList<>();
    private long lastWall = -1;
    private int timeMs;
    private boolean closed;

    public Timeline(String world, String label, int cx, int floor, int cz) {
        this.world = world;
        this.label = label == null || label.isBlank() ? "Timelapse" : label;
        this.cx = cx;
        this.floor = floor;
        this.cz = cz;
    }

    public String label() { return label; }

    public boolean record(int x, int y, int z, String blockData, long wallMs) {
        if (closed || events.size() >= MAX_EVENTS) return false;
        long delta = lastWall < 0 ? 0 : Math.max(0L, wallMs - lastWall);
        long step = delta > PAUSE_GAP_MS ? PAUSE_SHORT_MS : delta;
        timeMs = (int) Math.min(Integer.MAX_VALUE / 4L, (long) timeMs + step);
        lastWall = wallMs;
        Integer p = paletteIndex.get(blockData);
        if (p == null) {
            if (palette.size() >= MAX_PALETTE) return false;
            p = palette.size();
            palette.add(blockData);
            paletteIndex.put(blockData, p);
        }
        events.add(new Event(timeMs, p, x, y, z));
        return true;
    }

    public boolean isEmpty() { return events.isEmpty(); }

    public void close() { closed = true; }

    public Snapshot snapshot() {
        return new Snapshot(world, label, created, cx, floor, cz, palette, events);
    }

    public static Snapshot decode(byte[] bytes) throws IOException {
        String world = "world", label = "Timelapse";
        long created = System.currentTimeMillis();
        int[] origin = {0, 63, 0};
        List<String> palette = new ArrayList<>();
        List<Event> events = new ArrayList<>();
        try (JsonReader r = new JsonReader(new InputStreamReader(new GZIPInputStream(
                new ByteArrayInputStream(bytes)), StandardCharsets.UTF_8))) {
            r.beginObject();
            while (r.hasNext()) {
                String key = r.nextName();
                switch (key) {
                    case "format" -> Plan.require(r.nextInt() == FORMAT, "timelapse.format");
                    case "world" -> world = r.nextString();
                    case "label" -> label = r.nextString();
                    case "created" -> created = r.nextLong();
                    case "origin" -> {
                        r.beginArray();
                        for (int i = 0; i < 3; i++) {
                            Plan.require(r.hasNext(), "timelapse.format");
                            origin[i] = r.nextInt();
                        }
                        Plan.require(!r.hasNext(), "timelapse.format");
                        r.endArray();
                    }
                    case "palette" -> {
                        r.beginArray();
                        while (r.hasNext()) {
                            Plan.require(palette.size() < MAX_PALETTE, "timelapse.format");
                            palette.add(r.nextString());
                        }
                        r.endArray();
                    }
                    case "events" -> {
                        r.beginArray();
                        while (r.hasNext()) {
                            Plan.require(events.size() < MAX_EVENTS, "timelapse.format");
                            r.beginArray();
                            Plan.require(r.hasNext(), "timelapse.format");
                            int t = r.nextInt();
                            Plan.require(r.hasNext(), "timelapse.format");
                            int p = r.nextInt();
                            int x = r.hasNext() ? r.nextInt() : 0;
                            int y = r.hasNext() ? r.nextInt() : 0;
                            int z = r.hasNext() ? r.nextInt() : 0;
                            if (r.hasNext()) r.skipValue();
                            r.endArray();
                            Plan.require(p >= 0, "timelapse.format");
                            events.add(new Event(t, p, x, y, z));
                        }
                        r.endArray();
                    }
                    default -> r.skipValue();
                }
            }
            r.endObject();
        }
        for (Event e : events) Plan.require(e.palette() < palette.size(), "timelapse.format");
        return new Snapshot(world, label, created, origin[0], origin[1], origin[2], palette, events);
    }
}
