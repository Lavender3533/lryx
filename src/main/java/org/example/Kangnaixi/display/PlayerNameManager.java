package org.example.Kangnaixi.display;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.example.Kangnaixi.game.GameManager;
import org.example.Kangnaixi.game.PlayerRole;
import org.example.Kangnaixi.lryx;

import java.util.UUID;

/**
 * 玩家名字颜色管理器
 * 负责设置TAB菜单和头顶名字的颜色
 */
public class PlayerNameManager {
    
    private final lryx plugin;
    private final GameManager gameManager;
    private Scoreboard globalScoreboard; // 全局计分板
    
    // 团队名称常量
    private static final String HUNTER_TEAM = "hunters";
    private static final String SURVIVOR_TEAM = "survivors";
    private static final String DEFAULT_TEAM = "default";
    
    public PlayerNameManager(lryx plugin, GameManager gameManager) {
        this.plugin = plugin;
        this.gameManager = gameManager;
        initializeGlobalScoreboard();
    }
    
    /**
     * 初始化全局计分板
     */
    private void initializeGlobalScoreboard() {
        globalScoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        createTeamsIfNeeded(globalScoreboard);
    }
    
    /**
     * 初始化所有玩家的名字颜色系统
     */
    public void initializeNameColors() {
        // 为所有在线玩家设置全局计分板
        for (Player player : Bukkit.getOnlinePlayers()) {
            setupPlayerTeam(player);
        }
    }
    
    /**
     * 为玩家设置团队（决定名字颜色）
     */
    public void setupPlayerTeam(Player player) {
        // 使用全局计分板
        player.setScoreboard(globalScoreboard);
        
        // 根据角色分配团队
        UUID playerUuid = player.getUniqueId();
        
        // 先从所有团队中移除玩家
        removePlayerFromAllTeams(player);
        
        if (gameManager.getHunters().contains(playerUuid)) {
            // 玩家是猎人
            Team hunterTeam = globalScoreboard.getTeam(HUNTER_TEAM);
            if (hunterTeam != null) {
                hunterTeam.addPlayer(player);
            }
        } else if (gameManager.getSurvivors().contains(playerUuid)) {
            // 玩家是猎物
            Team survivorTeam = globalScoreboard.getTeam(SURVIVOR_TEAM);
            if (survivorTeam != null) {
                survivorTeam.addPlayer(player);
            }
        } else {
            // 默认（等待中）
            Team defaultTeam = globalScoreboard.getTeam(DEFAULT_TEAM);
            if (defaultTeam != null) {
                defaultTeam.addPlayer(player);
            }
        }
    }
    
    /**
     * 从所有团队中移除玩家
     */
    private void removePlayerFromAllTeams(Player player) {
        Team currentTeam = globalScoreboard.getPlayerTeam(player);
        if (currentTeam != null) {
            currentTeam.removePlayer(player);
        }
    }
    
    /**
     * 创建必要的团队
     */
    private void createTeamsIfNeeded(Scoreboard scoreboard) {
        // 猎人团队（红色）
        Team hunterTeam = scoreboard.getTeam(HUNTER_TEAM);
        if (hunterTeam == null) {
            hunterTeam = scoreboard.registerNewTeam(HUNTER_TEAM);
            hunterTeam.setColor(ChatColor.RED);
            hunterTeam.setPrefix("§c");
        }
        
        // 猎物团队（绿色）
        Team survivorTeam = scoreboard.getTeam(SURVIVOR_TEAM);
        if (survivorTeam == null) {
            survivorTeam = scoreboard.registerNewTeam(SURVIVOR_TEAM);
            survivorTeam.setColor(ChatColor.GREEN);
            survivorTeam.setPrefix("§a");
        }
        
        // 默认团队（白色）
        Team defaultTeam = scoreboard.getTeam(DEFAULT_TEAM);
        if (defaultTeam == null) {
            defaultTeam = scoreboard.registerNewTeam(DEFAULT_TEAM);
            defaultTeam.setColor(ChatColor.WHITE);
            defaultTeam.setPrefix("§f");
        }
    }
    
    /**
     * 更新所有玩家的名字颜色
     */
    public void updateAllPlayerColors() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            setupPlayerTeam(player);
        }
    }
    
    /**
     * 清除所有玩家的团队设置（游戏结束时）
     */
    public void clearAllTeams() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            removePlayerFromAllTeams(player);
            
            // 添加到默认团队
            Team defaultTeam = globalScoreboard.getTeam(DEFAULT_TEAM);
            if (defaultTeam != null) {
                defaultTeam.addPlayer(player);
            }
        }
    }
    
    /**
     * 处理玩家加入事件
     */
    public void onPlayerJoin(Player player) {
        setupPlayerTeam(player);
    }
}
