package io.stratila.voicehostswitcher;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import de.maxhenkel.voicechat.api.BukkitVoicechatService;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;


import javax.annotation.Nullable;
import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class VoiceHostSwitcherPlugin extends JavaPlugin implements Listener {

    public static final String PLUGIN_ID = "voicehostswitcher";
    public static final Logger LOGGER = LogManager.getLogger(PLUGIN_ID);

    // VoiceHostConfig data
    private final Map<UUID, Boolean> playerProxyEnabled = new ConcurrentHashMap<>();
    private final Map<String, List<String>> proxyCountries = new ConcurrentHashMap<>();
    private @Nullable String defaultProxy;

    @Nullable
    private VoicechatVoiceHostSwitcherPlugin voicechatPlugin;

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);

        saveResource("config.yml", false);
        saveResource("proxies.yml", false);

        // load config data
        loadPlayerFlags();
        loadProxyCountries();

        // warp data into one object
        VoiceHostConfig voiceHostConfig = new VoiceHostConfig(playerProxyEnabled, proxyCountries, defaultProxy);


        BukkitVoicechatService service = getServer().getServicesManager().load(BukkitVoicechatService.class);

        if (service != null) {
            // TODO: Pass playerProxyEnabled, proxyCountries, and defaultProxy as a class maybe?
            voicechatPlugin = new VoicechatVoiceHostSwitcherPlugin(voiceHostConfig);
            service.registerPlugin(voicechatPlugin);
            LOGGER.info("Successfully registered VoiceHostSwitcher plugin");
        } else {
            LOGGER.info("Failed to register VoiceHostSwitcher plugin");
        }

        // register commands
        this.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, commands -> {
            LiteralCommandNode<CommandSourceStack> setJoinMsgCommand = createVoiceHostToggleCommand("voicehost");
            commands.registrar().register(setJoinMsgCommand);
        });


    }

    @Override
    public void onDisable() {
        if (voicechatPlugin != null) {
            getServer().getServicesManager().unregister(voicechatPlugin);
            LOGGER.info("Successfully unregistered VoiceHostSwitcher plugin");
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        UUID playerUniqueId = event.getPlayer().getUniqueId();

        // Use Boolean object to allow null
        Boolean enabled = playerProxyEnabled.get(playerUniqueId);

        // If null, enable by default
        if (enabled == null) {
            enabled = true; // default value
            getConfig().set("players." + playerUniqueId, enabled);
            saveConfig();
        }

        getLogger().info("Player " + playerUniqueId + ", voice proxy enabled " + enabled);
    }

    private void loadProxyCountries() {
        File file = new File(getDataFolder(), "proxies.yml");
        if (!file.exists()) return; // nothing to load

        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);


        ConfigurationSection section = config.getConfigurationSection("proxies");
        if (section == null) return;

        // Load default proxy
        defaultProxy = config.getString("proxies.default");


        for (String proxyKey : section.getKeys(false)) {
            if (proxyKey.equals("default")) continue; // skip default
            List<String> countries = section.getStringList(proxyKey);
            proxyCountries.put(proxyKey, countries);
        }
        LOGGER.info("Default proxy: {}", defaultProxy);
        LOGGER.info("Loaded {} proxy entries from proxies.yml", proxyCountries.size());
    }

    private void loadPlayerFlags() {
        ConfigurationSection section = getConfig().getConfigurationSection("players");
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            UUID uuid = UUID.fromString(key);
            boolean enabled = section.getBoolean(key);
            playerProxyEnabled.put(uuid, enabled);
        }
    }

    public void togglePlayerFlag(UUID uuid) {
        boolean newValue = !playerProxyEnabled.getOrDefault(uuid, false);

        playerProxyEnabled.put(uuid, newValue);

        getConfig().set("players." + uuid.toString(), newValue);
        saveConfig();
    }

    public LiteralCommandNode<CommandSourceStack> createVoiceHostToggleCommand(String commandName) {
        return Commands.literal(commandName).then(Commands.literal("toggle").executes(ctx -> {
            CommandSourceStack source = ctx.getSource();
            Entity executor = source.getExecutor();

            if (!(executor instanceof Player player)) {
                source.getSender().sendPlainMessage("Only players can toggle this feature.");
                return Command.SINGLE_SUCCESS;
            }

            togglePlayerFlag(player.getUniqueId());

            boolean enabled = playerProxyEnabled.getOrDefault(player.getUniqueId(), false);

            player.sendMessage(Component.text("VoiceHost proxy is now " + (enabled ? "ENABLED" : "DISABLED")));

            return Command.SINGLE_SUCCESS;
        })).build();
    }


}
