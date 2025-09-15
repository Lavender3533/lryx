package org.example.Kangnaixi.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.example.Kangnaixi.lryx;

/**
 * 配置管理器
 * 负责管理插件的配置文件
 */
public class ConfigManager {
    
    private final lryx plugin;
    private FileConfiguration config;
    
    public ConfigManager(lryx plugin) {
        this.plugin = plugin;
        loadConfig();
    }
    
    /**
     * 加载配置文件
     */
    public void loadConfig() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();
        config = plugin.getConfig();
        
        // 设置默认值
        setDefaults();
    }
    
    /**
     * 设置默认配置值
     */
    private void setDefaults() {
        // 游戏设置
        config.addDefault("game.max-time", 0);                       // 最大游戏时间（秒，0为无限制）
        config.addDefault("game.min-players", 2);                    // 最少玩家数
        config.addDefault("game.hunter-percentage", 0.25);           // 猎人比例
        config.addDefault("game.survivor-lives", 3);                 // 逃生者生命数
        config.addDefault("game.soul-mode-duration", 30);            // 灵魂模式持续时间
        
        // 规则设置
        config.addDefault("rules.allow-pvp", true);                  // 允许PvP
        config.addDefault("rules.hunter-can-break-blocks", true);    // 猎人可以破坏方块
        config.addDefault("rules.survivor-can-break-blocks", true);  // 逃生者可以破坏方块
        config.addDefault("rules.allow-fall-damage", true);          // 允许摔落伤害
        config.addDefault("rules.allow-mob-damage", false);          // 允许怪物伤害
        config.addDefault("rules.hunter-speed-level", 1);            // 猎人速度等级
        config.addDefault("rules.keep-items-on-death", false);       // 死亡保留物品（关闭掉落）
        config.addDefault("rules.survivor-speed-level", 0);          // 逃生者速度等级
        config.addDefault("rules.enable-dragon-victory", true);      // 启用末影龙胜利条件
        config.addDefault("rules.prioritize-player-preference", true);   // 优先满足玩家角色偏好
        
        // 安全区设置
        config.addDefault("safe-zone.enabled", false);               // 启用安全区
        config.addDefault("safe-zone.radius", 50.0);                 // 安全区半径
        config.addDefault("safe-zone.world", "world");               // 安全区世界
        config.addDefault("safe-zone.x", 0.0);                       // 安全区X坐标
        config.addDefault("safe-zone.y", 64.0);                      // 安全区Y坐标
        config.addDefault("safe-zone.z", 0.0);                       // 安全区Z坐标
        
        // 消息设置
        config.addDefault("messages.prefix", "§8[§6猎人游戏§8] §r");
        config.addDefault("messages.game-start", "§6游戏开始！猎人：§c{hunters} §6逃生者：§a{survivors}");
        config.addDefault("messages.hunters-win", "§c§l猎人获得胜利！");
        config.addDefault("messages.survivors-win", "§a§l逃生者获得胜利！");
        config.addDefault("messages.game-draw", "§e§l游戏平局！");
        
        config.options().copyDefaults(true);
        plugin.saveConfig();
    }
    
    /**
     * 重载配置文件
     */
    public void reloadConfig() {
        loadConfig();
    }
    
    /**
     * 保存配置文件
     */
    public void saveConfig() {
        plugin.saveConfig();
    }
    
    // 游戏设置获取方法
    public int getMaxGameTime() {
        return config.getInt("game.max-time", 1800);
    }
    
    public int getMinPlayers() {
        return config.getInt("game.min-players", 2);
    }
    
    public double getHunterPercentage() {
        return config.getDouble("game.hunter-percentage", 0.25);
    }
    
    public int getSurvivorLives() {
        return config.getInt("game.survivor-lives", 3);
    }
    
    public int getSoulModeDuration() {
        return config.getInt("game.soul-mode-duration", 30);
    }
    
    // 规则设置获取方法
    public boolean isAllowPvP() {
        return config.getBoolean("rules.allow-pvp", true);
    }
    
    public boolean isHunterCanBreakBlocks() {
        return config.getBoolean("rules.hunter-can-break-blocks", true);
    }
    
    public boolean isSurvivorCanBreakBlocks() {
        return config.getBoolean("rules.survivor-can-break-blocks", false);
    }
    
    public boolean isAllowFallDamage() {
        return config.getBoolean("rules.allow-fall-damage", true);
    }
    
    public boolean isAllowMobDamage() {
        return config.getBoolean("rules.allow-mob-damage", false);
    }
    
    public boolean isKeepItemsOnDeath() {
        return config.getBoolean("rules.keep-items-on-death", false);
    }
    
    public boolean isPrioritizePlayerPreference() {
        return config.getBoolean("rules.prioritize-player-preference", true);
    }
    
    public int getHunterSpeedLevel() {
        return config.getInt("rules.hunter-speed-level", 1);
    }
    
    public int getSurvivorSpeedLevel() {
        return config.getInt("rules.survivor-speed-level", 0);
    }
    
    public boolean isEnableDragonVictory() {
        return config.getBoolean("rules.enable-dragon-victory", true);
    }
    
    // 安全区设置获取方法
    public boolean isSafeZoneEnabled() {
        return config.getBoolean("safe-zone.enabled", false);
    }
    
    public double getSafeZoneRadius() {
        return config.getDouble("safe-zone.radius", 50.0);
    }
    
    public String getSafeZoneWorld() {
        return config.getString("safe-zone.world", "world");
    }
    
    public double getSafeZoneX() {
        return config.getDouble("safe-zone.x", 0.0);
    }
    
    public double getSafeZoneY() {
        return config.getDouble("safe-zone.y", 64.0);
    }
    
    public double getSafeZoneZ() {
        return config.getDouble("safe-zone.z", 0.0);
    }
    
    // 消息获取方法
    public String getPrefix() {
        return config.getString("messages.prefix", "§8[§6猎人游戏§8] §r");
    }
    
    public String getGameStartMessage() {
        return config.getString("messages.game-start", "§6游戏开始！猎人：§c{hunters} §6逃生者：§a{survivors}");
    }
    
    public String getHuntersWinMessage() {
        return config.getString("messages.hunters-win", "§c§l猎人获得胜利！");
    }
    
    public String getSurvivorsWinMessage() {
        return config.getString("messages.survivors-win", "§a§l逃生者获得胜利！");
    }
    
    public String getGameDrawMessage() {
        return config.getString("messages.game-draw", "§e§l游戏平局！");
    }
    
    // 设置方法
    public void setMaxGameTime(int time) {
        config.set("game.max-time", time);
        saveConfig();
    }
    
    public void setMinPlayers(int players) {
        config.set("game.min-players", players);
        saveConfig();
    }
    
    public void setHunterPercentage(double percentage) {
        config.set("game.hunter-percentage", percentage);
        saveConfig();
    }
    
    public void setSafeZoneEnabled(boolean enabled) {
        config.set("safe-zone.enabled", enabled);
        saveConfig();
    }
    
    public void setSafeZoneRadius(double radius) {
        config.set("safe-zone.radius", radius);
        saveConfig();
    }
    
    public void setSafeZoneLocation(String world, double x, double y, double z) {
        config.set("safe-zone.world", world);
        config.set("safe-zone.x", x);
        config.set("safe-zone.y", y);
        config.set("safe-zone.z", z);
        saveConfig();
    }
}
