package dev.nightinferno;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Supplier;

public final class MenuScreen extends Screen {
    private static final int[] COLORS = {0xFFFFFF, 0xDC143C, 0x8B3DFF, 0x55FF55, 0x00E5FF, 0xFFD500};
    private int slot;
    private long opened;

    MenuScreen() { super(Component.literal("NIGHT INFERNO")); }

    @Override
    protected void init() {
        if (opened == 0) opened = System.currentTimeMillis();
        slot = 0;
        Config c = Config.get();
        Config.Profile p = c.p();
        option(() -> "Mode: " + c.mode, () -> { c.mode = next(c.mode); FpsProfiles.apply(c.p().fps); });
        option(() -> "FPS: " + p.fps, () -> { p.fps = next(p.fps); FpsProfiles.apply(p.fps); });
        option(() -> "Crosshair: " + p.cross, () -> p.cross = next(p.cross));
        option(() -> "Crosshair color: " + hex(p.crossColor), () -> p.crossColor = color(p.crossColor));
        option(() -> "Hit color: " + hex(p.hitColor), () -> p.hitColor = color(p.hitColor));
        option(() -> "Accent: " + hex(p.accent), () -> p.accent = color(p.accent));
        option(() -> "Hit marker: " + on(p.hitMarker), () -> p.hitMarker = !p.hitMarker);
        option(() -> "Hit sound: " + on(p.hitSound), () -> p.hitSound = !p.hitSound);
        option(() -> "Crit notice: " + on(p.critNotice), () -> p.critNotice = !p.critNotice);
        option(() -> "Head health: " + on(p.nameHealth), () -> p.nameHealth = !p.nameHealth);
        option(() -> "Show for: " + p.show, () -> p.show = next(p.show));
        option(() -> "Range: " + p.range, () -> p.range = p.range >= 64 ? 8 : p.range + 8);
        for (Config.Element e : Config.Element.values()) {
            Config.Box b = p.boxes.get(e);
            option(() -> e + ": " + on(b.on), () -> b.on = !b.on);
        }
        option(() -> "Edit HUD layout", () -> minecraft.gui.setScreen(new EditorScreen(this)));
        option(() -> "Reset this mode", () -> {
            c.profiles.remove(c.mode);
            FpsProfiles.apply(c.p().fps);
            rebuildWidgets();
        });
    }

    private void option(Supplier<String> label, Runnable action) {
        int col = slot % 3, row = slot / 3;
        slot++;
        addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
            Config before = Config.get();
            Config.Mode mode = before.mode;
            action.run();
            before.save();
            b.setMessage(Component.literal(label.get()));
            if (mode != before.mode) rebuildWidgets();
        }).bounds(width / 2 - 201 + col * 134, 26 + row * 19, 132, 18).build());
    }

    private static <E extends Enum<E>> E next(E e) {
        E[] all = e.getDeclaringClass().getEnumConstants();
        return all[(e.ordinal() + 1) % all.length];
    }
    private static int color(int now) {
        for (int i = 0; i < COLORS.length; i++) if (COLORS[i] == now) return COLORS[(i + 1) % COLORS.length];
        return COLORS[0];
    }
    private static String hex(int c) { return String.format("#%06X", c); }
    private static String on(boolean b) { return b ? "ON" : "OFF"; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        int alpha = (int) Math.min(255, 40 + (System.currentTimeMillis() - opened));
        g.centeredText(font, "NIGHT INFERNO", width / 2, 10, alpha << 24 | 0xDC143C);
        super.extractRenderState(g, mouseX, mouseY, delta);
    }
}
