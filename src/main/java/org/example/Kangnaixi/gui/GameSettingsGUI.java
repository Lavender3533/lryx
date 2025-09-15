package org.example.Kangnaixi.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.BookMeta;
import org.example.Kangnaixi.config.ConfigManager;
import org.example.Kangnaixi.lryx;

import java.util.Arrays;
import java.util.List;

/**
 * 游戏设置GUI管理器
 * 提供可视化的游戏规则配置界面
 */
public class GameSettingsGUI implements InventoryHolder {
    
    private final lryx plugin;
    private final ConfigManager configManager;
    private Inventory inventory;
    private int currentPage = 0; // 0=设置页面, 1=角色选择页面
    
    public static final int SETTINGS_PAGE = 0;
    public static final int ROLE_PAGE = 1;
    
    public GameSettingsGUI(lryx plugin) {
        this.plugin = plugin;
        this.configManager = plugin.getConfigManager();
        createInventory();
    }
    
    /**
     * 创建设置界面
     */
    private void createInventory() {
        updateInventoryTitle();
        updateInventory();
    }
    
    /**
     * 更新界面标题
     */
    private void updateInventoryTitle() {
        String title = currentPage == SETTINGS_PAGE ? "§6§l猎人游戏 - 游戏设置" : "§6§l猎人游戏 - 角色选择";
        inventory = Bukkit.createInventory(this, 54, title);
    }
    
    /**
     * 更新界面内容
     */
    public void updateInventory() {
        inventory.clear();
        
        if (currentPage == SETTINGS_PAGE) {
            createSettingsPage();
        } else if (currentPage == ROLE_PAGE) {
            createRolePage();
        }
        
        // 添加导航按钮
        addNavigationButtons();
        
        // 装饰性物品
        fillEmptySlots();
    }
    
    /**
     * 创建设置页面
     */
    private void createSettingsPage() {
        // 第一行 - 基本游戏设置
        inventory.setItem(10, createGameTimeItem());
        inventory.setItem(11, createMinPlayersItem());
        inventory.setItem(12, createHunterPercentageItem());
        inventory.setItem(13, createSurvivorLivesItem());
        inventory.setItem(14, createSoulModeDurationItem());
        
        // 第二行 - PvP和伤害设置
        inventory.setItem(19, createPvPItem());
        inventory.setItem(20, createFallDamageItem());
        inventory.setItem(21, createMobDamageItem());
        inventory.setItem(22, createKeepItemsItem());
        inventory.setItem(23, createDragonVictoryItem());
        
        // 第三行 - 方块和速度设置
        inventory.setItem(28, createHunterBreakBlocksItem());
        inventory.setItem(29, createSurvivorBreakBlocksItem());
        inventory.setItem(30, createHunterSpeedItem());
        inventory.setItem(31, createSurvivorSpeedItem());
        inventory.setItem(32, createSafeZoneItem());
        inventory.setItem(33, createPlayerPreferenceItem());
        
        // 第四行 - 操作按钮
        inventory.setItem(39, createStartGameItem());
        inventory.setItem(40, createSaveItem());
        inventory.setItem(41, createRuleBookItem());
    }
    
    /**
     * 创建角色选择页面
     */
    private void createRolePage() {
        // 角色选择说明
        inventory.setItem(4, createRoleInfoItem());
        
        // 角色选择按钮（使用默认实现，可能不显示正确的选择状态）
        inventory.setItem(20, createHunterRoleItem());
        inventory.setItem(22, createSurvivorRoleItem());
        inventory.setItem(24, createAutoRoleItem());
        
        // 当前角色状态
        inventory.setItem(31, createCurrentRoleStatusItem());
    }
    
    /**
     * 添加导航按钮
     */
    private void addNavigationButtons() {
        // 页面切换按钮
        if (currentPage == SETTINGS_PAGE) {
            inventory.setItem(53, createNextPageItem());
        } else {
            inventory.setItem(45, createPrevPageItem());
        }
        
        // 关闭按钮
        inventory.setItem(49, createCloseItem());
    }
    
    private ItemStack createGameTimeItem() {
        ItemStack item = new ItemStack(Material.CLOCK);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§e游戏时间限制");
        int time = configManager.getMaxGameTime();
        String timeStr = time == 0 ? "§a无限制" : "§c" + (time / 60) + " 分钟";
        meta.setLore(Arrays.asList(
            "§7当前设置: " + timeStr,
            "§7",
            "§e左键: 增加5分钟",
            "§e右键: 减少5分钟",
            "§e中键: 设为无限制"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createMinPlayersItem() {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§e最少玩家数");
        meta.setLore(Arrays.asList(
            "§7当前设置: §c" + configManager.getMinPlayers() + " 人",
            "§7",
            "§e左键: +1",
            "§e右键: -1"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createHunterPercentageItem() {
        ItemStack item = new ItemStack(Material.IRON_SWORD);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§c猎人比例");
        int percentage = (int)(configManager.getHunterPercentage() * 100);
        meta.setLore(Arrays.asList(
            "§7当前设置: §c" + percentage + "%",
            "§7",
            "§e左键: +5%",
            "§e右键: -5%"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createSurvivorLivesItem() {
        ItemStack item = new ItemStack(Material.GOLDEN_APPLE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§a逃生者生命数");
        meta.setLore(Arrays.asList(
            "§7当前设置: §c" + configManager.getSurvivorLives() + " 条命",
            "§7",
            "§e左键: +1",
            "§e右键: -1"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createSoulModeDurationItem() {
        ItemStack item = new ItemStack(Material.SOUL_LANTERN);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§d灵魂模式持续时间");
        meta.setLore(Arrays.asList(
            "§7当前设置: §c" + configManager.getSoulModeDuration() + " 秒",
            "§7",
            "§e左键: +5秒",
            "§e右键: -5秒"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createPvPItem() {
        ItemStack item = new ItemStack(configManager.isAllowPvP() ? Material.DIAMOND_SWORD : Material.WOODEN_SWORD);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§ePvP设置");
        meta.setLore(Arrays.asList(
            "§7当前状态: " + (configManager.isAllowPvP() ? "§a启用" : "§c禁用"),
            "§7",
            "§e点击切换"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createFallDamageItem() {
        ItemStack item = new ItemStack(configManager.isAllowFallDamage() ? Material.FEATHER : Material.LEAD);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§e摔落伤害");
        meta.setLore(Arrays.asList(
            "§7当前状态: " + (configManager.isAllowFallDamage() ? "§a启用" : "§c禁用"),
            "§7",
            "§e点击切换"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createMobDamageItem() {
        ItemStack item = new ItemStack(configManager.isAllowMobDamage() ? Material.ZOMBIE_HEAD : Material.BARRIER);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§e怪物伤害");
        meta.setLore(Arrays.asList(
            "§7当前状态: " + (configManager.isAllowMobDamage() ? "§a启用" : "§c禁用"),
            "§7",
            "§e点击切换"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createHunterBreakBlocksItem() {
        ItemStack item = new ItemStack(configManager.isHunterCanBreakBlocks() ? Material.DIAMOND_PICKAXE : Material.WOODEN_PICKAXE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§c猎人破坏方块");
        meta.setLore(Arrays.asList(
            "§7当前状态: " + (configManager.isHunterCanBreakBlocks() ? "§a允许" : "§c禁止"),
            "§7",
            "§e点击切换"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createSurvivorBreakBlocksItem() {
        ItemStack item = new ItemStack(configManager.isSurvivorCanBreakBlocks() ? Material.IRON_PICKAXE : Material.STONE_PICKAXE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§a逃生者破坏方块");
        meta.setLore(Arrays.asList(
            "§7当前状态: " + (configManager.isSurvivorCanBreakBlocks() ? "§a允许" : "§c禁止"),
            "§7",
            "§e点击切换"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createHunterSpeedItem() {
        ItemStack item = new ItemStack(Material.SUGAR);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§c猎人速度等级");
        meta.setLore(Arrays.asList(
            "§7当前设置: §c等级 " + configManager.getHunterSpeedLevel(),
            "§7",
            "§e左键: +1",
            "§e右键: -1"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createSurvivorSpeedItem() {
        ItemStack item = new ItemStack(Material.RABBIT_FOOT);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§a逃生者速度等级");
        meta.setLore(Arrays.asList(
            "§7当前设置: §c等级 " + configManager.getSurvivorSpeedLevel(),
            "§7",
            "§e左键: +1",
            "§e右键: -1"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createKeepItemsItem() {
        ItemStack item = new ItemStack(configManager.isKeepItemsOnDeath() ? Material.ENDER_CHEST : Material.CHEST);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§d死亡保留物品");
        meta.setLore(Arrays.asList(
            "§7当前状态: " + (configManager.isKeepItemsOnDeath() ? "§a保留物品" : "§c掉落物品"),
            "§7",
            "§7开启后玩家死亡时不会掉落物品",
            "§7关闭后玩家死亡时掉落所有物品",
            "§7",
            "§e点击切换"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createDragonVictoryItem() {
        ItemStack item = new ItemStack(configManager.isEnableDragonVictory() ? Material.DRAGON_HEAD : Material.DRAGON_EGG);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§6末影龙胜利条件");
        meta.setLore(Arrays.asList(
            "§7当前状态: " + (configManager.isEnableDragonVictory() ? "§a启用" : "§c禁用"),
            "§7击败末影龙可让逃生者获胜",
            "§7",
            "§e点击切换"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createSafeZoneItem() {
        ItemStack item = new ItemStack(configManager.isSafeZoneEnabled() ? Material.BEACON : Material.GLASS);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§b安全区");
        meta.setLore(Arrays.asList(
            "§7当前状态: " + (configManager.isSafeZoneEnabled() ? "§a启用" : "§c禁用"),
            "§7在安全区内无法造成伤害",
            "§7",
            "§e点击切换"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createStartGameItem() {
        ItemStack item = new ItemStack(Material.DIAMOND);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§a§l开始游戏");
        
        // 检查游戏状态
        if (plugin.getGameManager().getGameState() == org.example.Kangnaixi.game.GameState.PLAYING) {
            meta.setDisplayName("§c§l游戏进行中");
            meta.setLore(Arrays.asList(
                "§7游戏正在进行中",
                "§7请等待当前游戏结束"
            ));
            item.setType(Material.REDSTONE_BLOCK);
        } else {
            int playerCount = org.bukkit.Bukkit.getOnlinePlayers().size();
            int minPlayers = configManager.getMinPlayers();
            
            if (playerCount >= minPlayers) {
                meta.setLore(Arrays.asList(
                    "§7点击开始猎人游戏",
                    "§7",
                    "§a当前玩家: " + playerCount + "/" + minPlayers,
                    "§a满足开始条件！",
                    "§7",
                    "§e点击立即开始游戏"
                ));
            } else {
                meta.setDisplayName("§c§l无法开始");
                meta.setLore(Arrays.asList(
                    "§7需要更多玩家才能开始游戏",
                    "§7",
                    "§c当前玩家: " + playerCount + "/" + minPlayers,
                    "§c还需要 " + (minPlayers - playerCount) + " 名玩家",
                    "§7",
                    "§7等待更多玩家加入..."
                ));
                item.setType(Material.BARRIER);
            }
        }
        
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createSaveItem() {
        ItemStack item = new ItemStack(Material.EMERALD);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§a§l保存设置");
        meta.setLore(Arrays.asList(
            "§7点击保存所有更改",
            "§7并重载游戏配置"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createPlayerPreferenceItem() {
        ItemStack item = new ItemStack(configManager.isPrioritizePlayerPreference() ? Material.EMERALD : Material.REDSTONE);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§d优先玩家偏好");
        meta.setLore(Arrays.asList(
            "§7当前状态: " + (configManager.isPrioritizePlayerPreference() ? "§a启用" : "§c禁用"),
            "§7",
            "§7启用后将优先满足玩家的",
            "§7角色选择偏好，而不是",
            "§7严格按照猎人比例分配",
            "§7",
            "§e例如: 2个人都选择猎人",
            "§e启用时: 两人都成为猎人",
            "§e禁用时: 只有1人成为猎人",
            "§7",
            "§e点击切换"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    // ===== 角色选择页面物品 =====
    
    private ItemStack createRoleInfoItem() {
        ItemStack item = new ItemStack(Material.ENCHANTED_BOOK);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§6§l角色选择说明");
        meta.setLore(Arrays.asList(
            "§7选择你在游戏中的偏好角色",
            "§7",
            "§e• 选择后会优先分配该角色",
            "§e• 如果该角色已满，会分配其他角色",
            "§e• 自动分配会随机分配角色",
            "§7",
            "§a在下方选择你的角色偏好！"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createHunterRoleItem() {
        org.example.Kangnaixi.game.PlayerRole currentRole = getCurrentPlayerRole();
        boolean selected = (currentRole == org.example.Kangnaixi.game.PlayerRole.HUNTER);
        
        ItemStack item = new ItemStack(selected ? Material.NETHERITE_SWORD : Material.DIAMOND_SWORD);
        ItemMeta meta = item.getItemMeta();
        
        if (selected) {
            meta.setDisplayName("§c§l⚔ 猎人 §a§l(已选择)");
        } else {
            meta.setDisplayName("§c§l⚔ 猎人");
        }
        
        meta.setLore(Arrays.asList(
            "§7选择成为猎人",
            "§7",
            "§c§l职责：",
            "§c• 追捕并消灭所有逃生者",
            "§c• 阻止逃生者击败末影龙",
            "§7",
            "§c§l特点：",
            "§c• 拥有追踪指南针",
            "§c• 可以无限次复活",
            "§c• 更强的战斗能力",
            "§7",
            selected ? "§a§l✓ 当前选择" : "§e§l► 点击选择猎人"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createSurvivorRoleItem() {
        org.example.Kangnaixi.game.PlayerRole currentRole = getCurrentPlayerRole();
        boolean selected = (currentRole == org.example.Kangnaixi.game.PlayerRole.SURVIVOR);
        
        ItemStack item = new ItemStack(selected ? Material.NETHERITE_PICKAXE : Material.DIAMOND_PICKAXE);
        ItemMeta meta = item.getItemMeta();
        
        if (selected) {
            meta.setDisplayName("§a§l⛏ 逃生者 §a§l(已选择)");
        } else {
            meta.setDisplayName("§a§l⛏ 逃生者");
        }
        
        meta.setLore(Arrays.asList(
            "§7选择成为逃生者",
            "§7",
            "§a§l目标：",
            "§a• 击败末影龙获得胜利",
            "§a• 躲避猎人的追捕",
            "§7",
            "§a§l特点：",
            "§a• 拥有多条生命",
            "§a• 死亡后进入灵魂模式",
            "§a• 可以选择复活方式",
            "§a• 能够破坏方块建造",
            "§7",
            selected ? "§a§l✓ 当前选择" : "§e§l► 点击选择逃生者"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createAutoRoleItem() {
        org.example.Kangnaixi.game.PlayerRole currentRole = getCurrentPlayerRole();
        boolean selected = (currentRole == null);
        
        ItemStack item = new ItemStack(selected ? Material.NETHER_STAR : Material.COMPASS);
        ItemMeta meta = item.getItemMeta();
        
        if (selected) {
            meta.setDisplayName("§e§l✨ 自动分配 §a§l(已选择)");
        } else {
            meta.setDisplayName("§e§l✨ 自动分配");
        }
        
        meta.setLore(Arrays.asList(
            "§7让系统自动分配角色",
            "§7",
            "§e§l特点：",
            "§e• 系统会根据游戏平衡自动分配",
            "§e• 享受随机的游戏体验",
            "§e• 不用纠结选择哪个角色",
            "§7",
            "§6适合不确定想玩什么角色的玩家！",
            "§7",
            selected ? "§a§l✓ 当前选择" : "§e§l► 点击选择自动分配"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createCurrentRoleStatusItem() {
        org.example.Kangnaixi.game.PlayerRole currentRole = getCurrentPlayerRole();
        
        ItemStack item;
        ItemMeta meta;
        
        if (currentRole == org.example.Kangnaixi.game.PlayerRole.HUNTER) {
            item = new ItemStack(Material.RED_BANNER);
            meta = item.getItemMeta();
            meta.setDisplayName("§c§l当前偏好：猎人");
            meta.setLore(Arrays.asList(
                "§7你选择了猎人角色",
                "§7下次游戏开始时将优先分配为猎人",
                "§7",
                "§c准备好追捕逃生者了吗？"
            ));
        } else if (currentRole == org.example.Kangnaixi.game.PlayerRole.SURVIVOR) {
            item = new ItemStack(Material.GREEN_BANNER);
            meta = item.getItemMeta();
            meta.setDisplayName("§a§l当前偏好：逃生者");
            meta.setLore(Arrays.asList(
                "§7你选择了逃生者角色",
                "§7下次游戏开始时将优先分配为逃生者",
                "§7",
                "§a准备好击败末影龙了吗？"
            ));
        } else {
            item = new ItemStack(Material.WHITE_BANNER);
            meta = item.getItemMeta();
            meta.setDisplayName("§e§l当前偏好：自动分配");
            meta.setLore(Arrays.asList(
                "§7你选择了自动分配",
                "§7下次游戏开始时将随机分配角色",
                "§7",
                "§e准备好迎接未知的挑战了吗？"
            ));
        }
        
        item.setItemMeta(meta);
        return item;
    }
    
    // ===== 导航按钮 =====
    
    private ItemStack createNextPageItem() {
        ItemStack item = new ItemStack(Material.ARROW);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§a§l下一页 §7(角色选择)");
        meta.setLore(Arrays.asList(
            "§7点击切换到角色选择页面",
            "§7在那里可以选择你的偏好角色"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createPrevPageItem() {
        ItemStack item = new ItemStack(Material.ARROW);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§a§l上一页 §7(游戏设置)");
        meta.setLore(Arrays.asList(
            "§7点击返回到游戏设置页面",
            "§7在那里可以调整游戏规则"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createCloseItem() {
        ItemStack item = new ItemStack(Material.BARRIER);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName("§c§l关闭界面");
        meta.setLore(Arrays.asList(
            "§7点击关闭设置界面"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    // ===== 辅助方法 =====
    
    private org.example.Kangnaixi.game.PlayerRole getCurrentPlayerRole() {
        // 这个方法需要从当前打开GUI的玩家获取角色偏好
        // 由于无法直接获取当前查看GUI的玩家，我们需要通过其他方式
        // 在实际使用中，这个方法会被重写或通过参数传递玩家信息
        return null;
    }
    
    /**
     * 为特定玩家创建角色选择页面
     */
    public void createRolePageForPlayer(Player player) {
        currentPage = ROLE_PAGE;
        inventory.clear();
        
        // 角色选择说明
        inventory.setItem(4, createRoleInfoItem());
        
        // 角色选择按钮
        inventory.setItem(20, createHunterRoleItemForPlayer(player));
        inventory.setItem(22, createSurvivorRoleItemForPlayer(player));
        inventory.setItem(24, createAutoRoleItemForPlayer(player));
        
        // 当前角色状态
        inventory.setItem(31, createCurrentRoleStatusItemForPlayer(player));
        
        // 添加导航按钮
        addNavigationButtons();
        
        // 装饰性物品
        fillEmptySlots();
    }
    
    private ItemStack createHunterRoleItemForPlayer(Player player) {
        org.example.Kangnaixi.game.PlayerRole currentRole = plugin.getHunterGameCommand().getPlayerPreferredRole(player.getUniqueId());
        boolean selected = (currentRole == org.example.Kangnaixi.game.PlayerRole.HUNTER);
        
        ItemStack item = new ItemStack(selected ? Material.NETHERITE_SWORD : Material.DIAMOND_SWORD);
        ItemMeta meta = item.getItemMeta();
        
        if (selected) {
            meta.setDisplayName("§c§l⚔ 猎人 §a§l(已选择)");
        } else {
            meta.setDisplayName("§c§l⚔ 猎人");
        }
        
        meta.setLore(Arrays.asList(
            "§7选择成为猎人",
            "§7",
            "§c§l职责：",
            "§c• 追捕并消灭所有逃生者",
            "§c• 阻止逃生者击败末影龙",
            "§7",
            "§c§l特点：",
            "§c• 拥有追踪指南针",
            "§c• 可以无限次复活",
            "§c• 更强的战斗能力",
            "§7",
            selected ? "§a§l✓ 当前选择" : "§e§l► 点击选择猎人"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createSurvivorRoleItemForPlayer(Player player) {
        org.example.Kangnaixi.game.PlayerRole currentRole = plugin.getHunterGameCommand().getPlayerPreferredRole(player.getUniqueId());
        boolean selected = (currentRole == org.example.Kangnaixi.game.PlayerRole.SURVIVOR);
        
        ItemStack item = new ItemStack(selected ? Material.NETHERITE_PICKAXE : Material.DIAMOND_PICKAXE);
        ItemMeta meta = item.getItemMeta();
        
        if (selected) {
            meta.setDisplayName("§a§l⛏ 逃生者 §a§l(已选择)");
        } else {
            meta.setDisplayName("§a§l⛏ 逃生者");
        }
        
        meta.setLore(Arrays.asList(
            "§7选择成为逃生者",
            "§7",
            "§a§l目标：",
            "§a• 击败末影龙获得胜利",
            "§a• 躲避猎人的追捕",
            "§7",
            "§a§l特点：",
            "§a• 拥有多条生命",
            "§a• 死亡后进入灵魂模式",
            "§a• 可以选择复活方式",
            "§a• 能够破坏方块建造",
            "§7",
            selected ? "§a§l✓ 当前选择" : "§e§l► 点击选择逃生者"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createAutoRoleItemForPlayer(Player player) {
        org.example.Kangnaixi.game.PlayerRole currentRole = plugin.getHunterGameCommand().getPlayerPreferredRole(player.getUniqueId());
        boolean selected = (currentRole == null);
        
        ItemStack item = new ItemStack(selected ? Material.NETHER_STAR : Material.COMPASS);
        ItemMeta meta = item.getItemMeta();
        
        if (selected) {
            meta.setDisplayName("§e§l✨ 自动分配 §a§l(已选择)");
        } else {
            meta.setDisplayName("§e§l✨ 自动分配");
        }
        
        meta.setLore(Arrays.asList(
            "§7让系统自动分配角色",
            "§7",
            "§e§l特点：",
            "§e• 系统会根据游戏平衡自动分配",
            "§e• 享受随机的游戏体验",
            "§e• 不用纠结选择哪个角色",
            "§7",
            "§6适合不确定想玩什么角色的玩家！",
            "§7",
            selected ? "§a§l✓ 当前选择" : "§e§l► 点击选择自动分配"
        ));
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createCurrentRoleStatusItemForPlayer(Player player) {
        org.example.Kangnaixi.game.PlayerRole currentRole = plugin.getHunterGameCommand().getPlayerPreferredRole(player.getUniqueId());
        
        ItemStack item;
        ItemMeta meta;
        
        if (currentRole == org.example.Kangnaixi.game.PlayerRole.HUNTER) {
            item = new ItemStack(Material.RED_BANNER);
            meta = item.getItemMeta();
            meta.setDisplayName("§c§l当前偏好：猎人");
            meta.setLore(Arrays.asList(
                "§7你选择了猎人角色",
                "§7下次游戏开始时将优先分配为猎人",
                "§7",
                "§c准备好追捕逃生者了吗？"
            ));
        } else if (currentRole == org.example.Kangnaixi.game.PlayerRole.SURVIVOR) {
            item = new ItemStack(Material.GREEN_BANNER);
            meta = item.getItemMeta();
            meta.setDisplayName("§a§l当前偏好：逃生者");
            meta.setLore(Arrays.asList(
                "§7你选择了逃生者角色",
                "§7下次游戏开始时将优先分配为逃生者",
                "§7",
                "§a准备好击败末影龙了吗？"
            ));
        } else {
            item = new ItemStack(Material.WHITE_BANNER);
            meta = item.getItemMeta();
            meta.setDisplayName("§e§l当前偏好：自动分配");
            meta.setLore(Arrays.asList(
                "§7你选择了自动分配",
                "§7下次游戏开始时将随机分配角色",
                "§7",
                "§e准备好迎接未知的挑战了吗？"
            ));
        }
        
        item.setItemMeta(meta);
        return item;
    }
    
    private ItemStack createRuleBookItem() {
        ItemStack item = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) item.getItemMeta();
        meta.setDisplayName("§6§l游戏规则手册");
        meta.setAuthor("猎人游戏");
        meta.setTitle("游戏规则");
        
        // 创建规则书内容
        List<String> pages = Arrays.asList(
            "§0§l猎人游戏规则\n\n" +
            "§1基本规则：\n" +
            "§0• 玩家分为猎人和逃生者\n" +
            "§0• 猎人需要消灭所有逃生者\n" +
            "§0• 逃生者需要击败末影龙获胜\n" +
            "§0• 逃生者有多条生命\n\n" +
            "§1灵魂模式：\n" +
            "§0• 逃生者死亡后进入灵魂模式\n" +
            "§0• 可选择复活方式",
            
            "§0§l复活方式\n\n" +
            "§1随机复活：\n" +
            "§0输入 /soul random\n" +
            "§0在随机位置复活\n\n" +
            "§1队友复活：\n" +
            "§0右键点击活着的队友\n" +
            "§0在队友附近复活\n\n" +
            "§4注意：\n" +
            "§0灵魂模式有时间限制\n" +
            "§0超时会永久死亡！",
            
            "§0§l胜利条件\n\n" +
            "§1猎人胜利：\n" +
            "§0• 消灭所有逃生者\n\n" +
            "§1逃生者胜利：\n" +
            "§0• 击败末影龙\n\n" +
            "§1特殊规则：\n" +
            "§0• 逃生者可以破坏方块\n" +
            "§0• 没有时间限制\n" +
            "§0• 安全区内无法伤害"
        );
        
        meta.setPages(pages);
        item.setItemMeta(meta);
        return item;
    }
    
    private void fillEmptySlots() {
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = filler.getItemMeta();
        meta.setDisplayName(" ");
        filler.setItemMeta(meta);
        
        for (int i = 0; i < inventory.getSize(); i++) {
            if (inventory.getItem(i) == null) {
                inventory.setItem(i, filler);
            }
        }
    }
    
    /**
     * 打开GUI
     */
    public void openGUI(Player player) {
        updateInventory();
        player.openInventory(inventory);
    }
    
    /**
     * 打开指定页面的GUI
     */
    public void openGUI(Player player, int page) {
        currentPage = page;
        updateInventoryTitle();
        
        if (page == ROLE_PAGE) {
            createRolePageForPlayer(player);
        } else {
            updateInventory();
        }
        
        player.openInventory(inventory);
    }
    
    /**
     * 切换到下一页
     */
    public void nextPage(Player player) {
        if (currentPage < ROLE_PAGE) {
            currentPage++;
            updateInventoryTitle();
            
            if (currentPage == ROLE_PAGE) {
                createRolePageForPlayer(player);
            } else {
                updateInventory();
            }
            
            player.openInventory(inventory);
        }
    }
    
    /**
     * 切换到上一页
     */
    public void prevPage(Player player) {
        if (currentPage > SETTINGS_PAGE) {
            currentPage--;
            updateInventoryTitle();
            updateInventory();
            player.openInventory(inventory);
        }
    }
    
    /**
     * 获取当前页面
     */
    public int getCurrentPage() {
        return currentPage;
    }
    
    /**
     * 为特定玩家更新角色选择页面
     */
    public void updateRolePageForPlayer(Player player) {
        if (currentPage == ROLE_PAGE) {
            // 重新创建角色页面以反映最新的角色偏好
            createRolePage();
            addNavigationButtons();
            fillEmptySlots();
        }
    }
    
    @Override
    public Inventory getInventory() {
        return inventory;
    }
}