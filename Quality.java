package com.abdel.prism.render;

import com.abdel.prism.config.Config;
import net.minecraft.client.MinecraftClient;

/** Плавно убавляет количество эффектов, когда FPS проседает. Цель берётся из DLSS-вкладки или из «Авто-качества». */
public final class Quality {
    private static final int[] DLSS_TARGET = {60, 90, 120, 144};
    private static float factor = 1f;

    public static void tick(MinecraftClient client) {
        int target;
        if (Config.DLSSSMOOTH.enabled) target = Math.round(Config.DLSSSMOOTH.get(0));
        else if (Config.DLSS.enabled) target = DLSS_TARGET[Math.max(0, Math.min(3, Config.DLSS.idx(0)))];
        else if (Config.ADAPTIVE.enabled) target = Config.ADAPTIVE.idx(0);
        else { factor = 1f; return; }
        boolean low = client.getCurrentFps() < target;
        factor = Math.max(0.25f, Math.min(1f, factor + (low ? -0.01f : 0.005f)));
    }

    public static float factor() { return factor; }
}
