package org.entos.fairlight.scene;

import org.entos.fairlight.core.def.Catalog;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Brain;
import org.entos.fairlight.core.model.World;

import java.util.List;

/** Finds the light sources in a scene: fires and lamps, dragon fire, sparks, light through openings and the player's glow. */
public final class LightBuilder {
    private LightBuilder() { }

    /** Slot of a space in this scene: 0 for the current space, 1.. for a glimpse, -1 if not shown. */
    static int slotOf(Scene scene, String spaceId) {
        if (spaceId == null) return -1;
        if (spaceId.equals(scene.spaceId)) return 0;
        for (int k = 0; k < scene.glimpses.size() && k < 6; k++) if (spaceId.equals(scene.glimpses.get(k).spaceId)) return k + 1;
        return -1;
    }

    public static void build(World world, Scene scene, Environment env) {
        List<Light> out = scene.lights;
        for (Body b : world.bodies.values()) {
            if (!b.present()) continue;
            int slot = slotOf(scene, b.spaceId);
            if (slot < 0) continue;
            double top = b.z + b.sz;
            switch (b.kind) {
                case "torch" -> out.add(Light.point(b.x, b.y, top + 0.1, 0xffa050, 1.5f, 3.6f, slot, b.id));
                case "walltorch" -> out.add(Light.point(b.x, b.y, top + 0.05, 0xffa050, 1.4f, 3.4f, slot, b.id));
                case "brazier" -> out.add(Light.point(b.x, b.y, top + 0.25, 0xff9040, 1.9f, 4.2f, slot, b.id));
                case "embers" -> out.add(Light.point(b.x, b.y, top + 0.15, 0xff6a28, 1.1f, 3.4f, slot, b.id));
                case "candle" -> out.add(Light.point(b.x, b.y, top + 0.08, 0xffd080, 0.7f, 2.0f, slot, b.id));
                case "lantern" -> out.add(Light.point(b.x, b.y, b.z + b.sz * 0.5, 0xffc070, 1.0f, 2.8f, slot, b.id));
                case "forge" -> out.add(Light.point(b.x, b.y, top + 0.2, 0xff6a20, 1.9f, 4.2f, slot, b.id));
                case "hearth" -> out.add(Light.point(b.x, b.y + b.sy * 0.6, b.z + 0.4, 0xff7a28, 1.8f, 4.0f, slot, b.id));
                case "dragon" -> dragon(world, b, slot, out);
                default -> { }
            }
        }
        for (DrawItem it : scene.items) {
            if (it.kind() != DrawItem.Kind.EFFECT || !"spark".equals(it.sprite())) continue;
            double age = it.phase() / Math.max(1.0, Double.parseDouble(it.state()));
            if (age >= 1) continue;
            out.add(Light.point(it.box().centreX(), it.box().centreY(), it.box().minZ(), 0xffd080, (float) (0.9 * (1 - age)), 1.3f, 0, 0));
        }
        if (env == null || env.ambientOnly) return;
        float[] here = env.ambient(scene.kind, scene.outdoors, Environment.TOP);
        double hereLum = EnvironmentBuilder.lum(here);
        // light through doors and windows from a brighter neighbour
        for (int k = 0; k < scene.glimpses.size() && k < 6; k++) {
            Scene.Glimpse g = scene.glimpses.get(k);
            float[] there = env.ambient(g.kind, g.outdoors, Environment.TOP);
            double gain = EnvironmentBuilder.lum(there) - hereLum;
            if (gain < 0.08) continue;
            double cx = 0, cy = 0, cz = 0;
            for (double[] p : g.front) { cx += p[0] / 4; cy += p[1] / 4; cz += p[2] / 4; }
            cz = Math.min(cz, g.front[0][2] + 1.2); // an open side reaches the sky; the light comes in at head height
            boolean alongX = Math.abs(g.front[0][1] - g.front[1][1]) < 1e-6;
            if (alongX) cy += 0.6; else cx += 0.6;
            double l = Math.max(1e-6, EnvironmentBuilder.lum(there));
            out.add(new Light(cx, cy, cz, cx, cy, cz, (float) (there[0] / l), (float) (there[1] / l), (float) (there[2] / l),
                (float) Math.min(1.2, gain * 1.6), 3.0f, 0, 0, false));
        }
        // in the dark the player lights the lantern at her belt; a soft light in front of her keeps her face seen
        Body p = world.player();
        if (p != null && p.present() && slotOf(scene, p.spaceId) == 0) {
            double f = Math.max(0, Math.min(1, (0.42 - hereLum) / 0.30));
            if (f > 0) out.add(Light.point(p.x + 0.55, p.y + 0.55, p.z + 0.9, 0xfff0d8, (float) (0.5 * f), 2.4f, 0, 0));
            if (f > 0.15) {
                double fx = p.facing.ux(), fy = p.facing.uy();
                double lx = p.x + 0.03 * fx - 0.15 * fy, ly = p.y + 0.03 * fy + 0.15 * fx;
                out.add(Light.point(lx, ly, p.z + 0.42, 0xffd8a0, (float) (1.2 * f), 4.6f, 0, p.id));
                for (int i = 0; i < scene.items.size(); i++) {
                    DrawItem it = scene.items.get(i);
                    if (it.bodyId() != p.id || (it.flags() & DrawItem.LANTERN) != 0) continue;
                    scene.items.set(i, new DrawItem(it.kind(), it.box(), it.sprite(), it.bodyId(), it.facing(), it.state(), it.phase(),
                        it.flags() | DrawItem.LANTERN));
                }
            }
        }
    }

    private static void dragon(World world, Body d, int slot, List<Light> out) {
        Brain br = d.brain;
        if (br == null || br.headId < 0) return;
        Body head = world.bodies.get(br.headId);
        double ax = br.aimX - head.x, ay = br.aimY - head.y, al = Math.max(1e-6, Math.sqrt(ax * ax + ay * ay));
        if (br.state == Brain.State.FIRE) {
            // the light runs along the fire and stops where a stone stops the flames
            double len = Math.min(Catalog.Dragon.FIRE_LENGTH, FireGeometry.of(world, d, head).firstHit(ax / al, ay / al));
            double z = d.z + 0.6;
            out.add(new Light(head.x, head.y, z, head.x + ax / al * len, head.y + ay / al * len, z, 1f, 0.55f, 0.22f, 2.6f, 2.8f,
                slot, d.id, true));
        } else if (br.state == Brain.State.STRAFE) {
            // the fire from the air lights the ground where it lands, and the stream down to it
            double[] u = org.entos.fairlight.core.sim.DragonReach.flightDirection(br), g = org.entos.fairlight.core.sim.DragonReach.strafeGround(head, u);
            out.add(new Light(head.x + u[0], head.y + u[1], head.z, g[0], g[1], br.groundZ + 0.4, 1f, 0.55f, 0.22f, 2.4f, 2.8f, slot, d.id, false));
            out.add(Light.point(g[0], g[1], br.groundZ + 0.3, 0xff8030, 1.4f, 3.2f, slot, d.id + 1));
        } else if ((br.state == Brain.State.LAND || br.state == Brain.State.REST && br.afterRest == 2) && d.actor != null && d.actor.health > 0) {
            // the burning trail glows on for a while
            int t = br.state == Brain.State.LAND ? br.timer : 45 + br.timer;
            if (t < 200) {
                double mx = (br.flyX0 + br.flyX1) / 2, my = (br.flyY0 + br.flyY1) / 2;
                double[] u = org.entos.fairlight.core.sim.DragonReach.flightDirection(br);
                float f = (float) (1.2 * (1 - t / 200.0));
                out.add(Light.point(mx + u[0] * 3.5, my + u[1] * 3.5, br.groundZ + 0.3, 0xff7028, f, 3.4f, slot, d.id + 1));
            }
        } else if (br.state == Brain.State.INHALE) {
            out.add(Light.point(head.x, head.y, head.z + 0.5, 0xff5010, 1.2f, 2.2f, slot, d.id));
        } else if (br.state == Brain.State.REST && br.afterRest == 1 && br.timer < 90 && d.actor != null && d.actor.health > 0) {
            // the scorched ground still glows for a while; not marked as fire, so stones throw no shadow from it
            double len = Math.min(Catalog.Dragon.FIRE_LENGTH, FireGeometry.of(world, d, head).firstHit(ax / al, ay / al)) * 0.55;
            float f = (float) (1.3 * (1 - br.timer / 90.0));
            out.add(Light.point(head.x + ax / al * len, head.y + ay / al * len, d.z + 0.3, 0xff7028, f, 3.0f, slot, d.id + 1));
        }
    }
}
