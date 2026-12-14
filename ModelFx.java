package com.abdel.prism.render;

import com.abdel.prism.config.Config;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.RotationAxis;

/** Меняет только то, как модель нарисована. Хитбокс и позиция не трогаются. */
public final class ModelFx {
    private static float time() { return System.currentTimeMillis() % 1_000_000L / 1000f; }

    // ширина, высота, глубина для каждого типа телосложения
    private static final float[][] BUILDS = {
            {0.85f, 0.80f, 0.85f},  // низкий
            {0.95f, 1.20f, 0.95f},  // высокий
            {1.12f, 1.05f, 1.12f},  // атлет
            {0.86f, 1.00f, 0.86f},  // хрупкий
            {1.22f, 1.14f, 1.22f},  // богатырь
            {0.90f, 1.18f, 0.90f},  // эльф
            {0.60f, 0.60f, 0.60f},  // мини
            {1.50f, 1.50f, 1.50f},  // гигант
    };

    private static float axis(int axis) {
        float[] build = BUILDS[Math.max(0, Math.min(BUILDS.length - 1, Config.MODEL.idx(0)))];
        float strength = Config.MODEL.get(1);
        return Math.max(0.2f, 1f + (build[axis] - 1f) * strength);
    }

    /** Во сколько раз выше стала модель, чтобы косметика сидела на месте. */
    public static float heightScale() {
        return Config.MODEL.enabled ? axis(1) : 1f;
    }

    public static void player(MatrixStack matrices) {
        matrices.scale(axis(0), axis(1), axis(2));
    }

    public static void mob(MatrixStack matrices, float height) {
        switch (Config.MOBS.idx(0)) {
            case 0 -> flip(matrices, height);
            case 1 -> matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time() * 360 % 360));
            case 2 -> jelly(matrices, 1f);
            default -> matrices.scale(1.2f, 0.25f, 1.2f);
        }
    }

    private static void flip(MatrixStack matrices, float height) {
        matrices.translate(0, height, 0);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180));
    }

    private static void jelly(MatrixStack matrices, float power) {
        float wave = (float) Math.sin(time() * 7) * 0.18f * power;
        matrices.scale(1 - wave * 0.6f, 1 + wave, 1 - wave * 0.6f);
    }
}
