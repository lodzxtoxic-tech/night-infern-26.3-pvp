package dev.nightinferno;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Drag to move, mouse wheel to resize. */
public final class EditorScreen extends Screen {
    private final Screen parent;
    private final Map<Config.Element, int[]> bounds = new EnumMap<>(Config.Element.class);
    private Config.Box dragging;
    private double grabX, grabY;

    EditorScreen(Screen parent) {
        super(Component.literal("HUD editor"));
        this.parent = parent;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        Config.Profile p = Config.get().p();
        g.centeredText(font, "Drag to move, scroll to resize, Esc to save", width / 2, height / 2, 0xFFFFFFFF);
        for (Config.Element e : Config.Element.values()) {
            Config.Box b = p.boxes.get(e);
            if (b.on) bounds.put(e, Hud.box(g, minecraft, p, b, List.of(e.name())));
        }
    }

    private Config.Box at(double x, double y) {
        for (var e : bounds.entrySet()) {
            int[] r = e.getValue();
            if (x >= r[0] && x <= r[0] + r[2] && y >= r[1] && y <= r[1] + r[3]) return Config.get().p().boxes.get(e.getKey());
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        dragging = at(event.x(), event.y());
        if (dragging == null) return super.mouseClicked(event, doubleClick);
        grabX = event.x() - dragging.x * width;
        grabY = event.y() - dragging.y * height;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(event, dx, dy);
        dragging.x = (float) Math.clamp((event.x() - grabX) / width, 0.0, 0.98);
        dragging.y = (float) Math.clamp((event.y() - grabY) / height, 0.0, 0.98);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        Config.Box b = at(x, y);
        if (b == null) return super.mouseScrolled(x, y, scrollX, scrollY);
        b.scale = (float) Math.clamp(b.scale + scrollY * 0.1, 0.5, 2.5);
        return true;
    }

    @Override
    public void onClose() {
        Config.get().save();
        minecraft.gui.setScreen(parent);
    }
}
