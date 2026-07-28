package mitality.worldGuardCanvasBridge;

import org.bukkit.plugin.java.JavaPlugin;

public final class WorldGuardCanvasBridge extends JavaPlugin {

    @Override public void onEnable() {
        getServer().getPluginManager().registerEvents(new CanvasTeleportListener(this), this);
        getLogger().info("Bridging Canvas teleport events into WorldGuard's session manager.");
    }
}
