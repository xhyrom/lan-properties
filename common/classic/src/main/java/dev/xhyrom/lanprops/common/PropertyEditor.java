package dev.xhyrom.lanprops.common;

import dev.xhyrom.lanprops.common.accessors.CustomDedicatedServerProperties;
import dev.xhyrom.lanprops.common.utils.PropertyValues;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dedicated.DedicatedServerProperties;
import net.minecraft.server.dedicated.DedicatedServerSettings;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class PropertyEditor {
    private PropertyEditor() {}

    public static DedicatedServerSettings load(Path path) {
        boolean fresh = Files.notExists(path);
        DedicatedServerSettings settings = new DedicatedServerSettings(path);
        if (fresh) {
            Properties values = ((CustomDedicatedServerProperties) settings.getProperties()).lan_properties$properties();
            values.setProperty("allow-flight", "true");
            values.setProperty("enable-command-block", "true");
            values.setProperty("enforce-secure-profile", "false");
            values.setProperty("max-players", "8");
            values.setProperty("op-permission-level", "2");
            values.setProperty("pause-when-empty-seconds", "0");
            save(settings);
        }
        return settings;
    }

    public static void save(DedicatedServerSettings settings) {
        // forceSave alone writes the text but leaves the parsed server fields stale.
        settings.update(previous -> {
            Properties values = new Properties();
            values.putAll(((CustomDedicatedServerProperties) previous).lan_properties$properties());
            return new DedicatedServerProperties(values);
        });
    }

    public static AbstractWidget widget(Minecraft client, Properties values, String key, Class<?> type) {
        String initial = values.getProperty(key, "");
        if (type == boolean.class || type == Boolean.class) {
            return CycleButton.onOffBuilder(Boolean.parseBoolean(initial)).displayOnlyValue()
                    .create(0, 0, 150, 20, Component.empty(), (button, value) -> values.setProperty(key, value.toString()));
        }
        EditBox input = new EditBox(client.font, 0, 0, 148, 18, Component.empty());
        input.setMaxLength(Math.max(4096, initial.length()));
        input.setValue(initial);
        input.setResponder(text -> {
            boolean valid = (type != int.class && type != long.class) || PropertyValues.validNumber(key, text, type);
            // A rejected number falls back to the old value, not to its last valid prefix.
            values.setProperty(key, valid ? text : initial);
            input.setTextColor(valid ? 0xFFE0E0E0 : 0xFFFF5555);
        });
        return input;
    }
}
