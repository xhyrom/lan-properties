package dev.xhyrom.lanprops.common.mixin;

import dev.xhyrom.lanprops.common.screens.PropertiesScreen;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ShareToLanScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShareToLanScreen.class)
public abstract class ShareToLanScreenMixin extends Screen {
    @Shadow private int port;
    @Shadow private EditBox portEdit;
    @Unique private String lan_properties$typedPort;

    protected ShareToLanScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("HEAD"))
    private void lan_properties$init(CallbackInfo ci) {
        lan_properties$typedPort = portEdit == null ? "" : portEdit.getValue();
        if (lan_properties$typedPort.isEmpty()) port = PropertiesScreen.preferredPort(port);
        addRenderableWidget(PropertiesScreen.button(this));
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void lan_properties$restorePort(CallbackInfo ci) {
        if (!lan_properties$typedPort.isEmpty()) portEdit.setValue(lan_properties$typedPort);
    }
}
