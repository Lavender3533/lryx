package org.example.Kangnaixi.compass;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CompassMeta;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;
import org.example.Kangnaixi.data.PlayerData;
import org.example.Kangnaixi.game.GameManager;
import org.example.Kangnaixi.game.GameState;
import org.example.Kangnaixi.game.PlayerRole;
import org.example.Kangnaixi.lryx;

import java.util.*;

/**
 * 猎人指南针追踪系统
 * 为猎人提供追踪逃生者的指南针
 */
public class CompassTracker {
    
    private final lryx plugin;
    private final GameManager gameManager;
    private final Map<UUID, UUID> hunterTargets; // 猎人 -> 目标逃生者
    private final Map<UUID, List<UUID>> availableTargets; // 猎人 -> 可选目标列表
    private BukkitRunnable updateTask;
    
    public CompassTracker(lryx plugin, GameManager gameManager) {
        this.plugin = plugin;
        this.gameManager = gameManager;
        this.hunterTargets = new HashMap<>();
        this.availableTargets = new HashMap<>();
    }
    
    /**
     * 游戏开始时初始化指南针系统
     */
    public void startTracking() {
        hunterTargets.clear();
        availableTargets.clear();
        
        // 为所有猎人分配初始目标和指南针
        for (UUID hunterUuid : gameManager.getHunters()) {
            Player hunter = Bukkit.getPlayer(hunterUuid);
            if (hunter != null && hunter.isOnline()) {
                initializeHunterCompass(hunter);
                assignInitialTarget(hunter);
            }
        }
        
        // 启动更新任务
        startUpdateTask();
    }
    
    /**
     * 初始化猎人的指南针
     */
    private void initializeHunterCompass(Player hunter) {
        // 创建追踪指南针
        ItemStack compass = new ItemStack(Material.COMPASS);
        CompassMeta meta = (CompassMeta) compass.getItemMeta();
        meta.setDisplayName("§c§l猎人指南针");
        meta.setLore(Arrays.asList(
            "§7指向最近的逃生者",
            "§7",
            "§e右键: 切换追踪目标",
            "§e丢出: 切换到下一个目标",
            "§7",
            "§c当前目标: §f无"
        ));
        compass.setItemMeta(meta);
        
        // 放置在第9格（索引8）
        hunter.getInventory().setItem(8, compass);
        
        hunter.sendMessage("§6你获得了猎人指南针！右键或丢出来切换追踪目标。");
    }
    
    /**
     * 分配初始目标
     */
    private void assignInitialTarget(Player hunter) {
        List<UUID> targets = getAvailableTargets(hunter);
        if (!targets.isEmpty()) {
            // 选择最近的逃生者作为初始目标
            UUID closestTarget = findClosestTarget(hunter, targets);
            if (closestTarget != null) {
                setHunterTarget(hunter, closestTarget);
            }
        }
    }
    
    /**
     * 获取可用的追踪目标
     */
    private List<UUID> getAvailableTargets(Player hunter) {
        List<UUID> targets = new ArrayList<>();
        
        for (UUID survivorUuid : gameManager.getSurvivors()) {
            Player survivor = Bukkit.getPlayer(survivorUuid);
            PlayerData data = gameManager.getPlayerData(survivorUuid);
            
            // 只追踪存活的逃生者（包括灵魂模式）
            if (survivor != null && survivor.isOnline() && data != null && !data.isDead()) {
                targets.add(survivorUuid);
            }
        }
        
        availableTargets.put(hunter.getUniqueId(), targets);
        return targets;
    }
    
    /**
     * 找到最近的目标
     */
    private UUID findClosestTarget(Player hunter, List<UUID> targets) {
        if (targets.isEmpty()) return null;
        
        UUID closest = null;
        UUID firstAvailable = null; // 备用目标（不同世界的第一个可用目标）
        double minDistance = Double.MAX_VALUE;
        
        for (UUID targetUuid : targets) {
            Player target = Bukkit.getPlayer(targetUuid);
            if (target != null && target.isOnline()) {
                // 记录第一个可用的目标作为备用
                if (firstAvailable == null) {
                    firstAvailable = targetUuid;
                }
                
                // 检查是否在同一个世界
                if (!hunter.getWorld().equals(target.getWorld())) {
                    // 不同世界的玩家，跳过距离计算
                    continue;
                }
                
                double distance = hunter.getLocation().distance(target.getLocation());
                if (distance < minDistance) {
                    minDistance = distance;
                    closest = targetUuid;
                }
            }
        }
        
        // 如果同世界没有目标，返回第一个可用目标
        return closest != null ? closest : firstAvailable;
    }
    
    /**
     * 设置猎人的追踪目标
     */
    public void setHunterTarget(Player hunter, UUID targetUuid) {
        hunterTargets.put(hunter.getUniqueId(), targetUuid);
        
        Player target = Bukkit.getPlayer(targetUuid);
        String targetName = target != null ? target.getName() : "未知玩家";
        
        // 更新指南针指向
        updateCompassTarget(hunter, target);
        
        // 更新指南针描述
        updateCompassLore(hunter, targetName, target);
        
        hunter.sendMessage("§a指南针现在指向: §f" + targetName);
    }
    
    /**
     * 切换到下一个目标
     */
    public void switchToNextTarget(Player hunter) {
        List<UUID> targets = getAvailableTargets(hunter);
        if (targets.isEmpty()) {
            hunter.sendMessage("§c没有可追踪的逃生者！");
            return;
        }
        
        if (targets.size() == 1) {
            hunter.sendMessage("§c只有一个逃生者可追踪！");
            return;
        }
        
        UUID currentTarget = hunterTargets.get(hunter.getUniqueId());
        int currentIndex = currentTarget != null ? targets.indexOf(currentTarget) : -1;
        int nextIndex = (currentIndex + 1) % targets.size();
        
        UUID nextTarget = targets.get(nextIndex);
        setHunterTarget(hunter, nextTarget);
    }
    
    /**
     * 更新指南针指向目标
     */
    private void updateCompassTarget(Player hunter, Player target) {
        ItemStack compass = hunter.getInventory().getItem(8);
        if (compass != null && compass.getType() == Material.COMPASS) {
            CompassMeta meta = (CompassMeta) compass.getItemMeta();
            if (target != null && target.isOnline()) {
                if (hunter.getWorld().equals(target.getWorld())) {
                    // 同世界，直接指向目标
                    meta.setLodestone(target.getLocation());
                    meta.setLodestoneTracked(false);
                } else {
                    // 不同世界，指向猎人世界的出生点
                    meta.setLodestone(hunter.getWorld().getSpawnLocation());
                    meta.setLodestoneTracked(false);
                }
            }
            compass.setItemMeta(meta);
        }
    }
    
    /**
     * 更新指南针描述
     */
    private void updateCompassLore(Player hunter, String targetName, Player target) {
        ItemStack compass = hunter.getInventory().getItem(8);
        if (compass != null && compass.getType() == Material.COMPASS) {
            CompassMeta meta = (CompassMeta) compass.getItemMeta();
            
            List<String> lore = new ArrayList<>();
            lore.add("§7指向最近的逃生者");
            lore.add("§7");
            lore.add("§e右键: 切换追踪目标");
            lore.add("§e丢出: 切换到下一个目标");
            lore.add("§7");
            lore.add("§c当前目标: §f" + targetName);
            
            // 添加世界信息
            if (target != null && !hunter.getWorld().equals(target.getWorld())) {
                lore.add("§6世界: §f" + target.getWorld().getName());
                lore.add("§e§l(不同世界)");
            }
            
            meta.setLore(lore);
            compass.setItemMeta(meta);
        }
    }
    
    /**
     * 启动更新任务
     */
    private void startUpdateTask() {
        if (updateTask != null) {
            updateTask.cancel();
        }
        
        updateTask = new BukkitRunnable() {
            @Override
            public void run() {
                updateAllCompasses();
            }
        };
        
        updateTask.runTaskTimer(plugin, 0L, 20L); // 每秒更新
    }
    
    /**
     * 更新所有指南针
     */
    private void updateAllCompasses() {
        if (gameManager.getGameState() != GameState.PLAYING) {
            return;
        }
        
        for (UUID hunterUuid : gameManager.getHunters()) {
            Player hunter = Bukkit.getPlayer(hunterUuid);
            if (hunter != null && hunter.isOnline()) {
                updateHunterCompass(hunter);
            }
        }
    }
    
    /**
     * 更新单个猎人的指南针
     */
    private void updateHunterCompass(Player hunter) {
        UUID targetUuid = hunterTargets.get(hunter.getUniqueId());
        if (targetUuid == null) {
            // 没有目标，尝试分配一个
            assignInitialTarget(hunter);
            return;
        }
        
        Player target = Bukkit.getPlayer(targetUuid);
        PlayerData targetData = gameManager.getPlayerData(targetUuid);
        
        // 检查目标是否仍然有效
        if (target == null || !target.isOnline() || targetData == null || targetData.isDead()) {
            // 目标无效，切换到新目标
            List<UUID> availableTargets = getAvailableTargets(hunter);
            if (!availableTargets.isEmpty()) {
                UUID newTarget = findClosestTarget(hunter, availableTargets);
                if (newTarget != null) {
                    setHunterTarget(hunter, newTarget);
                }
            } else {
                // 没有可用目标
                hunterTargets.remove(hunter.getUniqueId());
                updateCompassLore(hunter, "无目标", null);
            }
            return;
        }
        
        // 更新指南针指向
        updateCompassTarget(hunter, target);
        
        // 显示距离信息
        double distance = hunter.getLocation().distance(target.getLocation());
        String distanceStr = String.format("%.1f", distance);
        
        hunter.sendActionBar("§c追踪目标: §f" + target.getName() + " §7(距离: " + distanceStr + "m)");
    }
    
    /**
     * 处理指南针右键事件
     */
    public void handleCompassRightClick(Player hunter) {
        if (gameManager.getGameState() != GameState.PLAYING) {
            return;
        }
        
        PlayerData hunterData = gameManager.getPlayerData(hunter.getUniqueId());
        if (hunterData == null || hunterData.getRole() != PlayerRole.HUNTER) {
            return;
        }
        
        switchToNextTarget(hunter);
    }
    
    /**
     * 处理指南针丢出事件
     */
    public void handleCompassDrop(Player hunter) {
        if (gameManager.getGameState() != GameState.PLAYING) {
            return;
        }
        
        PlayerData hunterData = gameManager.getPlayerData(hunter.getUniqueId());
        if (hunterData == null || hunterData.getRole() != PlayerRole.HUNTER) {
            return;
        }
        
        switchToNextTarget(hunter);
        
        // 防止指南针真的被丢出
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (hunter.isOnline()) {
                ItemStack compass = hunter.getInventory().getItem(8);
                if (compass == null || compass.getType() != Material.COMPASS) {
                    initializeHunterCompass(hunter);
                }
            }
        }, 1L);
    }
    
    /**
     * 玩家死亡时处理
     */
    public void onPlayerDeath(Player player) {
        UUID playerUuid = player.getUniqueId();
        
        // 如果是猎人死亡，什么都不做（猎人会重生，重生时会重新获得指南针）
        if (gameManager.getHunters().contains(playerUuid)) {
            // 猎人会无限重生，在重生事件中处理指南针
        }
        
        // 如果是逃生者死亡，更新所有猎人的目标列表
        if (gameManager.getSurvivors().contains(playerUuid)) {
            for (UUID hunterUuid : gameManager.getHunters()) {
                Player hunter = Bukkit.getPlayer(hunterUuid);
                if (hunter != null && hunter.isOnline()) {
                    UUID currentTarget = hunterTargets.get(hunterUuid);
                    if (playerUuid.equals(currentTarget)) {
                        // 当前追踪的目标死亡，切换到新目标
                        assignInitialTarget(hunter);
                    }
                }
            }
        }
    }
    
    /**
     * 停止追踪系统
     */
    public void stopTracking() {
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }
        
        hunterTargets.clear();
        availableTargets.clear();
        
        // 移除所有猎人的指南针
        for (UUID hunterUuid : gameManager.getHunters()) {
            Player hunter = Bukkit.getPlayer(hunterUuid);
            if (hunter != null && hunter.isOnline()) {
                hunter.getInventory().setItem(8, null);
            }
        }
    }
    
    /**
     * 玩家加入游戏时处理
     */
    public void onPlayerJoin(Player player) {
        if (gameManager.getGameState() == GameState.PLAYING) {
            PlayerData data = gameManager.getPlayerData(player.getUniqueId());
            if (data != null && data.getRole() == PlayerRole.HUNTER && !data.isDead()) {
                initializeHunterCompass(player);
                assignInitialTarget(player);
            }
        }
    }
}
