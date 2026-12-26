package se.giveaway;

import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Race, hjul, utslagning och bomb. Vinnaren lottas FÖRE animationen, lika chans för alla. */
class GameScreen extends Screen {
    enum Type { RACE, HJUL, UTSLAGNING, BOMB }

    private static final double COUNTDOWN = 3, LENGTH = 20;
    private final Type type;
    private final List<String> names;   // de som syns
    private final int win;              // index i names
    private final List<Integer> outOrder = new ArrayList<>();
    private final double[] finish, phase;
    private final double targetAngle;
    private final long start = System.currentTimeMillis();
    private int lastStep = -1;
    private boolean done;

    GameScreen(Type type) {
        super(Component.literal("Giveaway"));
        this.type = type;
        List<String> all = new ArrayList<>(GiveawayMod.PLAYERS);
        String chosen = all.get(GiveawayMod.RANDOM.nextInt(all.size()));
        int max = type == Type.HJUL ? all.size() : type == Type.RACE ? 14 : 16;
        all.remove(chosen);
        Collections.shuffle(all, GiveawayMod.RANDOM);
        names = new ArrayList<>(all.subList(0, Math.min(all.size(), max - 1)));
        names.add(chosen);
        Collections.shuffle(names, GiveawayMod.RANDOM);
        win = names.indexOf(chosen);

        int n = names.size();
        finish = new double[n];
        phase = new double[n];
        for (int i = 0; i < n; i++) {
            finish[i] = i == win ? 1 : 0.955 + GiveawayMod.RANDOM.nextDouble() * 0.033;
            phase[i] = GiveawayMod.RANDOM.nextDouble() * 6.28;
            if (i != win) outOrder.add(i);
        }
        if (n > 1) finish[(win + 1) % n] = 0.992; // alltid en jämn målgång
        Collections.shuffle(outOrder, GiveawayMod.RANDOM);
        double slice = Math.PI * 2 / n;
        double inside = 0.08 + GiveawayMod.RANDOM.nextDouble() * 0.84;
        targetAngle = Math.PI * 2 * 9 - (win + inside) * slice;
        GiveawayMod.winner = null; // sätts först när animationen är klar
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        double elapsed = (System.currentTimeMillis() - start) / 1000.0;
        double t = Math.max(0, Math.min(1, (elapsed - COUNTDOWN) / LENGTH));
        Fx.panel(g, 10, 10, width - 10, height - 10);
        Fx.text(g, (type == Type.RACE ? "HÄSTRACE" : type.name()) + " om " + GiveawayMod.amount, width / 2f, 26, 2f, Fx.rainbow(0));

        if (names.size() < GiveawayMod.PLAYERS.size())
            Fx.text(g, names.size() + " av " + GiveawayMod.PLAYERS.size() + " visas", width / 2f, 40, 0.8f, 0xFFAAAAAA);

        switch (type) {
            case RACE -> race(g, t);
            case HJUL -> wheel(g, t);
            default -> elimination(g, t);
        }

        if (elapsed < COUNTDOWN) {
            int left = (int) Math.ceil(COUNTDOWN - elapsed);
            float pulse = (float) (5 + 3 * (left - (COUNTDOWN - elapsed)));
            Fx.text(g, String.valueOf(left), width / 2f, height / 2f, pulse, 0xFFFFFFFF);
            step(left, 1.0f);
        }
        if (t >= 1) {
            if (!done) {
                done = true;
                GiveawayMod.winner = names.get(win);
                Fx.fanfare();
            }
            double after = elapsed - COUNTDOWN - LENGTH;
            Fx.confetti(g, width, height, after);
            float pop = (float) Math.min(1, after * 2.5);
            Fx.panel(g, width / 2 - 140, height / 2 - 35, width / 2 + 140, height / 2 + 35);
            Fx.text(g, names.get(win) + " VANN!", width / 2f, height / 2f - 10, 3f * pop, Fx.rainbow(1));
            Fx.text(g, "Esc, sedan J för att förifylla /pay", width / 2f, height / 2f + 20, 1f, 0xFFBBBBBB);
        }
    }

    private void step(int step, float pitch) {
        if (step != lastStep) {
            lastStep = step;
            Fx.click(pitch);
        }
    }

    private void race(GuiGraphicsExtractor g, double t) {
        int n = names.size(), lane = 28, top = 48;
        float s = Math.min(1f, (height - top - 30) / (float) (n * lane)); // krymp så alla banor får plats
        int w = (int) ((width - 20) / s), x0 = 14, x1 = w - 30;
        g.pose().pushMatrix();
        g.pose().translate(10, top);
        g.pose().scale(s, s);
        g.fill(0, 0, w, n * lane, 0xFF7A5230);                       // bana
        for (int y = 0; y < n * lane; y += 6)                        // mållinje
            for (int k = 0; k < 2; k++)
                g.fill(x1 + k * 6, y, x1 + k * 6 + 6, Math.min(y + 6, n * lane), (y / 6 + k) % 2 == 0 ? 0xFFFFFFFF : 0xFF000000);
        int lead = 0;
        for (int i = 0; i < n; i++) {
            double base = t * 0.75 + t * t * (3 - 2 * t) * 0.25;
            double wobble = (Math.sin(t * 17 + phase[i]) + 0.6 * Math.sin(t * 41 + phase[i] * 3)) * 0.04 * Math.sin(Math.PI * t);
            double p = Math.max(0, Math.min(t >= 1 ? 1 : 0.996, base * finish[i] + wobble));
            boolean running = t > 0 && t < 1;
            double gallop = running ? System.currentTimeMillis() / 60.0 + phase[i] : 0;
            int x = x0 + (int) (p * (x1 - x0 - 24));                 // nosen (x+24) når mållinjen
            int y = i * lane + (running ? (int) Math.round(Math.sin(gallop) * 1.5) : 0);
            g.fill(0, (i + 1) * lane - 1, w, (i + 1) * lane, 0x60FFFFFF);
            horse(g, x, y + 10, Fx.color(i), running ? (int) Math.round(Math.sin(gallop) * 2) : 0);
            if (running)
                for (int k = 1; k <= 3; k++)                         // damm
                    g.fill(x - k * 6, y + 22 - k, x - k * 6 + 3, y + 25 - k, (150 - k * 35) << 24 | 0xE0C9A6);
            Fx.text(g, names.get(i), Math.max(x + 12, font.width(names.get(i)) / 2 + 2), y + 5, 1f, 0xFFFFFFFF);
            lead = Math.max(lead, (int) (p * 60));
        }
        g.pose().popMatrix();
        if (running(t)) step(100 + lead, 1.4f);
        if (t > 0.85 && t < 1) Fx.text(g, "SPURTEN!", width / 2f, height - 20, 2f, Fx.rainbow(2));
    }

    private static boolean running(double t) { return t > 0 && t < 1; }

    /** Pixelhäst med ryttare, 24 x 17, nosen åt höger. */
    private void horse(GuiGraphicsExtractor g, int x, int y, int rider, int leg) {
        int brown = 0xFF3B2314, coat = 0xFFC8873F;
        g.fill(x, y + 4, x + 4, y + 10, brown);                      // svans
        g.fill(x + 3, y + 6, x + 18, y + 12, coat);                  // kropp
        g.fill(x + 15, y + 2, x + 19, y + 8, coat);                  // hals
        g.fill(x + 17, y + 1, x + 24, y + 5, coat);                  // huvud
        g.fill(x + 18, y - 1, x + 20, y + 1, coat);                  // öra
        g.fill(x + 15, y + 1, x + 17, y + 7, brown);                 // man
        g.fill(x + 21, y + 2, x + 22, y + 3, 0xFF000000);            // öga
        g.fill(x + 8, y + 1, x + 13, y + 7, rider);                  // ryttare
        g.fill(x + 9, y - 2, x + 13, y + 1, 0xFFF1C27D);
        g.fill(x + 4 - leg, y + 12, x + 6 - leg, y + 17, brown);     // ben
        g.fill(x + 7 + leg, y + 12, x + 9 + leg, y + 17, brown);
        g.fill(x + 13 - leg, y + 12, x + 15 - leg, y + 17, brown);
        g.fill(x + 16 + leg, y + 12, x + 18 + leg, y + 17, brown);
    }

    private void wheel(GuiGraphicsExtractor g, double t) {
        int n = names.size(), cx = width / 2, cy = height / 2 + 14;
        int r = Math.min(width, height) / 2 - 40;
        double angle = targetAngle * (1 - Math.pow(1 - t, 4));
        double slice = Math.PI * 2 / n;
        for (int i = 0; i < 360; i++) {
            double a = Math.toRadians(i);
            int idx = (int) (a / slice) % n;
            g.pose().pushMatrix();
            g.pose().translate(cx, cy);
            g.pose().rotate((float) (a + angle - Math.PI / 2));
            int c = n > 1 && idx == n - 1 && idx % Fx.COLORS.length == 0 ? Fx.color(3) : Fx.color(idx);
            g.fill(0, -1, r, 2, c);
            g.fill(r, -1, r + 5, 2, i % 12 < 6 ^ ((int) (t * 80) % 2 == 0) ? 0xFFFFFFFF : 0xFFFFD700); // blinkande lampor
            g.pose().popMatrix();
        }
        if (n <= 30)
            for (int i = 0; i < n; i++) {
                double a = (i + 0.5) * slice + angle - Math.PI / 2;
                Fx.text(g, names.get(i), (float) (cx + Math.cos(a) * r * 0.65), (float) (cy + Math.sin(a) * r * 0.65), 0.8f, 0xFFFFFFFF);
            }
        for (int k = 0; k < 14; k++) g.fill(cx - 7 + k / 2, cy - r - 12 + k, cx + 8 - k / 2, cy - r - 11 + k, 0xFFFFFFFF); // pil
        double underPointer = ((-angle % (Math.PI * 2)) + Math.PI * 2) % (Math.PI * 2);
        int current = Math.min(n - 1, (int) (underPointer / slice));
        Fx.text(g, names.get(current), cx, cy, 1.5f, 0xFFFFFFFF);
        if (t > 0 && t < 1) step(1000 + (int) (angle / slice), 1.2f);
    }

    /** UTSLAGNING: spotlight hoppar. BOMB: bomb kastas runt och sprängs. */
    private void elimination(GuiGraphicsExtractor g, double t) {
        int n = names.size(), cx = width / 2, cy = height / 2 + 14;
        int rx = width / 2 - 70, ry = height / 2 - 55;
        int outs = outOrder.size();
        double progress = Math.pow(t, 1.25) * outs;
        int gone = Math.min(outs, (int) progress);
        Set<Integer> dead = new HashSet<>(outOrder.subList(0, gone));
        List<Integer> alive = new ArrayList<>();
        for (int i = 0; i < n; i++) if (!dead.contains(i)) alive.add(i);

        // Hoppar slumpmässigt bland de levande och landar på offret precis före smällen.
        int hop = (int) (t * 140);
        int marked = gone < outs && progress - gone > 0.8
                ? outOrder.get(gone) : alive.get(Math.floorMod(hop * 7919 + hop / 3, alive.size()));

        double shake = 0;
        if (gone > 0 && progress - gone < 0.25 && t < 1) shake = 5 * Math.sin(t * 900);
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n - Math.PI / 2;
            int x = (int) (cx + Math.cos(a) * rx + shake), y = (int) (cy + Math.sin(a) * ry);
            boolean out = dead.contains(i), hot = i == marked && t > 0 && t < 1;
            if (hot) g.fill(x - 46, y - 14, x + 46, y + 14, Fx.rainbow(i));
            g.fill(x - 43, y - 11, x + 43, y + 11, out ? 0xFF222222 : Fx.color(i));
            Fx.text(g, out ? "X " + names.get(i) : names.get(i), x, y, 0.8f, out ? 0xFF777777 : 0xFFFFFFFF);
            if (hot && type == Type.BOMB) {
                g.fill(x - 6, y - 30, x + 6, y - 18, 0xFF101010);
                g.fill(x - 1, y - 35, x + 2, y - 30, Fx.rainbow(t * 50));
            }
            if (gone > 0 && i == outOrder.get(gone - 1) && progress - gone < 0.6 && t < 1) {
                double b = progress - gone;
                for (int k = 0; k < 24; k++) {
                    int px = x + (int) (Math.cos(k) * b * (60 + k * 3)), py = y + (int) (Math.sin(k) * b * (60 + k * 3));
                    g.fill(px, py, px + 4, py + 4, k % 2 == 0 ? 0xFFFF6600 : 0xFFFFDD00);
                }
            }
        }
        Fx.text(g, alive.size() + " kvar", cx, cy, 2f, 0xFFFFFFFF);
        if (t > 0 && t < 1) {
            if (2000 + gone * 1000 > lastStep) {
                if (gone > 0 && type == Type.BOMB) Fx.boom();
                step(2000 + gone * 1000, 0.6f);
            } else if (hop % 2 == 0) step(2000 + gone * 1000 + hop % 1000, 1.6f);
        }
    }
}
