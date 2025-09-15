package org.example.Kangnaixi.game;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.example.Kangnaixi.config.ConfigManager;
import org.example.Kangnaixi.data.PlayerData;
import org.example.Kangnaixi.lryx;
import org.example.Kangnaixi.soul.SoulManager;

import java.util.*;

/**
 * 游戏管理器
 * 负责管理游戏状态、玩家角色分配、游戏流程等
 */
public class GameManager {
    
    private final lryx plugin;
    private final ConfigManager configManager;
    
    private GameState gameState = GameState.WAITING;
    private final Set<UUID> hunters = new HashSet<>();
    private final Set<UUID> survivors = new HashSet<>();
    private final Map<UUID, PlayerData> playerDataMap = new HashMap<>();
    
    private BukkitTask gameTimer;
    private int gameTime = 0;
    private int maxGameTime;
    
    private SoulManager soulManager;
    
    public GameManager(lryx plugin, ConfigManager configManager) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.maxGameTime = configManager.getMaxGameTime();
    }
    
    /**
     * 初始化灵魂管理器
     */
    public void initializeSoulManager(int soulModeDuration) {
        this.soulManager = new SoulManager(plugin, this, soulModeDuration);
    }
    
    /**
     * 开始游戏
     */
    public boolean startGame() {
        if (gameState != GameState.WAITING) {
            return false;
        }
        
        List<Player> players = new ArrayList<>(Bukkit.getOnlinePlayers());
        if (players.size() < configManager.getMinPlayers()) {
            return false;
        }
        
        gameState = GameState.PLAYING;
        gameTime = 0;
        maxGameTime = configManager.getMaxGameTime();
        
        // 清除所有玩家的物品和buff
        plugin.getGameListener().clearAllPlayersItemsAndBuffs();
        
        // 分配角色
        assignRoles();
        
        // 启动计分板和指南针追踪
        if (plugin.getGameScoreboard() != null) {
            plugin.getGameScoreboard().startGameScoreboard();
        }
        
        if (plugin.getCompassTracker() != null) {
            plugin.getCompassTracker().startTracking();
        }
        
        // 启动游戏计时器
        startGameTimer();
        
        // 通知所有玩家
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage("§a§l游戏开始！");
        }
        
        return true;
    }
    
    /**
     * 结束游戏
     */
    public void endGame(GameResult result) {
        endGame(result, true);
    }
    
    /**
     * 结束游戏
     * @param result 游戏结果
     * @param withCelebration 是否进行庆祝（插件禁用时应为false）
     */
    public void endGame(GameResult result, boolean withCelebration) {
        if (gameState != GameState.PLAYING) {
            return;
        }
        
        gameState = GameState.ENDING;
        
        // 停止计时器
        if (gameTimer != null) {
            gameTimer.cancel();
        }
        
        // 停止计分板和指南针追踪
        if (plugin.getGameScoreboard() != null) {
            plugin.getGameScoreboard().stopScoreboard();
        }
        
        if (plugin.getCompassTracker() != null) {
            plugin.getCompassTracker().stopTracking();
        }
        
        // 设置所有玩家为观察者模式
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.setGameMode(GameMode.SPECTATOR);
        }
        
        if (withCelebration) {
            // 显示获胜方并开始庆祝
            startVictoryCelebration(result);
        } else {
            // 插件禁用时，直接显示结果消息而不启动任务
            showVictoryTitle(result);
            broadcastMessage(getResultMessage(result));
            
            // 立即设置游戏状态为等待
            gameState = GameState.WAITING;
        }
    }
    
    /**
     * 强制停止游戏
     */
    public void forceStopGame() {
        gameState = GameState.WAITING;
        
        if (gameTimer != null) {
            gameTimer.cancel();
        }
        
        hunters.clear();
        survivors.clear();
        playerDataMap.clear();
        gameTime = 0;
        
        // 停止计分板和指南针追踪
        if (plugin.getGameScoreboard() != null) {
            plugin.getGameScoreboard().stopScoreboard();
        }
        
        if (plugin.getCompassTracker() != null) {
            plugin.getCompassTracker().stopTracking();
        }
        
        // 重置所有玩家
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.setGameMode(GameMode.SURVIVAL);
            player.setHealth(20.0);
            player.setFoodLevel(20);
        }
        
        Bukkit.getOnlinePlayers().forEach(player -> 
            player.sendMessage("§c游戏已被强制停止！"));
    }
    
    /**
     * 分配角色
     */
    private void assignRoles() {
        List<Player> players = new ArrayList<>(Bukkit.getOnlinePlayers());
        
        int totalPlayers = players.size();
        int hunterCount = Math.max(1, totalPlayers / 4); // 25%的玩家为猎人
        
        hunters.clear();
        survivors.clear();
        playerDataMap.clear();
        
        // 设置所有玩家为生存模式
        for (Player player : players) {
            player.setGameMode(GameMode.SURVIVAL);
            player.setHealth(20.0);
            player.setFoodLevel(20);
        }
        
        // 获取角色偏好
        Map<UUID, PlayerRole> rolePreferences = plugin.getHunterGameCommand().getAllRolePreferences();
        boolean prioritizePreference = configManager.isPrioritizePlayerPreference();
        
        
        if (prioritizePreference) {
            // 优先考虑玩家偏好模式
            assignRolesWithPreference(players, rolePreferences, hunterCount);
        } else {
            // 传统随机分配模式
            assignRolesRandomly(players, hunterCount);
        }
        
        // 更新所有玩家的名字颜色
        if (plugin.getPlayerNameManager() != null) {
            plugin.getPlayerNameManager().updateAllPlayerColors();
        }
        
        // 强制重新创建所有玩家的计分板（解决角色显示缓存问题）
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                plugin.getGameScoreboard().createScoreboard(player);
            }
        }, 5L); // 延迟5tick确保角色数据完全设置完毕
        
    }
    
    /**
     * 根据玩家偏好分配角色
     */
    private void assignRolesWithPreference(List<Player> players, Map<UUID, PlayerRole> rolePreferences, int hunterCount) {
        // 分离有偏好和无偏好的玩家
        List<Player> hunterPreferred = new ArrayList<>();
        List<Player> survivorPreferred = new ArrayList<>();
        List<Player> noPreference = new ArrayList<>();
        
        for (Player player : players) {
            PlayerRole preferred = rolePreferences.get(player.getUniqueId());
            if (preferred == PlayerRole.HUNTER) {
                hunterPreferred.add(player);
            } else if (preferred == PlayerRole.SURVIVOR) {
                survivorPreferred.add(player);
            } else {
                noPreference.add(player);
            }
        }
        
        // 打乱无偏好玩家列表
        Collections.shuffle(noPreference);
        
        int totalPlayers = players.size();
        // 优先偏好模式：确保至少有一个逃生者，但优先满足玩家偏好
        int maxHunters = Math.min(hunterPreferred.size(), totalPlayers - 1);
        
        
        int assignedHunters = 0;
        
        // 分配所有偏好猎人的玩家为猎人（确保至少留一个逃生者）
        for (Player player : hunterPreferred) {
            if (assignedHunters < maxHunters) {
                assignHunter(player);
                assignedHunters++;
            } else {
                // 如果所有玩家都选择猎人，最后一个变成逃生者
                assignSurvivor(player);
            }
        }
        
        // 分配所有逃生者偏好玩家为逃生者
        for (Player player : survivorPreferred) {
            assignSurvivor(player);
        }
        
        // 分配无偏好玩家
        for (Player player : noPreference) {
            // 如果还需要更多猎人，并且不会导致没有逃生者
            if (assignedHunters < hunterCount && (survivors.size() + survivorPreferred.size() + (noPreference.size() - noPreference.indexOf(player) - 1)) > 0) {
                assignHunter(player);
                assignedHunters++;
            } else {
                assignSurvivor(player);
            }
        }
    }
    
    /**
     * 随机分配角色（传统模式）
     */
    private void assignRolesRandomly(List<Player> players, int hunterCount) {
        Collections.shuffle(players);
        
        int assignedHunters = 0;
        int totalPlayers = players.size();
        int maxHunters = Math.min(hunterCount, totalPlayers - 1); // 确保至少有一个逃生者
        
        for (Player player : players) {
            if (assignedHunters < maxHunters) {
                assignHunter(player);
                assignedHunters++;
            } else {
                assignSurvivor(player);
            }
        }
    }
    
    /**
     * 分配玩家为猎人
     */
    private void assignHunter(Player player) {
        hunters.add(player.getUniqueId());
        PlayerData data = new PlayerData(player, PlayerRole.HUNTER);
        playerDataMap.put(player.getUniqueId(), data);
        
        player.sendMessage("§c你被分配为猎人！消灭所有逃生者！");
        player.sendMessage("§e你拥有追踪指南针，可以无限复活。");
    }
    
    /**
     * 分配玩家为逃生者
     */
    private void assignSurvivor(Player player) {
        survivors.add(player.getUniqueId());
        PlayerData data = new PlayerData(player, PlayerRole.SURVIVOR, plugin.getConfigManager().getSurvivorLives());
        playerDataMap.put(player.getUniqueId(), data);
        
        player.sendMessage("§a你被分配为逃生者！击败末影龙获得胜利！");
        if (maxGameTime > 0) {
            player.sendMessage("§e你有 " + data.getLives() + " 条生命，游戏时间限制: " + (maxGameTime / 60) + " 分钟。");
        } else {
            player.sendMessage("§e你有 " + data.getLives() + " 条生命，没有时间限制。");
        }
    }
    
    /**
     * 启动游戏计时器
     */
    private void startGameTimer() {
        gameTimer = new BukkitRunnable() {
            @Override
            public void run() {
                gameTime++;
                
                // 检查时间限制（只有当maxGameTime > 0时才检查）
                if (maxGameTime > 0 && gameTime >= maxGameTime) {
                    endGame(GameResult.SURVIVORS_WIN);
                    return;
                }
                
                // 检查游戏结束条件
                checkGameEnd();
            }
        }.runTaskTimer(plugin, 20L, 20L); // 每秒执行一次
    }
    
    /**
     * 检查游戏结束条件
     */
    public void checkGameEnd() {
        if (gameState != GameState.PLAYING) {
            return;
        }
        
        int aliveHunters = 0;
        int aliveSurvivors = 0;
        
        
        for (UUID uuid : hunters) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                aliveHunters++;
            }
        }
        
        for (UUID uuid : survivors) {
            Player player = Bukkit.getPlayer(uuid);
            PlayerData data = playerDataMap.get(uuid);
            if (player != null && player.isOnline() && data != null && !data.isDead()) {
                aliveSurvivors++;
            }
        }
        
        if (aliveHunters == 0) {
            endGame(GameResult.SURVIVORS_WIN);
        } else if (aliveSurvivors == 0) {
            endGame(GameResult.HUNTERS_WIN);
        }
    }
    
    /**
     * 处理玩家死亡
     */
    public void onPlayerDeath(Player player) {
        PlayerData data = getPlayerData(player.getUniqueId());
        if (data != null) {
            // 注意：onDeath()已经在GameRules.applyDeathPenalty()中调用了，这里不要重复调用
            
            if (plugin.getCompassTracker() != null) {
                plugin.getCompassTracker().onPlayerDeath(player);
            }
            
            // 死亡处理后检查游戏结束条件
            checkGameEnd();
        }
    }
    
    /**
     * 开始胜利庆祝
     */
    private void startVictoryCelebration(GameResult result) {
        showVictoryTitle(result);
        startFireworksCelebration();
        
        // 10秒后传送所有玩家到主世界
        new BukkitRunnable() {
            @Override
            public void run() {
                teleportToMainWorldAndReset();
            }
        }.runTaskLater(plugin, 200L); // 10秒 = 200 ticks
    }
    
    /**
     * 显示胜利标题
     */
    private void showVictoryTitle(GameResult result) {
        String title;
        String subtitle;
        
        switch (result) {
            case HUNTERS_WIN:
                title = "§c§l猎人获胜！";
                subtitle = "§7所有逃生者都被消灭了";
                break;
            case SURVIVORS_WIN:
                title = "§a§l逃生者获胜！";
                subtitle = "§7时间到了或击败了末影龙";
                break;
            case SURVIVORS_DRAGON:
                title = "§a§l逃生者获胜！";
                subtitle = "§6击败了末影龙！";
                break;
            default:
                title = "§e§l游戏结束";
                subtitle = "";
                break;
        }
        
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendTitle(title, subtitle, 20, 100, 20);
        }
    }
    
    /**
     * 获取结果消息
     */
    private String getResultMessage(GameResult result) {
        switch (result) {
            case HUNTERS_WIN:
                return "§c§l猎人获胜！§7所有逃生者都被消灭了";
            case SURVIVORS_WIN:
                return "§a§l逃生者获胜！§7时间到了或击败了末影龙";
            case SURVIVORS_DRAGON:
                return "§a§l逃生者获胜！§6击败了末影龙！";
            case DRAW:
                return "§e§l游戏结束！§7服务器关闭或插件重载";
            default:
                return "§e§l游戏结束";
        }
    }
    
    /**
     * 开始烟花庆祝
     */
    private void startFireworksCelebration() {
        new BukkitRunnable() {
            int count = 0;
            
            @Override
            public void run() {
                if (count >= 20) { // 10秒，每0.5秒一次 = 20次
                    cancel();
                    return;
                }
                
                for (Player player : Bukkit.getOnlinePlayers()) {
                    launchFirework(player.getLocation().add(0, 10, 0));
                }
                
                count++;
            }
        }.runTaskTimer(plugin, 0L, 10L); // 每0.5秒执行一次
    }
    
    /**
     * 发射烟花
     */
    private void launchFirework(Location location) {
        Firework firework = (Firework) location.getWorld().spawnEntity(location, EntityType.FIREWORK_ROCKET);
        FireworkMeta meta = firework.getFireworkMeta();
        
        meta.setPower(1);
        meta.addEffect(org.bukkit.FireworkEffect.builder()
            .withColor(org.bukkit.Color.RED, org.bukkit.Color.BLUE, org.bukkit.Color.GREEN)
            .withFade(org.bukkit.Color.YELLOW)
            .with(org.bukkit.FireworkEffect.Type.BALL_LARGE)
            .withTrail()
            .withFlicker()
            .build());
        
        firework.setFireworkMeta(meta);
    }
    
    /**
     * 获取安全的重生点位置
     */
    private Location getSafeSpawnLocation() {
        World world = Bukkit.getWorlds().get(0);
        Location spawnLocation = world.getSpawnLocation();
        
        // 简单粗暴的解决方案：找到最高的固体方块，然后在上面放置玩家
        int x = spawnLocation.getBlockX();
        int z = spawnLocation.getBlockZ();
        int highestY = world.getHighestBlockYAt(x, z);
        
        // 创建安全的传送位置
        Location safeLocation = new Location(world, x + 0.5, highestY + 1.0, z + 0.5);
        
        
        return safeLocation;
    }
    
    /**
     * 传送所有玩家到主世界并重置游戏
     */
    private void teleportToMainWorldAndReset() {
        Location spawnLocation = getSafeSpawnLocation();
        
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.teleport(spawnLocation);
            player.setGameMode(GameMode.SURVIVAL);
            player.setHealth(20.0);
            player.setFoodLevel(20);
            player.sendMessage("§a游戏结束！你已被传送到主世界。");
            player.sendMessage("§e右键点击设置书打开游戏设置界面！");
            
            // 给玩家设置书
            plugin.getGameListener().giveSettingsBook(player);
            // 启动定期检查任务，确保设置书始终在第一个格子
            plugin.getGameListener().startSettingsBookCheckTask(player);
        }
        
        // 重置游戏状态
        gameState = GameState.WAITING;
        hunters.clear();
        survivors.clear();
        playerDataMap.clear();
        gameTime = 0;
        
        // 为等待中的玩家重新创建计分板和重置名字颜色
        for (Player player : Bukkit.getOnlinePlayers()) {
            plugin.getGameScoreboard().createScoreboard(player);
        }
        
        // 启动等待状态的计分板实时更新
        plugin.getGameScoreboard().startWaitingScoreboard();
        
        // 清除所有团队设置，恢复默认名字颜色
        if (plugin.getPlayerNameManager() != null) {
            plugin.getPlayerNameManager().clearAllTeams();
        }
    }
    
    // ===== Getter和Setter方法 =====
    
    public GameState getGameState() {
        return gameState;
    }
    
    public Set<UUID> getHunters() {
        return Collections.unmodifiableSet(hunters);
    }
    
    public Set<UUID> getSurvivors() {
        return Collections.unmodifiableSet(survivors);
    }
    
    public PlayerData getPlayerData(UUID playerUuid) {
        return playerDataMap.get(playerUuid);
    }
    
    public int getGameTime() {
        return gameTime;
    }
    
    public int getMaxGameTime() {
        return maxGameTime;
    }
    
    public lryx getPlugin() {
        return plugin;
    }
    
    public SoulManager getSoulManager() {
        return soulManager;
    }
    
    public Map<UUID, PlayerData> getPlayerDataMap() {
        return Collections.unmodifiableMap(playerDataMap);
    }
    
    /**
     * 向所有在线玩家广播消息
     */
    public void broadcastMessage(String message) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(message);
        }
    }
}