package com.clickgui;

import java.awt.Color;

public class Theme {
    public static String currentTheme = "Neon Purple";

    public static int getAccent() {
        return switch (currentTheme) {
            case "Cyber Cyan" -> 0xFF00E5FF;
            case "Crimson" -> 0xFFFF2E63;
            case "Emerald" -> 0xFF00E676;
            case "Gold" -> 0xFFFFB300;
            case "Rainbow" -> {
                float hue = (System.currentTimeMillis() % 4000L) / 4000f;
                yield 0xFF000000 | (Color.HSBtoRGB(hue, 0.72f, 1.0f) & 0x00FFFFFF);
            }
            default -> 0xFF9B5CFF;
        };
    }

    public static int getAccentSecondary() {
        return switch (currentTheme) {
            case "Cyber Cyan" -> 0xFF0077FF;
            case "Crimson" -> 0xFFFF6B35;
            case "Emerald" -> 0xFF00BFA5;
            case "Gold" -> 0xFFFF6D00;
            case "Rainbow" -> {
                float hue = ((System.currentTimeMillis() + 600L) % 4000L) / 4000f;
                yield 0xFF000000 | (Color.HSBtoRGB(hue, 0.72f, 1.0f) & 0x00FFFFFF);
            }
            default -> 0xFF5B3EFF;
        };
    }

    public static int withAlpha(int argb, int alpha) {
        return ((alpha & 0xFF) << 24) | (argb & 0x00FFFFFF);
    }

    public static int lerpColor(int c1, int c2, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int a1 = (c1 >> 24) & 0xFF, r1 = (c1 >> 16) & 0xFF, g1 = (c1 >> 8) & 0xFF, b1 = c1 & 0xFF;
        int a2 = (c2 >> 24) & 0xFF, r2 = (c2 >> 16) & 0xFF, g2 = (c2 >> 8) & 0xFF, b2 = c2 & 0xFF;
        int a = (int) (a1 + (a2 - a1) * t);
        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
