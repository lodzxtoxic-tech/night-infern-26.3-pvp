package dev.nightinferno;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.server.level.ParticleStatus;

/** Changes only vanilla video settings. It does not patch the renderer. */
public final class FpsProfiles {
    public static final class Saved {
        int render, simulation;
        double entities;
        boolean shadows;
        ParticleStatus particles;
        CloudStatus clouds;
    }

    public static void apply(Config.Fps fps) {
        Options o = Minecraft.getInstance().options;
        Config c = Config.get();
        if (fps == Config.Fps.OFF) {
            Saved s = c.original;
            if (s == null) return;
            set(o, s.render, s.simulation, s.entities, s.shadows, s.particles, s.clouds);
            c.original = null;
        } else {
            if (c.original == null) {
                Saved s = new Saved();
                s.render = o.renderDistance().get();
                s.simulation = o.simulationDistance().get();
                s.entities = o.entityDistanceScaling().get();
                s.shadows = o.entityShadows().get();
                s.particles = o.particles().get();
                s.clouds = o.cloudStatus().get();
                c.original = s;
            }
            switch (fps) {
                case POTATO -> set(o, 4, 5, 0.5, false, ParticleStatus.MINIMAL, CloudStatus.OFF);
                case LOW -> set(o, 6, 5, 0.75, false, ParticleStatus.MINIMAL, CloudStatus.OFF);
                case BALANCED -> set(o, 8, 6, 1.0, false, ParticleStatus.DECREASED, CloudStatus.FAST);
                case HIGH -> set(o, 12, 8, 1.0, true, ParticleStatus.DECREASED, CloudStatus.FAST);
                default -> set(o, 16, 10, 1.25, true, ParticleStatus.ALL, CloudStatus.FANCY);
            }
        }
        o.save();
    }

    private static void set(Options o, int render, int sim, double ent, boolean shadows, ParticleStatus p, CloudStatus cl) {
        o.renderDistance().set(render);
        o.simulationDistance().set(sim);
        o.entityDistanceScaling().set(ent);
        o.entityShadows().set(shadows);
        o.particles().set(p);
        o.cloudStatus().set(cl);
    }
}
