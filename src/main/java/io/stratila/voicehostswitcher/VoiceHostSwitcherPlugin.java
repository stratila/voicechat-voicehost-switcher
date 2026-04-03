package io.stratila.voicehostswitcher;

import de.maxhenkel.voicechat.api.BukkitVoicechatService;
import io.stratila.voicehostswitcher.configuration.VoiceHostSwitcherConfig;
import io.stratila.voicehostswitcher.commands.VoiceHostSwitcherCommand;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandMap;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;

import javax.annotation.Nullable;
import java.io.File;
import java.lang.reflect.Field;
import java.util.List;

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

        // Create players folder if it doesn't exist
        File playersFolder = new File(getDataFolder(), "players");
        if (!playersFolder.exists()) {
            if (playersFolder.mkdirs()) {
                getLogger().info("Created players directory");
            } else {
                getLogger().severe("Failed to create players directory");
            }
        }

        saveResource("config.yml", false);
        saveResource("proxies.yml", false);

        voiceHostConfig = new VoiceHostSwitcherConfig(this);
        // load config data from files
        voiceHostConfig.loadFromConfig();

        BukkitVoicechatService service = getServer().getServicesManager().load(BukkitVoicechatService.class);

        if (service != null) {
            voicechatPlugin = new VoicechatVoiceHostSwitcherPlugin(voiceHostConfig, getLogger());
            service.registerPlugin(voicechatPlugin);
            getLogger().info("Successfully registered VoiceHostSwitcher plugin");
        } else {
            getLogger().warning("Failed to register VoiceHostSwitcher plugin - Voicechat service not found");
        }

        registerCommands();
    }

    private void registerCommands() {
        try {
            // Access CommandMap through reflection (required for Bukkit/Spigot)
            final Field commandMapField = Bukkit.getServer().getClass().getDeclaredField("commandMap");
            commandMapField.setAccessible(true);
            final CommandMap commandMap = (CommandMap) commandMapField.get(Bukkit.getServer());

            // Register main VoiceHostSwitcher command with alias 'vhs'
            VoiceHostSwitcherCommand vhsCommand = new VoiceHostSwitcherCommand("voicehostswitcher",
                                                                               "Manage voice host proxy settings",
                                                                               "/voicehostswitcher "
                                                                                       + "<toggle|info|list|set>",
                                                                               List.of("vhs"), voiceHostConfig);
            commandMap.register("voicehostswitcher", vhsCommand);

            getLogger().info("Successfully registered custom commands");
        } catch (NoSuchFieldException | IllegalAccessException e) {
            getLogger().severe("Failed to register custom commands: " + e.getMessage());
            getLogger().severe("Stack trace:");
            for (StackTraceElement element : e.getStackTrace()) {
                getLogger().severe("  " + element.toString());
            }
        }
    }

    @Override
    public void onDisable() {
        // Sync any modified player data to disk
        if (voiceHostConfig != null) {
            voiceHostConfig.syncPlayers();
        }

        if (voicechatPlugin != null) {
            getServer().getServicesManager().unregister(voicechatPlugin);
            getLogger().info("Successfully unregistered VoiceHostSwitcher plugin");
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (voiceHostConfig != null) {
            voiceHostConfig.createPlayerData(event);
        }
    }

}
