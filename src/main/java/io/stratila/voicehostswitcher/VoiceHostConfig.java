package io.stratila.voicehostswitcher;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record VoiceHostConfig(Map<UUID, Boolean> playerProxyEnabled, Map<String, List<String>> proxyCountries, String defaultProxy) {
}