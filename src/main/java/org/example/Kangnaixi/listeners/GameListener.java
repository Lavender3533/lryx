package org.example.Kangnaixi.listeners;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.ItemMeta;
import java.util.List;
import org.bukkit.potion.PotionEffect;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.scheduler.BukkitTask;
import java.util.HashMap;
import java.util.Map;
import org.example.Kangnaixi.data.PlayerData;
import org.example.Kangnaixi.game.GameManager;
import org.example.Kangnaixi.game.GameResult;
import org.example.Kangnaixi.game.GameState;
import org.example.Kangnaixi.game.PlayerRole;
import org.example.Kangnaixi.rules.GameRules;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 游戏事件监听器
 * 处理游戏中的各种事件
 */
public class GameListener implements Listener {
    
    private final GameManager gameManager;
    private final GameRules gameRules;
    
    // 存储每个玩家的设置书检查任务
    private final Map<Player, BukkitTask> settingsBookTasks = new HashMap<>();
    private final Map<UUID, Boolean> playerInSafeZone; // 记录玩家是否在安全区
    
    public GameListener(GameManager gameManager, GameRules gameRules) {
        this.gameManager = gameManager;
        this.gameRules = gameRules;
        this.playerInSafeZone = new HashMap<>();
    }
    
    /**
     * 处理玩家加入事件
     */
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        
        // 设置玩家为生存模式
        player.setGameMode(org.bukkit.GameMode.SURVIVAL);
        player.setHealth(20.0);
        player.setFoodLevel(20);
        
        // 创建计分板
        if (gameManager.getGameState() == GameState.PLAYING) {
            player.sendMessage("§6游戏正在进行中！你将在下一局游戏中参与。");
            // 为观察者创建计分板
            gameManager.getPlugin().getGameScoreboard().onPlayerJoin(player);
        } else {
            player.sendMessage("§6欢迎来到猎人游戏！");
            player.sendMessage("§e右键点击设置书打开游戏设置界面！");
            
            // 给玩家设置书
            giveSettingsBook(player);
            
            // 启动定期检查任务，确保设置书始终在第一个格子
            startSettingsBookCheckTask(player);

            // 为等待中的玩家创建计分板和设置名字颜色
            gameManager.getPlugin().getGameScoreboard().onPlayerJoin(player);
            gameManager.getPlugin().getPlayerNameManager().onPlayerJoin(player);
        }
    }
    
    /**
     * 处理玩家离开事件
     */
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        playerInSafeZone.remove(player.getUniqueId());
        
        // 取消设置书检查任务
        BukkitTask task = settingsBookTasks.remove(player);
        if (task != null) {
            task.cancel();
        }
        
        // 清理计分板
        gameManager.getPlugin().getGameScoreboard().onPlayerQuit(player);
        
        if (gameManager.getGameState() == GameState.PLAYING) {
            // 如果游戏中有玩家离开，检查是否需要结束游戏
            gameManager.checkGameEnd();
        }
    }
    
    /**
     * 获取安全的重生点位置
     */
    private Location getSafeSpawnLocation() {
        World world = org.bukkit.Bukkit.getWorlds().get(0);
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
     * 处理玩家死亡事件
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        
        if (gameManager.getGameState() != GameState.PLAYING) {
            return;
        }
        
        PlayerData data = gameManager.getPlayerData(player.getUniqueId());
        if (data == null) {
            return;
        }
        
        // 处理击杀者
        Player killer = player.getKiller();
        if (killer != null && killer instanceof Player) {
            gameRules.applyKillReward(killer, player);
        }
        
        // 应用死亡惩罚
        gameRules.applyDeathPenalty(player);
        
        // 通知游戏管理器
        gameManager.onPlayerDeath(player);
        
        // 检查玩家角色，决定如何处理死亡
        PlayerData updatedData = gameManager.getPlayerData(player.getUniqueId());
        
        if (updatedData != null && updatedData.getRole() == org.example.Kangnaixi.game.PlayerRole.HUNTER) {
            // 猎人死亡：允许正常重生，但处理指南针掉落
            handleHunterItemDrop(event, player);
            
            player.sendMessage("§c你已死亡！正在重生...");
            event.deathMessage(null); // 不显示默认死亡消息
            return; // 让原版处理重生
        }
        
        // 逃生者死亡：取消死亡事件，手动处理
        event.setCancelled(true);
        
        // 处理物品掉落（对逃生者生效）
        if (!gameManager.getPlugin().getConfigManager().isKeepItemsOnDeath()) {
            // 不保留物品，手动创建掉落物
            Location deathLocation = player.getLocation();
            for (org.bukkit.inventory.ItemStack item : player.getInventory().getContents()) {
                if (item != null && item.getType() != org.bukkit.Material.AIR) {
                    deathLocation.getWorld().dropItemNaturally(deathLocation, item);
                }
            }
            // 清空背包和经验
            player.getInventory().clear();
            player.setLevel(0);
            player.setExp(0);
        }
        
        // 逃生者死亡状态处理
        if (updatedData != null && updatedData.getRole() == org.example.Kangnaixi.game.PlayerRole.SURVIVOR) {
            
            if (updatedData.isDead()) {
                // 完全死亡：设置为观察者模式
                player.setGameMode(org.bukkit.GameMode.SPECTATOR);
                player.setHealth(20.0);
                player.setFoodLevel(20);
                
                // 传送到死亡位置（避免卡在方块里）
                Location deathLoc = player.getLocation();
                deathLoc.setY(deathLoc.getY() + 2); // 稍微往上一点
                player.teleport(deathLoc);
                
                player.sendMessage("§c你已彻底死亡，进入观察者模式。");
            } else if (updatedData.isInSoulMode()) {
                // 进入灵魂模式：留在原地，不传送到重生点
                Location deathLocation = player.getLocation();
                
                // 先恢复基本状态
                player.setHealth(20.0);
                player.setFoodLevel(20);
                
                // 确保不会卡在方块里，稍微调整位置
                deathLocation.setY(deathLocation.getY() + 1.0);
                player.teleport(deathLocation);
                
                // 延迟让SoulManager处理灵魂模式设置，确保传送完成
                org.bukkit.Bukkit.getScheduler().runTaskLater(gameManager.getPlugin(), () -> {
                    if (player.isOnline() && gameManager.getPlugin().getSoulManager() != null) {
                        // SoulManager会设置观察者模式、隐身效果等
                        gameManager.getPlugin().getSoulManager().enterSoulMode(player);
                    }
                }, 10L); // 增加延迟到10tick确保传送完成
            }
            
            return; // 直接返回，不执行后续代码
        }
        
        // 其他情况的处理（理论上不应该到达这里）
        // 设置重生信息
        event.deathMessage(null); // 不显示默认死亡消息
    }
    
    /**
     * 处理猎人物品掉落
     */
    private void handleHunterItemDrop(PlayerDeathEvent event, Player player) {
        if (gameManager.getPlugin().getConfigManager().isKeepItemsOnDeath()) {
            // 保留物品：不掉落任何物品
            event.getDrops().clear();
            event.setDroppedExp(0);
        } else {
            // 不保留物品：掉落除指南针外的所有物品
            List<org.bukkit.inventory.ItemStack> drops = event.getDrops();
            drops.removeIf(item -> {
                if (item != null && item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
                    String displayName = item.getItemMeta().getDisplayName();
                    return displayName.equals("§c§l猎人指南针");
                }
                return false;
            });
        }
    }
    
    /**
     * 处理玩家重生事件
     */
    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        
        if (gameManager.getGameState() == GameState.PLAYING) {
            PlayerData data = gameManager.getPlayerData(player.getUniqueId());
            if (data != null && data.getRole() == org.example.Kangnaixi.game.PlayerRole.HUNTER) {
                // 猎人重生：重新给予指南针
                org.bukkit.Bukkit.getScheduler().runTaskLater(gameManager.getPlugin(), () -> {
                    if (player.isOnline() && gameManager.getPlugin().getCompassTracker() != null) {
                        // 确保猎人有指南针
                        org.bukkit.inventory.ItemStack compass = player.getInventory().getItem(8);
                        if (compass == null || compass.getType() != org.bukkit.Material.COMPASS || 
                            !compass.hasItemMeta() || !compass.getItemMeta().hasDisplayName() ||
                            !compass.getItemMeta().getDisplayName().equals("§c§l猎人指南针")) {
                            // 重新初始化指南针
                            gameManager.getPlugin().getCompassTracker().onPlayerJoin(player);
                        }
                    }
                }, 10L); // 延迟10tick确保重生完成
                
                player.sendMessage("§a你已重生！继续追捕逃生者！");
            }
        }
    }
    
    /**
     * 处理实体伤害事件
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        
        Player player = (Player) event.getEntity();
        
        if (gameManager.getGameState() != GameState.PLAYING) {
            return;
        }
        
        PlayerData data = gameManager.getPlayerData(player.getUniqueId());
        if (data == null || data.isDead()) {
            event.setCancelled(true);
            return;
        }
        
        // 检查伤害类型
        EntityDamageEvent.DamageCause cause = event.getCause();
        
        switch (cause) {
            case FALL:
                if (!gameRules.isAllowFallDamage()) {
                    event.setCancelled(true);
                }
                break;
                
            case ENTITY_ATTACK:
                // 由EntityDamageByEntityEvent处理
                break;
                
            case DROWNING:
            case LAVA:
            case FIRE:
            case FIRE_TICK:
                // 允许环境伤害
                break;
                
            default:
                if (!gameRules.isAllowMobDamage()) {
                    event.setCancelled(true);
                }
                break;
        }
        
        // 检查是否在安全区
        if (gameRules.isInSafeZone(player.getLocation())) {
            event.setCancelled(true);
        }
    }
    
    /**
     * 处理实体攻击事件
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player) || !(event.getDamager() instanceof Player)) {
            return;
        }
        
        Player victim = (Player) event.getEntity();
        Player damager = (Player) event.getDamager();
        
        if (gameManager.getGameState() != GameState.PLAYING) {
            event.setCancelled(true);
            return;
        }
        
        // 检查是否可以造成伤害
        if (!gameRules.canDamage(damager, victim)) {
            event.setCancelled(true);
            damager.sendMessage("§c你不能伤害这个玩家！");
            return;
        }
        
        // 检查是否在安全区
        if (gameRules.isInSafeZone(victim.getLocation()) || 
            gameRules.isInSafeZone(damager.getLocation())) {
            event.setCancelled(true);
            damager.sendMessage("§c在安全区内无法造成伤害！");
            return;
        }
    }
    
    /**
     * 处理方块破坏事件
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        
        if (gameManager.getGameState() != GameState.PLAYING) {
            return;
        }
        
        if (!gameRules.canBreakBlock(player)) {
            event.setCancelled(true);
            player.sendMessage("§c你的角色不能破坏方块！");
        }
    }
    
    /**
     * 处理玩家移动事件（用于安全区检测）
     */
    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        
        if (gameManager.getGameState() != GameState.PLAYING) {
            return;
        }
        
        PlayerData data = gameManager.getPlayerData(uuid);
        if (data == null || data.isDead()) {
            return;
        }
        
        // 检查安全区状态变化
        boolean currentlyInSafeZone = gameRules.isInSafeZone(player.getLocation());
        Boolean wasInSafeZone = playerInSafeZone.get(uuid);
        
        if (wasInSafeZone == null) {
            wasInSafeZone = false;
        }
        
        if (currentlyInSafeZone && !wasInSafeZone) {
            // 进入安全区
            gameRules.onEnterSafeZone(player);
            playerInSafeZone.put(uuid, true);
        } else if (!currentlyInSafeZone && wasInSafeZone) {
            // 离开安全区
            gameRules.onLeaveSafeZone(player);
            playerInSafeZone.put(uuid, false);
        }
    }
    
    /**
     * 处理玩家右键点击其他玩家事件（用于灵魂模式复活）
     */
    @EventHandler
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        if (gameManager.getGameState() != GameState.PLAYING) {
            return;
        }
        
        Player player = event.getPlayer();
        
        // 检查被点击的是否是玩家
        if (!(event.getRightClicked() instanceof Player)) {
            return;
        }
        
        Player clickedPlayer = (Player) event.getRightClicked();
        
        // 检查点击者是否在灵魂模式
        PlayerData playerData = gameManager.getPlayerData(player.getUniqueId());
        if (playerData == null || !playerData.isInSoulMode()) {
            return;
        }
        
        // 检查被点击的玩家是否是活着的队友
        PlayerData clickedData = gameManager.getPlayerData(clickedPlayer.getUniqueId());
        if (clickedData == null || clickedData.getRole() != PlayerRole.SURVIVOR || clickedData.isDead()) {
            player.sendMessage("§c这个玩家不是活着的队友！");
            return;
        }
        
        // 取消事件防止其他交互
        event.setCancelled(true);
        
        // 处理复活
        if (gameManager.getPlugin().getSoulManager() != null) {
            gameManager.getPlugin().getSoulManager().reviveNearTeammate(player, clickedPlayer);
        }
    }
    
    /**
     * 处理实体死亡事件（末影龙）
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityDeath(EntityDeathEvent event) {
        if (gameManager.getGameState() != GameState.PLAYING) {
            return;
        }
        
        // 检查是否是末影龙死亡
        if (event.getEntity() instanceof EnderDragon) {
            // 检查是否启用了末影龙胜利条件
            if (gameRules.isEnableDragonVictory()) {
                handleDragonDeath((EnderDragon) event.getEntity());
            }
        }
    }
    
    /**
     * 处理末影龙死亡
     */
    private void handleDragonDeath(EnderDragon dragon) {
        // 找到击杀末影龙的玩家
        Player killer = dragon.getKiller();
        
        if (killer != null) {
            PlayerData killerData = gameManager.getPlayerData(killer.getUniqueId());
            
            if (killerData != null && killerData.getRole() == PlayerRole.SURVIVOR) {
                // 逃生者击杀了末影龙，逃生者获胜
                String message = "§a§l逃生者 §f" + killer.getName() + " §a§l击败了末影龙！逃生者获得胜利！";
                gameManager.broadcastMessage(message);
                
                // 给击杀者特殊奖励统计
                killerData.onKill();
                
                // 结束游戏，逃生者胜利
                gameManager.endGame(GameResult.SURVIVORS_DRAGON);
                return;
            }
        }
        
        // 如果不是逃生者击杀，仍然广播消息
        String message = "§6末影龙已被击败！";
        if (killer != null) {
            PlayerData killerData = gameManager.getPlayerData(killer.getUniqueId());
            if (killerData != null && killerData.getRole() == PlayerRole.HUNTER) {
                message += "§c猎人 §f" + killer.getName() + " §6击败了末影龙！";
            }
        }
        gameManager.broadcastMessage(message);
    }
    
    /**
     * 处理玩家右键点击事件（设置书）
     */
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        
        if (item != null && item.getType() == Material.WRITTEN_BOOK && item.hasItemMeta()) {
            ItemMeta meta = item.getItemMeta();
            if (meta.getDisplayName().equals("§6§l猎人游戏 - 设置书")) {
                event.setCancelled(true);
                
                // 打开游戏设置GUI
                gameManager.getPlugin().getGameSettingsGUI().openGUI(player);
            }
        }
    }
    
    /**
     * 给玩家设置书
     */
    public void giveSettingsBook(Player player) {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) book.getItemMeta();
        
        meta.setDisplayName("§6§l猎人游戏 - 设置书");
        meta.setAuthor("§6猎人游戏系统");
        meta.setTitle("§6游戏设置");
        
        // 创建书本内容
        java.util.List<String> pages = java.util.Arrays.asList(
            "§0§l欢迎来到猎人游戏！\n\n" +
            "§1这是游戏设置书，右键点击可以打开设置界面。\n\n" +
            "§2在设置界面中，你可以：\n" +
            "§0• 调整游戏规则\n" +
            "§0• 选择角色偏好\n" +
            "§0• 开始游戏\n\n" +
            "§4注意：游戏开始后此书会自动消失！",
            
            "§0§l游戏模式说明\n\n" +
            "§c§l猎人：\n" +
            "§0• 追捕逃生者\n" +
            "§0• 拥有追踪指南针\n" +
            "§0• 可以无限复活\n\n" +
            "§a§l逃生者：\n" +
            "§0• 击败末影龙获胜\n" +
            "§0• 拥有多条生命\n" +
            "§0• 死亡后进入灵魂模式",
            
            "§0§l快速开始\n\n" +
            "§61. 右键点击此书\n" +
            "§62. 在第二页选择角色\n" +
            "§63. 返回第一页调整设置\n" +
            "§64. 点击开始游戏按钮\n\n" +
            "§e祝你游戏愉快！"
        );
        
        meta.setPages(pages);
        book.setItemMeta(meta);
        
        // 给玩家书本，锁定在第1个槽位（索引0）
        player.getInventory().setItem(0, book);
    }
    
    /**
     * 清除所有玩家的物品和buff（游戏开始时调用）
     */
    public void clearAllPlayersItemsAndBuffs() {
        // 取消所有设置书检查任务
        for (BukkitTask task : settingsBookTasks.values()) {
            if (task != null) {
                task.cancel();
            }
        }
        settingsBookTasks.clear();
        
        for (Player player : org.bukkit.Bukkit.getOnlinePlayers()) {
            clearPlayerItemsAndBuffs(player);
        }
    }
    
    /**
     * 清除单个玩家的物品和buff
     */
    private void clearPlayerItemsAndBuffs(Player player) {
        // 清除背包
        player.getInventory().clear();
        
        // 清除药水效果
        for (PotionEffect effect : player.getActivePotionEffects()) {
            player.removePotionEffect(effect.getType());
        }
        
        // 重置经验
        player.setLevel(0);
        player.setExp(0);
        
        // 重置健康和饥饿
        player.setHealth(20.0);
        player.setFoodLevel(20);
        player.setSaturation(20);
        
        // 重置飞行状态
        player.setAllowFlight(false);
        player.setFlying(false);
    }
    
    /**
     * 防止玩家丢弃设置书
     */
    @EventHandler
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        // 只在等待游戏状态时阻止丢弃设置书
        if (gameManager.getGameState() != GameState.WAITING) {
            return;
        }
        
        ItemStack item = event.getItemDrop().getItemStack();
        if (isSettingsBook(item)) {
            event.setCancelled(true);
            event.getPlayer().sendMessage("§c设置书无法丢弃！游戏开始后会自动清除。");
        }
    }
    
    /**
     * 防止玩家在背包中移动设置书（处理玩家自己的背包）
     */
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        // 只处理玩家自己的背包，不处理GUI界面
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (event.getInventory().getHolder() instanceof org.example.Kangnaixi.gui.GameSettingsGUI) return;
        
        Player player = (Player) event.getWhoClicked();
        
        // 只在等待游戏状态时保护设置书
        if (gameManager.getGameState() != GameState.WAITING) {
            return;
        }
        
        ItemStack clickedItem = event.getCurrentItem();
        ItemStack cursorItem = event.getCursor();
        
        // 检查是否试图移动设置书
        boolean clickedIsSettingsBook = isSettingsBook(clickedItem);
        boolean cursorIsSettingsBook = isSettingsBook(cursorItem);
        
        if (clickedIsSettingsBook || cursorIsSettingsBook) {
            // 如果点击的是第一个槽位的设置书，允许右键使用但不允许移动
            if (event.getSlot() == 0 && clickedIsSettingsBook && event.isRightClick()) {
                // 允许右键点击使用设置书，但不移动它
                return;
            }
            
            // 阻止所有其他对设置书的操作
            event.setCancelled(true);
            player.sendMessage("§c设置书被锁定在第一个格子，无法移动！");
            
            // 确保设置书始终在第一个格子
            ensureSettingsBookInSlot0(player);
        }
    }
    
    /**
     * 防止玩家拖拽设置书
     */
    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        // 只处理玩家自己的背包，不处理GUI界面
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (event.getInventory().getHolder() instanceof org.example.Kangnaixi.gui.GameSettingsGUI) return;
        
        Player player = (Player) event.getWhoClicked();
        
        // 只在等待游戏状态时保护设置书
        if (gameManager.getGameState() != GameState.WAITING) {
            return;
        }
        
        // 检查拖拽的物品是否是设置书
        if (isSettingsBook(event.getOldCursor())) {
            event.setCancelled(true);
            player.sendMessage("§c设置书无法移动！");
            
            // 确保设置书始终在第一个格子
            ensureSettingsBookInSlot0(player);
        }
    }
    
    /**
     * 检查物品是否是设置书
     */
    private boolean isSettingsBook(ItemStack item) {
        if (item == null || item.getType() != Material.WRITTEN_BOOK || !item.hasItemMeta()) {
            return false;
        }
        
        ItemMeta meta = item.getItemMeta();
        return meta.getDisplayName().equals("§6§l猎人游戏 - 设置书");
    }
    
    /**
     * 确保设置书在第一个格子，如果不在就放回去
     */
    private void ensureSettingsBookInSlot0(Player player) {
        ItemStack slot0Item = player.getInventory().getItem(0);
        
        // 如果第一个格子不是设置书，寻找设置书并放回第一个格子
        if (!isSettingsBook(slot0Item)) {
            // 在背包中寻找设置书
            for (int i = 0; i < player.getInventory().getSize(); i++) {
                ItemStack item = player.getInventory().getItem(i);
                if (isSettingsBook(item)) {
                    // 找到设置书，移动到第一个格子
                    player.getInventory().setItem(i, slot0Item); // 把第一个格子的物品放到设置书原来的位置
                    player.getInventory().setItem(0, item); // 把设置书放到第一个格子
                    player.updateInventory(); // 更新客户端显示
                    return;
                }
            }
            
            // 如果没有找到设置书，重新给一本
            if (gameManager.getGameState() == GameState.WAITING) {
                giveSettingsBook(player);
            }
        }
    }
    
    /**
     * 启动设置书检查任务，确保设置书始终在第一个格子
     */
    public void startSettingsBookCheckTask(Player player) {
        // 取消之前的任务（如果存在）
        BukkitTask existingTask = settingsBookTasks.get(player);
        if (existingTask != null) {
            existingTask.cancel();
        }
        
        // 创建新的检查任务
        BukkitTask task = org.bukkit.Bukkit.getScheduler().runTaskTimer(gameManager.getPlugin(), new Runnable() {
            @Override
            public void run() {
                // 如果游戏已经开始或玩家离线，停止任务
                if (gameManager.getGameState() != GameState.WAITING || !player.isOnline()) {
                    settingsBookTasks.remove(player);
                    return;
                }
                
                // 确保设置书在第一个格子
                ensureSettingsBookInSlot0(player);
            }
        }, 100L, 100L); // 5秒后开始，每5秒执行一次
        
        // 存储任务引用
        settingsBookTasks.put(player, task);
    }
}
