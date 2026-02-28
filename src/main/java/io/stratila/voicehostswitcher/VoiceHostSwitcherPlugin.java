package io.stratila.voicehostswitcher;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.maxhenkel.voicechat.api.BukkitVoicechatService;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;


import javax.annotation.Nullable;
import java.util.UUID;

public final class VoiceHostSwitcherPlugin extends JavaPlugin implements Listener {

    public static final String PLUGIN_ID = "voicehostswitcher";

    // VoiceHostConfig data
    @Nullable
    private VoiceHostSwitcherConfig voiceHostConfig;

    @Nullable
    private VoicechatVoiceHostSwitcherPlugin voicechatPlugin;

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);

        saveResource("config.yml", false);
        saveResource("proxies.yml", false);

        // load config data
        voiceHostConfig = VoiceHostSwitcherConfig.generateFromPluginConfigs(this);

        BukkitVoicechatService service = getServer().getServicesManager().load(BukkitVoicechatService.class);

        if (service != null) {
            // TODO: Pass playerProxyEnabled, proxyCountries, and defaultProxy as a class maybe?
            voicechatPlugin = new VoicechatVoiceHostSwitcherPlugin(voiceHostConfig, getLogger());
            service.registerPlugin(voicechatPlugin);
            getLogger().info("Successfully registered VoiceHostSwitcher plugin");
        } else {
            getLogger().info("Failed to register VoiceHostSwitcher plugin");
        }

        // register commands
        this.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, commands -> {
            LiteralCommandNode<CommandSourceStack> setJoinMsgCommand = createVoiceHostToggleCommand("vhs");
            commands.registrar().register(setJoinMsgCommand);
        });


    }

    @Override
    public void onDisable() {
        if (voicechatPlugin != null) {
            getServer().getServicesManager().unregister(voicechatPlugin);
            getLogger().info("Successfully unregistered VoiceHostSwitcher plugin");
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        UUID playerUniqueId = event.getPlayer().getUniqueId();
        if (voiceHostConfig != null) {
            voiceHostConfig.createPlayerFlag(this, playerUniqueId);
        }
    }

    public void togglePlayerFlag(UUID playerUniqueId) {
        if (voiceHostConfig != null) {
            voiceHostConfig.togglePlayerFlag(this, playerUniqueId);
        }
    }

    public LiteralCommandNode<CommandSourceStack> createVoiceHostToggleCommand(String commandName) {
        return Commands.literal(commandName).then(Commands.literal("toggle").executes(ctx -> {
            CommandSourceStack source = ctx.getSource();
            Entity executor = source.getExecutor();

            if (!(executor instanceof Player player)) {
                source.getSender().sendPlainMessage("[Voice Host Switcher] Only players can toggle this feature");
                return Command.SINGLE_SUCCESS;
            }

            togglePlayerFlag(player.getUniqueId());


            if (voiceHostConfig == null) {
                player.sendMessage(Component.text("[Voice Host Switcher] Configuration is not loaded"));
                return Command.SINGLE_SUCCESS;
            }

            boolean enabled = voiceHostConfig.playerProxyEnabled().getOrDefault(player.getUniqueId(), false);
            player.sendMessage(Component.text("[Voice Host Switcher] ", NamedTextColor.GRAY)
                                        .append(Component.text("Voice host relay is now ", NamedTextColor.WHITE))
                                        .append(Component.text(enabled ? "ENABLED" : "DISABLED",
                                                                 enabled ? NamedTextColor.GREEN : NamedTextColor.RED)
                                                         .decorate(TextDecoration.BOLD)));

            return Command.SINGLE_SUCCESS;
        })).build();
    }


}
