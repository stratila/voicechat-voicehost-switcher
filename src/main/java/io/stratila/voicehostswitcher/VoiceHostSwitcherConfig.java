package io.stratila.voicehostswitcher;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import javax.annotation.Nullable;
import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;


public record VoiceHostSwitcherConfig(Map<UUID, Boolean> playerProxyEnabled, Map<String, List<String>> proxyCountries,
                                      String defaultProxy) {

    public static VoiceHostSwitcherConfig generateFromPluginConfigs(JavaPlugin plugin) {
        plugin.saveDefaultConfig();

        Map<String, List<String>> proxyCountries = new HashMap<>();
        Map<UUID, Boolean> playerProxyEnabled = new HashMap<>();

        String defaultProxy = loadDefaultProxy(plugin);
        loadProxyCountries(plugin, proxyCountries);
        loadPlayerFlags(plugin, playerProxyEnabled);

        return new VoiceHostSwitcherConfig(playerProxyEnabled, proxyCountries, defaultProxy);
    }

    public void createPlayerFlag(JavaPlugin plugin, UUID playerUniqueId) {

        Boolean enabled;
        if (playerProxyEnabled != null) {
            enabled = playerProxyEnabled.get(playerUniqueId);
            // TODO: check for null
            plugin.getLogger()
                  .info("Voice host proxy feature is set to enabled=" + enabled + " for player " + playerUniqueId + ". No need to create a flag in the configuration.");

            // If null, enable by default
            if (enabled == null) {
                enabled = true; // default value
                plugin.getConfig().set("players." + playerUniqueId, true);
                plugin.saveConfig();
                // Save value to the memory
                playerProxyEnabled.put(playerUniqueId, enabled);
                plugin.getLogger()
                      .info("Voice host proxy feature is set to enabled=" + enabled + " for player " + playerUniqueId + ". Created a new record in the configuration.");
            }
        }
    }

    public void togglePlayerFlag(JavaPlugin plugin, UUID playerUniqueId) {
        Boolean newValue = !playerProxyEnabled.getOrDefault(playerUniqueId, false);
        playerProxyEnabled.put(playerUniqueId, newValue);

        plugin.getConfig().set("players." + playerUniqueId.toString(), newValue);
        plugin.saveConfig();
    }


    private static @Nullable String loadDefaultProxy(JavaPlugin plugin) {
        File file = new File(plugin.getDataFolder(), "proxies.yml");
        if (!file.exists()) {
            plugin.saveResource("proxies.yml", false);
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        String defaultProxy = yaml.getString("proxies.default", null);

        plugin.getLogger().info("Loaded default proxy " + defaultProxy);
        return defaultProxy;
    }


    private static void loadProxyCountries(JavaPlugin plugin, Map<String, List<String>> proxyCountries) {

        File file = new File(plugin.getDataFolder(), "proxies.yml");
        if (!file.exists()) return;

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = yaml.getConfigurationSection("proxies");

        if (section == null) return;

        for (String proxyKey : section.getKeys(false)) {
            if (proxyKey.equalsIgnoreCase("default")) continue;

            List<String> countries = section.getStringList(proxyKey);
            proxyCountries.put(proxyKey, countries);
        }

        plugin.getLogger().info("Loaded " + proxyCountries.size() + " proxy entries from proxies.yml");
    }


    public static void loadPlayerFlags(JavaPlugin plugin, Map<UUID, Boolean> playerProxyEnabled) {
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("players");
        if (section == null) return;

        for (String key : section.getKeys(false)) {
            UUID uuid = UUID.fromString(key);
            boolean enabled = section.getBoolean(key);
            playerProxyEnabled.put(uuid, enabled);
        }

        plugin.getLogger().info("Loaded toggle flag for " + playerProxyEnabled.size() + " players");
    }
}