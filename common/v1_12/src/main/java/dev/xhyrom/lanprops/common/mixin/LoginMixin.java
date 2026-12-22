package dev.xhyrom.lanprops.common.mixin;

import com.mojang.authlib.GameProfile;
import dev.xhyrom.lanprops.common.accessors.CustomDedicatedServerProperties;
import dev.xhyrom.lanprops.common.accessors.CustomIntegratedServer;
import dev.xhyrom.lanprops.common.hybrid.HybridMode;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.login.client.CPacketLoginStart;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.NetHandlerLoginServer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(NetHandlerLoginServer.class)
public abstract class LoginMixin {
    @Shadow @Final private MinecraftServer server;
    @Shadow @Final public NetworkManager networkManager;

    @Unique
    private volatile UUID lan_properties$onlineUuid;

    // Runs on the network thread, so the lookup does not stall the server.
    @Inject(method = "processLoginStart", at = @At("HEAD"))
    private void lan_properties$lookup(CPacketLoginStart packet, CallbackInfo ci) {
        if (this.networkManager.isLocalChannel() || !(this.server instanceof CustomIntegratedServer)) return;
        CustomDedicatedServerProperties properties = ((CustomIntegratedServer) this.server).lan_properties$customProperties();
        if (properties.lan_properties$onlineMode() || !properties.lan_properties$hybridMode()) return;
        this.lan_properties$onlineUuid = HybridMode.onlinePlayerUuid(packet.getProfile().getName());
    }

    @Inject(method = "getOfflineProfile", at = @At("RETURN"), cancellable = true)
    private void lan_properties$hybrid(GameProfile original, CallbackInfoReturnable<GameProfile> cir) {
        UUID uuid = this.lan_properties$onlineUuid;
        if (uuid != null) cir.setReturnValue(new GameProfile(uuid, original.getName()));
    }
}
