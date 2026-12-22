package dev.xhyrom.lanprops.common.mixin;

import dev.xhyrom.lanprops.common.LanServer;
import dev.xhyrom.lanprops.common.hybrid.HybridMode;
import net.minecraft.client.Minecraft;
import net.minecraft.core.UUIDUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

@Mixin(UUIDUtil.class)
public class UUIDUtilMixin {
    @Inject(method = "createOfflinePlayerUUID", at = @At("HEAD"), cancellable = true)
    private static void lan_properties$hybrid(String name, CallbackInfoReturnable<UUID> cir) {
        Minecraft client = Minecraft.getInstance();
        if (client == null || !(client.getSingleplayerServer() instanceof LanServer server)) return;
        if (server.lan_properties$config().onlineMode
                || !Boolean.parseBoolean(server.lan_properties$values().getProperty("hybrid-mode"))) return;
        UUID uuid = HybridMode.onlinePlayerUuid(name);
        if (uuid != null) cir.setReturnValue(uuid);
    }
}
