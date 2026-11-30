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
        BitmapFont.draw(g, "Askvinge has fallen: 25 kg", 4, 30, 2, Color.YELLOW);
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

    /** The game's real art and light in three spaces at three hours, with fixed weather. */
    @Test
    void artInTheBaseLevel() {
        Golden.assertMatches("pixel_yard_12", GalleryTest.space("C", 12, false));
        Golden.assertMatches("pixel_kitchen_19", GalleryTest.space("K", 19, false));
        Golden.assertMatches("pixel_field_01", GalleryTest.space("FD", 1, false));
        Golden.assertMatches("pixel_yard_rain", GalleryTest.space("C", 14, true));
    }
}
