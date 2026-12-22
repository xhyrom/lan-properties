package dev.xhyrom.lanprops.common.mixin;

import dev.xhyrom.lanprops.common.LanServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
    @Shadow @Final private MinecraftServer server;

    // The host must not be locked out of their own world by white-list=true.
    @Inject(method = "isWhiteListed", at = @At("HEAD"), cancellable = true)
    private void lan_properties$owner(NameAndId player, CallbackInfoReturnable<Boolean> cir) {
        if (server instanceof LanServer && server.isSingleplayerOwner(player)) cir.setReturnValue(true);
    }
}
