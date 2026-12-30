package dev.nightinferno;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.Map;

public final class Config {
    public enum Mode { SWORD, AXE, CRYSTAL, BEDWARS, UHC, PRACTICE, CUSTOM }
    public enum Fps { OFF, POTATO, LOW, BALANCED, HIGH, ULTRA }
    public enum Show { ALL, DAMAGED, TARGET }
    public enum Cross { VANILLA, DOT, PLUS, CIRCLE }
    public enum Element { FPS, PING, CPS, TARGET, ARMOR, EFFECTS, COORDS, COMBO, TOTEMS, MODE, KEYS }

    public static final class Box {
        public boolean on = true;
        public float x, y, scale = 1f;
        Box() {}
        Box(float x, float y) { this.x = x; this.y = y; }
    }

    public static final class Profile {
        public Fps fps = Fps.OFF;
        public Cross cross = Cross.VANILLA;
        public int crossColor = 0xFFFFFF, hitColor = 0xDC143C, accent = 0x8B3DFF;
        public int hpHigh = 0x55FF55, hpMid = 0xFFD500, hpLow = 0xFF3333;
        public boolean hitMarker = true, hitSound = true, critNotice = true;
        public boolean nameHealth = true;
        public Show show = Show.ALL;
        public int range = 32;
        public Map<Element, Box> boxes = new EnumMap<>(Element.class);

        void fill() {
            def(Element.FPS, 0.01f, 0.01f);
            def(Element.PING, 0.01f, 0.05f);
            def(Element.CPS, 0.01f, 0.09f);
            def(Element.COORDS, 0.01f, 0.13f);
            def(Element.MODE, 0.01f, 0.17f);
            def(Element.TOTEMS, 0.01f, 0.21f);
            def(Element.TARGET, 0.55f, 0.55f);
            def(Element.COMBO, 0.44f, 0.62f);
            def(Element.ARMOR, 0.80f, 0.70f);
            def(Element.EFFECTS, 0.80f, 0.30f);
            def(Element.KEYS, 0.01f, 0.65f);
            if (fps == null) fps = Fps.OFF;
            if (cross == null) cross = Cross.VANILLA;
            if (show == null) show = Show.ALL;
            range = Math.clamp(range, 4, 64);
        }

        private void def(Element e, float x, float y) { boxes.putIfAbsent(e, new Box(x, y)); }
    }

    public Mode mode = Mode.SWORD;
    public boolean hud = true, minimal = false;
    public Map<Mode, Profile> profiles = new EnumMap<>(Mode.class);
    // Vanilla video settings captured before the first FPS profile, so OFF can restore them.
    public FpsProfiles.Saved original;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config instance;

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("nightinferno.json"); }

    public static Config get() {
        if (instance == null) {
            try {
                if (Files.exists(file())) instance = GSON.fromJson(Files.readString(file()), Config.class);
            } catch (IOException | RuntimeException e) {
                System.err.println("[NightInferno] Bad config, keeping a .bak copy: " + e);
                try { Files.copy(file(), file().resolveSibling("nightinferno.json.bak"), StandardCopyOption.REPLACE_EXISTING); }
                catch (IOException ignored) {}
            }
            if (instance == null) instance = new Config();
            if (instance.mode == null) instance.mode = Mode.SWORD;
        }
        return instance;
    }

    public Profile p() {
        Profile p = profiles.computeIfAbsent(mode, m -> new Profile());
        if (p.boxes.size() < Element.values().length) p.fill();
        return p;
    }

    public void save() {
        try { Files.writeString(file(), GSON.toJson(this)); }
        catch (IOException e) { System.err.println("[NightInferno] Could not save config: " + e); }
    }
}
