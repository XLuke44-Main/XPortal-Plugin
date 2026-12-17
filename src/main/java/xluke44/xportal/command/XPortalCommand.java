package xluke44.xportal.command;

import xluke44.xportal.XPortalPlugin;
import xluke44.xportal.model.CoordinateDestination;
import xluke44.xportal.model.DestinationType;
import xluke44.xportal.model.Portal;
import xluke44.xportal.model.PortalSelection;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.Locale;

public class XPortalCommand implements CommandExecutor {
    private static final String ADMIN_PERMISSION = "xportal.admin";
    public static final short WAND_DAMAGE = (short) (Material.IRON_HOE.getMaxDurability() + 250);
    private final XPortalPlugin plugin;

    public XPortalCommand(XPortalPlugin plugin) {
        this.plugin = plugin;
    }

    public static boolean hasAdminPermission(Player player) {
        return player.isOp() || hasPermission(player, ADMIN_PERMISSION);
    }

    static Boolean invokeBoolean(Object target, String name, Object... args) {
        Object result = invoke(target, name, args);
        return result instanceof Boolean ? (Boolean) result : null;
    }

    static Object invoke(Object target, String name, Object... args) {
        if (target == null) {
            return null;
        }

        for (Method method : target.getClass().getMethods()) {
            if (!method.getName().equals(name) || method.getParameterTypes().length != args.length) {
                continue;
            }

            Class<?>[] parameterTypes = method.getParameterTypes();
            boolean matches = true;
            for (int i = 0; i < parameterTypes.length; i++) {
                if (args[i] == null || !parameterTypes[i].isAssignableFrom(args[i].getClass())) {
                    matches = false;
                    break;
                }
            }
            if (!matches) {
                continue;
            }

            try {
                return method.invoke(target, args);
            } catch (IllegalAccessException exception) {
                try {
                    method.setAccessible(true);
                    return method.invoke(target, args);
                } catch (Throwable ignored) {
                }
            } catch (Throwable ignored) {
            }
        }

        return null;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("This command is for players only.");
            return true;
        }

        Player player = (Player) sender;
        if (args.length < 1) {
            if (!hasAdminPermission(player)) {
                player.sendMessage("§cYou do not have permission to manage portals.");
                return true;
            }
            sendUsage(player);
            return true;
        }

        String subcommand = args[0];
        if (subcommand.equalsIgnoreCase("version")) {
            if (!hasPublicOrAdminPermission(player)) {
                player.sendMessage("§cYou do not have permission to use this command.");
                return true;
            }
            String version = plugin.getDescription().getVersion();
            player.sendMessage("§a[XPortal]: §2Running version " + version);
            return true;
        }

        if (subcommand.equalsIgnoreCase("credits")) {
            if (!hasPublicOrAdminPermission(player)) {
                player.sendMessage("§cYou do not have permission to use this command.");
                return true;
            }
            player.sendMessage("§6-- XPortal Credits §d;3 §6--");
            player.sendMessage("§6Author: §3X§bLuke§944 §2Howdy =^w^=");
            return true;
        }

        if (!hasAdminPermission(player)) {
            player.sendMessage("§cYou do not have permission to manage portals.");
            return true;
        }

        if (subcommand.equalsIgnoreCase("remove") || subcommand.equalsIgnoreCase("delete")) {
            if (args.length < 2) {
                player.sendMessage("§cUsage: /xportal remove <id|name>");
                return true;
            }

            String target = args[1];
            Portal portal = plugin.getPortalManager().getPortal(target);
            if (portal == null) {
                try {
                    int id = Integer.parseInt(target);
                    portal = plugin.getPortalManager().getPortalById(id);
                } catch (NumberFormatException ignored) {
                }
            }

            if (portal == null) {
                player.sendMessage("§cNo portal found with ID or name '" + oneLine(target) + "'.");
                return true;
            }

            String portalName = portal.getName();
            if (plugin.getPortalManager().removePortal(portalName)) {
                player.sendMessage("§a[XPortal]: §2Portal '" + oneLine(portalName) + "' removed successfully.");
            } else {
                player.sendMessage("§cCould not remove portal '" + oneLine(portalName) + "'.");
            }
            return true;
        }

        if (subcommand.equalsIgnoreCase("list")) {
            sendPortalList(player);
            return true;
        }

        if (subcommand.equalsIgnoreCase("wand")) {
            ItemStack wand = new ItemStack(Material.IRON_HOE, 1, WAND_DAMAGE);
            if (player.getInventory().firstEmpty() == -1) {
                player.getWorld().dropItem(player.getLocation(), wand);
                player.sendMessage("§a[XPortal]: Your inventory was full. Wand dropped at your feet!");
            } else {
                player.getInventory().addItem(wand);
                player.sendMessage("§a[XPortal]: §2Wand given!");
            }
            return true;
        }

        if (subcommand.equalsIgnoreCase("create")) {
            if (args.length < 5) {
                sendUsage(player);
                return true;
            }
        } else {
            sendUsage(player);
            return true;
        }

        String name = args[1];
        int triggerId;
        try {
            triggerId = Integer.parseInt(args[2]);
        } catch (NumberFormatException exception) {
            player.sendMessage("§cTriggerID must be a numeric block ID.");
            return true;
        }

        DestinationType destinationType;
        try {
            destinationType = DestinationType.valueOf(args[3].toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            player.sendMessage("§cDestination type must be either PORTAL or COORD.");
            return true;
        }

        String destination = args[4];
        PortalSelection selection = plugin.getSelectionManager().getSelection(player);
        if (!selection.isComplete()) {
            player.sendMessage("§cYou must select two opposite corners first using the wand.");
            player.sendMessage("§7Use '/xportal wand' to get the portal selection tool.");
            return true;
        }

        if (selection.getPos1().getWorld() != selection.getPos2().getWorld()) {
            player.sendMessage("§cBoth portal corners must be in the same world.");
            return true;
        }

        if (!plugin.isWithinWorldBounds(selection.getPos1().getBlockX(), selection.getPos1().getBlockY(), selection.getPos1().getBlockZ())
                || !plugin.isWithinWorldBounds(selection.getPos2().getBlockX(), selection.getPos2().getBlockY(), selection.getPos2().getBlockZ())) {
            player.sendMessage("§cPortal selection exceeds configured bounds: X ±" + plugin.getMaxX()
                    + ", Y 0-" + plugin.getMaxY() + ", Z ±" + plugin.getMaxZ() + ".");
            return true;
        }

        if (destinationType == DestinationType.COORD
                && !CoordinateDestination.parse(destination, plugin.getMaxX(), plugin.getMaxY(), plugin.getMaxZ()).isValid()) {
            player.sendMessage("§cInvalid or out-of-bounds destination. Expected world;x;y;z;yaw;pitch within X/Z ±"
                    + plugin.getMaxX() + "/±" + plugin.getMaxZ() + " and Y 0-" + plugin.getMaxY() + ".");
            return true;
        }

        Portal portal = new Portal(name, selection.getPos1(), selection.getPos2(),
                triggerId, destinationType, destination, player.getLocation());
        plugin.getPortalManager().addPortal(portal);

        player.sendMessage("§a[XPortal]: §2Portal '" + name + "' created successfully!");
        player.sendMessage("§a[XPortal]: §2Orientation detected: " + portal.getOrientation().name());
        return true;
    }

    private boolean hasPublicOrAdminPermission(Player player) {
        return hasPermission(player, "xportal.public") || hasAdminPermission(player);
    }

    private static boolean hasPermission(Player player, String permission) {
        try {
            if (player.hasPermission(permission)) {
                return true;
            }
        } catch (Throwable ignored) {
        }

        if (Bukkit.getServer() == null || Bukkit.getServer().getPluginManager() == null) {
            return false;
        }
        Plugin permissionsEx = Bukkit.getServer().getPluginManager().getPlugin("PermissionsEx");
        if (permissionsEx == null || !permissionsEx.isEnabled()) {
            return false;
        }

        Object manager = invoke(permissionsEx, "getPermissionManager");
        if (manager == null) {
            manager = invoke(permissionsEx, "getPermissionsManager");
        }

        Object user = invoke(manager, "getUser", player.getName());
        if (user == null) {
            user = invoke(manager, "getUser", player);
        }
        if (user == null) {
            user = invoke(permissionsEx, "getUser", player.getName());
        }
        if (user == null) {
            user = invoke(permissionsEx, "getUser", player);
        }

        if (hasUserPermission(user, player, permission)) {
            return true;
        }

        String worldName = player.getWorld() == null ? null : player.getWorld().getName();
        if (Boolean.TRUE.equals(invokeBoolean(manager, "has", player, permission))
                || Boolean.TRUE.equals(invokeBoolean(permissionsEx, "has", player, permission))) {
            return true;
        }
        return worldName != null
                && (Boolean.TRUE.equals(invokeBoolean(manager, "has", player, permission, worldName))
                || Boolean.TRUE.equals(invokeBoolean(manager, "has", player.getName(), permission, worldName))
                || Boolean.TRUE.equals(invokeBoolean(permissionsEx, "has", player, permission, worldName)));
    }

    private static boolean hasUserPermission(Object user, Player player, String permission) {
        if (user == null) {
            return false;
        }
        if (Boolean.TRUE.equals(invokeBoolean(user, "has", permission))
                || Boolean.TRUE.equals(invokeBoolean(user, "hasPermission", permission))) {
            return true;
        }
        return player.getWorld() != null
                && Boolean.TRUE.equals(invokeBoolean(user, "has", permission, player.getWorld().getName()));
    }

    private void sendPortalList(Player player) {
        player.sendMessage("§6--XPortal Portal List :3--");
        java.util.List<Portal> portals = plugin.getPortalManager().getAllPortalsSorted();

        if (portals.isEmpty()) {
            player.sendMessage("§2No portals registered :3");
            return;
        }

        for (int id = 0; id < portals.size(); id++) {
            Portal portal = portals.get(id);
            String orientation = portal.getOrientation() == null ? "UNKNOWN" : portal.getOrientation().name();
            String destinationType = portal.getDestType() == null ? "UNKNOWN" : portal.getDestType().name();
            String destination = oneLine(portal.getDestination());
            player.sendMessage("§2[§a" + id + "§2] [§a" + oneLine(portal.getName()) + "§2] §a" + oneLine(portal.getWorldName())
                    + " §2| §a(" + portal.getMinX() + "," + portal.getMinY() + "," + portal.getMinZ()
                    + ")- (" + portal.getMaxX() + "," + portal.getMaxY() + "," + portal.getMaxZ()
                    + ") §2| §aID " + portal.getTriggerId() + " §2| §a" + orientation
                    + " §2| §a" + destinationType + ": " + destination);
        }
    }

    private static String oneLine(String value) {
        return value == null ? "-" : value.replace('§', '?').replace('\n', ' ').replace('\r', ' ').replace('\t', ' ');
    }

    private void sendUsage(Player player) {
        player.sendMessage("§a-- XPortal Help §3:3 §a--");
        player.sendMessage("§2/xportal version §7- Show current version");
        player.sendMessage("§2/xportal credits §7- Show credits");
        player.sendMessage("§2/xportal create <name> <triggerID> <PORTAL|COORD> <destination> §7- Create portal");
        player.sendMessage("§2/xportal remove <id|name> §7- Remove portal");
        player.sendMessage("§2/xportal list §7- List all portals");
        player.sendMessage("§2/xportal wand §7- Obtain the region selection tool");
    }
}
