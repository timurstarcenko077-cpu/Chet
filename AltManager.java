package dev.wrench.alt;

import dev.wrench.WrenchClient;
import dev.wrench.mixin.MinecraftClientAccessor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

/** Offline accounts: nicknames only, for servers that do not check accounts. Saved in config/wrench/alts.txt. */
public final class AltManager {
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");
    private static final String[] ADJ = {"Cool", "Fast", "Dark", "Pixel", "Silent", "Frost", "Lucky", "Wild", "Swift", "Brave"};
    private static final String[] NOUN = {"Wolf", "Fox", "Ninja", "Tiger", "Raven", "Panda", "Knight", "Falcon", "Ghost", "Dragon"};
    private static final List<String> ALTS = new ArrayList<>();

    private AltManager() {}

    public static List<String> alts() { return ALTS; }

    public static boolean valid(String name) { return name != null && NAME.matcher(name).matches(); }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("wrench").resolve("alts.txt");
    }

    public static void load() {
        ALTS.clear();
        try {
            Path f = file();
            if (Files.isRegularFile(f) && Files.size(f) < 100_000) {
                for (String line : Files.readAllLines(f)) {
                    String n = line.trim();
                    if (valid(n) && !ALTS.contains(n)) ALTS.add(n);
                }
            }
        } catch (IOException | RuntimeException e) {
            WrenchClient.LOGGER.warn("Could not read alts.txt", e);
        }
    }

    private static void save() {
        try {
            Path f = file();
            Files.createDirectories(f.getParent());
            Files.write(f, ALTS);
        } catch (IOException e) {
            WrenchClient.LOGGER.warn("Could not save alts.txt", e);
        }
    }

    public static boolean add(String name) {
        if (!valid(name)) return false;
        if (!ALTS.contains(name) && ALTS.size() < 200) {
            ALTS.add(name);
            save();
        }
        return true;
    }

    public static void remove(String name) {
        if (ALTS.remove(name)) save();
    }

    public static String randomName() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        return ADJ[r.nextInt(ADJ.length)] + NOUN[r.nextInt(NOUN.length)] + r.nextInt(100);
    }

    public static String currentName() {
        return MinecraftClient.getInstance().getSession().getUsername();
    }

    /** Switches the game to an offline session with this nickname. */
    public static boolean use(String name) {
        if (!valid(name)) return false;
        UUID uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
        Session session = new Session(name, uuid, "0", Optional.empty(), Optional.empty());
        ((MinecraftClientAccessor) MinecraftClient.getInstance()).wrench$setSession(session);
        return true;
    }
}
