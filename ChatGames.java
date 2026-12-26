package se.giveaway;

import java.util.*;
import java.util.regex.*;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Chattspel: först att skriva rätt svar vinner. Visas som banner medan du spelar. */
final class ChatGames {
    private static final Pattern ANGLE = Pattern.compile("<(\\.?\\w{2,16})>\\s*(.+)$");
    private static final Pattern COLON = Pattern.compile("(\\.?\\b\\w{3,16})\\s*[:»]\\s+(.+)$");
    private static final String[] WORDS = {"diamant", "creeper", "spawner", "netherite", "giveaway", "munk",
            "elytra", "skelett", "enderman", "smaragd", "obsidian", "trollstav", "fyrverkeri"};

    static String question = null, answer = null, winText = null;
    private static long wonAt;

    static void number() {
        start("Gissa talet 1-100!", String.valueOf(1 + GiveawayMod.RANDOM.nextInt(100)));
    }

    static void math() {
        int a = 6 + GiveawayMod.RANDOM.nextInt(20), b = 3 + GiveawayMod.RANDOM.nextInt(10), c = GiveawayMod.RANDOM.nextInt(50);
        start("Räkna: " + a + " x " + b + " + " + c, String.valueOf(a * b + c));
    }

    static void unscramble() {
        String word = WORDS[GiveawayMod.RANDOM.nextInt(WORDS.length)];
        List<Character> letters = new ArrayList<>();
        for (char ch : word.toCharArray()) letters.add(ch);
        String mixed;
        do {
            Collections.shuffle(letters, GiveawayMod.RANDOM);
            StringBuilder sb = new StringBuilder();
            letters.forEach(sb::append);
            mixed = sb.toString();
        } while (mixed.equals(word));
        start("Lös ordet: " + mixed.toUpperCase(), word);
    }

    private static void start(String q, String a) {
        question = q;
        answer = a;
        winText = null;
        GiveawayMod.winner = null;
        GiveawayMod.prefill("GIVEAWAY " + GiveawayMod.amount + "! " + q);
    }

    static void stop() { question = null; answer = null; winText = null; }

    static void onChat(String raw) {
        String line = raw.replaceAll("§.", "");
        Matcher m = ANGLE.matcher(line);
        if (!m.find()) {
            m = COLON.matcher(line);
            if (!m.find()) return;
        }
        String name = m.group(1), msg = m.group(2).trim();
        var player = Minecraft.getInstance().player;
        if (player != null && name.equalsIgnoreCase(player.getName().getString())) return;

        if (answer != null && msg.equalsIgnoreCase(answer)) {
            GiveawayMod.winner = name;
            winText = name + " VANN! Svar: " + answer;
            wonAt = System.currentTimeMillis();
            answer = null;
            question = null;
            Fx.fanfare();
        }
    }

    static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
        int w = g.guiWidth(), h = g.guiHeight();
        if (GiveawayMod.signupOpen) {
            Fx.panel(g, w / 2 - 150, 8, w / 2 + 150, 66);
            Fx.text(g, "GIVEAWAY " + GiveawayMod.amount, w / 2f, 21, 1.6f, Fx.rainbow(0));
            Fx.text(g, "Skriv  !join DittMinecraftNamn  i Twitch-chatten", w / 2f, 40, 1f, 0xFFFFFFFF);
            Fx.text(g, GiveawayMod.PLAYERS.size() + " deltagare", w / 2f, 55, 1f, 0xFF80ED99);
        } else if (question != null) {
            Fx.panel(g, w / 2 - 130, 8, w / 2 + 130, 52);
            Fx.text(g, "GIVEAWAY " + GiveawayMod.amount, w / 2f, 21, 1.5f, Fx.rainbow(0));
            Fx.text(g, question, w / 2f, 40, 1.2f, 0xFFFFFFFF);
        } else if (winText != null) {
            double t = (System.currentTimeMillis() - wonAt) / 1000.0;
            if (t > 10) return;
            Fx.confetti(g, w, h, t);
            Fx.panel(g, w / 2 - 150, 8, w / 2 + 150, 56);
            Fx.text(g, winText, w / 2f, 24, 1.6f, Fx.rainbow(1));
            Fx.text(g, "Tryck J för att förifylla /pay", w / 2f, 43, 1f, 0xFFBBBBBB);
        }
    }
}
