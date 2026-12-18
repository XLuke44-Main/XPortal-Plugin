package xluke44.xportal.listener;

import xluke44.xportal.XPortalPlugin;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.world.WorldListener;
import org.bukkit.event.world.WorldLoadEvent;

public class XWorldListener extends WorldListener {
    private final XPortalPlugin plugin;

    public XWorldListener(XPortalPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void onChunkUnload(ChunkUnloadEvent event) {
        if (plugin.getPortalManager().isChunkProtected(
                event.getWorld().getName(), event.getChunk().getX(), event.getChunk().getZ())) {
            event.setCancelled(true);
        }
    }

    @Override
    public void onWorldLoad(WorldLoadEvent event) {
        plugin.getPortalManager().loadChunks(event.getWorld());
    }
}
