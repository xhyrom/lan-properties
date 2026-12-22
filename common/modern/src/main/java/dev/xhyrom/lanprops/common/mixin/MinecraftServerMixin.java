package dev.xhyrom.lanprops.common.mixin;

import dev.xhyrom.lanprops.common.LanServer;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
    @Inject(method = "allowFlight", at = @At("HEAD"), cancellable = true)
    private void lan_properties$flight(CallbackInfoReturnable<Boolean> cir) {
        if (this instanceof LanServer s) cir.setReturnValue(s.lan_properties$config().allowFlight.get());
    }

    @Inject(method = "enforceSecureProfile", at = @At("HEAD"), cancellable = true)
    private void lan_properties$secure(CallbackInfoReturnable<Boolean> cir) {
        if (this instanceof LanServer s) {
            var config = s.lan_properties$config();
            cir.setReturnValue(config.onlineMode && config.enforceSecureProfile
                    && ((MinecraftServer) (Object) this).services().canValidateProfileKeys());
        }
    }

    @Inject(method = "repliesToStatus", at = @At("HEAD"), cancellable = true)
    private void lan_properties$status(CallbackInfoReturnable<Boolean> cir) {
        if (this instanceof LanServer s) cir.setReturnValue(s.lan_properties$config().enableStatus.get());
    }

    @Inject(method = "hidesOnlinePlayers", at = @At("HEAD"), cancellable = true)
    private void lan_properties$hidePlayers(CallbackInfoReturnable<Boolean> cir) {
        if (this instanceof LanServer s) cir.setReturnValue(s.lan_properties$config().hideOnlinePlayers.get());
    }

    @Inject(method = "logIPs", at = @At("HEAD"), cancellable = true)
    private void lan_properties$logIPs(CallbackInfoReturnable<Boolean> cir) {
        if (this instanceof LanServer s) cir.setReturnValue(s.lan_properties$config().logIPs);
    }

    @Inject(method = "getCompressionThreshold", at = @At("HEAD"), cancellable = true)
    private void lan_properties$compression(CallbackInfoReturnable<Integer> cir) {
        if (this instanceof LanServer s) cir.setReturnValue(s.lan_properties$config().networkCompressionThreshold);
    }

    @Inject(method = "getAbsoluteMaxWorldSize", at = @At("HEAD"), cancellable = true)
    private void lan_properties$worldSize(CallbackInfoReturnable<Integer> cir) {
        if (this instanceof LanServer s) cir.setReturnValue(s.lan_properties$config().maxWorldSize);
    }

    @Inject(method = "getMaxChainedNeighborUpdates", at = @At("HEAD"), cancellable = true)
    private void lan_properties$neighborUpdates(CallbackInfoReturnable<Integer> cir) {
        if (this instanceof LanServer s) cir.setReturnValue(s.lan_properties$config().maxChainedNeighborUpdates);
    }

    @Inject(method = "getServerResourcePack", at = @At("HEAD"), cancellable = true)
    private void lan_properties$pack(CallbackInfoReturnable<Optional<MinecraftServer.ServerResourcePackInfo>> cir) {
        if (this instanceof LanServer s) cir.setReturnValue(s.lan_properties$config().serverResourcePackInfo);
    }

    @Inject(method = "acceptsTransfers", at = @At("HEAD"), cancellable = true)
    private void lan_properties$transfers(CallbackInfoReturnable<Boolean> cir) {
        if (this instanceof LanServer s) cir.setReturnValue(s.lan_properties$config().acceptsTransfers.get());
    }

    @Inject(method = "pauseWhenEmptySeconds", at = @At("HEAD"), cancellable = true)
    private void lan_properties$pause(CallbackInfoReturnable<Integer> cir) {
        if (this instanceof LanServer s) cir.setReturnValue(s.lan_properties$config().pauseWhenEmptySeconds.get());
    }
}
