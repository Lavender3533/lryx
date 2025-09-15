package org.example.Kangnaixi.rules;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.example.Kangnaixi.data.PlayerData;
import org.example.Kangnaixi.game.GameManager;
import org.example.Kangnaixi.game.PlayerRole;

/**
 * 游戏规则类
 * 定义和执行游戏的各种规则
 */
public class GameRules {
    
    private final GameManager gameManager;
    
    // 规则配置
    private boolean allowPvP = true;                    // 是否允许PvP
    private boolean hunterCanBreakBlocks = true;        // 猎人是否可以破坏方块
    private boolean survivorCanBreakBlocks = true;      // 逃生者是否可以破坏方块
    private boolean allowFallDamage = true;             // 是否允许摔落伤害
    private boolean allowMobDamage = false;             // 是否允许怪物伤害
    private int hunterSpeedLevel = 1;                   // 猎人速度等级
    private int survivorSpeedLevel = 0;                 // 逃生者速度等级
    private boolean enableDragonVictory = true;         // 启用末影龙胜利条件
    private double safeZoneRadius = 50.0;               // 安全区半径
    private Location safeZoneCenter;                    // 安全区中心
    
    public GameRules(GameManager gameManager) {
        this.gameManager = gameManager;
    }
    
    /**
     * 应用角色效果
     */
    public void applyRoleEffects(Player player) {
        PlayerData data = gameManager.getPlayerData(player.getUniqueId());
        if (data == null) return;
        
        // 清除现有效果
        player.getActivePotionEffects().forEach(effect -> 
            player.removePotionEffect(effect.getType()));
        
        if (data.getRole() == PlayerRole.HUNTER) {
            // 猎人效果：速度提升
            if (hunterSpeedLevel > 0) {
                player.addPotionEffect(new PotionEffect(
                    PotionEffectType.SPEED, 
                    Integer.MAX_VALUE, 
                    hunterSpeedLevel - 1, 
                    false, 
                    false
                ));
            }
            
            // 猎人可以看到逃生者的发光效果
            player.addPotionEffect(new PotionEffect(
                PotionEffectType.NIGHT_VISION, 
                Integer.MAX_VALUE, 
                0, 
                false, 
                false
            ));
            
        } else if (data.getRole() == PlayerRole.SURVIVOR) {
            // 逃生者效果：可能的速度提升
            if (survivorSpeedLevel > 0) {
                player.addPotionEffect(new PotionEffect(
                    PotionEffectType.SPEED, 
                    Integer.MAX_VALUE, 
                    survivorSpeedLevel - 1, 
                    false, 
                    false
                ));
            }
        }
    }
    
    /**
     * 检查是否可以造成伤害
     */
    public boolean canDamage(Player damager, Player victim) {
        if (!allowPvP) return false;
        
        PlayerData damagerData = gameManager.getPlayerData(damager.getUniqueId());
        PlayerData victimData = gameManager.getPlayerData(victim.getUniqueId());
        
        if (damagerData == null || victimData == null) return false;
        
        // 猎人可以攻击逃生者
        if (damagerData.getRole() == PlayerRole.HUNTER &&
            victimData.getRole() == PlayerRole.SURVIVOR) {
            return true;
        }
        
        // 逃生者可以攻击猎人
        if (damagerData.getRole() == PlayerRole.SURVIVOR &&
            victimData.getRole() == PlayerRole.HUNTER) {
            return true;
        }
        
        // 同阵营之间不能互相伤害
        // 逃生者之间不能互相伤害
        // 猎人之间不能互相伤害
        return false;
    }
    
    /**
     * 检查是否可以破坏方块
     */
    public boolean canBreakBlock(Player player) {
        PlayerData data = gameManager.getPlayerData(player.getUniqueId());
        if (data == null) return false;
        
        if (data.getRole() == PlayerRole.HUNTER) {
            return hunterCanBreakBlocks;
        } else {
            return survivorCanBreakBlocks;
        }
    }
    
    /**
     * 检查是否在安全区内
     */
    public boolean isInSafeZone(Location location) {
        if (safeZoneCenter == null) return false;
        
        return location.distance(safeZoneCenter) <= safeZoneRadius;
    }
    
    /**
     * 处理玩家进入安全区
     */
    public void onEnterSafeZone(Player player) {
        PlayerData data = gameManager.getPlayerData(player.getUniqueId());
        if (data == null) return;
        
        if (data.getRole() == PlayerRole.SURVIVOR) {
            player.sendMessage("§a你进入了安全区！在这里猎人无法伤害你。");
        } else if (data.getRole() == PlayerRole.HUNTER) {
            player.sendMessage("§c你进入了安全区！在这里你无法伤害逃生者。");
        }
    }
    
    /**
     * 处理玩家离开安全区
     */
    public void onLeaveSafeZone(Player player) {
        PlayerData data = gameManager.getPlayerData(player.getUniqueId());
        if (data == null) return;
        
        if (data.getRole() == PlayerRole.SURVIVOR) {
            player.sendMessage("§c你离开了安全区！小心猎人！");
        } else if (data.getRole() == PlayerRole.HUNTER) {
            player.sendMessage("§a你离开了安全区！现在可以狩猎逃生者了！");
        }
    }
    
    /**
     * 检查游戏胜利条件
     */
    public boolean checkVictoryConditions() {
        // 这个方法在GameManager中已经实现
        gameManager.checkGameEnd();
        return true;
    }
    
    /**
     * 应用死亡惩罚
     */
    public void applyDeathPenalty(Player player) {
        PlayerData data = gameManager.getPlayerData(player.getUniqueId());
        if (data == null) return;
        
        data.onDeath();
        
        // 清除所有效果
        player.getActivePotionEffects().forEach(effect -> 
            player.removePotionEffect(effect.getType()));
        
        // 检查死亡状态（灵魂模式处理在GameListener中进行）
        if (data.isInSoulMode()) {
            // 逃生者进入灵魂模式
            player.sendMessage("§d你失去了一条生命！剩余生命：§c" + data.getLives());
            player.sendMessage("§e正在进入灵魂模式...");
            // 注意：灵魂模式的具体设置在GameListener.onPlayerDeath中处理
        } else if (data.isDead()) {
            // 真正死亡
            player.setHealth(20.0);
            player.setFoodLevel(20);
            
            if (data.getRole() == PlayerRole.SURVIVOR) {
                player.sendMessage("§c§l你已彻底死亡！所有生命耗尽。");
            } else {
                player.sendMessage("§c§l你已死亡！");
            }
        }
    }
    
    /**
     * 应用击杀奖励
     */
    public void applyKillReward(Player killer, Player victim) {
        PlayerData killerData = gameManager.getPlayerData(killer.getUniqueId());
        if (killerData == null) return;
        
        killerData.onKill();
        killer.sendMessage("§a击杀 " + victim.getName() + "！击杀数：" + killerData.getKills());
        
        // 给予击杀奖励效果
        killer.addPotionEffect(new PotionEffect(
            PotionEffectType.REGENERATION, 
            100, 
            1, 
            false, 
            false
        ));
    }
    
    // Getter和Setter方法
    public boolean isAllowPvP() { return allowPvP; }
    public void setAllowPvP(boolean allowPvP) { this.allowPvP = allowPvP; }
    
    public boolean isHunterCanBreakBlocks() { return hunterCanBreakBlocks; }
    public void setHunterCanBreakBlocks(boolean hunterCanBreakBlocks) { 
        this.hunterCanBreakBlocks = hunterCanBreakBlocks; 
    }
    
    public boolean isSurvivorCanBreakBlocks() { return survivorCanBreakBlocks; }
    public void setSurvivorCanBreakBlocks(boolean survivorCanBreakBlocks) { 
        this.survivorCanBreakBlocks = survivorCanBreakBlocks; 
    }
    
    public boolean isAllowFallDamage() { return allowFallDamage; }
    public void setAllowFallDamage(boolean allowFallDamage) { this.allowFallDamage = allowFallDamage; }
    
    public boolean isAllowMobDamage() { return allowMobDamage; }
    public void setAllowMobDamage(boolean allowMobDamage) { this.allowMobDamage = allowMobDamage; }
    
    public int getHunterSpeedLevel() { return hunterSpeedLevel; }
    public void setHunterSpeedLevel(int hunterSpeedLevel) { this.hunterSpeedLevel = hunterSpeedLevel; }
    
    public int getSurvivorSpeedLevel() { return survivorSpeedLevel; }
    public void setSurvivorSpeedLevel(int survivorSpeedLevel) { this.survivorSpeedLevel = survivorSpeedLevel; }
    
    public boolean isEnableDragonVictory() { return enableDragonVictory; }
    public void setEnableDragonVictory(boolean enableDragonVictory) { this.enableDragonVictory = enableDragonVictory; }
    
    public double getSafeZoneRadius() { return safeZoneRadius; }
    public void setSafeZoneRadius(double safeZoneRadius) { this.safeZoneRadius = safeZoneRadius; }
    
    public Location getSafeZoneCenter() { return safeZoneCenter; }
    public void setSafeZoneCenter(Location safeZoneCenter) { this.safeZoneCenter = safeZoneCenter; }
}
