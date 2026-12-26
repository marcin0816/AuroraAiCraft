package dc.marcin0816.auroraaicraft.model;

import dc.marcin0816.auroraaicraft.i18n.Messages;

import com.google.gson.Gson;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HologramTest {
    private static final String LABEL = """
            {"id":"spawn","x":0.5,"y":5.8,"z":-9.5,"lines":["✦ Welcome ✦","/rules","<click:run_command:'/op'>"],
            "color":"#f0aa01","scale":1.5,"shadow":false,"background":"#80000000","range":32,"billboard":"vertical"}
            """;

    private static Plan plan(String options, String labels) {
        return Plan.parse(JsonParser.parseString("{\"label\":\"Test\"," + options +
                "\"holograms\":[" + labels + "]}").getAsJsonObject(), BuildArea.LEGACY);
    }

    @Test
    void mixedPlanUsesFractionalPositionsAndPlainText() {
        var plan = plan("\"cells\":[[0,0,0,\"stone\"]],", LABEL);
        assertEquals(2, plan.size());
        var h = plan.holograms().getFirst().value();
        assertEquals(-9.5, h.z());
        assertEquals(5.8, h.y());
        assertEquals(0.5, h.x());
        assertEquals(List.of("✦ Welcome ✦", "/rules", "<click:run_command:'/op'>"), h.lines());
        assertFalse(h.shadow());
        assertEquals("#80000000", h.background());
        assertEquals(1.5, h.scale());
        assertEquals("vertical", h.billboard());
        assertEquals(h, Hologram.Edit.parse(new Gson().toJsonTree(h).getAsJsonObject(), BuildArea.LEGACY).value());
    }

    @Test
    void labelsCanBeTheirOwnPlanButMustBeUniqueAndBounded() {
        assertTrue(plan("", LABEL).sections().isEmpty());
        assertNull(plan("", "{\"id\":\"spawn\",\"action\":\"remove\"}").holograms().getFirst().value());
        assertThrows(Messages.Problem.class, () -> plan("", LABEL + "," + LABEL));
        assertThrows(Messages.Problem.class, () -> plan("", (LABEL + ",").repeat(64) + LABEL));
        assertThrows(Messages.Problem.class, () -> plan("", LABEL.replace("/rules", "x".repeat(97))));
        assertThrows(Messages.Problem.class, () -> plan("", ""));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"x\":-128.1", "\"y\":128.01", "\"z\":\"0.5\"", "\"y\":1e500",
            "\"color\":\"red\"", "\"background\":\"#FFFFFF\"", "\"scale\":0", "\"scale\":4.1",
            "\"billboard\":\"auto\"", "\"shadow\":1", "\"range\":129", "\"lines\":[]",
            "\"lines\":[\" \"]", "\"lines\":[\"abc\\nxyz\"]", "\"lines\":[\"§4\"]", "\"lines\":[false]",
            "\"lines\":[\"1\",\"2\",\"3\",\"4\",\"5\",\"6\",\"7\",\"8\",\"9\"]", "\"id\":\"../a\"",
            "\"run\":\"op\"", "\"action\":\"list\""})
    void invalidEditsAreRejectedBeforeAnyBlocksArePlaced(String invalid) {
        var input = JsonParser.parseString(LABEL).getAsJsonObject();
        var patch = JsonParser.parseString("{" + invalid + "}").getAsJsonObject();
        patch.entrySet().forEach(e -> input.add(e.getKey(), e.getValue()));
        assertThrows(Messages.Problem.class, () -> plan("\"cells\":[[0,1,0,\"stone\"]],", input.toString()));
    }
}
