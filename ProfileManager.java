package dev.wrench.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.wrench.WrenchClient;
import dev.wrench.core.Module;
import dev.wrench.core.ModuleManager;
import dev.wrench.core.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ServerInfo;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

/**
 * One JSON profile per server address plus a "default" profile.
 * Files live in the Minecraft config folder under wrench/.
 */
public final class ProfileManager {
    public static final String DEFAULT = "default";
    private static final long MAX_BYTES = 1_000_000;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static String currentId = "local";

    private ProfileManager() {}

    public static String currentId() { return currentId; }

    public static String idFor(MinecraftClient mc) {
        ServerInfo info = mc.getCurrentServerEntry();
        if (info == null || info.address == null) return "local";
        return sanitize(info.address);
    }

    /** Only [a-z0-9._-] survives, so an id can never contain a path separator. */
    static String sanitize(String raw) {
        String s = raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
        if (s.isEmpty() || s.startsWith(".")) s = "_" + s;
        return s.length() > 64 ? s.substring(0, 64) : s;
    }

    private static Path file(String id) {
        return FabricLoader.getInstance().getConfigDir().resolve("wrench").resolve(sanitize(id) + ".json");
    }

    /** Called when joining a world or server: the server's own profile, else the default one. */
    public static void onJoin(MinecraftClient mc) {
        currentId = idFor(mc);
        if (!load(currentId)) load(DEFAULT);
    }

    public static boolean save(String id) {
        try {
            JsonObject root = new JsonObject();
            root.addProperty("version", 1);
            JsonObject mods = new JsonObject();
            for (Module m : ModuleManager.all()) {
                JsonObject o = new JsonObject();
                if (m.persistsEnabled()) o.addProperty("enabled", m.isEnabled());
                o.addProperty("key", m.getKey());
                JsonObject s = new JsonObject();
                for (Setting<?> st : m.getSettings()) s.add(st.name, st.toJson());
                o.add("settings", s);
                mods.add(m.name, o);
            }
            root.add("modules", mods);

            Path target = file(id);
            Files.createDirectories(target.getParent());
            Path tmp = target.resolveSibling(target.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(root));
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException | RuntimeException e) {
            WrenchClient.LOGGER.warn("Could not save profile {}", id, e);
            return false;
        }
    }

    public static boolean load(String id) {
        Path file = file(id);
        try {
            if (!Files.isRegularFile(file) || Files.size(file) > MAX_BYTES) return false;
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            JsonObject mods = root.getAsJsonObject("modules");
            if (mods == null) return false;
            for (Module m : ModuleManager.all()) {
                JsonElement el = mods.get(m.name);
                if (el != null && el.isJsonObject()) apply(m, el.getAsJsonObject());
            }
            return true;
        } catch (IOException | RuntimeException e) {
            WrenchClient.LOGGER.warn("Could not load profile {}", id, e);
            return false;
        }
    }

    private static void apply(Module m, JsonObject o) {
        if (o.has("settings") && o.get("settings").isJsonObject()) {
            JsonObject s = o.getAsJsonObject("settings");
            for (Setting<?> st : m.getSettings()) {
                JsonElement v = s.get(st.name);
                if (v == null) continue;
                try {
                    st.fromJson(v);
                } catch (RuntimeException e) {
                    WrenchClient.LOGGER.warn("Bad value for {}.{}", m.name, st.name);
                }
            }
        }
        if (o.has("key")) {
            try {
                int k = o.get("key").getAsInt();
                m.setKey(k >= GLFW.GLFW_KEY_UNKNOWN && k <= GLFW.GLFW_KEY_LAST ? k : GLFW.GLFW_KEY_UNKNOWN);
            } catch (RuntimeException ignored) {
                // keep the current key
            }
        }
        if (m.persistsEnabled() && o.has("enabled")) {
            try {
                m.setEnabled(o.get("enabled").getAsBoolean());
            } catch (RuntimeException ignored) {
                // keep the current state
            }
        }
    }
}
