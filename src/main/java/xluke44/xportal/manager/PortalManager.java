package xluke44.xportal.manager;

import xluke44.xportal.XPortalPlugin;
import xluke44.xportal.model.CoordinateDestination;
import xluke44.xportal.model.DestinationType;
import xluke44.xportal.model.Portal;
import xluke44.xportal.util.JsonStorage;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class PortalManager {
    private final XPortalPlugin plugin;
    private final JsonStorage storage;
    private Map<String, Portal> portals;
    private Map<String, Map<Integer, List<Portal>>> portalsByWorldAndTrigger;
    private Map<Portal, Portal> portalDestinations;
    private Map<Portal, Integer> portalOrder;
    private Map<String, Set<Long>> protectedChunksByWorld;

    public PortalManager(XPortalPlugin plugin) {
        this.plugin = plugin;
        this.storage = new JsonStorage(plugin.getDataFolder(), plugin.getServer().getLogger());
        this.portals = new HashMap<>();
        this.portalsByWorldAndTrigger = new HashMap<>();
        this.portalDestinations = new HashMap<>();
        this.portalOrder = new HashMap<>();
        this.protectedChunksByWorld = new HashMap<>();
    }

    public void load() {
        portals = storage.loadPortals();
        rebuildIndexes();
        plugin.getServer().getLogger().info("[XPortal]: Loaded " + portals.size() + " portals.");
    }

    public void save() {
        storage.savePortals(portals);
    }

    public void loadChunks(World world) {
        if (world == null) {
            return;
        }
        Set<Long> protectedChunks = protectedChunksByWorld.get(world.getName());
        if (protectedChunks == null) {
            return;
        }
        for (Long key : protectedChunks) {
            int chunkX = (int) (key >> 32);
            int chunkZ = (int) (long) key;
            if (!world.isChunkLoaded(chunkX, chunkZ)) {
                world.loadChunk(chunkX, chunkZ);
            }
        }
    }

    public boolean isChunkProtected(String worldName, int chunkX, int chunkZ) {
        Set<Long> protectedChunks = protectedChunksByWorld.get(worldName);
        return protectedChunks != null && protectedChunks.contains(chunkKey(chunkX, chunkZ));
    }

    public void addPortal(Portal portal) {
        if (!isPortalAllowed(portal)) {
            return;
        }
        portals.put(portal.getName().toLowerCase(Locale.ROOT), portal);
        rebuildIndexes();
        save();
    }

    public Portal getPortal(String name) {
        if (name == null) {
            return null;
        }
        Portal portal = portals.get(name.toLowerCase(Locale.ROOT));
        if (portal != null) {
            return portal;
        }
        for (Portal candidate : portals.values()) {
            if (candidate != null && candidate.getName() != null && candidate.getName().equalsIgnoreCase(name)) {
                return candidate;
            }
        }
        return null;
    }

    public Portal getPortalDestination(Portal source) {
        return portalDestinations.get(source);
    }

    public boolean hasPortalsInWorld(String worldName) {
        return portalsByWorldAndTrigger.containsKey(worldName);
    }

    public Portal findPortal(String worldName, int x, int y, int z,
                             int feetBlockTypeId, int headBlockTypeId) {
        Map<Integer, List<Portal>> worldPortals = portalsByWorldAndTrigger.get(worldName);
        if (worldPortals == null) {
            return null;
        }

        Portal feetPortal = findContainingPortal(worldPortals.get(feetBlockTypeId), x, y, z);
        Portal headPortal = findContainingPortal(worldPortals.get(headBlockTypeId), x, y + 1, z);
        return earlierPortal(feetPortal, headPortal);
    }

    public Portal findPortalAtPlayer(String worldName, World world, double x, double y, double z) {
        Map<Integer, List<Portal>> worldPortals = portalsByWorldAndTrigger.get(worldName);
        if (world == null || worldPortals == null) {
            return null;
        }

        int minX = (int) Math.floor(x - 0.3 + 0.000001);
        int maxX = (int) Math.floor(x + 0.3 - 0.000001);
        int minY = (int) Math.floor(y + 0.000001);
        int maxY = (int) Math.floor(y + 1.8 - 0.000001);
        int minZ = (int) Math.floor(z - 0.3 + 0.000001);
        int maxZ = (int) Math.floor(z + 0.3 - 0.000001);
        Portal match = null;

        for (int blockX = minX; blockX <= maxX; blockX++) {
            for (int blockY = minY; blockY <= maxY; blockY++) {
                for (int blockZ = minZ; blockZ <= maxZ; blockZ++) {
                    int typeId = world.getBlockTypeIdAt(blockX, blockY, blockZ);
                    Portal candidate = findContainingPortal(worldPortals.get(typeId), blockX, blockY, blockZ);
                    match = earlierPortal(match, candidate);
                    if (match != null && Integer.valueOf(0).equals(portalOrder.get(match))) {
                        return match;
                    }
                }
            }
        }
        return match;
    }

    private Portal earlierPortal(Portal first, Portal second) {
        if (first == null) {
            return second;
        }
        if (second == null || first == second) {
            return first;
        }
        Integer firstOrder = portalOrder.get(first);
        Integer secondOrder = portalOrder.get(second);
        int firstIndex = firstOrder == null ? Integer.MAX_VALUE : firstOrder;
        int secondIndex = secondOrder == null ? Integer.MAX_VALUE : secondOrder;
        return firstIndex <= secondIndex ? first : second;
    }

    public Collection<Portal> getAllPortals() {
        return portals.values();
    }

    public List<Portal> getAllPortalsSorted() {
        List<Portal> result = new ArrayList<>(portals.size());
        for (Portal portal : portals.values()) {
            if (portal != null) {
                result.add(portal);
            }
        }
        Collections.sort(result, new Comparator<Portal>() {
            @Override
            public int compare(Portal first, Portal second) {
                String firstName = first.getName() == null ? "" : first.getName();
                String secondName = second.getName() == null ? "" : second.getName();
                return firstName.compareToIgnoreCase(secondName);
            }
        });
        return result;
    }

    public Portal getPortalById(int id) {
        List<Portal> ordered = getAllPortalsSorted();
        return id < 0 || id >= ordered.size() ? null : ordered.get(id);
    }

    public boolean removePortal(String name) {
        if (name == null) {
            return false;
        }
        String key = name.toLowerCase(Locale.ROOT);
        boolean changed = portals.containsKey(key);
        portals.remove(key);
        if (!changed) {
            Iterator<Map.Entry<String, Portal>> iterator = portals.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, Portal> entry = iterator.next();
                Portal candidate = entry.getValue();
                if (entry.getKey().equalsIgnoreCase(name)
                        || (candidate != null && candidate.getName() != null
                        && candidate.getName().equalsIgnoreCase(name))) {
                    iterator.remove();
                    changed = true;
                    break;
                }
            }
        }
        if (!changed) {
            return false;
        }
        rebuildIndexes();
        save();
        return true;
    }

    private Portal findContainingPortal(List<Portal> candidates, int x, int y, int z) {
        if (candidates == null) {
            return null;
        }
        for (Portal portal : candidates) {
            if (portal.containsBlock(x, y, z)) {
                return portal;
            }
        }
        return null;
    }

    private boolean isPortalAllowed(Portal portal) {
        if (portal == null || !portal.isWithinBounds(plugin.getMaxX(), plugin.getMaxY(), plugin.getMaxZ())) {
            return false;
        }
        return portal.getDestType() != DestinationType.COORD
                || CoordinateDestination.parse(portal.getDestination(),
                plugin.getMaxX(), plugin.getMaxY(), plugin.getMaxZ()).isValid();
    }

    private void rebuildIndexes() {
        Map<String, Portal> portalLookup = new HashMap<>(portals);
        for (Portal candidate : portals.values()) {
            if (candidate != null && candidate.getName() != null) {
                portalLookup.putIfAbsent(candidate.getName().toLowerCase(Locale.ROOT), candidate);
            }
        }

        Map<String, Map<Integer, List<Portal>>> worldIndex = new HashMap<>();
        Map<Portal, Portal> destinationIndex = new HashMap<>();
        Map<Portal, Integer> orderIndex = new HashMap<>();
        Map<String, Set<Long>> protectedChunkIndex = new HashMap<>();
        int order = 0;

        for (Portal portal : portals.values()) {
            if (portal != null && portal.isWithinBounds(
                    plugin.getMaxX(), plugin.getMaxY(), plugin.getMaxZ())) {
                addPortalChunks(protectedChunkIndex, portal);
            }
            if (!isPortalAllowed(portal)) {
                continue;
            }
            orderIndex.put(portal, order++);

            Map<Integer, List<Portal>> triggerIndex = worldIndex.get(portal.getWorldName());
            if (triggerIndex == null) {
                triggerIndex = new HashMap<>();
                worldIndex.put(portal.getWorldName(), triggerIndex);
            }

            List<Portal> matchingPortals = triggerIndex.get(portal.getTriggerId());
            if (matchingPortals == null) {
                matchingPortals = new ArrayList<>();
                triggerIndex.put(portal.getTriggerId(), matchingPortals);
            }
            matchingPortals.add(portal);

            if (portal.getDestType() == DestinationType.PORTAL) {
                String destinationName = portal.getDestination();
                Portal destination = destinationName == null ? null
                        : portalLookup.get(destinationName.toLowerCase(Locale.ROOT));
                if (destination != null
                        && destination.isWithinBounds(plugin.getMaxX(), plugin.getMaxY(), plugin.getMaxZ())) {
                    destinationIndex.put(portal, destination);
                }
            } else if (portal.getDestType() == DestinationType.COORD) {
                CoordinateDestination destination = CoordinateDestination.parse(portal.getDestination(),
                        plugin.getMaxX(), plugin.getMaxY(), plugin.getMaxZ());
                if (destination.isValid()) {
                    addProtectedChunk(protectedChunkIndex, destination.getWorldName(),
                            ((int) Math.floor(destination.getX())) >> 4,
                            ((int) Math.floor(destination.getZ())) >> 4);
                }
            }
        }

        portalsByWorldAndTrigger = worldIndex;
        portalDestinations = destinationIndex;
        portalOrder = orderIndex;
        protectedChunksByWorld = protectedChunkIndex;
        for (World world : plugin.getServer().getWorlds()) {
            loadChunks(world);
        }
    }

    private void addPortalChunks(Map<String, Set<Long>> protectedChunkIndex, Portal portal) {
        int minChunkX = portal.getMinX() >> 4;
        int maxChunkX = portal.getMaxX() >> 4;
        int minChunkZ = portal.getMinZ() >> 4;
        int maxChunkZ = portal.getMaxZ() >> 4;
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                addProtectedChunk(protectedChunkIndex, portal.getWorldName(), chunkX, chunkZ);
            }
        }
    }

    private void addProtectedChunk(Map<String, Set<Long>> protectedChunkIndex,
                                   String worldName, int chunkX, int chunkZ) {
        if (worldName == null || worldName.isEmpty()) {
            return;
        }
        Set<Long> chunks = protectedChunkIndex.get(worldName);
        if (chunks == null) {
            chunks = new HashSet<>();
            protectedChunkIndex.put(worldName, chunks);
        }
        chunks.add(chunkKey(chunkX, chunkZ));
    }

    private long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xffffffffL);
    }
}
