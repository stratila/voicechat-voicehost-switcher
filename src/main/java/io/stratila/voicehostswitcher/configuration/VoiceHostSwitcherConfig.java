package io.stratila.voicehostswitcher.configuration;

import io.stratila.voicehostswitcher.VoiceHostSwitcherPlugin;
import io.stratila.voicehostswitcher.configuration.objects.PlayerData;
import io.stratila.voicehostswitcher.configuration.objects.ProxyEntry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.player.PlayerEvent;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;


public class VoiceHostSwitcherConfig {

    private final VoiceHostSwitcherPlugin plugin;

    private final List<PlayerData> players;

    private final List<ProxyEntry> proxies;

    public VoiceHostSwitcherConfig(VoiceHostSwitcherPlugin plugin) {
        this.plugin = plugin;
        this.players = new ArrayList<>();
        this.proxies = new ArrayList<>();

    }

    public void loadFromConfig() {
        loadPlayers();
        loadProxies();
    }


    public void createPlayerData(PlayerEvent playerEvent) {
        UUID playerUuid = playerEvent.getPlayer().getUniqueId();
        String playerName = playerEvent.getPlayer().getName();
        File playerFile = new File(plugin.getDataFolder(), "players/" + playerUuid + ".yml");
        YamlConfiguration playerConfig = YamlConfiguration.loadConfiguration(playerFile);
        // If file doesn't exist, create it with default values
        if (!playerFile.exists()) {
            playerConfig.set("uuid", playerUuid.toString());
            playerConfig.set("name", playerName);
            playerConfig.set("proxy-enabled", true); // default value

            // Save into memory
            players.add(new PlayerData(playerUuid, playerName, true));

            try {
                playerConfig.save(playerFile);
                plugin.getLogger().info("Created player data file for " + playerName + " (" + playerUuid + ")");
            } catch (Exception e) {
                plugin.getLogger().severe("Failed to save player data for " + playerName + " (" + playerUuid + "): "
                                                  + e.getMessage());
            }
        }
    }

    public PlayerData getPlayerData(UUID playerUuid) {
        for (PlayerData playerData : players) {
            if (playerData.getUuid().equals(playerUuid)) {
                return playerData;
            }
        }
        return null;
    }

    public void syncPlayers() {
        int syncedCount = 0;

        for (PlayerData playerData : players) {
            if (!playerData.isDirty()) {
                continue;
            }

            File playerFile = new File(plugin.getDataFolder(), "players/" + playerData.getUuid() + ".yml");
            YamlConfiguration playerConfig = YamlConfiguration.loadConfiguration(playerFile);
            playerConfig.set("uuid", playerData.getUuid().toString());
            playerConfig.set("name", playerData.getName());
            playerConfig.set("proxy-enabled", playerData.isFeatureEnabled());

            try {
                playerConfig.save(playerFile);
                playerData.markClean();
                syncedCount++;
            } catch (IOException e) {
                plugin.getLogger()
                      .severe("Failed to sync player data for " + playerData.getName() + " (" + playerData.getUuid()
                                      + "): " + e.getMessage());
            }
        }

        if (syncedCount > 0) {
            plugin.getLogger().info("Synced " + syncedCount + " player data file(s) to disk");
        }
    }

    private void loadPlayers() {
        File playersFolder = new File(plugin.getDataFolder(), "players");

        if (!playersFolder.exists() || !playersFolder.isDirectory()) {
            plugin.getLogger().info("No players folder found, skipping player data loading");
            return;
        }

        File[] playerFiles = playersFolder.listFiles((dir, name) -> name.endsWith(".yml"));

        if (playerFiles == null || playerFiles.length == 0) {
            plugin.getLogger().info("No player data files found");
            return;
        }
        players.clear();
        int loadedCount = 0;
        for (File playerFile : playerFiles) {
            try {
                YamlConfiguration playerConfig = YamlConfiguration.loadConfiguration(playerFile);

                // Extract UUID from filename (remove .yml extension)
                String fileName = playerFile.getName();
                UUID playerUuid = UUID.fromString(fileName.substring(0, fileName.length() - 4));

                // Read player data
                boolean proxyEnabled = playerConfig.getBoolean("proxy-enabled", true);
                String playerName = playerConfig.getString("name", "Unknown");

                players.add(new PlayerData(playerUuid, playerName, proxyEnabled));
                loadedCount++;
                plugin.getLogger().fine("Loaded player data for " + playerName + " (" + playerUuid + ")");

            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Invalid UUID in filename: " + playerFile.getName());
            } catch (Exception e) {
                plugin.getLogger()
                      .warning("Failed to load player data from " + playerFile.getName() + ": " + e.getMessage());
            }

        }
        plugin.getLogger().info("Loaded player data for " + loadedCount + " players");
    }

    private void loadProxies() {
        File proxiesFile = new File(plugin.getDataFolder(), "proxies.yml");

        if (!proxiesFile.exists()) {
            plugin.getLogger().info("No proxies.yml found, skipping proxy loading");
            return;
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(proxiesFile);
        ConfigurationSection section = yaml.getConfigurationSection("proxies");

        if (section == null) {
            plugin.getLogger().info("No 'proxies' section found in proxies.yml");
            return;
        }

        proxies.clear();
        int loadedCount = 0;
        ProxyEntry defaultProxy = null;
        for (String proxyKey : section.getKeys(false)) {
            try {
                ConfigurationSection proxySection = section.getConfigurationSection(proxyKey);
                if (proxySection == null) {
                    plugin.getLogger().warning("Invalid proxy entry: " + proxyKey);
                    continue;
                }

                String host = proxySection.getString("host");
                boolean isDefault = proxySection.getBoolean("default", false);
                List<String> countries = proxySection.getStringList("countries");

                ProxyEntry entry = new ProxyEntry(proxyKey, host, isDefault, countries);

                if (isDefault) {
                    if (defaultProxy != null) {
                        throw new IllegalStateException(
                                "Only one default proxy is allowed. '" + proxyKey + "' conflicts with '"
                                        + defaultProxy.getName() + "'");
                    }
                    defaultProxy = entry;
                }

                proxies.add(entry);
                loadedCount++;
                plugin.getLogger().fine("Loaded proxy: " + entry);

            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Failed to load proxy '" + proxyKey + "': " + e.getMessage());
            } catch (IllegalStateException e) {
                plugin.getLogger().severe(e.getMessage());
                return;
            }
        }

        plugin.getLogger().info("Loaded " + loadedCount + " proxy entries from proxies.yml");
    }

    public ProxyEntry getProxyEntry(String name) {
        for (ProxyEntry proxy : proxies) {
            if (proxy.getName().equalsIgnoreCase(name)) {
                return proxy;
            }
        }
        return null;
    }

    public List<ProxyEntry> getProxies() {
        return proxies;
    }

    public ProxyEntry getDefaultProxy() {
        for (ProxyEntry proxy : proxies) {
            if (proxy.isDefault()) {
                return proxy;
            }
        }
        return null;
    }
}