package com.abdel.prism.render;

import com.abdel.prism.config.Config;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/**
 * Маски-костюмы на голову, собранные из простых объёмов (коробки, эллипсоиды, цилиндры) с освещением.
 * Это стилизованные модели «в духе» персонажей, а не точные копии.
 */
public final class Masks {
    /** Система координат головы: начало в основании головы, вперёд по +z. */
    private record H(Vec3d neck, float yaw, float pitch, double k, double s) {
        Vec3d at(double x, double y, double z) {
            return neck.add(new Vec3d(x * s, y * s, z * s)
                    .rotateX((float) Math.toRadians(-pitch))
                    .rotateY((float) Math.toRadians(-yaw)).multiply(k));
        }

        Vec3d dir(double x, double y, double z) {
            Vec3d v = new Vec3d(x, y, z).rotateX((float) Math.toRadians(-pitch)).rotateY((float) Math.toRadians(-yaw));
            return v.lengthSquared() < 1.0e-9 ? new Vec3d(0, 1, 0) : v.normalize();
        }
    }

    public static void render(Lit lit, Vec3d neck, float yaw, float pitch, double k, double time) {
        H h = new H(neck, yaw, pitch, k, Config.MASK.get(1));
        double blink = (time % 4.0) < 0.14 ? 0.12 : 1.0;
        switch (Config.MASK.idx(0)) {
            case 0 -> bear(lit, h, blink);
            case 1 -> mouse(lit, h, blink);
            case 2 -> robot(lit, h);
            case 3 -> cyber(lit, h);
            case 4 -> demon(lit, h);
            case 5 -> astronaut(lit, h);
            default -> pumpkin(lit, h);
        }
    }

    // ------------------------------------------------------------------ примитивы

    private static void box(Lit lit, H h, double cx, double cy, double cz, double hx, double hy, double hz, int rgb, float gloss) {
        Vec3d[] c = new Vec3d[8];
        for (int i = 0; i < 8; i++) {
            double sx = (i & 1) == 0 ? -1 : 1, sy = (i & 2) == 0 ? -1 : 1, sz = (i & 4) == 0 ? -1 : 1;
            c[i] = h.at(cx + sx * hx, cy + sy * hy, cz + sz * hz);
        }
        lit.quad(c[0], c[2], c[6], c[4], rgb, 1f, gloss);
        lit.quad(c[1], c[3], c[7], c[5], rgb, 1f, gloss);
        lit.quad(c[0], c[1], c[5], c[4], rgb, 1f, gloss);
        lit.quad(c[2], c[3], c[7], c[6], rgb, 1f, gloss);
        lit.quad(c[0], c[1], c[3], c[2], rgb, 1f, gloss);
        lit.quad(c[4], c[5], c[7], c[6], rgb, 1f, gloss);
    }

    private static void ellipsoid(Lit lit, H h, double cx, double cy, double cz, double rx, double ry, double rz,
                                  int rgb, float gloss) {
        int lat = 7, lon = 12;
        for (int i = 0; i < lat; i++) {
            for (int j = 0; j < lon; j++) {
                Vec3d[] p = new Vec3d[4], n = new Vec3d[4];
                int[][] corner = {{i, j}, {i, j + 1}, {i + 1, j + 1}, {i + 1, j}};
                for (int q = 0; q < 4; q++) {
                    double phi = Math.PI * corner[q][0] / lat, theta = Math.PI * 2 * corner[q][1] / lon;
                    double dx = Math.sin(phi) * Math.cos(theta), dy = Math.cos(phi), dz = Math.sin(phi) * Math.sin(theta);
                    p[q] = h.at(cx + dx * rx, cy + dy * ry, cz + dz * rz);
                    n[q] = h.dir(dx / rx, dy / ry, dz / rz);
                }
                lit.smooth(p[0], p[1], p[2], p[3], n[0], n[1], n[2], n[3], rgb, rgb, rgb, rgb, 1f, gloss);
            }
        }
    }

    /** Цилиндр вдоль оси 'y' или 'z'. */
    private static void cyl(Lit lit, H h, double cx, double cy, double cz, char axis, double r, double len, int rgb, float gloss) {
        int n = 14;
        Vec3d u = new Vec3d(1, 0, 0), v = axis == 'z' ? new Vec3d(0, 1, 0) : new Vec3d(0, 0, 1);
        Vec3d a = axis == 'z' ? new Vec3d(0, 0, 1) : new Vec3d(0, 1, 0);
        Vec3d c0 = new Vec3d(cx, cy, cz).subtract(a.multiply(len / 2)), c1 = new Vec3d(cx, cy, cz).add(a.multiply(len / 2));
        for (int i = 0; i < n; i++) {
            double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
            Vec3d o0 = u.multiply(Math.cos(a0)).add(v.multiply(Math.sin(a0))), o1 = u.multiply(Math.cos(a1)).add(v.multiply(Math.sin(a1)));
            Vec3d p00 = h.at(c0.x + o0.x * r, c0.y + o0.y * r, c0.z + o0.z * r), p01 = h.at(c0.x + o1.x * r, c0.y + o1.y * r, c0.z + o1.z * r);
            Vec3d p10 = h.at(c1.x + o0.x * r, c1.y + o0.y * r, c1.z + o0.z * r), p11 = h.at(c1.x + o1.x * r, c1.y + o1.y * r, c1.z + o1.z * r);
            Vec3d n0 = h.dir(o0.x, o0.y, o0.z), n1 = h.dir(o1.x, o1.y, o1.z);
            lit.smooth(p00, p01, p11, p10, n0, n1, n1, n0, rgb, rgb, rgb, rgb, 1f, gloss);
            lit.tri(h.at(c1.x, c1.y, c1.z), p10, p11, rgb, 1f, gloss);
            lit.tri(h.at(c0.x, c0.y, c0.z), p01, p00, rgb, 1f, gloss);
        }
    }

    private static void glow(Lit lit, float amount) { lit.emissive = amount; }

    // ------------------------------------------------------------------ модели

    private static void bear(Lit lit, H h, double blink) {
        int brown = 0x6B3E1E, tan = 0xD9B48A, dark = 0x141010;
        ellipsoid(lit, h, 0, 0.27, 0, 0.33, 0.31, 0.31, brown, 0.2f);
        for (int s = -1; s <= 1; s += 2) {
            cyl(lit, h, s * 0.25, 0.60, -0.02, 'z', 0.12, 0.07, brown, 0.2f);
            cyl(lit, h, s * 0.25, 0.60, 0.03, 'z', 0.075, 0.03, 0x8A5A32, 0.2f);
        }
        ellipsoid(lit, h, 0, 0.15, 0.27, 0.17, 0.12, 0.11, tan, 0.2f);
        ellipsoid(lit, h, 0, 0.20, 0.375, 0.055, 0.035, 0.03, dark, 0.6f);
        box(lit, h, 0, 0.09, 0.378, 0.12, 0.012, 0.008, dark, 0.1f);
        for (int s = -1; s <= 1; s += 2) {
            box(lit, h, s * 0.13, 0.35, 0.29, 0.07, 0.065 * blink, 0.02, 0xF2F2F2, 0.5f);
            glow(lit, 0.6f);
            box(lit, h, s * 0.13, 0.35, 0.312, 0.035, 0.045 * blink, 0.01, 0x2A7BFF, 0.8f);
            glow(lit, 0f);
        }
        // цилиндр и бабочка
        cyl(lit, h, 0, 0.585, 0, 'y', 0.25, 0.025, 0x101010, 0.5f);
        cyl(lit, h, 0, 0.695, 0, 'y', 0.155, 0.22, 0x101010, 0.5f);
        cyl(lit, h, 0, 0.62, 0, 'y', 0.158, 0.04, 0x4A0F14, 0.3f);
        box(lit, h, -0.05, -0.05, 0.15, 0.04, 0.025, 0.015, 0x101010, 0.3f);
        box(lit, h, 0.05, -0.05, 0.15, 0.04, 0.025, 0.015, 0x101010, 0.3f);
        box(lit, h, 0, -0.05, 0.16, 0.015, 0.02, 0.015, 0x303030, 0.3f);
    }

    private static void mouse(Lit lit, H h, double blink) {
        int black = 0x141414, peach = 0xF3C9A0;
        ellipsoid(lit, h, 0, 0.27, 0, 0.31, 0.29, 0.29, black, 0.3f);
        for (int s = -1; s <= 1; s += 2) cyl(lit, h, s * 0.27, 0.60, -0.03, 'z', 0.19, 0.06, black, 0.3f);
        ellipsoid(lit, h, 0, 0.19, 0.2, 0.22, 0.17, 0.12, peach, 0.2f);
        ellipsoid(lit, h, 0, 0.245, 0.325, 0.05, 0.04, 0.04, black, 0.7f);
        for (int s = -1; s <= 1; s += 2) {
            box(lit, h, s * 0.075, 0.345, 0.283, 0.05, 0.08 * blink, 0.015, 0xF5F5F5, 0.5f);
            box(lit, h, s * 0.07, 0.335, 0.298, 0.025, 0.045 * blink, 0.01, black, 0.6f);
        }
        box(lit, h, 0, 0.115, 0.31, 0.09, 0.015, 0.01, 0x6A1010, 0.2f);
    }

    private static void robot(Lit lit, H h) {
        int metal = 0x9AA3AE;
        box(lit, h, 0, 0.27, 0, 0.30, 0.27, 0.27, metal, 0.9f);
        box(lit, h, 0, 0.28, 0.275, 0.22, 0.12, 0.012, 0x0A0F14, 1f);
        glow(lit, 1f);
        for (int s = -1; s <= 1; s += 2) box(lit, h, s * 0.08, 0.28, 0.29, 0.045, 0.05, 0.008, 0x40E0FF, 1f);
        glow(lit, 0f);
        for (int s = -1; s <= 1; s += 2) {
            box(lit, h, s * 0.32, 0.27, 0, 0.03, 0.11, 0.11, 0x6E7782, 0.9f);
            cyl(lit, h, s * 0.35, 0.27, 0, 'z', 0.03, 0.02, 0x3A4048, 0.9f);
        }
        box(lit, h, 0, 0.12, 0.275, 0.18, 0.02, 0.01, 0x6E7782, 0.9f);
        cyl(lit, h, 0.12, 0.62, 0, 'y', 0.013, 0.16, 0x5A626C, 0.9f);
        glow(lit, 1f);
        ellipsoid(lit, h, 0.12, 0.72, 0, 0.04, 0.04, 0.04, Colors.theme(0.1f), 1f);
        glow(lit, 0f);
    }

    private static void cyber(Lit lit, H h) {
        box(lit, h, 0, 0.27, 0, 0.29, 0.27, 0.29, 0x1A1A28, 1f);
        glow(lit, 0.9f);
        box(lit, h, 0, 0.30, 0.29, 0.26, 0.06, 0.01, Colors.theme(0), 1f);
        box(lit, h, 0, 0.56, -0.04, 0.02, 0.07, 0.22, Colors.theme(0.3f), 1f);
        for (int s = -1; s <= 1; s += 2) box(lit, h, s * 0.295, 0.27, 0, 0.01, 0.12, 0.12, Colors.theme(0.6f), 1f);
        glow(lit, 0f);
        box(lit, h, 0, 0.13, 0.29, 0.2, 0.05, 0.015, 0x2A2A3A, 1f);
    }

    private static void demon(Lit lit, H h) {
        box(lit, h, 0, 0.27, 0, 0.29, 0.27, 0.29, 0xA01818, 0.5f);
        glow(lit, 1f);
        for (int s = -1; s <= 1; s += 2) box(lit, h, s * 0.13, 0.33, 0.295, 0.07, 0.035, 0.01, 0xFFE040, 1f);
        glow(lit, 0f);
        for (int i = -2; i <= 2; i++) box(lit, h, i * 0.06, 0.09, 0.296, 0.02, 0.035, 0.008, 0xF2F2F2, 0.6f);
        for (int s = -1; s <= 1; s += 2) {
            List<Vec3d> pts = new ArrayList<>();
            int n = 8;
            double[] radius = new double[n];
            int[] rgb = new int[n];
            for (int i = 0; i < n; i++) {
                double t = i / (double) (n - 1);
                pts.add(h.at(s * (0.17 + 0.18 * t - 0.04 * t * t), 0.50 + 0.34 * t, 0.02 - 0.12 * t * t));
                radius[i] = h.k() * h.s() * (0.05 * (1 - t) + 0.006);
                rgb[i] = Colors.mix(0x2A1010, 0xE8DCC0, (float) t);
            }
            lit.tube(pts, radius, rgb, 7, 0.5f);
        }
    }

    private static void astronaut(Lit lit, H h) {
        ellipsoid(lit, h, 0, 0.27, 0, 0.39, 0.37, 0.37, 0xECEFF4, 0.9f);
        ellipsoid(lit, h, 0, 0.28, 0.12, 0.29, 0.21, 0.30, 0x1B1608, 1f);
        box(lit, h, 0, -0.01, 0, 0.31, 0.035, 0.31, 0xB8BEC8, 0.8f);
        glow(lit, 0.8f);
        box(lit, h, 0.3, 0.45, 0.2, 0.03, 0.03, 0.03, 0x40FF80, 1f);
        glow(lit, 0f);
    }

    private static void pumpkin(Lit lit, H h) {
        ellipsoid(lit, h, 0, 0.27, 0, 0.38, 0.32, 0.38, 0xE87A12, 0.3f);
        cyl(lit, h, 0, 0.62, 0, 'y', 0.05, 0.11, 0x3A5A1A, 0.2f);
        glow(lit, 1f);
        for (int s = -1; s <= 1; s += 2) box(lit, h, s * 0.14, 0.33, 0.368, 0.07, 0.06, 0.02, 0xFFC040, 1f);
        box(lit, h, 0, 0.22, 0.372, 0.03, 0.03, 0.02, 0xFFC040, 1f);
        for (int i = -2; i <= 2; i++) box(lit, h, i * 0.09, 0.10 + 0.03 * (Math.abs(i) % 2), 0.36, 0.045, 0.02, 0.02, 0xFFC040, 1f);
        glow(lit, 0f);
    }
}
