package io.stratila.voicehostswitcher.configuration.objects;

import java.util.UUID;

public class PlayerData {

    private final UUID uuid;
    private String name;
    private boolean featureEnabled;
    private boolean dirty;

    public PlayerData(UUID uuid, String name, boolean featureEnabled) {
        this.uuid = uuid;
        this.name = name;
        this.featureEnabled = featureEnabled;
        this.dirty = false;
    }

    public UUID getUuid() {
        return uuid;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (!this.name.equals(name)) {
            this.name = name;
            this.dirty = true;
        }
    }

    public boolean isFeatureEnabled() {
        return featureEnabled;
    }

    public void setFeatureEnabled(boolean featureEnabled) {
        if (this.featureEnabled != featureEnabled) {
            this.featureEnabled = featureEnabled;
            this.dirty = true;
        }
    }

    public void toggleFeature() {
        this.featureEnabled = !this.featureEnabled;
        this.dirty = true;
    }

    public boolean isDirty() {
        return dirty;
    }

    public void markClean() {
        this.dirty = false;
    }

    @Override
    public String toString() {
        return "PlayerData{uuid=" + uuid + ", name='" + name + "', featureEnabled=" + featureEnabled + "}";
    }
}

