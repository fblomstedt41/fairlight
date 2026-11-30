package org.entos.fairlight.game;

import org.entos.fairlight.core.def.Rules;
import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.core.sim.InputFrame;
import org.entos.fairlight.core.sim.Simulation;
import org.entos.fairlight.core.sim.StepResult;
import org.entos.fairlight.scene.CameraDirector;
import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.Scene;
import org.entos.fairlight.scene.SceneBuilder;

import java.util.ArrayList;
import java.util.List;

/** Ett pågående spel: världen, reglerna och kameran. Går att köra utan fönster. */
public final class Session {
    public final World world;
    public final Simulation sim;
    public final CameraDirector director = new CameraDirector();

    public Session(World world, Rules rules) {
        this.world = world;
        this.sim = new Simulation(world, rules);
        director.snap(world);
    }

    public Session(World world) { this(world, new Rules()); }

    /** En kortlivad effekt: gnistor, damm eller aska. Rent för ögat, påverkar inte spelet. */
    public record Effect(String kind, double x, double y, double z, String spaceId, long start, int ticks) { }

    private final List<Effect> effects = new ArrayList<>();

    public List<Effect> effects() { return effects; }

    public StepResult step(InputFrame in) {
        StepResult r = sim.step(in);
        for (GameEvent e : r.events()) react(e);
        effects.removeIf(fx -> world.tick - fx.start() >= fx.ticks());
        director.step(world, Rules.DT);
        return r;
    }

    private void add(String kind, Body b, double zFrac, int ticks) {
        if (b == null) return;
        effects.add(new Effect(kind, b.x, b.y, b.z + b.sz * zFrac, b.spaceId, world.tick, ticks));
    }

    private void react(GameEvent e) {
        if (e instanceof GameEvent.Hit h) {
            Body t = world.bodies.get(h.target());
            // a blow on the dragon lands on its head
            if (t != null && "dragon".equals(t.kind) && t.brain != null && t.brain.headId >= 0) t = world.bodies.get(t.brain.headId);
            add("spark", t, 0.6, 10);
            if (t != null && t.id == world.playerId) director.shake(8, 2);
        } else if (e instanceof GameEvent.Blocked b) {
            Body a = world.bodies.get(b.attacker());
            if (a != null) {
                Dir8 f = a.facing;
                effects.add(new Effect("spark", a.x + f.dx * 0.6, a.y + f.dy * 0.6, a.z + 0.6, a.spaceId, world.tick, 8));
            }
        } else if (e instanceof GameEvent.Landed l && l.height() >= 0.6) {
            add("dust", world.bodies.get(l.body()), 0, 22);
        } else if (e instanceof GameEvent.Pushed p) {
            add("dust", world.bodies.get(p.target()), 0, 18);
        } else if (e instanceof GameEvent.Died d && !"player".equals(d.kind()) && !"dragon".equals(d.kind())) {
            Body b = world.bodies.get(d.body());
            add("ash", b, 0.2, 45);
            // the figure falls apart into ash where it stood
            if (b != null && SceneBuilder.FIGURES.contains(b.kind)) add("crumble:" + b.kind + ":" + b.facing.name(), b, 0, 42);
        } else if (e instanceof GameEvent.Dragon d) {
            switch (d.what()) {
                case "thud", "stunned" -> director.shake(20, 5);
                case "wake", "rage" -> director.shake(30, 3);
                case "claw" -> director.shake(8, 2);
                case "tail" -> director.shake(10, 3);
                case "death" -> {
                    director.shake(45, 4);
                    for (Body b : world.bodies.values()) if ("dragon".equals(b.kind)) add("ash", b, 0.3, 90);
                }
                default -> { }
            }
        }
    }

    public Scene scene() {
        Scene scene = SceneBuilder.build(world, world.player().spaceId, false);
        for (Effect fx : effects) {
            if (!fx.spaceId().equals(scene.spaceId)) continue;
            scene.items.add(new DrawItem(DrawItem.Kind.EFFECT, Bounds3D.ofCentre(fx.x(), fx.y(), fx.z(), 0.1, 0.1, 0.1),
                fx.kind(), -1, Dir8.S, String.valueOf(fx.ticks()), world.tick - fx.start()));
        }
        return org.entos.fairlight.scene.Atmosphere.decorate(scene, world);
    }
}
