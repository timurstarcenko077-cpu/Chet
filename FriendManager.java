package dev.wrench.util;

import dev.wrench.WrenchClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Friends are never attacked by KillAura or TriggerBot and are drawn green by ESP. Saved in config/wrench/friends.txt. */
public final class FriendManager {
    private static final Set<String> FRIENDS = new LinkedHashSet<>();
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    private FriendManager() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("wrench").resolve("friends.txt");
    }

    public static void load() {
        FRIENDS.clear();
        Path f = file();
        try {
            if (Files.isRegularFile(f) && Files.size(f) < 100_000) {
                for (String line : Files.readAllLines(f)) {
                    String n = line.trim();
                    if (NAME.matcher(n).matches()) FRIENDS.add(n.toLowerCase(Locale.ROOT));
                }
            }
        } catch (IOException | RuntimeException e) {
            WrenchClient.LOGGER.warn("Could not read friends.txt", e);
        }
    }

    private static void save() {
        try {
            Path f = file();
            Files.createDirectories(f.getParent());
            Files.write(f, FRIENDS);
        } catch (IOException e) {
            WrenchClient.LOGGER.warn("Could not save friends.txt", e);
        }
    }

    public static boolean isFriend(String name) {
        return name != null && FRIENDS.contains(name.toLowerCase(Locale.ROOT));
    }

    /** Handles ".friend add|remove|list|clear <name>" (also ".f"). Returns true if the message was such a command. */
    public static boolean handleCommand(String message) {
        String m = message.trim();
        String lower = m.toLowerCase(Locale.ROOT);
        if (!(lower.equals(".friend") || lower.startsWith(".friend ") || lower.equals(".f") || lower.startsWith(".f "))) {
            return false;
        }
        String[] a = m.split("\\s+");
        String sub = a.length > 1 ? a[1].toLowerCase(Locale.ROOT) : "list";
        String name = a.length > 2 ? a[2] : "";

        switch (sub) {
            case "add" -> {
                if (!NAME.matcher(name).matches()) say("Usage: .friend add <name>");
                else if (FRIENDS.size() >= 500) say("Friend list is full");
                else {
                    FRIENDS.add(name.toLowerCase(Locale.ROOT));
                    save();
                    say("Added " + name);
                }
            }
            case "remove", "del" -> {
                if (FRIENDS.remove(name.toLowerCase(Locale.ROOT))) {
                    save();
                    say("Removed " + name);
                } else {
                    say(name.isEmpty() ? "Usage: .friend remove <name>" : name + " is not on the list");
                }
            }
            case "clear" -> {
                FRIENDS.clear();
                save();
                say("Friend list cleared");
            }
            default -> say(FRIENDS.isEmpty() ? "No friends yet. Use .friend add <name>" : "Friends: " + String.join(", ", FRIENDS));
        }
        return true;
    }

    private static void say(String s) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(Text.literal("[Wrench] " + s), false);
    }
}
