package dev.wrench.alt;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;

import java.util.List;

/** Puts an "Alt Manager" button on the main menu (under Options / Quit) and in the corner of the server list. */
public final class AltHooks {
    private AltHooks() {}

    public static void init() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (screen instanceof TitleScreen) addTitleButton(screen, width, height);
            else if (screen instanceof MultiplayerScreen) addCornerButton(screen, width);
        });
    }

    private static Text label() {
        return Text.literal("Alt Manager: " + AltManager.currentName());
    }

    private static void addTitleButton(Screen screen, int width, int height) {
        List<ClickableWidget> buttons = Screens.getButtons(screen);
        int bottom = 0;
        for (ClickableWidget b : buttons) {
            if (b.getWidth() >= 98) bottom = Math.max(bottom, b.getY() + b.getHeight());
        }
        int y = bottom + 4;
        int x = width / 2 - 100;
        if (bottom == 0 || y + 20 > height) {
            x = 6;
            y = 6;
        }
        buttons.add(ButtonWidget.builder(label(), b -> MinecraftClient.getInstance().setScreen(new AltScreen(screen)))
                .dimensions(x, y, 200, 20).build());
    }

    private static void addCornerButton(Screen screen, int width) {
        Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Alt Manager"),
                        b -> MinecraftClient.getInstance().setScreen(new AltScreen(screen)))
                .dimensions(width - 106, 6, 100, 20).build());
    }
}
