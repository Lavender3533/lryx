package org.example.Kangnaixi.commands;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.example.Kangnaixi.data.PlayerData;
import org.example.Kangnaixi.game.GameManager;
import org.example.Kangnaixi.game.GameState;
import org.example.Kangnaixi.game.PlayerRole;
import org.example.Kangnaixi.lryx;

import java.util.ArrayList;
import java.util.*;

/**
 * 猎人游戏主命令类
 * 处理所有与游戏相关的命令
 */
public class HunterGameCommand implements CommandExecutor, TabCompleter {
    
    private final lryx plugin;
    private final GameManager gameManager;
    private final Map<UUID, PlayerRole> playerRolePreferences = new HashMap<>();
    
    public HunterGameCommand(lryx plugin, GameManager gameManager) {
        this.plugin = plugin;
        this.gameManager = gameManager;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "start":
                return handleStart(sender);
                
            case "stop":
                return handleStop(sender);
                
            case "status":
                return handleStatus(sender);
                
            case "stats":
                return handleStats(sender, args);
                
            case "rules":
                return handleRules(sender);
                
            case "gui":
            case "settings":
                return handleGUI(sender);
                
            case "join":
                return handleJoin(sender, args);
                
            case "help":
                sendHelp(sender);
                return true;
                
            default:
                sender.sendMessage("§c未知命令！使用 /huntergame help 查看帮助。");
                return true;
        }
    }
    
    /**
     * 处理开始游戏命令
     */
    private boolean handleStart(CommandSender sender) {
        if (!sender.hasPermission("huntergame.admin")) {
            sender.sendMessage("§c你没有权限执行此命令！");
            return true;
        }
        
        if (gameManager.getGameState() != GameState.WAITING) {
            sender.sendMessage("§c游戏已经在进行中！");
            return true;
        }
        
        if (Bukkit.getOnlinePlayers().size() < 2) {
            sender.sendMessage("§c至少需要2名玩家才能开始游戏！");
            return true;
        }
        
        if (gameManager.startGame()) {
            sender.sendMessage("§a游戏已开始！");
        } else {
            sender.sendMessage("§c无法开始游戏！");
        }
        
        return true;
    }
    
    /**
     * 处理停止游戏命令
     */
    private boolean handleStop(CommandSender sender) {
        if (!sender.hasPermission("huntergame.admin")) {
            sender.sendMessage("§c你没有权限执行此命令！");
            return true;
        }
        
        if (gameManager.getGameState() != GameState.PLAYING) {
            sender.sendMessage("§c当前没有游戏在进行！");
            return true;
        }
        
        gameManager.endGame(org.example.Kangnaixi.game.GameResult.DRAW);
        sender.sendMessage("§a游戏已强制结束！");
        
        return true;
    }
    
    /**
     * 处理游戏状态命令
     */
    private boolean handleStatus(CommandSender sender) {
        StringBuilder status = new StringBuilder();
        status.append("§6=== 猎人游戏状态 ===\n");
        status.append("§e游戏状态: §f").append(getGameStateString()).append("\n");
        status.append("§e在线玩家: §f").append(Bukkit.getOnlinePlayers().size()).append("\n");
        
        if (gameManager.getGameState() == GameState.PLAYING) {
            status.append("§e猎人数量: §c").append(gameManager.getHunters().size()).append("\n");
            status.append("§e逃生者数量: §a").append(gameManager.getSurvivors().size()).append("\n");
            
            int minutes = gameManager.getGameTime() / 60;
            int seconds = gameManager.getGameTime() % 60;
            status.append("§e游戏时间: §f").append(String.format("%02d:%02d", minutes, seconds)).append("\n");
            
            int maxMinutes = gameManager.getMaxGameTime() / 60;
            int maxSeconds = gameManager.getMaxGameTime() % 60;
            status.append("§e最大时间: §f").append(String.format("%02d:%02d", maxMinutes, maxSeconds));
        }
        
        sender.sendMessage(status.toString());
        return true;
    }
    
    /**
     * 处理统计信息命令
     */
    private boolean handleStats(CommandSender sender, String[] args) {
        Player target;
        
        if (args.length > 1) {
            if (!sender.hasPermission("huntergame.admin")) {
                sender.sendMessage("§c你没有权限查看其他玩家的统计信息！");
                return true;
            }
            target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                sender.sendMessage("§c玩家 " + args[1] + " 不在线！");
                return true;
            }
        } else {
            if (!(sender instanceof Player)) {
                sender.sendMessage("§c控制台需要指定玩家名称！");
                return true;
            }
            target = (Player) sender;
        }
        
        PlayerData data = gameManager.getPlayerData(target.getUniqueId());
        if (data == null) {
            sender.sendMessage("§c该玩家没有游戏数据！");
            return true;
        }
        
        sender.sendMessage(data.getStats());
        return true;
    }
    
    /**
     * 处理GUI命令
     */
    private boolean handleGUI(CommandSender sender) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§c只有玩家可以使用GUI！");
            return true;
        }
        
        if (!sender.hasPermission("huntergame.admin")) {
            sender.sendMessage("§c你没有权限打开设置界面！");
            return true;
        }
        
        Player player = (Player) sender;
        plugin.getGameSettingsGUI().openGUI(player);
        return true;
    }
    
    /**
     * 处理规则命令
     */
    private boolean handleRules(CommandSender sender) {
        StringBuilder rules = new StringBuilder();
        rules.append("§6=== 猎人游戏规则 ===\n");
        rules.append("§e1. §f游戏开始时随机分配角色\n");
        rules.append("§e2. §c猎人§f需要消灭所有§a逃生者§f获得胜利\n");
        
        // 根据时间设置显示不同的胜利条件
        if (gameManager.getMaxGameTime() > 0) {
            rules.append("§e3. §a逃生者§f需要躲避猎人直到时间结束获得胜利\n");
            int minutes = gameManager.getMaxGameTime() / 60;
            rules.append("§e4. §f游戏时间限制：§c" + minutes + "分钟\n");
        } else {
            rules.append("§e3. §a逃生者§f需要击败末影龙获得胜利\n");
            rules.append("§e4. §f游戏无时间限制\n");
        }
        
        rules.append("§e5. §f逃生者有多条生命，死亡后进入灵魂模式\n");
        rules.append("§e6. §f只有猎人可以伤害逃生者\n");
        rules.append("§e7. §f可能存在安全区，在安全区内无法造成伤害");
        
        sender.sendMessage(rules.toString());
        return true;
    }
    
    /**
     * 处理加入游戏/选择角色命令
     */
    private boolean handleJoin(CommandSender sender, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§c只有玩家可以使用此命令！");
            return true;
        }
        
        Player player = (Player) sender;
        
        // 如果游戏正在进行，不允许选择角色
        if (gameManager.getGameState() == GameState.PLAYING) {
            sender.sendMessage("§c游戏正在进行中，无法选择角色！");
            return true;
        }
        
        if (args.length < 2) {
            sender.sendMessage("§e请选择角色：");
            sender.sendMessage("§c/hg join hunter §7- 选择成为猎人");
            sender.sendMessage("§a/hg join survivor §7- 选择成为逃生者");
            sender.sendMessage("§e/hg join auto §7- 自动分配角色");
            return true;
        }
        
        String role = args[1].toLowerCase();
        switch (role) {
            case "hunter":
                setPlayerPreferredRole(player, PlayerRole.HUNTER);
                sender.sendMessage("§c你选择了猎人角色！下次游戏开始时将优先分配为猎人。");
                break;
                
            case "survivor":
                setPlayerPreferredRole(player, PlayerRole.SURVIVOR);
                sender.sendMessage("§a你选择了逃生者角色！下次游戏开始时将优先分配为逃生者。");
                break;
                
            case "auto":
                removePlayerPreferredRole(player);
                sender.sendMessage("§e你选择了自动分配角色！下次游戏开始时将随机分配角色。");
                break;
                
            default:
                sender.sendMessage("§c无效的角色选择！请使用 hunter、survivor 或 auto。");
                break;
        }
        
        return true;
    }
    
    /**
     * 设置玩家偏好角色
     */
    public void setPlayerPreferredRole(Player player, PlayerRole role) {
        playerRolePreferences.put(player.getUniqueId(), role);
    }
    
    /**
     * 移除玩家偏好角色
     */
    public void removePlayerPreferredRole(Player player) {
        playerRolePreferences.remove(player.getUniqueId());
    }
    
    /**
     * 获取玩家偏好角色
     */
    public PlayerRole getPlayerPreferredRole(UUID playerUuid) {
        return playerRolePreferences.get(playerUuid);
    }
    
    /**
     * 获取所有角色偏好
     */
    public Map<UUID, PlayerRole> getAllRolePreferences() {
        return new HashMap<>(playerRolePreferences);
    }
    
    /**
     * 发送帮助信息
     */
    private void sendHelp(CommandSender sender) {
        StringBuilder help = new StringBuilder();
        help.append("§6=== 猎人游戏命令帮助 ===\n");
        help.append("§e/huntergame start §f- 开始游戏 §7(需要管理员权限)\n");
        help.append("§e/huntergame stop §f- 停止游戏 §7(需要管理员权限)\n");
        help.append("§e/huntergame status §f- 查看游戏状态\n");
        help.append("§e/huntergame stats [玩家] §f- 查看统计信息\n");
        help.append("§e/huntergame rules §f- 查看游戏规则\n");
        help.append("§e/huntergame join <hunter|survivor|auto> §f- 选择角色偏好\n");
        help.append("§e/huntergame gui §f- 打开设置界面 §7(包含角色选择)\n");
        help.append("§e/huntergame help §f- 显示此帮助信息");
        
        sender.sendMessage(help.toString());
    }
    
    /**
     * 获取游戏状态字符串
     */
    private String getGameStateString() {
        switch (gameManager.getGameState()) {
            case WAITING:
                return "§7等待开始";
            case PLAYING:
                return "§a进行中";
            case ENDING:
                return "§c结束中";
            default:
                return "§7未知";
        }
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            List<String> subCommands = Arrays.asList("start", "stop", "status", "stats", "rules", "gui", "help");
            String input = args[0].toLowerCase();
            
            for (String subCommand : subCommands) {
                if (subCommand.startsWith(input)) {
                    completions.add(subCommand);
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("stats")) {
            // 为stats命令提供在线玩家名称补全
            String input = args[1].toLowerCase();
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.getName().toLowerCase().startsWith(input)) {
                    completions.add(player.getName());
                }
            }
        }
        
        return completions;
    }
}
