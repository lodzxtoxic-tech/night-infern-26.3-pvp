package dev.nightinferno;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** State built only from data the client already receives. */
public final class Combat {
    static LivingEntity target;
    static final List<Player> visible = new ArrayList<>();
    static int combo;
    static long lastHit, targetSeen, critUntil;

    private static LivingEntity pending;
    private static int pendingTicks, lastHurtTime, ticks;
    private static boolean pendingCrit;
    private static float lastOwnHealth;

    static void attacked(LocalPlayer me, LivingEntity e) {
        target = e;
        targetSeen = System.currentTimeMillis();
        pending = e;
        pendingTicks = 12;
        lastHurtTime = e.hurtTime;
        // Heuristic: vanilla critical conditions as seen by the client.
        pendingCrit = me.fallDistance > 0 && !me.onGround() && !me.isInWater() && !me.onClimbable()
                && !me.isSprinting() && me.getAttackStrengthScale(0.5f) > 0.9f;
    }

    static void tick(Minecraft mc) {
        LocalPlayer me = mc.player;
        if (me == null || mc.level == null) { reset(); return; }
        long now = System.currentTimeMillis();

        if (pending != null) {
            // Confirmed when the target starts a hurt animation soon after our attack.
            if (pending.hurtTime > lastHurtTime) {
                combo++;
                lastHit = now;
                if (pendingCrit) critUntil = now + 800;
                if (Config.get().p().hitSound) me.playSound(SoundEvents.ARROW_HIT_PLAYER, 0.5f, pendingCrit ? 1.4f : 1.0f);
                pending = null;
            } else {
                lastHurtTime = pending.hurtTime;
                if (--pendingTicks <= 0) pending = null;
            }
        }
        float hp = me.getHealth();
        if (hp < lastOwnHealth || now - lastHit > 3000) combo = 0;
        lastOwnHealth = hp;

        if (target != null && (target.isRemoved() || !target.isAlive() || now - targetSeen > 5000)) target = null;

        if (++ticks % 2 == 0) {
            visible.clear();
            int range = Config.get().p().range;
            LivingEntity aimed = null;
            double best = 0.985;
            for (Player other : mc.level.players()) {
                if (other == me || other.isInvisible() || other.isSpectator() || !other.isAlive()) continue;
                if (me.distanceTo(other) > range || !me.hasLineOfSight(other)) continue;
                visible.add(other);
                Vec3 to = other.getEyePosition(1f).add(0, -0.5, 0).subtract(me.getEyePosition(1f)).normalize();
                double dot = to.dot(me.getViewVector(1f));
                if (dot > best) { best = dot; aimed = other; }
            }
            if (aimed != null) { target = aimed; targetSeen = now; }
        }
    }

    static void reset() {
        target = null;
        pending = null;
        visible.clear();
        combo = 0;
        lastHit = critUntil = 0;
    }
}
