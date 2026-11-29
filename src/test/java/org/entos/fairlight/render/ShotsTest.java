package org.entos.fairlight.render;

import org.entos.fairlight.core.level.WorldBuilder;
import org.entos.fairlight.testkit.Fixtures;
import org.entos.fairlight.testkit.Golden;
import org.entos.fairlight.testkit.Shots;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/** Fasta scener som jämförs med sparade referensbilder. */
class ShotsTest {
    @Test
    void font() {
        BufferedImage img = new BufferedImage(400, 60, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        BitmapFont.draw(g, "ABCDEFGHIJKLMNOPQRSTUVWXYZÅÄÖ 0123456789", 4, 4, 1, Color.WHITE);
        BitmapFont.draw(g, "abcdefghijklmnopqrstuvwxyzåäö .,:;!?-+=/()'\"%", 4, 16, 1, Color.WHITE);
        BitmapFont.draw(g, "Askvinge är fallen: 25 kg", 4, 30, 2, Color.YELLOW);
        g.dispose();
        Golden.assertMatches("font", img);
    }

    @Test
    void roomSeenFromInside() {
        WorldBuilder b = Fixtures.threeSpaces();
        b.player(3, 5, 0);
        Golden.assertMatches("fixture_room", Shots.picture(b.build()));
    }

    @Test
    void yardWithGlimpseIntoTheRoom() {
        WorldBuilder b = Fixtures.threeSpaces();
        b.player(8, 5, 0);
        Golden.assertMatches("fixture_yard", Shots.picture(b.build()));
    }

    @Test
    void upperFloor() {
        WorldBuilder b = Fixtures.threeSpaces();
        b.player(3, 5, 2.5);
        Golden.assertMatches("fixture_upper", Shots.picture(b.build()));
    }

    private static java.awt.image.BufferedImage art(String space, java.util.function.Consumer<org.entos.fairlight.core.model.World> setup) {
        org.entos.fairlight.core.model.World w = org.entos.fairlight.core.level.WorldFactory.build(
            org.entos.fairlight.core.level.BaseLevel.def());
        org.junit.jupiter.api.Assertions.assertTrue(GalleryTest.placePlayer(w, w.spaces.get(space)));
        setup.accept(w);
        return Shots.of(w, new org.entos.fairlight.art.ArtPainter(), 1).image();
    }

    /** Spelets riktiga bilder i tre utrymmen: gård, kök och fältet med draken vaken. */
    @Test
    void artInTheBaseLevel() {
        Golden.assertMatches("art_yard", art("C", w -> { }));
        Golden.assertMatches("art_kitchen", art("K", w -> { }));
        Golden.assertMatches("art_field", art("FD", w -> {
            org.entos.fairlight.core.model.Body d = w.byName("askvinge");
            d.brain.state = org.entos.fairlight.core.model.Brain.State.FIRE;
            d.brain.phase = 1;
            w.player().x = 15;
            w.player().y = 12;
            d.brain.aimX = 15;
            d.brain.aimY = 12;
            w.bodies.get(d.brain.headId).z = 2;
        }));
    }
}
