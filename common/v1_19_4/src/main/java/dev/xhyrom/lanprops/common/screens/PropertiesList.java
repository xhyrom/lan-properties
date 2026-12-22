package dev.xhyrom.lanprops.common.screens;

import dev.xhyrom.lanprops.common.PropertyEditor;
import dev.xhyrom.lanprops.common.accessors.CustomDedicatedServerProperties;
import dev.xhyrom.lanprops.common.accessors.CustomSettings;
import dev.xhyrom.lanprops.common.utils.StringUtils;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dedicated.DedicatedServerProperties;

import java.util.List;

public class PropertiesList extends ContainerObjectSelectionList<PropertiesList.Entry> {
    public PropertiesList(PropertiesScreen screen, Minecraft minecraft, DedicatedServerProperties config) {
        super(minecraft, screen.width, screen.height, 20, screen.height - 32, 24);
        var values = ((CustomDedicatedServerProperties) config).lan_properties$properties();
        var types = ((CustomSettings) config).lan_properties$keys();
        types.keySet().stream().filter(values::containsKey).sorted().forEach(key ->
                addEntry(new Entry(key, PropertyEditor.widget(minecraft, values, key, types.get(key)))));
    }

    @Override
    protected int getScrollbarPosition() {
        return super.getScrollbarPosition() + 15;
    }

    @Override
    public int getRowWidth() {
        return 320;
    }

    public class Entry extends ContainerObjectSelectionList.Entry<Entry> {
        private final Component label;
        private final AbstractWidget widget;

        Entry(String key, AbstractWidget widget) {
            label = Component.literal(StringUtils.kebabCaseToTitleCase(key));
            this.widget = widget;
        }

        @Override
        public void render(PoseStack graphics, int index, int top, int left, int width, int height,
                           int mouseX, int mouseY, boolean hovered, float partialTick) {
            GuiComponent.drawString(graphics, minecraft.font, label, left, top + (height - 9) / 2, -1);
            widget.setX(left + 160);
            widget.setY(top);
            widget.render(graphics, mouseX, mouseY, partialTick);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(widget);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(widget);
        }
    }
}
