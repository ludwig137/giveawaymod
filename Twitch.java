package se.giveaway;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import javax.net.ssl.SSLSocketFactory;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

/** Läser Twitch-chatten anonymt (ingen inloggning eller token). Skickar aldrig något i chatten. */
final class Twitch {
    private static final Pattern MESSAGE = Pattern.compile(":(\\w+)!\\S+ PRIVMSG #\\w+ :(.*)");
    private static final Pattern JOIN = Pattern.compile("(?i)^!join\\s+(\\.?\\w{3,16})\\b.*");
    private static final Map<String, String> VIEWERS = new HashMap<>(); // Twitch-namn -> Minecraft-namn
    private static volatile Socket socket;
    private static volatile int generation;

    static volatile String status = "Inte ansluten";
    static String channel = "";

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("donutgiveaway-twitch.txt"); }

    static void loadAndConnect() {
        try {
            if (Files.exists(file())) connect(Files.readString(file()).trim());
        } catch (IOException e) {
            status = "Kunde inte läsa sparad kanal";
        }
    }

    static void connect(String name) {
        String clean = name.trim().toLowerCase(Locale.ROOT).replaceFirst("^.*twitch\\.tv/", "").replace("#", "").replace("/", "");
        if (!clean.matches("\\w{3,25}")) {
            status = "Ogiltigt kanalnamn";
            return;
        }
        channel = clean;
        try { Files.writeString(file(), clean); } catch (IOException ignored) { }
        int mine = ++generation;
        close();
        Thread thread = new Thread(() -> run(clean, mine), "giveaway-twitch");
        thread.setDaemon(true);
        thread.start();
    }

    private static void close() {
        try { if (socket != null) socket.close(); } catch (IOException ignored) { }
    }

    private static void run(String chan, int mine) {
        while (mine == generation) {
            status = "Ansluter till " + chan + "...";
            try (Socket s = SSLSocketFactory.getDefault().createSocket("irc.chat.twitch.tv", 6697)) {
                socket = s;
                s.setSoTimeout(6 * 60 * 1000); // Twitch pingar ungefär var femte minut
                var in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                var out = new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8);
                out.write("NICK justinfan" + (10000 + GiveawayMod.RANDOM.nextInt(80000)) + "\r\nJOIN #" + chan + "\r\n");
                out.flush();
                String line;
                while (mine == generation && (line = in.readLine()) != null) {
                    if (line.startsWith("PING")) {
                        out.write("PONG :tmi.twitch.tv\r\n"); // håller anslutningen vid liv
                        out.flush();
                    } else if (line.contains(" 366 ")) {
                        status = "Ansluten till " + chan;
                    } else {
                        Matcher m = MESSAGE.matcher(line);
                        if (!m.find()) continue;
                        String viewer = m.group(1);
                        Matcher join = JOIN.matcher(m.group(2).trim());
                        if (join.matches()) {
                            String mc = join.group(1);
                            Minecraft.getInstance().execute(() -> add(viewer, mc));
                        }
                    }
                }
            } catch (IOException e) {
                if (mine == generation) status = "Tappade anslutningen, försöker igen";
            }
            try { Thread.sleep(5000); } catch (InterruptedException e) { return; }
        }
    }

    /** En anmälan per tittare och per Minecraft-namn, så ingen får extra lotter. */
    private static void add(String viewer, String mc) {
        if (!GiveawayMod.signupOpen || VIEWERS.containsKey(viewer)) return;
        if (GiveawayMod.PLAYERS.stream().anyMatch(mc::equalsIgnoreCase)) return;
        VIEWERS.put(viewer, mc);
        GiveawayMod.PLAYERS.add(mc);
        Fx.click(1.8f);
    }

    static void reset() {
        VIEWERS.clear();
        GiveawayMod.PLAYERS.clear();
    }
}
