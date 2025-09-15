package org.example.Kangnaixi.scoreboard;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.*;
import org.example.Kangnaixi.data.PlayerData;
import org.example.Kangnaixi.game.GameManager;
import org.example.Kangnaixi.game.GameState;
import org.example.Kangnaixi.game.PlayerRole;
import org.example.Kangnaixi.lryx;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 游戏计分板管理器
 */
public class GameScoreboard {
    
    private final lryx plugin;
    private final GameManager gameManager;
    private final Map<UUID, Scoreboard> playerScoreboards;
    private BukkitRunnable updateTask;
    private long gameStartTime;
    
    public GameScoreboard(lryx plugin, GameManager gameManager) {
        this.plugin = plugin;
        this.gameManager = gameManager;
        this.playerScoreboards = new HashMap<>();
        this.gameStartTime = 0;
    }
    
    /**
     * 为玩家创建计分板
     */
    public void createScoreboard(Player player) {
        Scoreboard scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
        
        // 创建团队并设置颜色
        createTeamsWithColors(scoreboard);
        
        // 将玩家添加到对应团队
        addPlayerToTeam(player, scoreboard);
        
        player.setScoreboard(scoreboard);
        
        // 创建objective
        Objective objective = scoreboard.registerNewObjective("huntergame", "dummy", "§6猎人游戏");
        objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        
        // 更新内容
        updateScoreboardContent(player, scoreboard, objective);
        
        // 保存计分板
        playerScoreboards.put(player.getUniqueId(), scoreboard);
    }
    
    /**
     * 在计分板上创建团队并设置颜色
     */
    private void createTeamsWithColors(Scoreboard scoreboard) {
        // 创建猎人团队（红色）
        Team hunterTeam = scoreboard.getTeam("hunters");
        if (hunterTeam == null) {
            hunterTeam = scoreboard.registerNewTeam("hunters");
            hunterTeam.setColor(ChatColor.RED);
            hunterTeam.setPrefix("§c");
        }
        
        // 创建逃生者团队（绿色）
        Team survivorTeam = scoreboard.getTeam("survivors");
        if (survivorTeam == null) {
            survivorTeam = scoreboard.registerNewTeam("survivors");
            survivorTeam.setColor(ChatColor.GREEN);
            survivorTeam.setPrefix("§a");
        }
        
        // 创建默认团队（白色）
        Team defaultTeam = scoreboard.getTeam("default");
        if (defaultTeam == null) {
            defaultTeam = scoreboard.registerNewTeam("default");
            defaultTeam.setColor(ChatColor.WHITE);
            defaultTeam.setPrefix("§f");
        }
    }
    
    /**
     * 将玩家添加到对应的团队
     */
    private void addPlayerToTeam(Player player, Scoreboard scoreboard) {
        UUID playerUuid = player.getUniqueId();
        
        // 先从所有团队中移除玩家
        for (Team team : scoreboard.getTeams()) {
            team.removePlayer(player);
        }
        
        // 根据角色添加到对应团队
        if (gameManager.getHunters().contains(playerUuid)) {
            Team hunterTeam = scoreboard.getTeam("hunters");
            if (hunterTeam != null) {
                hunterTeam.addPlayer(player);
            }
        } else if (gameManager.getSurvivors().contains(playerUuid)) {
            Team survivorTeam = scoreboard.getTeam("survivors");
            if (survivorTeam != null) {
                survivorTeam.addPlayer(player);
            }
        } else {
            Team defaultTeam = scoreboard.getTeam("default");
            if (defaultTeam != null) {
                defaultTeam.addPlayer(player);
            }
        }
        
        // 同时将所有其他在线玩家也添加到这个计分板的团队中（用于TAB列表显示）
        for (Player otherPlayer : Bukkit.getOnlinePlayers()) {
            if (!otherPlayer.equals(player)) {
                UUID otherUuid = otherPlayer.getUniqueId();
                if (gameManager.getHunters().contains(otherUuid)) {
                    Team hunterTeam = scoreboard.getTeam("hunters");
                    if (hunterTeam != null) {
                        hunterTeam.addPlayer(otherPlayer);
                    }
                } else if (gameManager.getSurvivors().contains(otherUuid)) {
                    Team survivorTeam = scoreboard.getTeam("survivors");
                    if (survivorTeam != null) {
                        survivorTeam.addPlayer(otherPlayer);
                    }
                } else {
                    Team defaultTeam = scoreboard.getTeam("default");
                    if (defaultTeam != null) {
                        defaultTeam.addPlayer(otherPlayer);
                    }
                }
            }
        }
    }
    
    /**
     * 更新计分板内容
     */
    private void updateScoreboardContent(Player player, Scoreboard scoreboard, Objective objective) {
        // 清除旧的分数
        for (String entry : scoreboard.getEntries()) {
            scoreboard.resetScores(entry);
        }
        
        PlayerData playerData = gameManager.getPlayerData(player.getUniqueId());
        int line = 15;
        
        // 空行
        objective.getScore("§r").setScore(line--);
        
        // 游戏状态
        String gameStateStr = getGameStateString();
        objective.getScore("§e状态: " + gameStateStr).setScore(line--);
        
        // 空行
        objective.getScore("§1").setScore(line--);
        
        if (gameManager.getGameState() == GameState.PLAYING) {
            // 游戏时间
            String gameTime = getFormattedGameTime();
            objective.getScore("§a游戏时间: §f" + gameTime).setScore(line--);
            
            // 空行
            objective.getScore("§2").setScore(line--);
            
            // 玩家统计
            int aliveHunters = getAlivePlayersCount(PlayerRole.HUNTER);
            int aliveSurvivors = getAlivePlayersCount(PlayerRole.SURVIVOR);
            
            objective.getScore("§c猎人: §f" + aliveHunters).setScore(line--);
            objective.getScore("§a逃生者: §f" + aliveSurvivors).setScore(line--);
            
            // 空行
            objective.getScore("§3").setScore(line--);
            
            // 玩家角色
            if (playerData != null) {
                String roleStr = playerData.getRole() == PlayerRole.HUNTER ? "§c猎人" : "§a逃生者";
                objective.getScore("§e你的角色: " + roleStr).setScore(line--);
                
                String status;
                if (playerData.isDead()) {
                    status = "§c已死亡";
                } else {
                    status = "§a存活";
                }
                objective.getScore("§e状态: " + status).setScore(line--);
                
                objective.getScore("§e击杀: §f" + playerData.getKills()).setScore(line--);
            }
        } else {
            // 等待状态显示在线玩家数 - 实时更新
            int onlinePlayers = Bukkit.getOnlinePlayers().size();
            int minPlayers = plugin.getConfigManager().getMinPlayers();
            objective.getScore("§e在线玩家: §f" + onlinePlayers + "/" + minPlayers).setScore(line--);
        }
        
        // 空行
        objective.getScore("§4").setScore(line--);
        
        // 服务器信息
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");
        objective.getScore("§7" + sdf.format(new Date())).setScore(line--);
    }
    
    /**
     * 获取游戏状态字符串
     */
    private String getGameStateString() {
        switch (gameManager.getGameState()) {
            case WAITING:
                return "§f等待中";
            case PLAYING:
                return "§f进行中";
            case ENDING:
                return "§f已结束";
            default:
                return "§f未知";
        }
    }
    
    /**
     * 获取格式化的游戏时间
     */
    private String getFormattedGameTime() {
        if (gameStartTime == 0) {
            return "00:00";
        }
        
        long elapsedTime = (System.currentTimeMillis() - gameStartTime) / 1000;
        long minutes = elapsedTime / 60;
        long seconds = elapsedTime % 60;
        
        return String.format("%02d:%02d", minutes, seconds);
    }
    
    /**
     * 获取存活玩家数量
     */
    private int getAlivePlayersCount(PlayerRole role) {
        int count = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            PlayerData data = gameManager.getPlayerData(player.getUniqueId());
            if (data != null && data.getRole() == role && !data.isDead()) {
                count++;
            }
        }
        return count;
    }
    
    /**
     * 开始游戏计分板
     */
    public void startGameScoreboard() {
        this.gameStartTime = System.currentTimeMillis();
        
        // 开始更新任务
        if (updateTask == null) {
            startUpdateTask();
        }
    }
    
    /**
     * 开始等待状态计分板（实时显示玩家数量）
     */
    public void startWaitingScoreboard() {
        // 开始更新任务
        if (updateTask == null) {
            startUpdateTask();
        }
    }
    
    /**
     * 开始更新任务
     */
    private void startUpdateTask() {
        updateTask = new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    Scoreboard scoreboard = playerScoreboards.get(player.getUniqueId());
                    if (scoreboard != null) {
                        Objective objective = scoreboard.getObjective("huntergame");
                        if (objective != null) {
                            updateScoreboardContent(player, scoreboard, objective);
                        }
                    }
                }
            }
        };
        updateTask.runTaskTimer(plugin, 0L, 20L); // 每秒更新一次
    }
    
    /**
     * 停止更新任务
     */
    public void stopUpdateTask() {
        if (updateTask != null) {
            updateTask.cancel();
            updateTask = null;
        }
    }
    
    /**
     * 移除玩家计分板
     */
    public void removePlayerScoreboard(Player player) {
        playerScoreboards.remove(player.getUniqueId());
        player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
    }
    
    /**
     * 重置计分板
     */
    public void resetScoreboard() {
        gameStartTime = 0;
        
        // 重新创建所有计分板
        for (Player player : Bukkit.getOnlinePlayers()) {
            createScoreboard(player);
        }
    }
    
    /**
     * 停止计分板
     */
    public void stopScoreboard() {
        stopUpdateTask();
    }
    
    /**
     * 玩家加入时的处理
     */
    public void onPlayerJoin(Player player) {
        createScoreboard(player);
    }
    
    /**
     * 玩家离开时的处理
     */
    public void onPlayerQuit(Player player) {
        removePlayerScoreboard(player);
    }
}