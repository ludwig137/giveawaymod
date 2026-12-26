package se.giveaway;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** Gemensamma ritfunktioner, konfetti och ljud. */
final class Fx {
    static final int[] COLORS = {0xFFFF4D6D, 0xFFFFB703, 0xFF06D6A0, 0xFF4CC9F0, 0xFF9B5DE5, 0xFFF15BB5, 0xFF80ED99, 0xFFFF7B00};

    static int color(int i) { return COLORS[Math.floorMod(i, COLORS.length)]; }

    static int rainbow(double offset) {
        double t = System.currentTimeMillis() / 400.0 + offset;
        int r = (int) (160 + 95 * Math.sin(t)), g = (int) (160 + 95 * Math.sin(t + 2.1)), b = (int) (160 + 95 * Math.sin(t + 4.2));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** Centrerad, skalbar text. */
    static void text(GuiGraphicsExtractor g, String s, float x, float y, float scale, int color) {
        Font font = Minecraft.getInstance().font;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.text(font, s, -font.width(s) / 2, -4, color, true);
        g.pose().popMatrix();
    }

    static void panel(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2) {
        g.fillGradient(x1, y1, x2, y2, 0xE0181030, 0xE0050510);
        int c = rainbow(0);
        g.fill(x1, y1, x2, y1 + 2, c);
        g.fill(x1, y2 - 2, x2, y2, c);
        g.fill(x1, y1, x1 + 2, y2, c);
        g.fill(x2 - 2, y1, x2, y2, c);
    }

    /** Fyrverkeri av konfetti; t = sekunder sedan vinsten. Deterministiskt, så inget tillstånd behövs. */
    static void confetti(GuiGraphicsExtractor g, int width, int height, double t) {
        if (t < 0 || t > 6) return;
        for (int i = 0; i < 260; i++) {
            double a = i * 2.39996, speed = 60 + (i * 37 % 200);
            double ox = width * (i % 3 + 1) / 4.0;
            double x = ox + Math.cos(a) * speed * (1 - Math.exp(-t * 1.8));
            double y = height * 0.4 + Math.sin(a) * speed * (1 - Math.exp(-t * 1.8)) + 22 * t * t;
            int w = 2 + i % 4, h = 1 + (int) Math.abs(4 * Math.sin(t * 9 + i));
            g.fill((int) x, (int) y, (int) x + w, (int) y + h, color(i));
        }
    }

    static void click(float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch));
    }

    static void fanfare() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1f));
    }

    static void boom() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.GENERIC_EXPLODE, 1f));
    }
}
