package dev.xhyrom.lanprops.common.screens;

import dev.xhyrom.lanprops.common.LanServer;
import dev.xhyrom.lanprops.common.utils.PropertyValues;
import dev.xhyrom.lanprops.common.utils.StringUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.util.HttpUtil;
import net.minecraft.world.level.storage.LevelResource;

import java.util.Properties;
import java.util.Set;

public final class PropertiesScreen extends Screen {
    // Quilt loads no mod resources without QSL, which has no release for these versions.
    private static final Component TITLE = Component.translatableWithFallback("lan_properties.gui.properties", "Properties");
    private static final Component OPEN_WORLD = Component.translatableWithFallback("lan_properties.gui.open_world", "Open World Folder");
    // Only the keys the mixins honour; world rules belong to vanilla's own screens.
    private static final Set<String> SHOWN = Set.of(
            "accepts-transfers", "allow-flight", "broadcast-console-to-ops", "enable-status",
            "enforce-secure-profile", "enforce-whitelist", "entity-broadcast-range-percentage",
            "force-gamemode", "function-permission-level", "hide-online-players", "hybrid-mode", "log-ips",
            "max-chained-neighbor-updates", "max-players", "max-world-size", "motd",
            "network-compression-threshold", "online-mode", "op-permission-level", "pause-when-empty-seconds",
            "player-idle-timeout", "prevent-proxy-connections", "rate-limit", "require-resource-pack",
            "resource-pack", "resource-pack-id", "resource-pack-prompt", "resource-pack-sha1",
            "server-port", "use-native-transport", "white-list");
    private static final Set<String> NUMBERS = Set.of(
            "server-port", "player-idle-timeout", "pause-when-empty-seconds", "max-players",
            "entity-broadcast-range-percentage", "network-compression-threshold", "rate-limit",
            "max-chained-neighbor-updates", "max-world-size");
    private final Screen parent;
    private final LanServer server;
    private final Properties pending = new Properties();
    private HeaderAndFooterLayout layout;
    private ScrollableLayout scroll;

    private PropertiesScreen(Screen parent, LanServer server) {
        super(TITLE);
        this.parent = parent;
        this.server = server;
        pending.putAll(server.lan_properties$values());
    }

    public static int preferredPort(int fallback) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        if (!(server instanceof LanServer lan) || server.isPublished()) return fallback;
        String port = lan.lan_properties$values().getProperty("server-port");
        if (!PropertyValues.validNumber("server-port", port, int.class)) return fallback;
        int preferred = Integer.parseInt(port);
        return HttpUtil.isPortAvailable(preferred) ? preferred : fallback;
    }

    public static Button button(Screen parent) {
        return Button.builder(TITLE, button -> {
            Minecraft client = Minecraft.getInstance();
            if (client.getSingleplayerServer() instanceof LanServer server) {
                client.setScreenAndShow(new PropertiesScreen(parent, server));
            }
        }).bounds(8, 6, 90, 20).build();
    }

    @Override
    protected void init() {
        layout = new HeaderAndFooterLayout(this);
        layout.addTitleHeader(TITLE, font);
        var rows = LinearLayout.vertical().spacing(5);
        pending.stringPropertyNames().stream().sorted().forEach(key -> {
            if (!SHOWN.contains(key)) return;
            var row = rows.addChild(LinearLayout.horizontal().spacing(6));
            var label = Component.literal(StringUtils.kebabCaseToTitleCase(key));
            row.addChild(new StringWidget(154, 20, label, font)).setTooltip(Tooltip.create(Component.literal(key)));
            row.addChild(editor(key, label));
        });
        scroll = layout.addToContents(new ScrollableLayout(minecraft, rows, layout.getContentHeight()));
        var footer = layout.addToFooter(LinearLayout.horizontal().spacing(8));
        footer.addChild(Button.builder(OPEN_WORLD,
                button -> WorldFolder.open(minecraft.getSingleplayerServer().getWorldPath(LevelResource.ROOT))).build());
        footer.addChild(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).build());
        layout.visitWidgets(this::addRenderableWidget);
        repositionElements();
    }

    private AbstractWidget editor(String key, Component label) {
        String value = pending.getProperty(key);
        if ("true".equals(value) || "false".equals(value)) {
            return CycleButton.onOffBuilder(Boolean.parseBoolean(value)).displayOnlyValue()
                    .create(0, 0, 130, 20, label, (button, enabled) -> pending.setProperty(key, enabled.toString()));
        }
        EditBox input = new EditBox(font, 0, 0, 130, 20, label);
        input.setMaxLength(Math.max(4096, value.length()));
        input.setValue(value);
        input.setResponder(text -> {
            boolean valid = !NUMBERS.contains(key) || PropertyValues.validNumber(key, text, int.class);
            // A rejected number falls back to the old value, not to its last valid prefix.
            pending.setProperty(key, valid ? text : value);
            input.setTextColor(valid ? 0xFFE0E0E0 : 0xFFFF5555);
        });
        return input;
    }

    @Override
    protected void repositionElements() {
        // setMaxHeight clamps to the current content height, which is zero until the rows are arranged.
        scroll.arrangeElements();
        scroll.setMaxHeight(layout.getContentHeight());
        layout.arrangeElements();
    }

    @Override
    public void onClose() {
        server.lan_properties$settings().update(previous -> new DedicatedServerProperties(pending));
        var running = minecraft.getSingleplayerServer();
        if (running != null && running.isPublished()) running.execute(server::lan_properties$apply);
        minecraft.setScreenAndShow(parent);
    }
}
