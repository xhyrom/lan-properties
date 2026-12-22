package dev.xhyrom.lanprops.common.mixin;

import dev.xhyrom.lanprops.common.LanServer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(IntegratedServer.class)
public abstract class PermissionMixin implements LanServer {
    @Inject(method = "operatorUserPermissions", at = @At("HEAD"), cancellable = true)
    private void lan_properties$operator(CallbackInfoReturnable<LevelBasedPermissionSet> cir) {
        cir.setReturnValue(lan_properties$config().opPermissions.get());
    }

    @Inject(method = "getFunctionCompilationPermissions()Lnet/minecraft/server/permissions/LevelBasedPermissionSet;",
            at = @At("HEAD"), cancellable = true)
    private void lan_properties$functions(CallbackInfoReturnable<LevelBasedPermissionSet> cir) {
        cir.setReturnValue(lan_properties$config().functionPermissions);
    }

    @Inject(method = "useNativeTransport", at = @At("HEAD"), cancellable = true)
    private void lan_properties$transport(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(lan_properties$config().useNativeTransport);
    }
}
