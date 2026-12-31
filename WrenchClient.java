package dev.wrench;

import dev.wrench.alt.AltHooks;
import dev.wrench.alt.AltManager;
import dev.wrench.util.FriendManager;
import dev.wrench.core.ModuleManager;
import dev.wrench.module.visual.TargetHudModule;
import net.minecraft.client.MinecraftClient;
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
        AltManager.load();
        AltHooks.init();
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            if (FriendManager.handleCommand(message)) return false;
            return !handleHudCommand(message);
        });
    }

    private static boolean handleHudCommand(String raw) {
        if (raw == null || !(raw.equalsIgnoreCase(".hud") || raw.toLowerCase(java.util.Locale.ROOT).startsWith(".hud "))) return false;
        String[] a = raw.trim().split("\\s+");
        TargetHudModule hud = ModuleManager.targetHud();
        if (hud == null) return true;
        try {
            if (a.length == 1 || a[1].equalsIgnoreCase("edit")) {
                hud.setEditMode(true);
                MinecraftClient.getInstance().mouse.unlockCursor();
                if (MinecraftClient.getInstance().player != null) MinecraftClient.getInstance().player.sendMessage(net.minecraft.text.Text.literal("[Wrench] HUD editor: drag the card with left mouse; .hud done to finish."), false);
            } else if (a[1].equalsIgnoreCase("done")) {
                hud.setEditMode(false);
                MinecraftClient.getInstance().mouse.lockCursor();
                if (MinecraftClient.getInstance().player != null) MinecraftClient.getInstance().player.sendMessage(net.minecraft.text.Text.literal("[Wrench] HUD position saved in current profile."), false);
            } else if (a[1].equalsIgnoreCase("scale") && a.length > 2) {
                hud.setScaleValue(Double.parseDouble(a[2]));
            } else if (a[1].equalsIgnoreCase("distance") && a.length > 2) {
                hud.setShowDistance(a[2].equalsIgnoreCase("on") || a[2].equalsIgnoreCase("true"));
            } else if (a[1].equalsIgnoreCase("items") && a.length > 2) {
                hud.setItems(a[2].equalsIgnoreCase("on") || a[2].equalsIgnoreCase("true"));
            } else if (a[1].equalsIgnoreCase("anchor") && a.length > 2) {
                String anchor = switch (a[2].toLowerCase(java.util.Locale.ROOT)) {
                    case "left", "topleft" -> "Top left";
                    case "bottom" -> "Bottom";
                    default -> "Crosshair";
                };
                hud.setAnchorValue(anchor);
            } else if (a[1].equalsIgnoreCase("range") && a.length > 2) {
                ModuleManager.killAura().setAttackRange(Double.parseDouble(a[2]));
            } else if (a[1].equalsIgnoreCase("aimrange") && a.length > 2) {
                ModuleManager.killAura().setAimRange(Double.parseDouble(a[2]));
            } else if (a[1].equalsIgnoreCase("help")) {
                MinecraftClient.getInstance().player.sendMessage(net.minecraft.text.Text.literal("[Wrench] .hud edit | done | scale <0.5-1.5> | distance on/off | items on/off | anchor crosshair/left/bottom | range <2-6> | aimrange <2-8>"), false);
            } else {
                MinecraftClient.getInstance().player.sendMessage(net.minecraft.text.Text.literal("[Wrench] Unknown HUD command. Use .hud help"), false);
            }
        } catch (RuntimeException ex) {
            MinecraftClient.getInstance().player.sendMessage(net.minecraft.text.Text.literal("[Wrench] Invalid value. Use .hud help"), false);
        }
        return true;
    }
}
