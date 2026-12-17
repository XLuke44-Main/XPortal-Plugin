package xluke44.xportal.util;

import xluke44.xportal.lib.gson.Gson;
import xluke44.xportal.lib.gson.GsonBuilder;
import xluke44.xportal.lib.gson.reflect.TypeToken;
import xluke44.xportal.model.Portal;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public class JsonStorage {
    private static final Type PORTAL_MAP_TYPE = new TypeToken<Map<String, Portal>>() {}.getType();

    private final File dataFile;
    private final Gson gson;
    private final Logger logger;

    public JsonStorage(File dataFolder, Logger logger) {
        this.logger = logger;
        if (!dataFolder.exists()) {
            dataFolder.mkdirs();
        }
        this.dataFile = new File(dataFolder, "portals.json");
        this.gson = new GsonBuilder().setPrettyPrinting().create();
    }

    public Map<String, Portal> loadPortals() {
        if (!dataFile.exists()) {
            return new HashMap<>();
        }

        try (Reader reader = new FileReader(dataFile)) {
            Map<String, Portal> portals = gson.fromJson(reader, PORTAL_MAP_TYPE);
            return portals == null ? new HashMap<>() : portals;
        } catch (Exception e) {
            logger.log(Level.SEVERE, "[XPortal]: Failed to load portals.json.", e);
            return new HashMap<>();
        }
    }

    public void savePortals(Map<String, Portal> portals) {
        try (Writer writer = new FileWriter(dataFile)) {
            gson.toJson(portals, writer);
        } catch (Exception e) {
            logger.log(Level.SEVERE, "[XPortal]: Failed to save portals.json.", e);
        }
    }
}
