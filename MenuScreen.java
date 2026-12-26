package se.giveaway;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

class MenuScreen extends Screen {
    private EditBox channelBox, amountBox, nameBox;
    private String message = "";

    MenuScreen() { super(Component.literal("Donut Giveaway")); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        int left = width / 2 - 154;
        channelBox = box(left, 28, 200, "Twitch-kanal", Twitch.channel);
        button("Anslut Twitch", left + 204, 28, 104, () -> Twitch.connect(channelBox.getValue()));

        amountBox = box(left, 52, 100, "Belopp", GiveawayMod.amount);
        amountBox.setResponder(v -> { if (v.matches("\\d+(\\.\\d+)?[kKmMbB]?")) GiveawayMod.amount = v; });
        int x = left + 104;
        for (String preset : new String[] {"100k", "500k", "1m", "5m"}) {
            button(preset, x, 52, 48, () -> amountBox.setValue(preset));
            x += 52;
        }

        int i = 0;
        for (GameScreen.Type type : GameScreen.Type.values()) {
            String label = type == GameScreen.Type.RACE ? "HÄSTRACE" : type.name();
            button(GiveawayMod.selected == type ? "> " + label + " <" : label, left + 78 * i++, 76, 74, () -> {
                GiveawayMod.selected = type;
                rebuildWidgets();
            });
        }

        button("1. Öppna !join", left, 100, 150, () -> {
            Twitch.reset();
            ChatGames.stop();
            GiveawayMod.winner = null;
            GiveawayMod.signupOpen = true;
            minecraft.gui.setScreen(null);
        });
        button("2. Starta spelet", left + 158, 100, 150, () -> {
            if (GiveawayMod.PLAYERS.size() < 2) message = "Minst 2 deltagare krävs";
            else {
                GiveawayMod.signupOpen = false;
                ChatGames.stop();
                minecraft.gui.setScreen(new GameScreen(GiveawayMod.selected));
            }
        });

        button("Gissa talet", left, 124, 100, () -> chatGame(ChatGames::number));
        button("Matte", left + 104, 124, 100, () -> chatGame(ChatGames::math));
        button("Ordpussel", left + 208, 124, 100, () -> chatGame(ChatGames::unscramble));

        button("Förifyll /pay", left, 148, 100, GiveawayMod::prefillPay);
        button("Rensa / stäng", left + 104, 148, 100, () -> {
            Twitch.reset();
            ChatGames.stop();
            GiveawayMod.signupOpen = false;
        });
        nameBox = box(left + 208, 148, 70, "Namn", "");
        button("+", left + 280, 148, 28, () -> {
            String name = nameBox.getValue().trim();
            if (name.matches("\\.?\\w{3,16}")) GiveawayMod.PLAYERS.add(name);
            nameBox.setValue("");
        });
    }

    private void chatGame(Runnable game) {
        GiveawayMod.signupOpen = false;
        game.run();
    }

    private EditBox box(int x, int y, int w, String label, String value) {
        EditBox box = new EditBox(font, x, y, w, 20, Component.literal(label));
        box.setValue(value);
        return addRenderableWidget(box);
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, w, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        Fx.panel(g, width / 2 - 164, 4, width / 2 + 164, height - 4);
        super.extractRenderState(g, mouseX, mouseY, delta);
        Fx.text(g, "DONUT GIVEAWAY", width / 2f, 17, 1.6f, Fx.rainbow(0));
        Fx.text(g, Twitch.status + " | " + GiveawayMod.PLAYERS.size() + " deltagare", width / 2f, 177, 1f, 0xFFFFFFFF);
        Fx.text(g, message.isEmpty() && GiveawayMod.winner != null ? "Vinnare: " + GiveawayMod.winner : message,
                width / 2f, 189, 1f, 0xFFFFB703);
        int k = 0;
        for (String name : GiveawayMod.PLAYERS) {
            int y = 198 + (k / 3) * 10;
            if (y > height - 14) break;
            g.text(font, name, width / 2 - 154 + (k % 3) * 104, y, Fx.color(k), true);
            k++;
        }
    }
}
