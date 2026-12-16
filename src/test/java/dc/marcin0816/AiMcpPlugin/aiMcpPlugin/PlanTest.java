package dc.marcin0816.AiMcpPlugin.aiMcpPlugin;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class PlanTest {
    private static Plan parse(String json) {
        return Plan.parse(JsonParser.parseString(json).getAsJsonObject());
    }

    @Test
    void backwardsCuboidsIncludeBothEndsAndAcceptNegativeOffsets() {
        var plan = parse("""
                {"label":"Kładka","cells":[[2,1,-1,"stone", -2,-1,-2],[0,2,0,"lantern"]]}
                """);
        assertEquals(31, plan.size());
        assertEquals(new Plan.Box(-2, -1, -2, 5, 3, 2, "stone"),
                plan.sections().getFirst().boxes().getFirst());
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
