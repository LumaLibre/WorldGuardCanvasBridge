package mitality.worldGuardCanvasBridge;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.LocalPlayer;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.config.ConfigurationManager;
import com.sk89q.worldguard.config.WorldConfiguration;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.flags.StateFlag;
import com.sk89q.worldguard.protection.regions.RegionQuery;
import com.sk89q.worldguard.session.MoveType;
import com.sk89q.worldguard.session.Session;
import com.sk89q.worldguard.session.SessionManager;
import io.canvasmc.canvas.event.EntityPostTeleportAsyncEvent;
import io.canvasmc.canvas.event.EntityTeleportAsyncEvent;
import io.canvasmc.canvas.event.EntityTeleportAsyncEvent.TeleportType;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.plugin.Plugin;

public final class CanvasTeleportListener implements Listener {

    private final Plugin plugin;

    CanvasTeleportListener(Plugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onEntityTeleportAsync(EntityTeleportAsyncEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        Location to = event.getTo();
        if (!teleportChecksEnabled(player)) {
            return;
        }

        if (isProjectileTeleportDenied(player, event.getFrom(), to, event.getCause())) {
            event.setCancelled(true);
            return;
        }

        if (!isSameRegion(event.getFrom(), to) || !Bukkit.isOwnedByCurrentRegion(player)) {
            return;
        }

        if (testMoveTo(player, to) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityPostTeleportAsync(EntityPostTeleportAsyncEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        if (isSameRegion(event.getFrom(), event.getTo()) || !teleportChecksEnabled(player)) {
            return;
        }

        player.getScheduler().run(this.plugin, task -> syncSession(player), null);
    }

    private void syncSession(Player player) {
        com.sk89q.worldedit.util.Location rejected = testMoveTo(player, player.getLocation());
        if (rejected == null) {
            return;
        }

        player.teleportAsync(BukkitAdapter.adapt(rejected), TeleportCause.PLUGIN);
    }

    private com.sk89q.worldedit.util.Location testMoveTo(Player player, Location to) {
        LocalPlayer localPlayer = WorldGuardPlugin.inst().wrapPlayer(player);
        Session session = WorldGuard.getInstance().getPlatform().getSessionManager().get(localPlayer);

        return session.testMoveTo(localPlayer, BukkitAdapter.adapt(to), MoveType.TELEPORT);
    }

    // Mirrors the enderpearl / chorus-fruit handling from WorldGuard's teleport listener
    @SuppressWarnings("deprecation")
    private boolean isProjectileTeleportDenied(Player player, Location from, Location to, TeleportCause cause) {
        StateFlag flag = switch (cause) {
            case ENDER_PEARL -> Flags.ENDERPEARL;
            case CONSUMABLE_EFFECT -> Flags.CHORUS_TELEPORT;
            default -> null;
        };

        if (flag == null) {
            return false;
        }

        LocalPlayer localPlayer = WorldGuardPlugin.inst().wrapPlayer(player);
        SessionManager sessionManager = WorldGuard.getInstance().getPlatform().getSessionManager();
        if (sessionManager.hasBypass(localPlayer, localPlayer.getWorld())) {
            return false;
        }

        RegionQuery query = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery();
        ApplicableRegionSet fromSet = query.getApplicableRegions(BukkitAdapter.adapt(from));
        ApplicableRegionSet toSet = query.getApplicableRegions(BukkitAdapter.adapt(to));

        String message;
        if (!fromSet.testState(localPlayer, flag)) {
            message = fromSet.queryValue(localPlayer, Flags.EXIT_DENY_MESSAGE);
        } else if (!toSet.testState(localPlayer, flag)) {
            message = toSet.queryValue(localPlayer, Flags.ENTRY_DENY_MESSAGE);
        } else {
            return false;
        }

        if (message != null && !message.isEmpty()) {
            player.sendMessage(message);
        }

        return true;
    }

    private boolean teleportChecksEnabled(Player player) {
        ConfigurationManager config = WorldGuard.getInstance().getPlatform().getGlobalStateManager();
        if (!config.usePlayerTeleports) {
            return false;
        }

        WorldConfiguration worldConfig = config.get(BukkitAdapter.adapt(player.getWorld()));
        return worldConfig.useRegions;
    }

    private boolean isSameRegion(Location from, Location to) {
        if (!from.getWorld().equals(to.getWorld())) return false;
        return Bukkit.isOwnedByCurrentRegion(from) && Bukkit.isOwnedByCurrentRegion(to);
    }
}
