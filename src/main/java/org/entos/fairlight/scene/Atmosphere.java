package org.entos.fairlight.scene;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Layer;
import org.entos.fairlight.core.model.Piece;
import org.entos.fairlight.core.model.World;

/** Adds light, sky and contact shadows to a built scene. */
public final class Atmosphere {
    private Atmosphere() { }

    public static Scene decorate(Scene scene, World world) { return decorate(scene, world, EnvironmentBuilder.build(world)); }

    public static Scene decorate(Scene scene, World world, Environment env) {
        scene.env = env;
        scene.tick = world.tick;
        LightBuilder.build(world, scene, env);
        shadows(world, scene);
        casters(world, scene);
        return scene;
    }

    /** What throws shadows on the floor of the current space: walls on its edges and solid bodies in it. */
    private static void casters(World world, Scene scene) {
        double[] b = scene.bounds;
        if (b == null) return;
        Bounds3D room = new Bounds3D(b[0] - 0.2, b[1] - 0.2, b[4] - 0.01, b[2] + 0.2, b[3] + 0.2, b[4] + 12);
        for (Piece p : world.statics()) {
            if (p.part() == Piece.Part.FLOOR || p.part() == Piece.Part.BARS) continue;
            if (p.box().intersects(room, 1e-6) && p.box().maxZ() > b[4] + 0.05) scene.casters.add(p.box());
        }
        for (Body o : world.bodies.values()) {
            if (!o.solidNow() || o.layer == Layer.ITEM || !scene.spaceId.equals(o.spaceId)) continue;
            if ("plate".equals(o.kind) || "step".equals(o.kind)) continue;
            scene.casters.add(o.bounds());
            if (o.sz >= org.entos.fairlight.core.def.Catalog.Dragon.COVER_HEIGHT - 1e-6 && o.actor == null) scene.fireCasters.add(o.bounds());
        }
        for (Body d : world.bodies.values()) {
            if (d.brain == null || d.brain.headId < 0 || !scene.spaceId.equals(d.spaceId) || !"dragon".equals(d.kind)) continue;
            org.entos.fairlight.core.model.Brain br = d.brain;
            Body head = world.bodies.get(br.headId);
            double ax = br.aimX - head.x, ay = br.aimY - head.y, al = Math.max(1e-6, Math.sqrt(ax * ax + ay * ay));
            if (br.state == org.entos.fairlight.core.model.Brain.State.FIRE) {
                scene.fireOrigin = new double[] { head.x, head.y, d.z, ax / al, ay / al };
            }
            int stage = br.state == org.entos.fairlight.core.model.Brain.State.INHALE ? 0
                : br.state == org.entos.fairlight.core.model.Brain.State.FIRE ? 1
                : br.state == org.entos.fairlight.core.model.Brain.State.REST && br.afterRest == 1 && br.timer < 150 ? 2 : -1;
            if (stage < 0 || d.actor == null || d.actor.health <= 0) continue;
            // the mouth sits at the end of the snout, towards the aim
            double ux = ax / al, uy = ay / al;
            double mz = head.z + 0.42 - 0.12;
            scene.breath = new Scene.Breath(head.x, head.y, head.x + ux * 0.95, head.y + uy * 0.95, mz, ux, uy, d.z, stage, br.timer, d.id,
                FireGeometry.of(world, d, head));
        }
    }

    private static boolean casts(Body b) {
        if (!b.present() || b.door != null) return false;
        return switch (b.kind) {
            case "step", "plate", "dragonhead", "walltorch", "lantern", "hook", "niche", "spring", "embers" -> false;
            default -> true;
        };
    }

    /** A soft shadow under each body, on the surface right below it. */
    private static void shadows(World world, Scene scene) {
        for (DrawItem it : scene.items) {
            if (it.kind() != DrawItem.Kind.BODY || it.bodyId() < 0) continue;
            Body b = world.bodies.get(it.bodyId());
            if (b == null || !casts(b)) continue;
            double zs = b.grounded || b.fixed ? b.z : below(world, b);
            double lift = b.z - zs;
            float strength = (float) (0.55 * Math.max(0, 1 - lift / 2.5));
            if (strength <= 0.02) continue;
            double grow = b.layer == Layer.ITEM ? 0.75 : 0.62;
            scene.shadows.add(new Shadow(b.x, b.y, zs, b.sx * grow, b.sy * grow, strength));
        }
    }

    /** Height of the highest surface under the body's centre. */
    private static double below(World world, Body b) {
        double best = -1e9;
        for (Piece p : world.statics()) {
            Bounds3D box = p.box();
            if (b.x >= box.minX() && b.x <= box.maxX() && b.y >= box.minY() && b.y <= box.maxY() && box.maxZ() <= b.z + 1e-6) {
                best = Math.max(best, box.maxZ());
            }
        }
        for (Body o : world.bodies.values()) {
            if (o == b || !o.solidNow() || o.layer == Layer.ITEM || o.actor != null) continue;
            Bounds3D box = o.bounds();
            if (b.x >= box.minX() && b.x <= box.maxX() && b.y >= box.minY() && b.y <= box.maxY() && box.maxZ() <= b.z + 1e-6) {
                best = Math.max(best, box.maxZ());
            }
        }
        return best < -1e8 ? b.z : best;
    }
}
