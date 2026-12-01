package org.entos.fairlight.testkit;

import org.entos.fairlight.art.BoxPainter;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.render.IdPainter;
import org.entos.fairlight.render.ItemPainter;
import org.entos.fairlight.render.Renderer;
import org.entos.fairlight.scene.CameraDirector;
import org.entos.fairlight.scene.Scene;
import org.entos.fairlight.scene.SceneBuilder;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Ritar en värld till en bild i minnet, som spelet skulle visa den när kameran står still. */
public final class Shots {
    private Shots() { }

    public record Shot(BufferedImage image, Scene scene, IdPainter ids, org.entos.fairlight.scene.Camera camera, int k) {
        /** Bildens x för en bildpunkt i grundskala. */
        public double imgX(double artX) { return Math.round(image.getWidth() / 2.0 - camera.cx * k) + artX * k; }
        public double imgY(double artY) { return Math.round(image.getHeight() / 2.0 - camera.cy * k) + artY * k; }
    }

    public static Shot of(World world, ItemPainter painter, int k) {
        Scene scene = SceneBuilder.build(world, world.player().spaceId, false);
        CameraDirector dir = new CameraDirector();
        dir.snap(world);
        double zoom = dir.camera.zoom;
        int w = (int) Math.round(640 * k / zoom), h = (int) Math.round(360 * k / zoom);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        Renderer.draw(g, scene, dir.camera, k, w, h, painter);
        g.dispose();
        return new Shot(img, scene, painter instanceof IdPainter ip ? ip : null, dir.camera, k);
    }

    public static BufferedImage picture(World world) { return of(world, new BoxPainter(), 1).image(); }

    public static Shot ids(World world) { return of(world, new IdPainter(), 1); }
}
