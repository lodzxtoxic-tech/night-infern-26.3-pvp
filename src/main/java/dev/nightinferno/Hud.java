package dev.nightinferno;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class Hud {
    private static final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private static boolean leftWas, rightWas;
    private static final long[] frames = new long[240];
    private static int frame;
    private static long lastNanos, statsAt;
    private static String frameText = "";

    static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Config c = Config.get();
        sample(mc);
        if (mc.player == null || mc.level == null || mc.gui.hud.isHidden() || !c.hud) return;
        Config.Profile p = c.p();
        if (p.nameHealth && !c.minimal && mc.options.getCameraType().isFirstPerson()) labels(g, mc, p, delta);
        feedback(g, mc, p);
        for (Config.Element e : Config.Element.values()) {
            Config.Box b = p.boxes.get(e);
            if (!b.on) continue;
            if (c.minimal && e != Config.Element.FPS && e != Config.Element.TARGET) continue;
            List<String> lines = lines(mc, e);
            if (!lines.isEmpty()) box(g, mc, p, b, lines);
        }
    }

    /** Draws one element; also used by the HUD editor. Returns {x, y, width, height}. */
    static int[] box(GuiGraphicsExtractor g, Minecraft mc, Config.Profile p, Config.Box b, List<String> lines) {
        int w = 8;
        for (String s : lines) w = Math.max(w, mc.font.width(s) + 8);
        int h = lines.size() * 10 + 5;
        int sw = (int) (w * b.scale), sh = (int) (h * b.scale);
        int x = Math.clamp((int) (b.x * g.guiWidth()), 0, Math.max(0, g.guiWidth() - sw));
        int y = Math.clamp((int) (b.y * g.guiHeight()), 0, Math.max(0, g.guiHeight() - sh));
        g.pose().pushMatrix();
        g.pose().translate((float) x, (float) y);
        g.pose().scale(b.scale, b.scale);
        g.fill(0, 0, w, h, 0x90101014);
        g.fill(0, 0, 2, h, 0xFF000000 | p.accent);
        for (int i = 0; i < lines.size(); i++) g.text(mc.font, lines.get(i), 5, 3 + i * 10, 0xFFFFFFFF, true);
        g.pose().popMatrix();
        return new int[] {x, y, sw, sh};
    }

    private static void sample(Minecraft mc) {
        long now = System.nanoTime();
        if (lastNanos != 0) frames[frame++ % frames.length] = now - lastNanos;
        lastNanos = now;
        if (now - statsAt > 500_000_000L && frame >= frames.length) {
            statsAt = now;
            long[] copy = frames.clone();
            Arrays.sort(copy);
            frameText = String.format(Locale.ROOT, "%.1f ms (slow 1%%: %.1f)",
                    copy[copy.length / 2] / 1e6, copy[copy.length * 99 / 100] / 1e6);
        }
        // Polled per frame so clicks faster than the 20 Hz tick are still counted.
        boolean l = mc.options.keyAttack.isDown(), r = mc.options.keyUse.isDown();
        if (l && !leftWas) left.add(now);
        if (r && !rightWas) right.add(now);
        leftWas = l;
        rightWas = r;
        while (!left.isEmpty() && now - left.peek() > 1_000_000_000L) left.poll();
        while (!right.isEmpty() && now - right.peek() > 1_000_000_000L) right.poll();
    }

    private static List<String> lines(Minecraft mc, Config.Element e) {
        LocalPlayer me = mc.player;
        List<String> out = new ArrayList<>();
        switch (e) {
            case FPS -> { out.add("FPS " + mc.getFps()); if (!frameText.isEmpty()) out.add(frameText); }
            case PING -> {
                PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(me.getUUID());
                if (info != null) out.add("Ping " + info.getLatency() + " ms");
            }
            case CPS -> out.add("CPS " + left.size() + " | " + right.size());
            case COORDS -> out.add(String.format(Locale.ROOT, "XYZ %.0f %.0f %.0f", me.getX(), me.getY(), me.getZ()));
            case MODE -> out.add(Config.get().mode + " / FPS " + Config.get().p().fps);
            case TOTEMS -> {
                int n = 0;
                for (int i = 0; i < me.getInventory().getContainerSize(); i++) {
                    ItemStack s = me.getInventory().getItem(i);
                    if (s.is(Items.TOTEM_OF_UNDYING)) n += s.getCount();
                }
                out.add("Totems " + n);
            }
            case ARMOR -> {
                for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    ItemStack s = me.getItemBySlot(slot);
                    if (s.isEmpty()) continue;
                    String d = s.isDamageableItem() ? " " + (s.getMaxDamage() - s.getDamageValue()) + "/" + s.getMaxDamage() : "";
                    out.add(s.getHoverName().getString() + d);
                }
            }
            case EFFECTS -> {
                for (MobEffectInstance fx : me.getActiveEffects()) {
                    int sec = fx.getDuration() / 20;
                    String time = fx.isInfiniteDuration() ? "inf" : String.format(Locale.ROOT, "%d:%02d", sec / 60, sec % 60);
                    out.add(fx.getEffect().value().getDisplayName().getString() + " " + (fx.getAmplifier() + 1) + " " + time);
                }
            }
            case COMBO -> {
                if (Combat.combo > 0) out.add(String.format(Locale.ROOT, "Combo %d  (%.1fs)",
                        Combat.combo, (System.currentTimeMillis() - Combat.lastHit) / 1000.0));
            }
            case TARGET -> {
                LivingEntity t = Combat.target;
                if (t != null) {
                    out.add(t.getName().getString());
                    out.add(hp(t) + String.format(Locale.ROOT, "  %.1f m", me.distanceTo(t)));
                    out.add("Armor " + t.getArmorValue());
                }
            }
            case KEYS -> {
                out.add("    " + key(mc.options.keyUp.isDown(), "W"));
                out.add(key(mc.options.keyLeft.isDown(), "A") + " " + key(mc.options.keyDown.isDown(), "S") + " " + key(mc.options.keyRight.isDown(), "D"));
                out.add(key(leftWas, "LMB") + " " + key(rightWas, "RMB") + " " + key(mc.options.keyJump.isDown(), "JMP"));
            }
        }
        return out;
    }

    private static String key(boolean down, String name) { return down ? "[" + name + "]" : " " + name + " "; }

    private static String hp(LivingEntity t) {
        String s = String.format(Locale.ROOT, "%.0f/%.0f HP", Math.ceil(t.getHealth()), t.getMaxHealth());
        return t.getAbsorptionAmount() > 0 ? s + " +" + (int) Math.ceil(t.getAbsorptionAmount()) : s;
    }

    private static void labels(GuiGraphicsExtractor g, Minecraft mc, Config.Profile p, DeltaTracker delta) {
        float pt = delta.getGameTimeDeltaPartialTick(false);
        LocalPlayer me = mc.player;
        Vec3 eye = me.getEyePosition(pt);
        for (Player o : Combat.visible) {
            if (o.isRemoved()) continue;
            if (p.show == Config.Show.TARGET && o != Combat.target) continue;
            if (p.show == Config.Show.DAMAGED && o.getHealth() >= o.getMaxHealth()) continue;
            Vec3 d = o.getPosition(pt).add(0, o.getBbHeight() + 0.8, 0).subtract(eye);
            float[] s = Project.toScreen(d.x, d.y, d.z, me.getViewYRot(pt), me.getViewXRot(pt),
                    mc.options.fov().get(), g.guiWidth(), g.guiHeight());
            if (s == null) continue;
            int x = (int) s[0], y = (int) s[1];
            float frac = Math.clamp(o.getHealth() / Math.max(1f, o.getMaxHealth()), 0f, 1f);
            int color = 0xFF000000 | (frac > 0.6f ? p.hpHigh : frac > 0.3f ? p.hpMid : p.hpLow);
            String text = hp(o) + String.format(Locale.ROOT, " | %.0fm | A%d", me.distanceTo(o), o.getArmorValue());
            g.centeredText(mc.font, text, x, y - 12, color);
            g.fill(x - 21, y - 2, x + 21, y + 3, 0xC0000000);
            g.fill(x - 20, y - 1, x - 20 + (int) (40 * frac), y + 2, color);
        }
    }

    private static void feedback(GuiGraphicsExtractor g, Minecraft mc, Config.Profile p) {
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        long now = System.currentTimeMillis(), age = now - Combat.lastHit;
        if (p.hitMarker && age < 250) {
            int off = 4 + (int) (age / 60), col = 0xFF000000 | p.hitColor;
            for (int i = 0; i < 4; i++) {
                int a = off + i;
                for (int sx : new int[] {-1, 1})
                    for (int sy : new int[] {-1, 1}) g.fill(cx + sx * a, cy + sy * a, cx + sx * a + 1, cy + sy * a + 1, col);
            }
        }
        if (p.critNotice && now < Combat.critUntil) g.centeredText(mc.font, "CRIT!", cx, cy - 24, 0xFF000000 | p.hitColor);
    }

    static void crosshair(GuiGraphicsExtractor g, Config.Profile p) {
        int x = g.guiWidth() / 2, y = g.guiHeight() / 2, c = 0xFF000000 | p.crossColor;
        switch (p.cross) {
            case DOT -> g.fill(x - 1, y - 1, x + 1, y + 1, c);
            case PLUS -> { g.fill(x - 5, y, x + 6, y + 1, c); g.fill(x, y - 5, x + 1, y + 6, c); }
            case CIRCLE -> {
                for (int a = 0; a < 360; a += 15) {
                    int px = x + (int) Math.round(5 * Math.cos(Math.toRadians(a)));
                    int py = y + (int) Math.round(5 * Math.sin(Math.toRadians(a)));
                    g.fill(px, py, px + 1, py + 1, c);
                }
            }
            default -> {}
        }
    }
}
