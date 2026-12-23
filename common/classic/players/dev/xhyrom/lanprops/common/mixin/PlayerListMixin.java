package dev.xhyrom.lanprops.common.mixin;

import com.mojang.authlib.GameProfile;
import dev.xhyrom.lanprops.common.accessors.CustomIntegratedServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.players.PlayerList;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
    @Shadow @Final protected int maxPlayers;
    @Shadow @Final private MinecraftServer server;

    @Redirect(method = {"canPlayerLogin", "getMaxPlayers"},
            at = @At(value = "FIELD", target = "Lnet/minecraft/server/players/PlayerList;maxPlayers:I", opcode = Opcodes.GETFIELD))
    private int lan_properties$maxPlayers(PlayerList self) {
        if (server instanceof CustomIntegratedServer lan && lan.lan_properties$settings() != null) {
            return lan.lan_properties$properties().maxPlayers;
        }
        return maxPlayers;
    }

    // The host must not be locked out of their own world by white-list=true.
    @Inject(method = "isWhiteListed", at = @At("HEAD"), cancellable = true)
    private void lan_properties$owner(GameProfile player, CallbackInfoReturnable<Boolean> cir) {
        if (server instanceof CustomIntegratedServer && server.isSingleplayerOwner(player)) cir.setReturnValue(true);
    }
}
