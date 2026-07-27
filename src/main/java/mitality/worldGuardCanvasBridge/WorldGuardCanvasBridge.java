package mitality.worldGuardCanvasBridge;

import org.bukkit.plugin.java.JavaPlugin;

public final class WorldGuardCanvasBridge extends JavaPlugin {

    private static final String CANVAS_TELEPORT_EVENT = "io.canvasmc.canvas.event.EntityTeleportAsyncEvent";

    @Override public void onEnable() {
        if (!isPresent(CANVAS_TELEPORT_EVENT)) {
            getLogger().severe("Canvas' teleport events are missing, so this server is not running CanvasMC.");
            getLogger().severe("There is nothing to bridge here - disabling.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        getServer().getPluginManager().registerEvents(new CanvasTeleportListener(this), this);
        getLogger().info("Bridging Canvas teleport events into WorldGuard's session manager.");
    }

    private static boolean isPresent(String className) {
        try {
            Class.forName(className);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
