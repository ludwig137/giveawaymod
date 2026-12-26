package se.giveaway;

import com.mojang.blaze3d.platform.InputConstants;
import java.security.SecureRandom;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.resources.Identifier;

/** Skickar aldrig något själv: all chatt och alla kommandon bara förifylls. */
public class GiveawayMod implements ClientModInitializer {
    static final SecureRandom RANDOM = new SecureRandom();
    static final Set<String> PLAYERS = new LinkedHashSet<>();
    static boolean signupOpen = false;
    static GameScreen.Type selected = GameScreen.Type.RACE;
    static String amount = "100k";
    static String winner = null;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("donutgiveaway", "main"));
        KeyMapping menu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.donutgiveaway.menu_k", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, cat));
        KeyMapping pay = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.donutgiveaway.payout", InputConstants.Type.KEYBOARD, InputConstants.KEY_J, cat));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.consumeClick()) mc.gui.setScreen(new MenuScreen());
            while (pay.consumeClick()) prefillPay();
        });
        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> { if (!overlay) ChatGames.onChat(msg.getString()); });
        ClientReceiveMessageEvents.CHAT.register((msg, signed, sender, type, time) -> ChatGames.onChat(msg.getString()));
        Twitch.loadAndConnect();
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath("donutgiveaway", "hud"), ChatGames::draw);
    }

    static void prefill(String text) {
        Minecraft.getInstance().gui.setScreen(new ChatScreen(text, false));
    }

    static void prefillPay() {
        if (winner != null) prefill("/pay " + winner + " " + amount);
    }
}
