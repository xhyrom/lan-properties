package dev.xhyrom.lanprops.common;

import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.server.players.PlayerList;

import java.io.IOException;

public final class PlayerLimits {
    private PlayerLimits() {}

    public static void applyWhitelist(PlayerList players, DedicatedServerProperties config) {
        boolean enabled = config.whiteList.get();
        if (enabled) {
            // Only dedicated servers read whitelist.json, and /whitelist does not exist in LAN worlds.
            try {
                players.getWhiteList().load();
            } catch (IOException e) {
                AbstractLanPropertiesClient.LOGGER.warn(e, "Failed to load whitelist.json");
            }
        }
        players.setUsingWhiteList(enabled);
    }
}
