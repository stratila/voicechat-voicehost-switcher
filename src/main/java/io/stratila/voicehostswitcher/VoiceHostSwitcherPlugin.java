package io.stratila.voicehostswitcher;

import de.maxhenkel.voicechat.api.BukkitVoicechatService;
import io.stratila.voicehostswitcher.configuration.VoiceHostSwitcherConfig;
import io.stratila.voicehostswitcher.commands.VoiceHostSwitcherCommand;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import net.ess3.api.IEssentials;
import com.earth2me.essentials.User;

import javax.annotation.Nullable;
import java.io.File;

public final class VoiceHostSwitcherPlugin extends JavaPlugin implements Listener {

	public static final String PLUGIN_ID = "voicehostswitcher";

	// VoiceHostConfig data
	@Nullable private VoiceHostSwitcherConfig voiceHostConfig;

	@Nullable private VoicechatVoiceHostSwitcherPlugin voicechatPlugin;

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
		VoiceHostSwitcherCommand vhsCommand = new VoiceHostSwitcherCommand(this);
		PluginCommand command = getCommand("voicehostswitcher");
		if (command != null) {
			command.setExecutor(vhsCommand);
			command.setTabCompleter(vhsCommand);
			getLogger().info("Successfully registered custom commands");
		} else {
			getLogger().severe("Failed to register commands - command 'voicehostswitcher' not found in plugin.yml");
		}
	}

	@Override
	public void onDisable() {
		// Sync any modified player data to disk
		if (voiceHostConfig != null) {
			voiceHostConfig.syncPlayers();
			getLogger().info("Successfully saved players' configuration data");
		}

		if (voicechatPlugin != null) {
			getServer().getServicesManager().unregister(voicechatPlugin);
			getLogger().info("Successfully unregistered VoiceHostSwitcher plugin");
		}
	}

	@EventHandler
	public void onPlayerJoin(PlayerJoinEvent event) {
		IEssentials ess = (IEssentials) Bukkit.getPluginManager().getPlugin("Essentials");
		if (voiceHostConfig != null) {
			voiceHostConfig.createPlayerData(event);
			Bukkit.getScheduler().runTaskAsynchronously(this, () -> {
				if (ess != null) {
					User user = ess.getUser(event.getPlayer());
					String geoLocation = user.getGeoLocation();
                    getLogger().info("Player " + user.getLocation() + " joined the game");
					voiceHostConfig.setPlayerCountry(event.getPlayer().getUniqueId(), geoLocation);
				}
			});
		}
	}

	@Nullable public VoiceHostSwitcherConfig getVoiceHostConfig() {
		return voiceHostConfig;
	}

}
