package dev.xhyrom.lanprops.common;

import dev.xhyrom.lanprops.common.mixin.SettingsAccessor;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.server.dedicated.DedicatedServerSettings;

import java.util.Properties;

public interface LanServer {
    DedicatedServerSettings lan_properties$settings();

    /** Pushes the parsed settings into the running server. */
    void lan_properties$apply();

    default DedicatedServerProperties lan_properties$config() {
        return lan_properties$settings().getProperties();
    }

    default Properties lan_properties$values() {
        return ((SettingsAccessor) lan_properties$config()).lan_properties$values();
    }
}
