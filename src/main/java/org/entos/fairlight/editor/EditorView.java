package org.entos.fairlight.editor;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.level.LevelDef;
import org.entos.fairlight.core.level.LevelDef.OpeningDef;
import org.entos.fairlight.core.level.LevelDef.SpaceDef;
import org.entos.fairlight.core.level.LevelDef.ThingDef;
import org.entos.fairlight.core.level.LevelDef.WallDef;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.render.BitmapFont;
import org.entos.fairlight.render.FrameComposer;
import org.entos.fairlight.render.Iso;
import org.entos.fairlight.art.PixelArt;
import org.entos.fairlight.scene.Camera;
import org.entos.fairlight.scene.DrawItem;
import org.entos.fairlight.scene.Projection;
import org.entos.fairlight.scene.Scene;
import org.entos.fairlight.scene.SceneBuilder;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.geom.AffineTransform;
import java.util.List;

/** The editor's picture: the current space drawn with the game's own drawing code, and markings on top. */
public final class EditorView {
    public final Camera camera = new Camera();
    private final FrameComposer composer = new FrameComposer();
    /** The rectangle dragged out with the mouse for a new space: {x0, y0, x1, y1}, or null. */
    public double[] rubber;

    /** Sets the camera so the whole current space is seen. */
    public void frame(EditorState ed) {
        SpaceDef s = ed.space();
        if (s == null) return;
        double[] r = Projection.screenRect(new Bounds3D(s.minX - 1, s.minY - 1, s.floorZ, s.maxX + 1, s.maxY + 1, s.floorZ + 2.5));
        camera.cx = (r[0] + r[2]) / 2;
        camera.cy = (r[1] + r[3]) / 2;
        double fit = Math.min(Projection.VIEW_W / (r[2] - r[0]), Projection.VIEW_H / (r[3] - r[1]));
        camera.zoom = Math.max(0.3, Math.min(1.0, fit));
    }

    /** The point on the current space's floor under a pixel in the window: {x, y}. */
    public double[] toWorld(EditorState ed, int mx, int my, int w, int h) {
        double scale = w / (double) Projection.VIEW_W * camera.zoom;
        double ax = camera.cx + (mx - w / 2.0) / scale, ay = camera.cy + (my - h / 2.0) / scale;
        double z = ed.space() == null ? 0 : ed.space().floorZ;
        return new double[] { Projection.worldX(ax, ay, z), Projection.worldY(ax, ay, z) };
    }

    /** The thing in front under a pixel in the window, or null. */
    public ThingDef pick(EditorState ed, int mx, int my, int w, int h) {
        if (ed.world == null || ed.spaceId == null) return null;
        double scale = w / (double) Projection.VIEW_W * camera.zoom;
        double ax = camera.cx + (mx - w / 2.0) / scale, ay = camera.cy + (my - h / 2.0) / scale;
        List<DrawItem> items = SceneBuilder.build(ed.world, ed.spaceId, true).items;
        for (int i = items.size() - 1; i >= 0; i--) {
            DrawItem it = items.get(i);
            if (it.kind() != DrawItem.Kind.BODY || !ed.bodyIndex.containsKey(it.bodyId())) continue;
            Bounds3D b = it.box();
            // small things get a larger hit area
            if (b.sizeX() < 0.4 && b.sizeY() < 0.4) b = b.growXY(0.15);
            if (Iso.silhouette(b).contains(ax, ay)) return ed.bodyIndex.get(it.bodyId());
        }
        return null;
    }

    public void draw(Graphics2D g, int w, int h, EditorState ed, PixelArt painter) {
        g.setColor(new Color(0x101018));
        g.fillRect(0, 0, w, h);
        SpaceDef s = ed.space();
        if (ed.world != null && s != null) {
            Scene scene = SceneBuilder.build(ed.world, ed.spaceId, true);
            // the editor shows the hour chosen in its panel; far out it shows plain light, to stay quick
            org.entos.fairlight.scene.Environment env = org.entos.fairlight.scene.EnvironmentBuilder.build(
                org.entos.fairlight.core.model.DaySettings.fixed(ed.previewHour), ed.world.weather, ed.world.tick);
            env.ambientOnly = camera.zoom < 0.5;
            org.entos.fairlight.scene.Atmosphere.decorate(scene, ed.world, env);
            if (env.ambientOnly) scene.lights.clear();
            composer.draw(g, w, h, scene, camera, painter);
            AffineTransform old = g.getTransform();
            double scale = w / (double) Projection.VIEW_W * camera.zoom;
            g.translate(w / 2.0 - camera.cx * scale, h / 2.0 - camera.cy * scale);
            g.scale(scale, scale);
            overlay(g, ed, s, (float) (1 / scale));
            g.setTransform(old);
        }
        text(g, w, h, ed, s);
    }

    private static void quad(Graphics2D g, double x0, double y0, double x1, double y1, double z) {
        g.drawPolygon(Iso.horizontal(new Bounds3D(x0, y0, z, x1, y1, z), z));
    }

    private void overlay(Graphics2D g, EditorState ed, SpaceDef s, float px) {
        double z = s.floorZ;
        g.setStroke(new BasicStroke(px));
        // neighbours as thin outlines
        g.setColor(new Color(255, 255, 255, 50));
        for (SpaceDef o : ed.def.spaces) {
            if (o != s && Math.abs(o.floorZ - s.floorZ) < 0.01) quad(g, o.minX, o.minY, o.maxX, o.maxY, o.floorZ);
        }
        // grid
        g.setColor(new Color(255, 255, 255, 34));
        for (double x = Math.ceil(s.minX); x <= s.maxX; x++) g.drawLine(Iso.px(x, s.minY), Iso.py(x, s.minY, z), Iso.px(x, s.maxY), Iso.py(x, s.maxY, z));
        for (double y = Math.ceil(s.minY); y <= s.maxY; y++) g.drawLine(Iso.px(s.minX, y), Iso.py(s.minX, y, z), Iso.px(s.maxX, y), Iso.py(s.maxX, y, z));
        // openings
        g.setStroke(new BasicStroke(3 * px));
        for (WallDef w : ed.def.walls) {
            double e1 = w.alongX ? s.minY : s.minX, e2 = w.alongX ? s.maxY : s.maxX;
            if (Math.abs(w.at - e1) > 1e-6 && Math.abs(w.at - e2) > 1e-6) continue;
            if (w.baseZ > s.floorZ + 1e-6 || w.baseZ + w.height <= s.floorZ) continue;
            for (OpeningDef o : w.openings) {
                g.setColor(o == ed.selected ? Color.WHITE : switch (o.kind) {
                    case "DOOR" -> o.door != null && o.door.locked ? new Color(0xe05050) : new Color(0xe0a040);
                    case "WINDOW" -> new Color(0x50c0e0);
                    case "OPEN_SIDE" -> new Color(0x60d060);
                    default -> new Color(0xe0e050);
                });
                double zz = z + 0.25;
                if (w.alongX) g.drawLine(Iso.px(o.from, w.at), Iso.py(o.from, w.at, zz), Iso.px(o.to, w.at), Iso.py(o.to, w.at, zz));
                else g.drawLine(Iso.px(w.at, o.from), Iso.py(w.at, o.from, zz), Iso.px(w.at, o.to), Iso.py(w.at, o.to, zz));
            }
        }
        // holes in the floor
        g.setColor(new Color(0x60d0ff));
        for (double[] h : s.holes) quad(g, h[0], h[1], h[2], h[3], z);
        // mechanisms
        g.setStroke(new BasicStroke(2 * px));
        for (LevelDef.TriggerDef t : ed.def.triggers) {
            if (Math.abs(t.z - s.floorZ) > 0.01) continue;
            g.setColor(t == ed.selected ? Color.WHITE : new Color(0xd060d0));
            quad(g, t.x - 0.5, t.y - 0.5, t.x + 0.5, t.y + 0.5, t.z + 0.06);
        }
        // selection
        g.setColor(Color.WHITE);
        if (ed.selected instanceof ThingDef t && ed.world != null) {
            for (Body b : ed.world.bodies.values()) {
                if (ed.bodyIndex.get(b.id) == t) {
                    Polygon p = Iso.silhouette(b.bounds());
                    g.drawPolygon(p);
                }
            }
        } else if (ed.selected instanceof SpaceDef sel) {
            quad(g, sel.minX, sel.minY, sel.maxX, sel.maxY, sel.floorZ);
        }
        if (rubber != null) {
            g.setColor(new Color(0x60d0ff));
            quad(g, Math.min(rubber[0], rubber[2]), Math.min(rubber[1], rubber[3]), Math.max(rubber[0], rubber[2]),
                Math.max(rubber[1], rubber[3]), z);
        }
    }

    private void text(Graphics2D g, int w, int h, EditorState ed, SpaceDef s) {
        g.setColor(new Color(10, 10, 16, 210));
        g.fillRect(0, 0, w, 34);
        String head = "EDITOR   " + (s == null ? "" : s.id + " " + s.name) + "   tool: " + toolName(ed.tool);
        BitmapFont.draw(g, head, 12, 10, 2, new Color(0xe8c050));
        int y = 44;
        if (ed.report != null) {
            List<String> errs = ed.report.errors(), warns = ed.report.warnings();
            for (int i = 0; i < Math.min(5, errs.size()); i++, y += 20) BitmapFont.draw(g, "ERROR: " + clip(errs.get(i)), 12, y, 2, new Color(0xff7060));
            if (errs.size() > 5) {
                BitmapFont.draw(g, "... and " + (errs.size() - 5) + " more errors", 12, y, 2, new Color(0xff7060));
                y += 20;
            }
            for (int i = 0; i < Math.min(2, warns.size()); i++, y += 20) BitmapFont.draw(g, "NOTE: " + clip(warns.get(i)), 12, y, 2, new Color(0xe0c060));
            if (errs.isEmpty()) BitmapFont.draw(g, "The level is valid and can be won", 12, y, 2, new Color(0x70d080));
        }
        g.setColor(new Color(10, 10, 16, 210));
        g.fillRect(0, h - 56, w, 56);
        BitmapFont.draw(g, clip(ed.status), 12, h - 48, 2, Color.WHITE);
        BitmapFont.draw(g, "Click: place or select   Drag: move, new space, stairs   Delete: remove   F5: play-test   Ctrl+Z: undo   Ctrl+S: save   PgUp/PgDn: change space   Esc: menu",
            12, h - 24, 1, new Color(0xa39d8e));
    }

    private static String clip(String s) { return s == null ? "" : s.length() > 100 ? s.substring(0, 100) + "..." : s; }

    public static String toolName(EditorState.Tool t) {
        return switch (t) {
            case SELECT -> "select and move";
            case SPACE -> "new space";
            case STAIRS -> "stairs up";
            case OPENING -> "opening";
            case THING -> "place thing";
            case TRIGGER -> "mechanism";
        };
    }
}
