package io.stratila.voicehostswitcher;

import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.VoiceHostEvent;
import de.maxhenkel.voicechat.api.ServerPlayer;
import io.stratila.voicehostswitcher.configuration.VoiceHostSwitcherConfig;
import io.stratila.voicehostswitcher.configuration.objects.PlayerData;
import io.stratila.voicehostswitcher.configuration.objects.ProxyEntry;

import java.util.logging.Logger;

public class VoicechatVoiceHostSwitcherPlugin implements VoicechatPlugin {

    private final VoiceHostSwitcherConfig config;
    private final Logger logger;

    public VoicechatVoiceHostSwitcherPlugin(VoiceHostSwitcherConfig config, Logger logger) {
        this.config = config;
        this.logger = logger;
    }

    /**
     * @return the unique ID for this voice chat plugin
     */
    @Override
    public String getPluginId() {
        return VoiceHostSwitcherPlugin.PLUGIN_ID;
    }

    /**
     * Called when the voice chat initializes the plugin.
     *
     * @param api the voice chat API
     */
    @Override
    public void initialize(VoicechatApi api) {
        logger.info("Initialize VoicechatVoiceHostSwitcherPlugin");
    }

    /**
     * Called once by the voice chat to register all events.
     *
     * @param registration the event registration
     */
    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(VoiceHostEvent.class, this::onVoiceHostEvent);
    }

    /**
     *
     * @param event VoiceHostEvent object
     */
    private void onVoiceHostEvent(VoiceHostEvent event) {
        ProxyEntry defaultProxy = config.getDefaultProxy();
        if (defaultProxy == null) {
            logger.info("No default proxy configured. Using voicechat default voice host: " + event.getVoiceHost());
            return;
        }

        ServerPlayer serverPlayer = event.getPlayer();
        PlayerData playerData = config.getPlayerData(serverPlayer.getUuid());

        if (playerData == null) {
            logger.warning("No player data found for player UUID: " + serverPlayer.getUuid());
            return;
        }

        boolean enabled = playerData.isFeatureEnabled();
        if (!enabled) {
            logger.info("Voice host feature disabled for " + playerData.getName() + " (" + playerData.getUuid()
                                + "). Using voicechat default voice host: " + event.getVoiceHost());
            return;
        }

        event.setVoiceHost(defaultProxy.getHost());
        logger.info(
                "Assigned proxy voice host " + defaultProxy.getName() + " (" + defaultProxy.getHost() + ") to player "
                        + playerData.getName() + " (" + playerData.getUuid() + ")");
    }


}
