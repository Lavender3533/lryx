package org.example.Kangnaixi.data;

import org.bukkit.entity.Player;
import org.example.Kangnaixi.game.PlayerRole;

import java.util.UUID;

/**
 * 玩家数据类
 * 存储玩家在游戏中的状态和信息
 */
public class PlayerData {
    
    private final UUID uuid;
    private final String name;
    private PlayerRole role;
    private boolean isDead;
    private boolean inSoulMode; // 是否处于灵魂模式
    private int lives;          // 剩余生命数
    private int maxLives;       // 最大生命数
    private int kills;          // 击杀数
    private int deaths;         // 死亡数
    private long survivalTime;  // 存活时间（毫秒）
    private long joinTime;      // 加入游戏时间
    private long soulModeStart; // 灵魂模式开始时间
    
    public PlayerData(Player player, PlayerRole role) {
        this.uuid = player.getUniqueId();
        this.name = player.getName();
        this.role = role;
        this.isDead = false;
        this.inSoulMode = false;
        this.lives = (role == PlayerRole.SURVIVOR) ? 3 : 1; // 逃生者默认3条命，猎人1条命
        this.maxLives = this.lives;
        this.kills = 0;
        this.deaths = 0;
        this.joinTime = System.currentTimeMillis();
        this.survivalTime = 0;
        this.soulModeStart = 0;
    }
    
    public PlayerData(Player player, PlayerRole role, int survivorLives) {
        this.uuid = player.getUniqueId();
        this.name = player.getName();
        this.role = role;
        this.isDead = false;
        this.inSoulMode = false;
        this.lives = (role == PlayerRole.SURVIVOR) ? survivorLives : 1;
        this.maxLives = this.lives;
        this.kills = 0;
        this.deaths = 0;
        this.joinTime = System.currentTimeMillis();
        this.survivalTime = 0;
        this.soulModeStart = 0;
    }
    
    /**
     * 玩家死亡处理
     */
    public void onDeath() {
        this.deaths++;
        
        if (this.role == PlayerRole.HUNTER) {
            // 猎人可以无限重生，不标记为死亡，不减少生命数
            // 只增加死亡次数用于统计
        } else {
            // 逃生者才减少生命数
            this.lives--;
            
            if (this.lives <= 0) {
                // 逃生者没有生命了，真正死亡
                this.isDead = true;
                this.survivalTime = System.currentTimeMillis() - joinTime;
            } else {
                // 逃生者还有生命，进入灵魂模式
                this.inSoulMode = true;
                this.soulModeStart = System.currentTimeMillis();
            }
        }
    }
    
    /**
     * 复活玩家
     */
    public void revive() {
        this.inSoulMode = false;
        this.soulModeStart = 0;
        // 不恢复生命数，保持当前生命数
    }
    
    /**
     * 检查灵魂模式是否过期
     */
    public boolean isSoulModeExpired(int durationSeconds) {
        if (!inSoulMode) return false;
        long elapsed = (System.currentTimeMillis() - soulModeStart) / 1000;
        return elapsed >= durationSeconds;
    }
    
    /**
     * 强制死亡（灵魂模式超时）
     */
    public void forceDeath() {
        this.isDead = true;
        this.inSoulMode = false;
        this.lives = 0;
        this.survivalTime = System.currentTimeMillis() - joinTime;
    }
    
    /**
     * 玩家击杀处理
     */
    public void onKill() {
        this.kills++;
    }
    
    /**
     * 重置玩家数据（新游戏开始时）
     */
    public void reset(PlayerRole newRole, int survivorLives) {
        this.role = newRole;
        this.isDead = false;
        this.inSoulMode = false;
        this.lives = (newRole == PlayerRole.SURVIVOR) ? survivorLives : 1;
        this.maxLives = this.lives;
        this.joinTime = System.currentTimeMillis();
        this.survivalTime = 0;
        this.soulModeStart = 0;
    }
    
    /**
     * 获取当前存活时间
     */
    public long getCurrentSurvivalTime() {
        if (isDead) {
            return survivalTime;
        }
        return System.currentTimeMillis() - joinTime;
    }
    
    /**
     * 获取格式化的存活时间
     */
    public String getFormattedSurvivalTime() {
        long time = getCurrentSurvivalTime();
        long seconds = time / 1000;
        long minutes = seconds / 60;
        seconds = seconds % 60;
        
        return String.format("%02d:%02d", minutes, seconds);
    }
    
    /**
     * 获取玩家统计信息
     */
    public String getStats() {
        StringBuilder stats = new StringBuilder();
        stats.append("§6=== ").append(name).append(" 的统计信息 ===\n");
        stats.append("§e角色: ").append(role == PlayerRole.HUNTER ? "§c猎人" : "§a逃生者").append("\n");
        
        String status;
        if (isDead) {
            status = "§c死亡";
        } else if (inSoulMode) {
            status = "§d灵魂模式";
        } else {
            status = "§a存活";
        }
        stats.append("§e状态: ").append(status).append("\n");
        
        if (role == PlayerRole.SURVIVOR) {
            stats.append("§e剩余生命: §f").append(lives).append("/").append(maxLives).append("\n");
        }
        
        stats.append("§e击杀数: §f").append(kills).append("\n");
        stats.append("§e死亡数: §f").append(deaths).append("\n");
        stats.append("§e存活时间: §f").append(getFormattedSurvivalTime());
        
        return stats.toString();
    }
    
    // Getter和Setter方法
    public UUID getUuid() { return uuid; }
    public String getName() { return name; }
    public PlayerRole getRole() { return role; }
    public void setRole(PlayerRole role) { this.role = role; }
    public boolean isDead() { return isDead; }
    public void setDead(boolean dead) { isDead = dead; }
    public int getKills() { return kills; }
    public void setKills(int kills) { this.kills = kills; }
    public int getDeaths() { return deaths; }
    public void setDeaths(int deaths) { this.deaths = deaths; }
    public long getSurvivalTime() { return survivalTime; }
    public void setSurvivalTime(long survivalTime) { this.survivalTime = survivalTime; }
    public long getJoinTime() { return joinTime; }
    public void setJoinTime(long joinTime) { this.joinTime = joinTime; }
    public boolean isInSoulMode() { return inSoulMode; }
    public void setInSoulMode(boolean inSoulMode) { this.inSoulMode = inSoulMode; }
    public int getLives() { return lives; }
    public void setLives(int lives) { this.lives = lives; }
    public int getMaxLives() { return maxLives; }
    public void setMaxLives(int maxLives) { this.maxLives = maxLives; }
    public long getSoulModeStart() { return soulModeStart; }
    public void setSoulModeStart(long soulModeStart) { this.soulModeStart = soulModeStart; }
}
