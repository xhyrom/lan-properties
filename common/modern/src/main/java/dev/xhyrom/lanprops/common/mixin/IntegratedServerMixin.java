package dev.xhyrom.lanprops.common.mixin;

import dev.xhyrom.lanprops.common.AbstractLanPropertiesClient;
import dev.xhyrom.lanprops.common.LanServer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.server.dedicated.DedicatedServerSettings;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.LevelResource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Properties;

@Mixin(IntegratedServer.class)
public abstract class IntegratedServerMixin implements LanServer {
    @Unique private DedicatedServerSettings lan_properties$settings;

    @Override
    public DedicatedServerSettings lan_properties$settings() {
        return lan_properties$settings;
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void lan_properties$load(CallbackInfo ci) {
        var server = (IntegratedServer) (Object) this;
        var file = server.getWorldPath(LevelResource.ROOT).resolve("server.properties");
        boolean fresh = Files.notExists(file);
        lan_properties$settings = new DedicatedServerSettings(file);
        Properties values = new Properties();
        values.putAll(lan_properties$values());
        values.putIfAbsent("hybrid-mode", "true");
        if (fresh) {
            // Keep singleplayer behaviour instead of the dedicated server defaults.
            values.setProperty("allow-flight", "true");
            values.setProperty("enforce-secure-profile", "false");
            values.setProperty("max-players", "8");
            values.setProperty("op-permission-level", "2");
            values.setProperty("pause-when-empty-seconds", "0");
            // On by default since 26.3, which would turn away every LAN guest.
            values.setProperty("white-list", "false");
        }
        lan_properties$settings.update(previous -> new DedicatedServerProperties(values));
    }

    @Inject(method = "initServer", at = @At("RETURN"))
    private void lan_properties$start(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) lan_properties$apply();
    }

    // 26.2+ has two publishServer overloads and the LAN screens call the shorter one.
    @Inject(method = "publishServer*", at = @At("HEAD"))
    private void lan_properties$publish(CallbackInfoReturnable<Boolean> cir) {
        lan_properties$apply();
    }

    @Override
    public void lan_properties$apply() {
        var server = (IntegratedServer) (Object) this;
        DedicatedServerProperties config = lan_properties$config();
        server.setUsesAuthentication(config.onlineMode);
        server.setPreventProxyConnections(config.preventProxyConnections);
        // Vanilla names the world itself, so only a customised motd replaces that.
        if (!"A Minecraft Server".equals(config.motd.get())) server.setMotd(config.motd.get());
        server.setPlayerIdleTimeout(config.playerIdleTimeout.get());
        server.setEnforceWhitelist(config.enforceWhitelist.get());
        if (config.whiteList.get()) {
            // Only dedicated servers read whitelist.json, and /whitelist does not exist in LAN worlds.
            try {
                server.getPlayerList().getWhiteList().load();
            } catch (IOException e) {
                AbstractLanPropertiesClient.LOGGER.warn(e, "Failed to load whitelist.json");
            }
        }
        server.setUsingWhitelist(config.whiteList.get());
    }

    @Inject(method = "publishServer*", at = @At("RETURN"))
    private void lan_properties$rememberPort(CallbackInfoReturnable<Boolean> cir) {
        int port = ((IntegratedServer) (Object) this).getPort();
        if (cir.getReturnValueZ() && port > 0) {
            lan_properties$values().setProperty("server-port", Integer.toString(port));
            lan_properties$settings.forceSave();
        }
    }

    @Inject(method = "getRateLimitPacketsPerSecond", at = @At("HEAD"), cancellable = true)
    private void lan_properties$rateLimit(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(lan_properties$config().rateLimitPacketsPerSecond);
    }

    @Inject(method = "getMaxPlayers", at = @At("HEAD"), cancellable = true)
    private void lan_properties$maxPlayers(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(lan_properties$config().maxPlayers.get());
    }

    @Inject(method = "getScaledTrackingDistance", at = @At("HEAD"), cancellable = true)
    private void lan_properties$tracking(int distance, CallbackInfoReturnable<Integer> cir) {
        int percentage = lan_properties$config().entityBroadcastRangePercentage.get();
        // 100 is the default: leave the client's own entity distance option in charge.
        if (percentage != 100) cir.setReturnValue(percentage * distance / 100);
    }

    @Inject(method = "getForcedGameType", at = @At("HEAD"), cancellable = true)
    private void lan_properties$forceGameMode(CallbackInfoReturnable<GameType> cir) {
        if (lan_properties$config().forceGameMode.get()) {
            cir.setReturnValue(((IntegratedServer) (Object) this).getWorldData().getGameType());
        }
    }

    @Inject(method = "shouldRconBroadcast", at = @At("HEAD"), cancellable = true)
    private void lan_properties$rcon(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(lan_properties$config().broadcastRconToOps);
    }

    @Inject(method = "shouldInformAdmins", at = @At("HEAD"), cancellable = true)
    private void lan_properties$admins(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(lan_properties$config().broadcastConsoleToOps);
    }
}
