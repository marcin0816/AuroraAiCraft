package dc.marcin0816.auroraaicraft;

import fr.xephi.authme.api.v3.AuthMeApi;
import fr.xephi.authme.events.LoginEvent;
import fr.xephi.authme.events.LogoutEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.Plugin;

import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static dc.marcin0816.auroraaicraft.model.Plan.require;

/** Loaded only when the server explicitly requires AuthMe. All checks run on the server thread. */
final class AuthMeLogin implements Listener, Predicate<Player> {
    private final Plugin studio;
    private final Plugin authMe;
    private final AuthMeApi api;
    private final UUID owner;
    private final Consumer<Player> enter;
    private final Consumer<Player> exit;
    private Player session;

    AuthMeLogin(Plugin studio, Plugin authMe, UUID owner, Consumer<Player> enter, Consumer<Player> exit) {
        this.studio = studio;
        this.authMe = authMe;
        this.owner = owner;
        this.enter = enter;
        this.exit = exit;
        api = AuthMeApi.getInstance();
        require(api != null, "config.authme");
        studio.getServer().getPluginManager().registerEvents(this, studio);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void login(LoginEvent event) {
        Player player = event.getPlayer();
        if (!owner.equals(player.getUniqueId()) || studio.getServer().getPlayer(owner) != player) return;
        // AuthMe's API checks a name. Bind that result to the connection that actually logged in.
        session = player;
        if (test(player)) enter.accept(player);
    }

    @Override
    public boolean test(Player player) {
        if (session != player) return false;
        if (authMe.isEnabled() && api.isAuthenticated(player)) return true;
        revoke(player);
        return false;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void logout(LogoutEvent event) {
        revoke(event.getPlayer());
    }

    @EventHandler
    public void quit(PlayerQuitEvent event) {
        revoke(event.getPlayer());
    }

    private void revoke(Player player) {
        if (session != player) return;
        session = null;
        exit.accept(player);
    }

    @EventHandler
    public void disabled(PluginDisableEvent event) {
        if (event.getPlugin() != authMe) return;
        if (session != null) revoke(session);
        studio.getServer().getPluginManager().disablePlugin(studio);
    }
}
