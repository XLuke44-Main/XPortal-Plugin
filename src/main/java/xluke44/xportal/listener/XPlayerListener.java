package xluke44.xportal.listener;

import xluke44.xportal.XPortalPlugin;
import xluke44.xportal.command.XPortalCommand;
import xluke44.xportal.manager.PortalManager;
import xluke44.xportal.model.CoordinateDestination;
import xluke44.xportal.model.DestinationType;
import xluke44.xportal.model.Orientation;
import xluke44.xportal.model.Portal;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerListener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public class XPlayerListener extends PlayerListener {
    private final XPortalPlugin plugin;
    private final Set<String> playersInPortal = new HashSet<>();
    private final Map<Portal, CoordinateDestination> coordinateDestinations = new WeakHashMap<>();

    public XPlayerListener(XPortalPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if (item == null || item.getType() != Material.IRON_HOE || item.getDurability() != XPortalCommand.WAND_DAMAGE) {
            return;
        }

        event.setCancelled(true);
        if (!XPortalCommand.hasAdminPermission(player)) {
            return;
        }

        if (event.getAction() == Action.LEFT_CLICK_BLOCK) {
            plugin.getSelectionManager().setPos1(player, event.getClickedBlock().getLocation());
        } else if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            plugin.getSelectionManager().setPos2(player, event.getClickedBlock().getLocation());
        }
    }

    @Override
    public void onPlayerMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        Player player = event.getPlayer();
        String playerName = player.getName();

        if (playersInPortal.contains(playerName)
                && from.getWorld() == to.getWorld()
                && sameOccupiedBlockRange(from, to)) {
            return;
        }

        PortalManager portalManager = plugin.getPortalManager();
        World world = to.getWorld();
        String worldName = world.getName();
        if (!portalManager.hasPortalsInWorld(worldName)) {
            playersInPortal.remove(playerName);
            return;
        }

        Portal triggeredPortal = portalManager.findPortalAtPlayer(
                worldName, world, to.getX(), to.getY(), to.getZ());

        if (triggeredPortal == null) {
            playersInPortal.remove(playerName);
        } else if (playersInPortal.add(playerName) && !teleportPlayer(player, triggeredPortal, to)) {
            playersInPortal.remove(playerName);
        }
    }

    @Override
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        playersInPortal.remove(player.getName());
        plugin.getSelectionManager().removeSelection(player);
    }

    private boolean teleportPlayer(Player player, Portal sourcePortal, Location entryLocation) {
        if (sourcePortal.getDestType() == DestinationType.PORTAL) {
            Portal destinationPortal = plugin.getPortalManager().getPortalDestination(sourcePortal);
            if (destinationPortal == null) {
                player.sendMessage("§cDestination portal '" + sourcePortal.getDestination() + "' does not exist.");
                return true;
            }

            World destinationWorld = plugin.getServer().getWorld(destinationPortal.getWorldName());
            if (destinationWorld == null) {
                return true;
            }
            Location destination = destinationPortal.getSafeSpawnPoint(destinationWorld);
            if (destination == null) {
                return false;
            }
            float yawOffset;
            if (sourcePortal.getOrientation() == Orientation.HORIZONTAL
                    || destinationPortal.getOrientation() == Orientation.HORIZONTAL) {
                yawOffset = destinationPortal.getOrientation().getYawOffset()
                        - sourcePortal.getOrientation().getYawOffset();
            } else {
                yawOffset = destinationPortal.getFacingYaw()
                        - sourcePortal.getFacingYaw() + 180.0f;
            }
            Location incomingLocation = entryLocation == null ? player.getLocation() : entryLocation;
            destination.setYaw(incomingLocation.getYaw() + yawOffset);
            destination.setPitch(incomingLocation.getPitch());
            Vector incomingVelocity = player.getVelocity().clone();
            Vector exitVelocity = rotateHorizontalVelocity(incomingVelocity, yawOffset);
            boolean teleported = player.teleport(destination);
            if (teleported) {
                player.setVelocity(exitVelocity);
                player.setFallDistance(0.0f);
            }
            return teleported;
        } else if (sourcePortal.getDestType() == DestinationType.COORD) {
            CoordinateDestination target = getCoordinateDestination(sourcePortal);
            if (!target.isValid()) {
                player.sendMessage("§cInvalid or out-of-bounds coordinate destination.");
                return true;
            }

            World world = plugin.getServer().getWorld(target.getWorldName());
            if (world == null) {
                player.sendMessage("§cTarget world '" + target.getWorldName() + "' not loaded.");
                return true;
            }

            Location destination = new Location(world, target.getX(), target.getY(), target.getZ(),
                    target.getYaw(), target.getPitch());
            return player.teleport(destination);
        }
        return true;
    }


    static Vector rotateHorizontalVelocity(Vector velocity, float yawOffset) {
        double radians = Math.toRadians(yawOffset);
        double cosine = Math.cos(radians);
        double sine = Math.sin(radians);
        double x = velocity.getX();
        double z = velocity.getZ();
        return new Vector(
                x * cosine - z * sine,
                0.0,
                x * sine + z * cosine
        );
    }

    private boolean sameOccupiedBlockRange(Location first, Location second) {
        return minBlock(first.getX(), 0.3) == minBlock(second.getX(), 0.3)
                && maxBlock(first.getX(), 0.3) == maxBlock(second.getX(), 0.3)
                && minBlock(first.getY(), 0.0) == minBlock(second.getY(), 0.0)
                && maxBlock(first.getY() + 1.8 - 0.000001, 0.0)
                == maxBlock(second.getY() + 1.8 - 0.000001, 0.0)
                && minBlock(first.getZ(), 0.3) == minBlock(second.getZ(), 0.3)
                && maxBlock(first.getZ(), 0.3) == maxBlock(second.getZ(), 0.3);
    }

    private int minBlock(double coordinate, double halfSize) {
        return (int) Math.floor(coordinate - halfSize + 0.000001);
    }

    private int maxBlock(double coordinate, double halfSize) {
        return (int) Math.floor(coordinate + halfSize - 0.000001);
    }

    private CoordinateDestination getCoordinateDestination(Portal portal) {
        CoordinateDestination destination = coordinateDestinations.get(portal);
        if (destination == null) {
            destination = CoordinateDestination.parse(portal.getDestination(),
                    plugin.getMaxX(), plugin.getMaxY(), plugin.getMaxZ());
            coordinateDestinations.put(portal, destination);
        }
        return destination;
    }

}
