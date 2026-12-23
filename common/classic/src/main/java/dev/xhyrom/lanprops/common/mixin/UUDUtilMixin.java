package dev.xhyrom.lanprops.common.mixin;

import dev.xhyrom.lanprops.common.accessors.CustomIntegratedServer;
import dev.xhyrom.lanprops.common.hybrid.HybridMode;
import net.minecraft.client.Minecraft;
import net.minecraft.core.UUIDUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(UUIDUtil.class)
public class UUDUtilMixin {
    @Inject(method = "createOfflinePlayerUUID", at = @At("HEAD"), cancellable = true)
    private static void createOfflinePlayerUUID(String name, CallbackInfoReturnable<UUID> cir) {
        Minecraft client = Minecraft.getInstance();
        if (client == null || !(client.getSingleplayerServer() instanceof CustomIntegratedServer server)) return;
        var properties = server.lan_properties$customProperties();
        if (properties.lan_properties$onlineMode() || !properties.lan_properties$hybridMode()) return;

        final UUID uuid = HybridMode.onlinePlayerUuid(name);
        if (uuid != null) {
            cir.setReturnValue(uuid);
            cir.cancel();
        }
    }
}
