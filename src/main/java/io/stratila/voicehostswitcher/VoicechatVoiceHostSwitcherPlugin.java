package io.stratila.voicehostswitcher;

import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.VoiceHostEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;
import java.net.URI;

public class VoicechatVoiceHostSwitcherPlugin implements VoicechatPlugin {

    public static final Logger LOGGER = LogManager.getLogger(VoiceHostSwitcherPlugin.PLUGIN_ID);
    private final VoiceHostSwitcherConfig voiceHostConfig;

    public VoicechatVoiceHostSwitcherPlugin(VoiceHostSwitcherConfig voiceHostConfig) {
        this.voiceHostConfig = voiceHostConfig;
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
        LOGGER.info("Initialize VoicechatVoiceHostSwitcherPlugin");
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
        if (voiceHostConfig.defaultProxy() == null) return;
        /*
        // TODO: Implement custom voice host selection based on the player's properties
        ServerPlayer serverPlayer = event.getPlayer();
        Player player = Bukkit.getPlayer(serverPlayer.getUuid());
        if (player == null || player.getAddress() == null) {
            return;
        }
        String clientIp = player.getAddress().getHostString();
        */

        event.setVoiceHost(voiceHostConfig.defaultProxy());
        LOGGER.debug("Assigned proxy voice host '{}'", voiceHostConfig.defaultProxy());
    }

    /**
     * a
     *
     * @param host host string to validate
     * @return valid host string or null
     */
    private static @Nullable String validate(@Nullable String host) {
        if (host == null || host.isBlank()) {
            return null;
        }

        try {
            new URI("voicechat://" + host);
            return host;
        } catch (Exception e) {
            LOGGER.warn("Invalid voice host configuration: {}", host, e);
            return null;
        }
    }


}
