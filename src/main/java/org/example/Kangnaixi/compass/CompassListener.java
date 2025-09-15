package org.example.Kangnaixi.compass;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

/**
 * 指南针事件监听器
 * 处理指南针的右键和丢出事件
 */
public class CompassListener implements Listener {
    
    private final CompassTracker compassTracker;
    
    public CompassListener(CompassTracker compassTracker) {
        this.compassTracker = compassTracker;
    }
    
    /**
     * 处理玩家交互事件（右键）
     */
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        
        if (item == null || item.getType() != Material.COMPASS) {
            return;
        }
        
        // 检查是否是猎人指南针
        if (!item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) {
            return;
        }
        
        String displayName = item.getItemMeta().getDisplayName();
        if (!displayName.equals("§c§l猎人指南针")) {
            return;
        }
        
        // 只处理右键点击
        if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            event.setCancelled(true);
            compassTracker.handleCompassRightClick(player);
        }
    }
    
    /**
     * 处理玩家丢弃物品事件
     */
    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItemDrop().getItemStack();
        
        if (item.getType() != Material.COMPASS) {
            return;
        }
        
        // 检查是否是猎人指南针
        if (!item.hasItemMeta() || !item.getItemMeta().hasDisplayName()) {
            return;
        }
        
        String displayName = item.getItemMeta().getDisplayName();
        if (!displayName.equals("§c§l猎人指南针")) {
            return;
        }
        
        // 取消丢弃事件
        event.setCancelled(true);
        
        // 处理切换目标
        compassTracker.handleCompassDrop(player);
    }
}
