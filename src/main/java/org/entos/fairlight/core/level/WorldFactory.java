package org.entos.fairlight.core.level;

import org.entos.fairlight.core.def.Catalog;
import org.entos.fairlight.core.def.Rules;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Opening;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.model.SpaceKind;
import org.entos.fairlight.core.model.World;

import java.util.HashMap;
import java.util.Map;

/** Bygger en spelbar värld av en kartbeskrivning. Samma beskrivning ger alltid samma värld. */
public final class WorldFactory {
    private WorldFactory() { }

    public static World build(LevelDef def) { return build(def, new Rules()); }

    public static World build(LevelDef def, Rules rules) { return build(def, rules, null); }

    /**
     * @param index fylls, om den inte är null, med vilken beskrivning varje låda kom ifrån.
     *              Editorn använder det för att veta vad som ligger under muspekaren.
     */
    public static World build(LevelDef def, Rules rules, Map<Integer, LevelDef.ThingDef> index) {
        WorldBuilder b = new WorldBuilder(rules);
        b.world.name = def.name;
        b.world.winBody = def.winBody;
        if (def.day != null) {
            b.world.day = new org.entos.fairlight.core.model.DaySettings(def.day.startHour, def.day.realMinutesPerDay,
                def.day.fixedHour == null ? Double.NaN : def.day.fixedHour);
        }
        if (def.weather != null) {
            b.world.weather = new org.entos.fairlight.core.model.WeatherSettings(def.weather.seed, def.weather.rain,
                def.weather.cloud);
        }
        for (LevelDef.SpaceDef s : def.spaces) {
            Space sp = b.space(s.id, s.name, SpaceKind.valueOf(s.kind), s.minX, s.minY, s.maxX, s.maxY, s.floorZ,
                s.height, s.floor);
            for (double[] h : s.holes) sp.floorHoles.add(h.clone());
            sp.ambience = s.ambience;
        }
        for (LevelDef.WallDef w : def.walls) {
            b.wall(w.id, w.alongX, w.at, w.from, w.to, w.baseZ, w.height, w.material);
            for (LevelDef.OpeningDef o : w.openings) {
                Opening op;
                if (o.door != null) {
                    Body door = b.door(o.door.name, w.id, o.from, o.to, o.z1 - o.z0);
                    door.door.locked = o.door.locked;
                    door.door.mechanical = o.door.mechanical;
                    door.door.grille = o.door.grille;
                    door.door.boltSide = o.door.boltSide;
                    if (o.door.grille) door.kind = "grille";
                    op = b.findWall(w.id).openings.get(b.findWall(w.id).openings.size() - 1);
                } else {
                    op = b.opening(w.id, Opening.Kind.valueOf(o.kind), o.from, o.to, o.z0, o.z1);
                }
                op.barred = o.barred;
                op.seeThrough = o.seeThrough;
            }
        }
        for (LevelDef.HatchDef h : def.hatches) b.hatch(h.name, h.space, h.minX, h.minY, h.maxX, h.maxY);
        Map<String, Body> named = new HashMap<>();
        Map<Body, String> carriers = new HashMap<>();
        for (LevelDef.ThingDef t : def.things) {
            Body body;
            if ("player".equals(t.kind)) {
                body = b.player(t.x, t.y, t.z);
            } else if ("dragon".equals(t.kind)) {
                body = b.dragon(t.name != null ? t.name : "dragon", t.x, t.y, t.z);
            } else if (Catalog.enemy(t.kind) != null) {
                body = b.enemy(t.kind, t.x, t.y, t.z);
                if (t.patrol != null) body.brain.patrol = t.patrol.clone();
                if (t.faceX != 0 || t.faceY != 0) {
                    body.brain.faceX = t.faceX;
                    body.brain.faceY = t.faceY;
                }
            } else if (t.sx > 0 && t.sy > 0 && t.sz > 0) {
                body = b.fixture(t.kind, t.x, t.y, t.z, t.sx, t.sy, t.sz);
            } else {
                body = t.turned ? b.thingTurned(t.kind, t.x, t.y, t.z) : b.thing(t.kind, t.x, t.y, t.z);
            }
            if (index != null) {
                index.put(body.id, t);
                if (body.brain != null && body.brain.headId >= 0) index.put(body.brain.headId, t);
            }
            if (t.name != null && !"player".equals(t.kind)) body.name = t.name;
            if (body.item != null) {
                if (t.label != null) body.item.label = t.label;
                if (t.text != null) body.item.text = t.text;
                if (t.opens != null) body.item.opens = t.opens;
            }
            if (body.name != null) named.put(body.name, body);
            if (t.carriedBy != null) carriers.put(body, t.carriedBy);
        }
        for (Map.Entry<Body, String> e : carriers.entrySet()) {
            Body carrier = named.get(e.getValue());
            if (carrier != null) b.carries(carrier, e.getKey());
        }
        for (LevelDef.TriggerDef t : def.triggers) {
            if ("BASKET".equals(t.type)) b.basket(t.name, t.x, t.y, t.z, t.needKg, t.door);
            else b.plate(t.name, t.x, t.y, t.z, t.needKg, t.door);
        }
        return b.build();
    }
}
