package dc.marcin0816.auroraaicraft.model;

import com.google.gson.JsonObject;

import java.util.List;
import java.util.Map;

import static dc.marcin0816.auroraaicraft.model.Plan.require;

/** Snapshot at feedback/status time. The server independently checks it on the tick of execution. */
public record BuildTarget(String serverId, String boot, long revision, String player, String playerUuid,
                   String worldUuid, List<Integer> origin) {
    public static BuildTarget parse(JsonObject json) {
        require(json != null && json.has("origin") && json.get("origin").isJsonArray(), "error.revision");
        var xyz = json.getAsJsonArray("origin");
        require(xyz.size() == 3, "error.revision");
        return new BuildTarget(json.get("serverId").getAsString(), json.get("boot").getAsString(),
                json.get("revision").getAsBigDecimal().longValueExact(), json.get("player").getAsString(),
                json.get("playerUuid").getAsString(), json.get("worldUuid").getAsString(),
                List.of(Plan.number(xyz.get(0)), Plan.number(xyz.get(1)), Plan.number(xyz.get(2))));
    }

    public void describe(Map<String, Object> state) {
        state.put("serverId", serverId);
        state.put("boot", boot);
        state.put("revision", revision);
        state.put("player", player);
        state.put("playerUuid", playerUuid);
        state.put("worldUuid", worldUuid);
        state.put("origin", origin);
        state.put("guard", boot + ":" + revision);
    }
}
