package dev.xhyrom.lanprops.common.mixin;

import dev.xhyrom.lanprops.common.LanServer;
import net.minecraft.client.server.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(IntegratedServer.class)
public abstract class PermissionMixin implements LanServer {
    @Inject(method = "operatorUserPermissionLevel", at = @At("HEAD"), cancellable = true)
    private void lan_properties$operator(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(lan_properties$config().opPermissionLevel.get());
    }

    @Inject(method = "getFunctionCompilationLevel", at = @At("HEAD"), cancellable = true)
    private void lan_properties$functions(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(lan_properties$config().functionPermissionLevel);
    }

    @Inject(method = "isEpollEnabled", at = @At("HEAD"), cancellable = true)
    private void lan_properties$transport(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(lan_properties$config().useNativeTransport);
    }
}
