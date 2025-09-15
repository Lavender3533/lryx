package org.example.Kangnaixi;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.example.Kangnaixi.commands.HunterGameCommand;
import org.example.Kangnaixi.commands.SoulCommand;
import org.example.Kangnaixi.compass.CompassListener;
import org.example.Kangnaixi.compass.CompassTracker;
import org.example.Kangnaixi.config.ConfigManager;
import org.example.Kangnaixi.game.GameManager;
import org.example.Kangnaixi.gui.GUIListener;
import org.example.Kangnaixi.gui.GameSettingsGUI;
import org.example.Kangnaixi.listeners.GameListener;
import org.example.Kangnaixi.rules.GameRules;
import org.example.Kangnaixi.scoreboard.GameScoreboard;

public final class lryx extends JavaPlugin {

    private GameManager gameManager;
    private GameRules gameRules;
    private ConfigManager configManager;
    private GameListener gameListener;
    private GameSettingsGUI gameSettingsGUI;
    private GUIListener guiListener;
    private GameScoreboard gameScoreboard;
    private CompassTracker compassTracker;
    private CompassListener compassListener;
    private HunterGameCommand hunterGameCommand;
    private org.example.Kangnaixi.display.PlayerNameManager playerNameManager;

    @Override
    public void onEnable() {
        // 显示启动logo和版本信息
        showStartupLogo();
        
        // 初始化配置管理器
        configManager = new ConfigManager(this);
        
        // 初始化游戏管理器
        gameManager = new GameManager(this, configManager);
        
        // 初始化游戏规则
        gameRules = new GameRules(gameManager);
        
        // 从配置文件加载规则设置
        loadRulesFromConfig();
        
        // 初始化灵魂管理器
        gameManager.initializeSoulManager(configManager.getSoulModeDuration());
        
        // 初始化事件监听器
        gameListener = new GameListener(gameManager, gameRules);
        
        // 初始化GUI
        gameSettingsGUI = new GameSettingsGUI(this);
        guiListener = new GUIListener(this);
        
        // 初始化计分板系统
        gameScoreboard = new GameScoreboard(this, gameManager);
        
        // 初始化玩家名字颜色管理器
        playerNameManager = new org.example.Kangnaixi.display.PlayerNameManager(this, gameManager);
        
        // 为已在线的玩家创建等待状态的计分板和设置名字颜色
        for (Player player : Bukkit.getOnlinePlayers()) {
            gameScoreboard.createScoreboard(player);
            playerNameManager.setupPlayerTeam(player);
        }
        
        // 启动等待状态的计分板实时更新
        gameScoreboard.startWaitingScoreboard();
        
        // 初始化指南针追踪系统
        compassTracker = new CompassTracker(this, gameManager);
        compassListener = new CompassListener(compassTracker);
        
        // 注册事件监听器
        Bukkit.getPluginManager().registerEvents(gameListener, this);
        Bukkit.getPluginManager().registerEvents(guiListener, this);
        Bukkit.getPluginManager().registerEvents(compassListener, this);
        
        // 注册命令
        hunterGameCommand = new HunterGameCommand(this, gameManager);
        getCommand("huntergame").setExecutor(hunterGameCommand);
        getCommand("huntergame").setTabCompleter(hunterGameCommand);
        
        SoulCommand soulCommandExecutor = new SoulCommand(this, gameManager);
        getCommand("soul").setExecutor(soulCommandExecutor);
        getCommand("soul").setTabCompleter(soulCommandExecutor);
        
        getLogger().info("猎人游戏插件已成功启动！");
        getLogger().info("使用 /huntergame help 查看命令帮助");
    }

    @Override
    public void onDisable() {
        // 插件关闭逻辑
        getLogger().info("猎人游戏插件正在关闭...");
        
        // 如果游戏正在进行，强制结束（不进行庆祝以避免任务注册错误）
        if (gameManager != null) {
            if (gameManager.getGameState() == org.example.Kangnaixi.game.GameState.PLAYING) {
                gameManager.endGame(org.example.Kangnaixi.game.GameResult.DRAW, false);
                getLogger().info("游戏已强制结束");
            }
        }
        
        // 停止计分板和指南针系统
        if (gameScoreboard != null) {
            gameScoreboard.stopScoreboard();
        }
        
        if (compassTracker != null) {
            compassTracker.stopTracking();
        }
        
        // 取消所有插件相关的任务
        Bukkit.getScheduler().cancelTasks(this);
        
        getLogger().info("猎人游戏插件已关闭");
    }
    
    /**
     * 从配置文件加载规则设置
     */
    private void loadRulesFromConfig() {
        // 加载游戏设置
        // maxGameTime 在GameManager构造器中已经设置
        
        // 加载规则设置
        gameRules.setAllowPvP(configManager.isAllowPvP());
        gameRules.setHunterCanBreakBlocks(configManager.isHunterCanBreakBlocks());
        gameRules.setSurvivorCanBreakBlocks(configManager.isSurvivorCanBreakBlocks());
        gameRules.setAllowFallDamage(configManager.isAllowFallDamage());
        gameRules.setAllowMobDamage(configManager.isAllowMobDamage());
        gameRules.setHunterSpeedLevel(configManager.getHunterSpeedLevel());
        gameRules.setSurvivorSpeedLevel(configManager.getSurvivorSpeedLevel());
        gameRules.setEnableDragonVictory(configManager.isEnableDragonVictory());
        
        // 加载安全区设置
        if (configManager.isSafeZoneEnabled()) {
            String worldName = configManager.getSafeZoneWorld();
            if (Bukkit.getWorld(worldName) != null) {
                Location safeZoneCenter = new Location(
                    Bukkit.getWorld(worldName),
                    configManager.getSafeZoneX(),
                    configManager.getSafeZoneY(),
                    configManager.getSafeZoneZ()
                );
                gameRules.setSafeZoneCenter(safeZoneCenter);
                gameRules.setSafeZoneRadius(configManager.getSafeZoneRadius());
                getLogger().info("安全区已设置在世界 " + worldName + " 坐标 " + 
                    configManager.getSafeZoneX() + ", " + 
                    configManager.getSafeZoneY() + ", " + 
                    configManager.getSafeZoneZ());
            } else {
                getLogger().warning("安全区世界 " + worldName + " 不存在，安全区功能已禁用");
            }
        }
    }
    
    /**
     * 重载插件配置
     */
    public void reloadPluginConfig() {
        configManager.reloadConfig();
        loadRulesFromConfig();
        getLogger().info("配置已重载");
    }
    
    // Getter方法
    public GameManager getGameManager() {
        return gameManager;
    }
    
    public GameRules getGameRules() {
        return gameRules;
    }
    
    public ConfigManager getConfigManager() {
        return configManager;
    }
    
    public GameListener getGameListener() {
        return gameListener;
    }
    
    public GameSettingsGUI getGameSettingsGUI() {
        return gameSettingsGUI;
    }
    
    public GameScoreboard getGameScoreboard() {
        return gameScoreboard;
    }
    
    public CompassTracker getCompassTracker() {
        return compassTracker;
    }
    
    public org.example.Kangnaixi.soul.SoulManager getSoulManager() {
        return gameManager != null ? gameManager.getSoulManager() : null;
    }
    
    public HunterGameCommand getHunterGameCommand() {
        return hunterGameCommand;
    }
    
    public org.example.Kangnaixi.display.PlayerNameManager getPlayerNameManager() {
        return playerNameManager;
    }
    
    /**
     * 显示启动Logo和版本信息
     */
    private void showStartupLogo() {
        getLogger().info(" ");
        getLogger().info("__________          ____  __.                                   .__       .__ ");
        getLogger().info("\\______   \\___.__. |    |/ _|____    ____    ____   ____ _____  |__|__  __|__|");
        getLogger().info(" |    |  _<   |  | |      < \\__  \\  /    \\  / ___\\ /    \\\\__  \\ |  |\\  \\/  /  |");
        getLogger().info(" |    |   \\\\___  | |    |  \\ / __ \\|   |  \\/ /_/  >   |  \\/ __ \\|  |>    <|  |");
        getLogger().info(" |______  // ____| |____|__ (____  /___|  /\\___  /|___|  (____  /__/__/\\_ \\__|");
        getLogger().info("        \\/ \\/              \\/    \\/     \\//_____/      \\/     \\/         \\/   ");
        getLogger().info(" ");
        getLogger().info("§6§l=== 猎人游戏插件 Hunter Game Plugin ===");
        getLogger().info("§e版本: §fv" + getDescription().getVersion());
        getLogger().info("§e作者: §f" + String.join(", ", getDescription().getAuthors()));
        getLogger().info("§e描述: §f" + getDescription().getDescription());
        getLogger().info("§e API版本: §f" + getDescription().getAPIVersion());
        getLogger().info("§b许可证: §f开源插件 (Open Source)");
        getLogger().info("§d项目地址: §fhttps://github.com/Kangnaixi/lryx");
        getLogger().info("§a插件正在启动...");
        getLogger().info(" ");
    }
    
}
