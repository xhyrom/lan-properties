package dev.xhyrom.lanprops.common.mixin;

import dev.xhyrom.lanprops.common.accessors.CustomDedicatedServerProperties;
import dev.xhyrom.lanprops.common.accessors.CustomIntegratedServer;
import dev.xhyrom.lanprops.common.screens.PropertiesScreen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ShareToLanScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.HttpUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShareToLanScreen.class)
public class ShareToLanScreenMixin extends Screen {
    @Unique
    private static final Component LAN_PROPERTIES = Component.translatable("lan_properties.gui.properties");

    @Shadow private int port;
    @Shadow private EditBox portEdit;
    @Unique private String lan_properties$typedPort;

    protected ShareToLanScreenMixin(Component component) {
        super(component);
    }

    @Inject(method = "init", at = @At("HEAD"))
    public void onInit(CallbackInfo ci) {
        assert this.minecraft != null;
        final CustomIntegratedServer server = (CustomIntegratedServer) this.minecraft.getSingleplayerServer();

        assert server != null;
        final CustomDedicatedServerProperties properties = server.lan_properties$customProperties();

        lan_properties$typedPort = portEdit == null ? "" : portEdit.getValue();
        int preferred = properties.lan_properties$serverPort();
        if (lan_properties$typedPort.isEmpty() && preferred >= 1024 && preferred <= 65535 && HttpUtil.isPortAvailable(preferred))
            this.port = preferred;

        this.addRenderableWidget(
                Button.builder(LAN_PROPERTIES, (btn) -> this.minecraft.setScreen(new PropertiesScreen(this)))
                        .bounds(8, 6, 90, 20)
                        .build()
        );
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void lan_properties$restorePort(CallbackInfo ci) {
        if (!lan_properties$typedPort.isEmpty()) portEdit.setValue(lan_properties$typedPort);
    }
}
