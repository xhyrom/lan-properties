package dev.xhyrom.lanprops.common.mixin;

import dev.xhyrom.lanprops.common.screens.PropertiesScreen;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.WorldOptionsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldOptionsScreen.class)
public abstract class WorldOptionsScreenMixin extends Screen {
    @Shadow private int port;
    @Shadow private EditBox portEdit;

    protected WorldOptionsScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("HEAD"))
    private void lan_properties$init(CallbackInfo ci) {
        if (minecraft.getSingleplayerServer() == null) return;
        addRenderableWidget(PropertiesScreen.button(this));
    }

    // Returning from Properties reuses the widgets. Only refresh the default, never typed text.
    @Inject(method = "repositionElements", at = @At("HEAD"))
    private void lan_properties$refreshPort(CallbackInfo ci) {
        if (portEdit == null || !portEdit.getValue().isEmpty()) return;
        port = PropertiesScreen.preferredPort(port);
        if (portEdit.active) portEdit.setHint(Component.literal(Integer.toString(port)));
    }
}
