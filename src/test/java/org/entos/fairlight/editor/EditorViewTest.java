package org.entos.fairlight.editor;

import org.entos.fairlight.art.PixelArt;
import org.entos.fairlight.core.level.LevelDef.ThingDef;
import org.entos.fairlight.scene.Projection;
import org.entos.fairlight.testkit.Golden;
import org.junit.jupiter.api.Test;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

/** The editor's picture and mouse picking, without a window. */
class EditorViewTest {
    private static final int W = 1280, H = 720;

    private static int[] toWindow(EditorView v, double x, double y, double z) {
        double scale = W / (double) Projection.VIEW_W * v.camera.zoom;
        return new int[] { (int) Math.round((Projection.sx(x, y) - v.camera.cx) * scale + W / 2.0),
            (int) Math.round((Projection.sy(x, y, z) - v.camera.cy) * scale + H / 2.0) };
    }

    @Test
    void theMousePointsAtTheFloorAndAtThings() {
        EditorState ed = EditorStateTest.buildMini();
        ed.spaceId = ed.def.spaces.get(0).id;
        EditorView v = new EditorView();
        v.frame(ed);
        int[] m = toWindow(v, 3, 8.5, 0);
        double[] p = v.toWorld(ed, m[0], m[1], W, H);
        assertEquals(3, p[0], 0.03);
        assertEquals(8.5, p[1], 0.03);
        int[] onBarrel = toWindow(v, 4.5, 8.5, 0.3);
        ThingDef hit = v.pick(ed, onBarrel[0], onBarrel[1], W, H);
        assertNotNull(hit);
        assertEquals("barrel", hit.kind);
        int[] empty = toWindow(v, 2.5, 11.3, 0);
        assertNull(v.pick(ed, empty[0], empty[1], W, H));
        int[] player = toWindow(v, 1.5, 10.5, 0.5);
        assertEquals("player", v.pick(ed, player[0], player[1], W, H).kind);
    }

    @Test
    void theEditorPicture() {
        EditorState ed = EditorStateTest.buildMini();
        ed.spaceId = ed.def.spaces.get(0).id;
        ed.selected = ed.def.things.stream().filter(t -> "barrel".equals(t.kind)).findFirst().orElseThrow();
        ed.status = "Ale barrel placed";
        EditorView v = new EditorView();
        v.frame(ed);
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        v.draw(g, W, H, ed, new PixelArt());
        g.dispose();
        Golden.assertMatches("editor_view", img);
    }
}
