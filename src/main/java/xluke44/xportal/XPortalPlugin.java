package xluke44.xportal;

import xluke44.xportal.command.XPortalCommand;
import xluke44.xportal.listener.XPlayerListener;
import xluke44.xportal.listener.XWorldListener;
import xluke44.xportal.manager.PortalManager;
import xluke44.xportal.manager.SelectionManager;
import org.bukkit.event.Event;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.config.Configuration;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.logging.Logger;

public class XPortalPlugin extends JavaPlugin {
    private static final int DEFAULT_COORDINATE_MAX_X = 12550821;
    private static final int DEFAULT_COORDINATE_MAX_Z = 12550821;
    private static final int DEFAULT_COORDINATE_MAX_Y = 128;
    private Logger logger;
    private int maxX = DEFAULT_COORDINATE_MAX_X;
    private int maxZ = DEFAULT_COORDINATE_MAX_Z;
    private int maxY = DEFAULT_COORDINATE_MAX_Y;
    private PortalManager portalManager;
    private SelectionManager selectionManager;

    @Override
    public void onEnable() {
        logger = getServer().getLogger();
        loadBounds();
        selectionManager = new SelectionManager();
        portalManager = new PortalManager(this);

        getCommand("xportal").setExecutor(new XPortalCommand(this));

        PluginManager pluginManager = getServer().getPluginManager();
        XPlayerListener playerListener = new XPlayerListener(this);
        XWorldListener worldListener = new XWorldListener(this);
        pluginManager.registerEvent(Event.Type.PLAYER_INTERACT, playerListener, Event.Priority.Normal, this);
        pluginManager.registerEvent(Event.Type.PLAYER_MOVE, playerListener, Event.Priority.Normal, this);
        pluginManager.registerEvent(Event.Type.PLAYER_QUIT, playerListener, Event.Priority.Normal, this);
        pluginManager.registerEvent(Event.Type.CHUNK_UNLOAD, worldListener, Event.Priority.Highest, this);
        pluginManager.registerEvent(Event.Type.WORLD_LOAD, worldListener, Event.Priority.Normal, this);

        portalManager.load();

        logger.info("[XPortal]: Loaded successfully, also Hi Mantis ^w^");
    }

    @Override
    public void onDisable() {
        if (portalManager != null) {
            portalManager.save();
        }
        logger.info("[XPortal]: Disabled successfully.");
    }

    private void loadBounds() {
        File folder = getDataFolder();
        if (!folder.exists() && !folder.mkdirs() && !folder.isDirectory()) {
            logger.severe("[XPortal]: Could not create the plugin data folder.");
        }

        File file = new File(folder, "config.yml");
        if (!file.exists()) {
            try (InputStream input = getClass().getClassLoader().getResourceAsStream("config.yml")) {
                if (input == null) {
                    throw new IOException("config.yml is missing from the plugin JAR.");
                }
                try (OutputStream output = new FileOutputStream(file)) {
                    byte[] buffer = new byte[4096];
                    int length;
                    while ((length = input.read(buffer)) != -1) {
                        output.write(buffer, 0, length);
                    }
                }
            } catch (IOException exception) {
                logger.severe("[XPortal]: Could not create config.yml: " + exception.getMessage());
            }
        }

        if (!file.isFile() || !file.canRead()) {
            logger.severe("[XPortal]: Could not read config.yml. Using default coordinate bounds.");
            return;
        }

        Configuration configuration = new Configuration(file);
        configuration.load();
        maxX = readLimit(configuration, "max-x", DEFAULT_COORDINATE_MAX_X);
        maxZ = readLimit(configuration, "max-z", DEFAULT_COORDINATE_MAX_Z);
        maxY = readLimit(configuration, "max-y", DEFAULT_COORDINATE_MAX_Y);
    }

    private int readLimit(Configuration configuration, String key, int fallback) {
        Object configuredValue = configuration.getProperty(key);
        if (configuredValue == null) {
            return fallback;
        }
        try {
            int value = Integer.parseInt(String.valueOf(configuredValue).trim());
            if (value >= 0) {
                return value;
            }
        } catch (NumberFormatException ignored) {
        }
        logger.warning("[XPortal]: Invalid " + key + " value. Using " + fallback + ".");
        return fallback;
    }

    public boolean isWithinWorldBounds(double x, double y, double z) {
        return !Double.isNaN(x) && !Double.isInfinite(x)
                && !Double.isNaN(y) && !Double.isInfinite(y)
                && !Double.isNaN(z) && !Double.isInfinite(z)
                && x >= -((double) maxX) && x <= maxX
                && y >= 0.0 && y <= maxY
                && z >= -((double) maxZ) && z <= maxZ;
    }

    public int getMaxX() {
        return maxX;
    }

    public int getMaxY() {
        return maxY;
    }

    public int getMaxZ() {
        return maxZ;
    }

    public PortalManager getPortalManager() {
        return portalManager;
    }

    public SelectionManager getSelectionManager() {
        return selectionManager;
    }
}
