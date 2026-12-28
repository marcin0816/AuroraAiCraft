package dc.marcin0816.auroraaicraft.build;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TimelineTest {
    @Test
    void recordsBlocksPaletteAndCompressesLongPauses() {
        Timeline t = new Timeline("world", "Brama", 10, 63, -5);
        assertTrue(t.record(0, 1, 0, "minecraft:stone_bricks", 1_000L));
        assertTrue(t.record(1, 1, 0, "minecraft:stone_bricks", 1_050L));
        assertTrue(t.record(2, 1, 0, "minecraft:stone", 2_000L));
        // A 5-second pause is compressed to 250 ms so AI thinking gaps don't bore the viewer.
        assertTrue(t.record(2, 2, 0, "minecraft:stone", 7_000L));

        Timeline.Snapshot s = t.snapshot();
        assertEquals("Brama", s.label());
        assertEquals(List.of("minecraft:stone_bricks", "minecraft:stone"), s.palette());
        assertEquals(4, s.events().size());
        assertEquals(0, s.events().get(0).timeMs());
        assertEquals(50, s.events().get(1).timeMs());
        assertEquals(1_000, s.events().get(2).timeMs());
        assertEquals(1_250, s.events().get(3).timeMs());
        assertEquals(0, s.startOffsetMs());
        assertEquals(1_300, s.durationMs());
        assertEquals(2, s.bounds().maxX());
        assertEquals(0, s.bounds().minX());
        assertEquals(2, s.bounds().maxY());
    }

    @Test
    void cursorBinarySearchAndGzipRoundTripPreserveData() throws Exception {
        Timeline t = new Timeline("world", "Timelapse", -12, 70, 40);
        for (int i = 0; i < 500; i++) {
            t.record(i - 250, i % 17, -i, i % 3 == 0 ? "minecraft:stone" : "minecraft:glass", 10_000L + i * 5L);
        }
        t.close();
        assertFalse(t.record(0, 0, 0, "minecraft:stone", 999_999L));
        Timeline.Snapshot original = t.snapshot();
        byte[] bytes = original.toBytes();
        assertTrue(bytes.length < 20_000); // gzip compresses repetitive sequences well

        Timeline.Snapshot decoded = Timeline.decode(bytes);
        assertEquals(original.world(), decoded.world());
        assertEquals(original.label(), decoded.label());
        assertEquals(original.created(), decoded.created());
        assertArrayEquals(new int[]{original.cx(), original.floor(), original.cz()}, new int[]{decoded.cx(), decoded.floor(), decoded.cz()});
        assertEquals(original.palette(), decoded.palette());
        assertEquals(original.events(), decoded.events());
        assertEquals(original.durationMs(), decoded.durationMs());
        assertEquals(original.bounds(), decoded.bounds());

        assertEquals(0, decoded.indexAt(-1));
        assertEquals(1, decoded.indexAt(decoded.events().get(0).timeMs()));
        assertEquals(decoded.events().size(), decoded.indexAt(Long.MAX_VALUE));
    }

    @Test
    void packCoordinatesRoundTripInBuildRange() {
        for (int[] p : new int[][]{{0, 0, 0}, {-250, -8, 250}, {250, 128, -250}, {127, 63, -127}}) {
            long key = Timelapse.pack(p[0], p[1], p[2]);
            assertEquals(p[0], Timelapse.xOf(key));
            assertEquals(p[1], Timelapse.yOf(key));
            assertEquals(p[2], Timelapse.zOf(key));
        }
    }
}
