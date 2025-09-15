package org.example.Kangnaixi.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;
import org.example.Kangnaixi.config.ConfigManager;
import org.example.Kangnaixi.lryx;

/**
 * GUI事件监听器
 * 处理游戏设置界面的点击事件
 */
public class GUIListener implements Listener {
    
    private final lryx plugin;
    private final ConfigManager configManager;
    
    public GUIListener(lryx plugin) {
        this.plugin = plugin;
        this.configManager = plugin.getConfigManager();
    }
    
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (!(event.getInventory().getHolder() instanceof GameSettingsGUI)) return;
        
        // 完全取消所有点击事件，防止物品被拿取
        event.setCancelled(true);
        
        Player player = (Player) event.getWhoClicked();
        GameSettingsGUI gui = (GameSettingsGUI) event.getInventory().getHolder();
        ItemStack clickedItem = event.getCurrentItem();
        
        // 如果点击的是空槽位或没有物品元数据，直接返回
        if (clickedItem == null || !clickedItem.hasItemMeta()) {
            return;
        }
        
        String displayName = clickedItem.getItemMeta().getDisplayName();
        ClickType clickType = event.getClick();
        
        // 如果显示名称为空、只是空格或是装饰性物品，直接返回
        if (displayName == null || displayName.trim().isEmpty() || displayName.equals(" ")) {
            return;
        }
        
        // 处理导航按钮（不需要管理员权限）
        if (handleNavigationClick(player, gui, displayName)) {
            return;
        }
        
        // 处理游戏规则手册（不需要管理员权限，任何人都可以获取）
        if (displayName.equals("§6§l游戏规则手册")) {
            // 规则书可以被拿取，允许玩家获取
            event.setCancelled(false);
            player.sendMessage("§a§l游戏规则手册已获取！");
            player.sendMessage("§e右键点击书本即可阅读游戏规则。");
            return;
        }
        
        // 处理角色选择（不需要管理员权限）
        if (gui.getCurrentPage() == GameSettingsGUI.ROLE_PAGE) {
            handleRolePageClick(player, gui, displayName);
            return;
        }
        
        // 检查权限（只有设置页面需要管理员权限）
        if (gui.getCurrentPage() == GameSettingsGUI.SETTINGS_PAGE && !player.hasPermission("huntergame.admin")) {
            player.sendMessage("§c你没有权限修改游戏设置！");
            return;
        }
        
        boolean changed = false;
        
        switch (displayName) {
            case "§e游戏时间限制":
                changed = handleGameTimeClick(clickType, player);
                break;
            case "§e最少玩家数":
                changed = handleMinPlayersClick(clickType, player);
                break;
            case "§c猎人比例":
                changed = handleHunterPercentageClick(clickType, player);
                break;
            case "§a逃生者生命数":
                changed = handleSurvivorLivesClick(clickType, player);
                break;
            case "§d灵魂模式持续时间":
                changed = handleSoulModeDurationClick(clickType, player);
                break;
            case "§ePvP设置":
                changed = handlePvPClick(player);
                break;
            case "§e摔落伤害":
                changed = handleFallDamageClick(player);
                break;
            case "§e怪物伤害":
                changed = handleMobDamageClick(player);
                break;
            case "§c猎人破坏方块":
                changed = handleHunterBreakBlocksClick(player);
                break;
            case "§a逃生者破坏方块":
                changed = handleSurvivorBreakBlocksClick(player);
                break;
            case "§c猎人速度等级":
                changed = handleHunterSpeedClick(clickType, player);
                break;
            case "§a逃生者速度等级":
                changed = handleSurvivorSpeedClick(clickType, player);
                break;
            case "§d死亡保留物品":
                changed = handleKeepItemsClick(player);
                break;
            case "§6末影龙胜利条件":
                changed = handleDragonVictoryClick(player);
                break;
            case "§b安全区":
                changed = handleSafeZoneClick(player);
                break;
            case "§d优先玩家偏好":
                changed = handlePlayerPreferenceClick(player);
                break;
            case "§a§l保存设置":
                handleSaveClick(player);
                return;
            case "§a§l开始游戏":
                handleStartGameClick(player, gui);
                return;       
                }
        
        if (changed) {
            gui.updateInventory();
        }
    }
    
    private boolean handleGameTimeClick(ClickType clickType, Player player) {
        int currentTime = configManager.getMaxGameTime();
        int newTime = currentTime;
        
        switch (clickType) {
            case LEFT:
                newTime = currentTime + 300; // +5分钟
                break;
            case RIGHT:
                newTime = Math.max(0, currentTime - 300); // -5分钟，最小0
                break;
            case MIDDLE:
                newTime = 0; // 无限制
                break;
            default:
                return false;
        }
        
        configManager.setMaxGameTime(newTime);
        String timeStr = newTime == 0 ? "无限制" : (newTime / 60) + "分钟";
        player.sendMessage("§a游戏时间设置为: " + timeStr);
        return true;
    }
    
    private boolean handleMinPlayersClick(ClickType clickType, Player player) {
        int current = configManager.getMinPlayers();
        int newValue = current;
        
        if (clickType == ClickType.LEFT) {
            newValue = Math.min(20, current + 1);
        } else if (clickType == ClickType.RIGHT) {
            newValue = Math.max(2, current - 1);
        } else {
            return false;
        }
        
        configManager.setMinPlayers(newValue);
        player.sendMessage("§a最少玩家数设置为: " + newValue);
        return true;
    }
    
    private boolean handleHunterPercentageClick(ClickType clickType, Player player) {
        double current = configManager.getHunterPercentage();
        double newValue = current;
        
        if (clickType == ClickType.LEFT) {
            newValue = Math.min(0.5, current + 0.05); // 最多50%
        } else if (clickType == ClickType.RIGHT) {
            newValue = Math.max(0.1, current - 0.05); // 最少10%
        } else {
            return false;
        }
        
        configManager.setHunterPercentage(newValue);
        player.sendMessage("§a猎人比例设置为: " + (int)(newValue * 100) + "%");
        return true;
    }
    
    private boolean handleSurvivorLivesClick(ClickType clickType, Player player) {
        int current = configManager.getSurvivorLives();
        int newValue = current;
        
        if (clickType == ClickType.LEFT) {
            newValue = Math.min(10, current + 1);
        } else if (clickType == ClickType.RIGHT) {
            newValue = Math.max(1, current - 1);
        } else {
            return false;
        }
        
        plugin.getConfig().set("game.survivor-lives", newValue);
        plugin.saveConfig();
        player.sendMessage("§a逃生者生命数设置为: " + newValue);
        return true;
    }
    
    private boolean handleSoulModeDurationClick(ClickType clickType, Player player) {
        int current = configManager.getSoulModeDuration();
        int newValue = current;
        
        if (clickType == ClickType.LEFT) {
            newValue = Math.min(120, current + 5); // 最多2分钟
        } else if (clickType == ClickType.RIGHT) {
            newValue = Math.max(10, current - 5); // 最少10秒
        } else {
            return false;
        }
        
        plugin.getConfig().set("game.soul-mode-duration", newValue);
        plugin.saveConfig();
        player.sendMessage("§a灵魂模式持续时间设置为: " + newValue + "秒");
        return true;
    }
    
    private boolean handlePvPClick(Player player) {
        boolean current = configManager.isAllowPvP();
        plugin.getConfig().set("rules.allow-pvp", !current);
        plugin.saveConfig();
        player.sendMessage("§aPvP设置: " + (!current ? "启用" : "禁用"));
        return true;
    }
    
    private boolean handleFallDamageClick(Player player) {
        boolean current = configManager.isAllowFallDamage();
        plugin.getConfig().set("rules.allow-fall-damage", !current);
        plugin.saveConfig();
        player.sendMessage("§a摔落伤害: " + (!current ? "启用" : "禁用"));
        return true;
    }
    
    private boolean handleMobDamageClick(Player player) {
        boolean current = configManager.isAllowMobDamage();
        plugin.getConfig().set("rules.allow-mob-damage", !current);
        plugin.saveConfig();
        player.sendMessage("§a怪物伤害: " + (!current ? "启用" : "禁用"));
        return true;
    }
    
    private boolean handleHunterBreakBlocksClick(Player player) {
        boolean current = configManager.isHunterCanBreakBlocks();
        plugin.getConfig().set("rules.hunter-can-break-blocks", !current);
        plugin.saveConfig();
        player.sendMessage("§a猎人破坏方块: " + (!current ? "启用" : "禁用"));
        return true;
    }
    
    private boolean handleSurvivorBreakBlocksClick(Player player) {
        boolean current = configManager.isSurvivorCanBreakBlocks();
        plugin.getConfig().set("rules.survivor-can-break-blocks", !current);
        plugin.saveConfig();
        player.sendMessage("§a逃生者破坏方块: " + (!current ? "启用" : "禁用"));
        return true;
    }
    
    private boolean handleHunterSpeedClick(ClickType clickType, Player player) {
        int current = configManager.getHunterSpeedLevel();
        int newValue = current;
        
        if (clickType == ClickType.LEFT) {
            newValue = Math.min(3, current + 1);
        } else if (clickType == ClickType.RIGHT) {
            newValue = Math.max(0, current - 1);
        } else {
            return false;
        }
        
        plugin.getConfig().set("rules.hunter-speed-level", newValue);
        plugin.saveConfig();
        player.sendMessage("§a猎人速度等级设置为: " + newValue);
        return true;
    }
    
    private boolean handleSurvivorSpeedClick(ClickType clickType, Player player) {
        int current = configManager.getSurvivorSpeedLevel();
        int newValue = current;
        
        if (clickType == ClickType.LEFT) {
            newValue = Math.min(3, current + 1);
        } else if (clickType == ClickType.RIGHT) {
            newValue = Math.max(0, current - 1);
        } else {
            return false;
        }
        
        plugin.getConfig().set("rules.survivor-speed-level", newValue);
        plugin.saveConfig();
        player.sendMessage("§a逃生者速度等级设置为: " + newValue);
        return true;
    }
    
    private boolean handleKeepItemsClick(Player player) {
        boolean current = configManager.isKeepItemsOnDeath();
        plugin.getConfig().set("rules.keep-items-on-death", !current);
        plugin.saveConfig();
        player.sendMessage("§a死亡保留物品: " + (!current ? "启用" : "禁用"));
        return true;
    }
    
    private boolean handleDragonVictoryClick(Player player) {
        boolean current = configManager.isEnableDragonVictory();
        plugin.getConfig().set("rules.enable-dragon-victory", !current);
        plugin.saveConfig();
        player.sendMessage("§a末影龙胜利条件: " + (!current ? "启用" : "禁用"));
        return true;
    }
    
    private boolean handleSafeZoneClick(Player player) {
        // 安全区功能待实现
        player.sendMessage("§c安全区功能暂未实现！");
        return false;
    }
    
    private boolean handlePlayerPreferenceClick(Player player) {
        boolean current = configManager.isPrioritizePlayerPreference();
        plugin.getConfig().set("rules.prioritize-player-preference", !current);
        plugin.saveConfig();
        player.sendMessage("§a优先玩家偏好: " + (!current ? "§a启用" : "§c禁用"));
        if (!current) {
            player.sendMessage("§e现在将优先满足玩家的角色选择偏好！");
        } else {
            player.sendMessage("§e现在将严格按照猎人比例分配角色。");
        }
        return true;
    }
    
    private void handleSaveClick(Player player) {
        // 保存配置并重载
        plugin.reloadPluginConfig();
        player.sendMessage("§a§l设置已保存并重载！");
        player.sendMessage("§e新设置将在下次游戏开始时生效。");
        player.closeInventory();
    }
    
    /**
     * 处理导航按钮点击
     */
    private boolean handleNavigationClick(Player player, GameSettingsGUI gui, String displayName) {
        if (displayName.contains("下一页")) {
            gui.nextPage(player);
            return true;
        } else if (displayName.contains("上一页")) {
            gui.prevPage(player);
            return true;
        } else if (displayName.contains("关闭界面")) {
            player.closeInventory();
            return true;
        }
        return false;
    }
    
    /**
     * 处理角色选择页面点击
     */
    private void handleRolePageClick(Player player, GameSettingsGUI gui, String displayName) {
        // 检查游戏状态
        if (plugin.getGameManager().getGameState() == org.example.Kangnaixi.game.GameState.PLAYING) {
            player.sendMessage("§c游戏正在进行中，无法更改角色偏好！");
            return;
        }
        
        boolean changed = false;
        
        if (displayName.contains("猎人")) {
            plugin.getHunterGameCommand().setPlayerPreferredRole(player, org.example.Kangnaixi.game.PlayerRole.HUNTER);
            player.sendMessage("§c你选择了猎人角色！下次游戏开始时将优先分配为猎人。");
            changed = true;
        } else if (displayName.contains("逃生者")) {
            plugin.getHunterGameCommand().setPlayerPreferredRole(player, org.example.Kangnaixi.game.PlayerRole.SURVIVOR);
            player.sendMessage("§a你选择了逃生者角色！下次游戏开始时将优先分配为逃生者。");
            changed = true;
        } else if (displayName.contains("自动分配")) {
            plugin.getHunterGameCommand().removePlayerPreferredRole(player);
            player.sendMessage("§e你选择了自动分配角色！下次游戏开始时将随机分配角色。");
            changed = true;
        }
        
        if (changed) {
            // 重新创建角色选择页面以更新显示
            gui.createRolePageForPlayer(player);
        }
    }
    
    /**
     * 处理开始游戏按钮点击
     */
    private void handleStartGameClick(Player player, GameSettingsGUI gui) {
        // 检查权限
        if (!player.hasPermission("huntergame.admin")) {
            player.sendMessage("§c你没有权限开始游戏！");
            return;
        }
        
        // 检查游戏状态
        if (plugin.getGameManager().getGameState() != org.example.Kangnaixi.game.GameState.WAITING) {
            player.sendMessage("§c游戏已经在进行中！");
            return;
        }
        
        // 检查玩家数量
        int playerCount = org.bukkit.Bukkit.getOnlinePlayers().size();
        int minPlayers = plugin.getConfigManager().getMinPlayers();
        
        if (playerCount < minPlayers) {
            player.sendMessage("§c玩家数量不足！需要至少 " + minPlayers + " 名玩家，当前只有 " + playerCount + " 名玩家。");
            return;
        }
        
        // 保存设置并重载配置
        plugin.reloadPluginConfig();
        
        // 开始游戏
        boolean success = plugin.getGameManager().startGame();
        
        if (success) {
            player.sendMessage("§a§l游戏开始！");
            player.closeInventory();
            
            // 广播游戏开始消息
            plugin.getGameManager().broadcastMessage("§a§l===== 猎人游戏开始 =====");
            plugin.getGameManager().broadcastMessage("§e所有物品和效果已清除！");
            plugin.getGameManager().broadcastMessage("§6祝各位游戏愉快！");
            
        } else {
            player.sendMessage("§c开始游戏失败！请检查游戏状态和玩家数量。");
        }
    }
    
    /**
     * 处理物品拖拽事件，防止拖拽GUI中的物品
     */
    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        if (!(event.getInventory().getHolder() instanceof GameSettingsGUI)) return;
        
        // 取消所有拖拽操作
        event.setCancelled(true);
    }
}