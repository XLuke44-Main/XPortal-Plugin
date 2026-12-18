package xluke44.xportal.manager;

import xluke44.xportal.model.PortalSelection;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;

public class SelectionManager {
    private final Map<String, PortalSelection> selections = new HashMap<>();

    public PortalSelection getSelection(Player player) {
        String playerName = player.getName();
        PortalSelection selection = selections.get(playerName);
        if (selection == null) {
            selection = new PortalSelection();
            selections.put(playerName, selection);
        }
        return selection;
    }

    public void setPos1(Player player, Location loc) {
        getSelection(player).setPos1(loc);
        player.sendMessage("§a[XPortal]: §2Position 1 set.");
    }

    public void setPos2(Player player, Location loc) {
        getSelection(player).setPos2(loc);
        player.sendMessage("§a[XPortal]: §2Position 2 set.");
    }

    public void removeSelection(Player player) {
        selections.remove(player.getName());
    }
}
