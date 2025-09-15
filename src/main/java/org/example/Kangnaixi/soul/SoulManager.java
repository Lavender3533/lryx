package org.example.Kangnaixi.soul;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.example.Kangnaixi.chat.ReviveChatUI;
import org.example.Kangnaixi.data.PlayerData;
import org.example.Kangnaixi.game.GameManager;
import org.example.Kangnaixi.game.PlayerRole;
import org.example.Kangnaixi.lryx;

import java.util.*;

/**
 * 灵魂模式管理器
 * 处理玩家的灵魂模式和复活系统
 */
public class SoulManager {
    
    private final lryx plugin;
    private final GameManager gameManager;
    private final Map<UUID, BukkitRunnable> soulTimers;
    private final int soulModeDuration;
    private final ReviveChatUI chatUI;
    
    public SoulManager(lryx plugin, GameManager gameManager, int soulModeDuration) {
        this.plugin = plugin;
        this.gameManager = gameManager;
        this.soulTimers = new HashMap<>();
        this.soulModeDuration = soulModeDuration;
        this.chatUI = new ReviveChatUI(plugin);
    }
    
    /**
     * 让玩家进入灵魂模式
     */
    public void enterSoulMode(Player player) {
        PlayerData data = gameManager.getPlayerData(player.getUniqueId());
        if (data == null || data.getRole() != PlayerRole.SURVIVOR) {
            return;
        }
        
        // 设置为观察者模式
        player.setGameMode(GameMode.SPECTATOR);
        
        // 添加灵魂模式效果
        player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, Integer.MAX_VALUE, 0, false, false));
        
        // 使用聊天框UI发送欢迎消息和复活选项
        chatUI.sendSoulModeWelcome(player, soulModeDuration, data.getLives());
        
        // 启动倒计时
        startSoulTimer(player);
        
        // 通知其他玩家
        String message = "§d" + player.getName() + " §6进入了灵魂模式！剩余生命：§c" + data.getLives();
        gameManager.broadcastMessage(message);
    }
    
    /**
     * 启动灵魂模式倒计时
     */
    private void startSoulTimer(Player player) {
        UUID uuid = player.getUniqueId();
        
        // 取消现有计时器
        BukkitRunnable existingTimer = soulTimers.get(uuid);
        if (existingTimer != null) {
            existingTimer.cancel();
        }
        
        BukkitRunnable timer = new BukkitRunnable() {
            int timeLeft = soulModeDuration;
            
            @Override
            public void run() {
                if (!player.isOnline()) {
                    cancel();
                    soulTimers.remove(uuid);
                    return;
                }
                
                PlayerData data = gameManager.getPlayerData(uuid);
                if (data == null || !data.isInSoulMode()) {
                    cancel();
                    soulTimers.remove(uuid);
                    return;
                }
                
                timeLeft--;
                
                // 使用聊天框UI发送倒计时提醒
                chatUI.sendCountdownWarning(player, timeLeft);
                
                if (timeLeft <= 0) {
                    // 时间到，自动随机复活
                    player.sendMessage("§e灵魂模式时间到！正在自动随机复活...");
                    randomRevive(player);
                    cancel();
                    soulTimers.remove(uuid);
                }
            }
        };
        
        timer.runTaskTimer(plugin, 20L, 20L); // 每秒执行一次
        soulTimers.put(uuid, timer);
    }
    
    /**
     * 随机复活
     */
    public void randomRevive(Player player) {
        PlayerData data = gameManager.getPlayerData(player.getUniqueId());
        if (data == null || !data.isInSoulMode()) {
            chatUI.sendReviveFailed(player, "你不在灵魂模式中");
            return;
        }
        
        // 取消计时器
        BukkitRunnable timer = soulTimers.remove(player.getUniqueId());
        if (timer != null) {
            timer.cancel();
        }
        
        // 找一个随机安全位置
        Location reviveLocation = findRandomSafeLocation(player);
        if (reviveLocation == null) {
            chatUI.sendReviveFailed(player, "找不到安全的复活位置");
            return;
        }
        
        revivePlayer(player, reviveLocation, "随机位置");
    }
    
    /**
     * 在队友附近复活
     */
    public void reviveNearTeammate(Player player, Player teammate) {
        PlayerData playerData = gameManager.getPlayerData(player.getUniqueId());
        PlayerData teammateData = gameManager.getPlayerData(teammate.getUniqueId());
        
        if (playerData == null || !playerData.isInSoulMode()) {
            chatUI.sendReviveFailed(player, "你不在灵魂模式中");
            return;
        }
        
        if (teammateData == null || teammateData.getRole() != PlayerRole.SURVIVOR || teammateData.isDead()) {
            chatUI.sendReviveFailed(player, "这个玩家不是活着的队友");
            return;
        }
        
        // 取消计时器
        BukkitRunnable timer = soulTimers.remove(player.getUniqueId());
        if (timer != null) {
            timer.cancel();
        }
        
        // 在队友附近找位置
        Location teammateLocation = teammate.getLocation();
        Location reviveLocation = findSafeLocationNear(teammateLocation, 5);
        
        if (reviveLocation == null) {
            chatUI.sendReviveFailed(player, "在队友附近找不到安全位置");
            return;
        }
        
        revivePlayer(player, reviveLocation, teammate.getName() + " 附近");
    }
    
    /**
     * 复活玩家
     */
    private void revivePlayer(Player player, Location location, String locationDesc) {
        PlayerData data = gameManager.getPlayerData(player.getUniqueId());
        if (data == null) return;
        
        // 复活玩家
        data.revive();
        
        // 传送到复活位置
        player.teleport(location);
        
        // 恢复游戏模式
        player.setGameMode(GameMode.SURVIVAL);
        
        // 清除效果
        player.getActivePotionEffects().forEach(effect -> 
            player.removePotionEffect(effect.getType()));
        
        // 恢复生命值
        player.setHealth(20.0);
        player.setFoodLevel(20);
        
        // 给予短暂无敌时间
        player.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 100, 4, false, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 100, 2, false, false));
        
        // 使用聊天框UI发送复活成功消息
        chatUI.sendReviveSuccess(player, locationDesc, data.getLives());
        
        // 通知其他玩家
        String message = "§a" + player.getName() + " §6已复活！剩余生命：§c" + data.getLives();
        gameManager.broadcastMessage(message);
    }
    
    /**
     * 强制死亡
     */
    private void forceDeath(Player player) {
        PlayerData data = gameManager.getPlayerData(player.getUniqueId());
        if (data == null) return;
        
        data.forceDeath();
        
        player.sendMessage("§c§l灵魂模式时间到！你已死亡！");
        
        // 通知游戏管理器检查游戏结束
        gameManager.onPlayerDeath(player);
    }
    
    /**
     * 找到随机安全位置
     */
    private Location findRandomSafeLocation(Player player) {
        // 使用系统时间作为种子确保真正的随机性
        Random random = new Random(System.currentTimeMillis() + player.getUniqueId().hashCode());
        World world = player.getWorld();
        
        // 尝试多种策略找到安全位置
        Location safeLocation = null;
        
        // 策略1: 在世界边界内随机位置（更大范围）
        for (int i = 0; i < 30; i++) {
            int x = random.nextInt(2000) - 1000; // -1000 到 1000
            int z = random.nextInt(2000) - 1000;
            int y = world.getHighestBlockYAt(x, z) + 1;
            
            Location testLocation = new Location(world, x + 0.5, y, z + 0.5);
            if (isSafeLocation(testLocation)) {
                safeLocation = testLocation;
                break;
            }
        }
        
        // 策略2: 如果策略1失败，在出生点附近寻找
        if (safeLocation == null) {
            Location spawnLocation = world.getSpawnLocation();
            for (int i = 0; i < 20; i++) {
                int x = spawnLocation.getBlockX() + random.nextInt(400) - 200; // -200 到 200
                int z = spawnLocation.getBlockZ() + random.nextInt(400) - 200;
                int y = world.getHighestBlockYAt(x, z) + 1;
                
                Location testLocation = new Location(world, x + 0.5, y, z + 0.5);
                if (isSafeLocation(testLocation)) {
                    safeLocation = testLocation;
                    break;
                }
            }
        }
        
        // 策略3: 最后回退，但添加随机偏移
        if (safeLocation == null) {
            Location spawnLocation = world.getSpawnLocation();
            int offsetX = random.nextInt(20) - 10;
            int offsetZ = random.nextInt(20) - 10;
            safeLocation = spawnLocation.add(offsetX, 1, offsetZ);
        }
        
        return safeLocation;
    }
    
    /**
     * 在指定位置附近找安全位置
     */
    private Location findSafeLocationNear(Location center, int radius) {
        Random random = new Random();
        
        for (int i = 0; i < 20; i++) {
            int x = center.getBlockX() + random.nextInt(radius * 2) - radius;
            int z = center.getBlockZ() + random.nextInt(radius * 2) - radius;
            int y = center.getWorld().getHighestBlockYAt(x, z) + 1;
            
            Location testLocation = new Location(center.getWorld(), x + 0.5, y, z + 0.5);
            if (isSafeLocation(testLocation)) {
                return testLocation;
            }
        }
        
        return null;
    }
    
    /**
     * 检查位置是否安全
     */
    private boolean isSafeLocation(Location location) {
        if (location.getY() < 0 || location.getY() > 320) {
            return false; // Y坐标超出范围
        }
        
        // 创建副本避免修改原位置
        Location testLoc = location.clone();
        
        // 检查脚下的方块（不能是空气）
        if (testLoc.add(0, -1, 0).getBlock().getType().isAir()) {
            return false;
        }
        
        // 检查玩家站立的位置（必须是空气）
        testLoc = location.clone();
        if (!testLoc.getBlock().getType().isAir()) {
            return false;
        }
        
        // 检查头部位置（必须是空气）
        if (!testLoc.add(0, 1, 0).getBlock().getType().isAir()) {
            return false;
        }
        
        // 检查是否在水中或岩浆中
        testLoc = location.clone();
        Material blockType = testLoc.getBlock().getType();
        if (blockType.toString().contains("WATER") || blockType.toString().contains("LAVA")) {
            return false;
        }
        
        return true;
    }
    
    /**
     * 清理玩家的灵魂模式状态
     */
    public void cleanup(Player player) {
        UUID uuid = player.getUniqueId();
        BukkitRunnable timer = soulTimers.remove(uuid);
        if (timer != null) {
            timer.cancel();
        }
    }
    
    /**
     * 清理所有状态
     */
    public void cleanupAll() {
        soulTimers.values().forEach(BukkitRunnable::cancel);
        soulTimers.clear();
    }
}
