package io.stratila.voicehostswitcher.commands;

import io.stratila.voicehostswitcher.configuration.VoiceHostSwitcherConfig;
import io.stratila.voicehostswitcher.configuration.objects.PlayerData;
import io.stratila.voicehostswitcher.configuration.objects.ProxyEntry;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.defaults.BukkitCommand;
import org.bukkit.entity.Player;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;

public class VoiceHostSwitcherCommand extends BukkitCommand {

    private final VoiceHostSwitcherConfig config;

    public VoiceHostSwitcherCommand(String name, String description, String usageMessage, List<String> aliases,
            VoiceHostSwitcherConfig config) {
        super(name, description, usageMessage, aliases);
        this.config = config;
    }

    @Override
    public boolean execute(@NonNull CommandSender sender, @NonNull String commandLabel, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        return switch (subCommand) {
            case "toggle" -> handleToggle(sender, args);
            case "info" -> handleInfo(sender, args);
            case "list" -> handleList(sender);
            case "set" -> handleSet(sender, args);
            default -> {
                sendHelp(sender);
                yield true;
            }
        };
    }

    private boolean handleToggle(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can toggle the voice host feature.");
            return true;
        }

        if (config == null) {
            player.sendMessage(ChatColor.RED + "Configuration is not loaded.");
            return true;
        }

        PlayerData playerData = config.getPlayerData(player.getUniqueId());
        boolean enabled = !playerData.isFeatureEnabled();
        playerData.setFeatureEnabled(enabled);
        // TODO: Find a way to reconnect player to the voice chat
        player.sendMessage(
                ChatColor.GRAY + "[Voice Host Switcher] " + ChatColor.WHITE + "Voice host relay is now " + (enabled ?
                        ChatColor.GREEN + "ENABLED" : ChatColor.RED + "DISABLED"));

        return true;
    }

    private boolean handleInfo(CommandSender sender, String[] args) {
        if (config == null) {
            sender.sendMessage(ChatColor.RED + "Configuration is not loaded.");
            return true;
        }

        // info <player>
        if (args.length >= 2) {
            if (!sender.hasPermission("voicehostswitcher.info.others")) {
                sender.sendMessage(ChatColor.RED + "You don't have permission to view other players' info.");
                return true;
            }

            Player target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Player not found: " + args[1]);
                return true;
            }

            showPlayerInfo(sender, target, config);
            return true;
        }

        // info (self)
        if (!(sender instanceof Player)) {
            sender.sendMessage(ChatColor.RED + "Console must specify a player: /vhs info <player>");
            return true;
        }

        Player player = (Player) sender;
        showPlayerInfo(sender, player, config);
        return true;
    }

    private void showPlayerInfo(CommandSender sender, Player target, VoiceHostSwitcherConfig config) {
        boolean enabled = config.getPlayerData(target.getUniqueId()).isFeatureEnabled();
        ProxyEntry defaultProxy = config.getDefaultProxy();
        sender.sendMessage(ChatColor.GOLD + "===== Voice Host Info for " + target.getName() + " =====");
        sender.sendMessage(ChatColor.GRAY + "Feature Status: " + (enabled ?
                ChatColor.GREEN + "ENABLED" : ChatColor.RED + "DISABLED"));

        if (defaultProxy != null) {
            sender.sendMessage(ChatColor.GRAY + "Selected Proxy: " + ChatColor.AQUA + defaultProxy.getName());
        } else {
            sender.sendMessage(ChatColor.GRAY + "Selected Proxy: " + ChatColor.YELLOW + "None");
        }
    }

    private boolean handleList(CommandSender sender) {
        if (config == null) {
            sender.sendMessage(ChatColor.RED + "Configuration is not loaded.");
            return true;
        }

        List<ProxyEntry> proxies = config.getProxies();

        sender.sendMessage(ChatColor.GOLD + "===== Available Voice Host Proxies =====");

        if (proxies.isEmpty()) {
            sender.sendMessage(ChatColor.YELLOW + "No proxies configured.");
            return true;
        }

        for (ProxyEntry proxy : proxies) {
            sender.sendMessage(
                    ChatColor.AQUA + proxy.getName() + ChatColor.GRAY + ": " + ChatColor.WHITE + proxy.getHost()
                            + (proxy.isDefault() ? ChatColor.GREEN + " [DEFAULT]" : ""));
        }

        return true;
    }

    private boolean handleSet(CommandSender sender, String[] args) {
        if (!sender.hasPermission("voicehostswitcher.set")) {
            sender.sendMessage(ChatColor.RED + "You don't have permission to set proxies.");
            return true;
        }

        if (args.length < 3) {
            sender.sendMessage(ChatColor.RED + "Usage: /vhs set <player> <proxy>");
            return true;
        }

        if (config == null) {
            sender.sendMessage(ChatColor.RED + "Configuration is not loaded.");
            return true;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(ChatColor.RED + "Player not found: " + args[1]);
            return true;
        }

        String proxyName = args[2];
        ProxyEntry proxy = config.getProxyEntry(proxyName);

        if (proxy == null) {
            sender.sendMessage(ChatColor.RED + "Proxy not found: " + proxyName);
            sender.sendMessage(ChatColor.GRAY + "Use " + ChatColor.AQUA + "/vhs list" + ChatColor.GRAY
                                       + " to see available proxies.");
            return true;
        }

        // TODO: Implement setting player-specific proxy
        ProxyEntry defaultProxy = config.getDefaultProxy();
        sender.sendMessage(ChatColor.YELLOW + "Setting player-specific proxies is not yet implemented.");
        sender.sendMessage(ChatColor.GRAY + "Currently, all players use the default proxy: " + ChatColor.AQUA + (
                defaultProxy != null ? defaultProxy.getName() : "None"));

        return true;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ChatColor.GOLD + "===== Voice Host Switcher Commands =====");
        sender.sendMessage(ChatColor.AQUA + "/vhs toggle" + ChatColor.GRAY + " - Toggle voice host relay on/off");
        sender.sendMessage(ChatColor.AQUA + "/vhs info" + ChatColor.GRAY + " - Show your proxy status");
        sender.sendMessage(ChatColor.AQUA + "/vhs info <player>" + ChatColor.GRAY + " - Show player's proxy status");
        sender.sendMessage(ChatColor.AQUA + "/vhs list" + ChatColor.GRAY + " - List all available proxies");
        sender.sendMessage(ChatColor.AQUA + "/vhs set <player> <proxy>" + ChatColor.GRAY + " - Set proxy for a player");
    }

    @Override
    public @NonNull List<String> tabComplete(@NonNull CommandSender sender, @NonNull String alias, String[] args) throws IllegalArgumentException {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            // First argument: subcommands
            List<String> subCommands = List.of("toggle", "info", "list", "set");
            String partial = args[0].toLowerCase();

            for (String cmd : subCommands) {
                if (cmd.startsWith(partial)) {
                    completions.add(cmd);
                }
            }
            return completions;
        }

        if (args.length == 2) {
            String subCommand = args[0].toLowerCase();

            // For 'info' and 'set', suggest player names
            if (subCommand.equals("info") || subCommand.equals("set")) {
                String partial = args[1].toLowerCase();
                for (Player player : Bukkit.getOnlinePlayers()) {
                    if (player.getName().toLowerCase().startsWith(partial)) {
                        completions.add(player.getName());
                    }
                }
                return completions;
            }
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("set")) {
            // For 'set <player> <proxy>', suggest proxy names
            if (config != null) {
                String partial = args[2].toLowerCase();
                for (ProxyEntry proxy : config.getProxies()) {
                    if (proxy.getName().toLowerCase().startsWith(partial)) {
                        completions.add(proxy.getName());
                    }
                }
            }
            return completions;
        }

        return completions;
    }
}

