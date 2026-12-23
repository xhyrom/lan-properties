package dev.xhyrom.lanprops.common.screens;

import com.mojang.blaze3d.Blaze3D;

import java.nio.file.Path;

final class WorldFolder {
    static void open(Path path) {
        Blaze3D.openPath(path);
    }
}
