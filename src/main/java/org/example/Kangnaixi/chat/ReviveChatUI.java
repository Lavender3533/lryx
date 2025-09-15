package org.example.Kangnaixi.chat;

import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.entity.Player;
import org.example.Kangnaixi.lryx;

/**
 * 复活聊天框UI管理器
 * 创建可点击的聊天框复活选择界面
 */
public class ReviveChatUI {
    
    private final lryx plugin;
    
    public ReviveChatUI(lryx plugin) {
        this.plugin = plugin;
    }
    
    /**
     * 发送复活选择界面
     */
    public void sendReviveOptions(Player player) {
        // 发送标题
        player.sendMessage("");
        player.sendMessage("§d§l=== 选择复活方式 ===");
        player.sendMessage("");
        
        // 创建随机复活按钮
        TextComponent randomButton = new TextComponent("§a§l[随机复活]");
        randomButton.setHoverEvent(new HoverEvent(
            HoverEvent.Action.SHOW_TEXT,
            new ComponentBuilder("§e点击在随机位置复活\n§7在地图上的随机安全位置重生").create()
        ));
        randomButton.setClickEvent(new ClickEvent(
            ClickEvent.Action.RUN_COMMAND,
            "/soul random"
        ));
        
        // 创建队友复活按钮
        TextComponent teammateButton = new TextComponent("§b§l[队友复活]");
        teammateButton.setHoverEvent(new HoverEvent(
            HoverEvent.Action.SHOW_TEXT,
            new ComponentBuilder("§e点击选择队友复活\n§7右键点击活着的队友在其附近复活").create()
        ));
        teammateButton.setClickEvent(new ClickEvent(
            ClickEvent.Action.SUGGEST_COMMAND,
            "右键点击活着的队友"
        ));
        
        // 组合消息
        TextComponent message = new TextComponent("§6请选择: ");
        message.addExtra(randomButton);
        message.addExtra(new TextComponent("  §7或  "));
        message.addExtra(teammateButton);
        
        // 发送可点击消息
        player.spigot().sendMessage(message);
        
        // 发送说明文字
        player.sendMessage("");
        player.sendMessage("§7§o提示: 点击上方按钮或右键点击队友");
        player.sendMessage("§c§o注意: 灵魂模式有时间限制！");
        player.sendMessage("");
    }
    
    /**
     * 发送复活成功消息
     */
    public void sendReviveSuccess(Player player, String method, int remainingLives) {
        player.sendMessage("");
        player.sendMessage("§a§l✓ 复活成功！");
        player.sendMessage("§e复活方式: §f" + method);
        player.sendMessage("§e剩余生命: §c" + remainingLives);
        player.sendMessage("§6你有5秒无敌时间保护！");
        player.sendMessage("");
    }
    
    /**
     * 发送复活失败消息
     */
    public void sendReviveFailed(Player player, String reason) {
        player.sendMessage("");
        player.sendMessage("§c§l✗ 复活失败！");
        player.sendMessage("§e原因: §f" + reason);
        player.sendMessage("§7请尝试其他复活方式");
        player.sendMessage("");
    }
    
    /**
     * 发送灵魂模式倒计时提醒
     */
    public void sendCountdownWarning(Player player, int timeLeft) {
        if (timeLeft <= 10) {
            // 最后10秒发送可点击的紧急提醒
            TextComponent urgentMessage = new TextComponent("§c§l⚠ 紧急！还有 " + timeLeft + " 秒！ ");
            
            TextComponent quickRevive = new TextComponent("§e§l[快速复活]");
            quickRevive.setHoverEvent(new HoverEvent(
                HoverEvent.Action.SHOW_TEXT,
                new ComponentBuilder("§c立即随机复活！").create()
            ));
            quickRevive.setClickEvent(new ClickEvent(
                ClickEvent.Action.RUN_COMMAND,
                "/soul random"
            ));
            
            urgentMessage.addExtra(quickRevive);
            player.spigot().sendMessage(urgentMessage);
        } else if (timeLeft % 5 == 0) {
            // 每5秒提醒一次
            player.sendMessage("§d灵魂模式倒计时: §c" + timeLeft + " §d秒");
        }
    }
    
    /**
     * 发送队友列表（用于选择复活位置）
     */
    public void sendTeammateList(Player player) {
        player.sendMessage("§6=== 可复活的队友 ===");
        
        // 这里可以添加显示在线队友列表的逻辑
        // 由于需要访问GameManager，我们在SoulManager中实现
        
        player.sendMessage("§7右键点击任意活着的队友进行复活");
    }
    
    /**
     * 创建带有点击事件的文本组件
     */
    public TextComponent createClickableText(String text, String command, String hoverText) {
        TextComponent component = new TextComponent(text);
        component.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command));
        component.setHoverEvent(new HoverEvent(
            HoverEvent.Action.SHOW_TEXT,
            new ComponentBuilder(hoverText).create()
        ));
        return component;
    }
    
    /**
     * 发送进入灵魂模式的欢迎消息
     */
    public void sendSoulModeWelcome(Player player, int duration, int remainingLives) {
        player.sendMessage("");
        player.sendMessage("§d§l=== 进入灵魂模式 ===");
        player.sendMessage("§f你失去了一条生命！");
        player.sendMessage("§e剩余生命: §c" + remainingLives);
        player.sendMessage("§e时间限制: §c" + duration + " §e秒");
        player.sendMessage("");
        
        // 立即发送复活选择
        sendReviveOptions(player);
    }
}
