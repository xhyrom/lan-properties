package dev.xhyrom.lanprops.common.screens;

import net.minecraft.Util;

import java.nio.file.Path;

final class WorldFolder {
    static void open(Path path) {
        Util.getPlatform().openPath(path);
    }
}
