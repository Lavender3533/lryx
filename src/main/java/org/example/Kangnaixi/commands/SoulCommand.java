package org.example.Kangnaixi.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.example.Kangnaixi.data.PlayerData;
import org.example.Kangnaixi.game.GameManager;
import org.example.Kangnaixi.game.GameState;
import org.example.Kangnaixi.lryx;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 灵魂模式命令处理器
 * 处理灵魂模式中的复活命令
 */
public class SoulCommand implements CommandExecutor, TabCompleter {
    
    private final lryx plugin;
    private final GameManager gameManager;
    
    public SoulCommand(lryx plugin, GameManager gameManager) {
        this.plugin = plugin;
        this.gameManager = gameManager;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§c只有玩家可以使用此命令！");
            return true;
        }
        
        Player player = (Player) sender;
        
        // 检查游戏状态
        if (gameManager.getGameState() != GameState.PLAYING) {
            player.sendMessage("§c游戏未在进行中！");
            return true;
        }
        
        // 检查玩家数据
        PlayerData data = gameManager.getPlayerData(player.getUniqueId());
        if (data == null) {
            player.sendMessage("§c你不在游戏中！");
            return true;
        }
        
        // 检查是否在灵魂模式
        if (!data.isInSoulMode()) {
            player.sendMessage("§c你不在灵魂模式中！");
            return true;
        }
        
        if (args.length == 0) {
            sendHelp(player);
            return true;
        }
        
        String subCommand = args[0].toLowerCase();
        
        switch (subCommand) {
            case "random":
                return handleRandomRevive(player);
                
            case "help":
                sendHelp(player);
                return true;
                
            default:
                player.sendMessage("§c未知命令！使用 /soul help 查看帮助。");
                return true;
        }
    }
    
    /**
     * 处理随机复活命令
     */
    private boolean handleRandomRevive(Player player) {
        if (plugin.getSoulManager() != null) {
            plugin.getSoulManager().randomRevive(player);
        } else {
            player.sendMessage("§c灵魂系统未初始化！");
        }
        return true;
    }
    
    /**
     * 发送帮助信息
     */
    private void sendHelp(Player player) {
        player.sendMessage("§d=== 灵魂模式命令帮助 ===");
        player.sendMessage("§e/soul random §f- 在随机位置复活");
        player.sendMessage("§e右键点击队友 §f- 在队友附近复活");
        player.sendMessage("§c注意：灵魂模式有时间限制！");
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        
        if (args.length == 1) {
            List<String> subCommands = Arrays.asList("random", "help");
            String input = args[0].toLowerCase();
            
            for (String subCommand : subCommands) {
                if (subCommand.startsWith(input)) {
                    completions.add(subCommand);
                }
            }
        }
        
        return completions;
    }
}
