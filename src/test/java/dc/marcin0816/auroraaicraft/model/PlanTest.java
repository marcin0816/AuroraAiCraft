package dc.marcin0816.auroraaicraft.model;

import dc.marcin0816.auroraaicraft.i18n.Messages;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlanTest {
    private static Plan parse(String json) {
        return Plan.parse(JsonParser.parseString(json).getAsJsonObject(), BuildArea.LEGACY);
    }

    @Test
    void backwardsCuboidsIncludeBothEndsAndAcceptNegativeOffsets() {
        var plan = parse("""
                {"label":"Kładka","cells":[[2,1,-1,"stone", -2,-1,-2],[0,2,0,"lantern"]]}
                """);
        assertEquals(31, plan.size());
        assertEquals(new Plan.Box(-2, -1, -2, 5, 3, 2, new Plan.Placement("stone", List.of(), null)),
                plan.sections().getFirst().boxes().getFirst());
    }

    @Test
    void configuredSingleBlocksKeepTheirOwnItemsAndSpawnerType() {
        var plan = parse("""
                {"label":"Kitchen","cells":[
                  [1,1,1,"smoker",{"items":[{"slot":1,"item":"minecraft:coal","count":8}]}],
                  [2,1,1,"smoker",{"items":[{"slot":0,"item":"porkchop"}]}],
                  [3,1,1,"spawner",{"mob":"minecraft:pig"}]
                ]}
                """);
        var boxes = plan.sections().getFirst().boxes();
        assertEquals(3, plan.size());
        assertEquals(List.of(new Plan.Stack(1, "coal", 8)), boxes.get(0).placement().items());
        assertEquals(List.of(new Plan.Stack(0, "porkchop", 1)), boxes.get(1).placement().items());
        assertEquals("pig", boxes.get(2).placement().mob());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}", "{\"mob\":\"pig\",\"items\":[]}", "{\"items\":[]}", "{\"mob\":\"other:pig\"}",
            "{\"items\":[{\"item\":\"coal\",\"slot\":-1}]}",
            "{\"items\":[{\"item\":\"coal\",\"slot\":0},{\"item\":\"glass\",\"slot\":0}]}",
            "{\"items\":[{\"item\":\"coal\",\"slot\":1,\"count\":0}]}",
            "{\"items\":[{\"item\":\"coal\",\"slot\":1,\"count\":65}]}",
            "{\"items\":[{\"item\":\"coal\",\"slot\":1,\"count\":1.5}]}",
            "{\"items\":[{\"item\":\"coal\",\"slot\":1,\"nbt\":{}}]}",
            "{\"items\":[{\"item\":\"stone[custom_data={}]\",\"slot\":1}]}",
            "{\"items\":[{\"item\":\"coal\"}]}"
    })
    void invalidOptionsCannotEnterTheQueue(String options) {
        assertThrows(Messages.Problem.class, () ->
                parse("{\"label\":\"test\",\"cells\":[[0,1,0,\"chest\"," + options + "]]}"));
    }

    @Test
    void repairsAreClippedAtTheStudioBoundary() {
        var plan = Plan.reconnect("Fences", -128, -8, 128, BuildArea.LEGACY);
        assertEquals(new Plan.Box(-128, -8, 120, 9, 6, 9, Plan.RECONNECT),
                plan.sections().getFirst().boxes().getFirst());
        assertThrows(Messages.Problem.class, () -> Plan.reconnect("Fences", 0, 0, 129, BuildArea.LEGACY));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "[-129,0,0,\"stone\"]", "[0,0,0,\"stone\",0,129,0]", "[0,-9,0,\"stone\"]",
            "[0,0,0,\"stone\",1,0,129]", "[0,0,0,\"stone\",1]", "[\"2\",0,0,\"stone\"]",
            "[0,1.5,0,\"stone\"]", "[0,4294967296,0,\"stone\"]", "[0,1,0,true]"
    })
    void rejectsInvalidEditsBeforeTheyCanEnterTheQueue(String row) {
        assertThrows(RuntimeException.class, () -> parse("{\"label\":\"test\",\"cells\":[" + row + "]}"));
    }

    @Test
    void workLimitIncludesEarlierStagesAndRepeatedCoordinates() {
        assertThrows(IllegalArgumentException.class, () -> parse("""
                {"label":"Limit","sections":[
                  {"label":"First","cells":[[-50,0,-50,"stone",49,9,49]]},
                  {"label":"Second","cells":[[-50,0,-50,"air",49,9,49]]}
                ]}
                """));
    }

    @Test
    void bundledDemoLoadsAsOneStagedPlan() throws IOException {
        try (var in = getClass().getResourceAsStream("/plans/aurora.json")) {
            assertNotNull(in);
            var demo = parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            assertTrue(demo.sections().size() > 1);
            assertEquals("Aurora", demo.label());
        }
    }
}
