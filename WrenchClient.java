package dev.wrench;

import dev.wrench.core.ModuleManager;
import dev.wrench.util.FriendManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class WrenchClient implements ClientModInitializer {
    public static final String MOD_ID = "wrench";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        ModuleManager.init();
        FriendManager.load();
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> !FriendManager.handleCommand(message));
    }
}
