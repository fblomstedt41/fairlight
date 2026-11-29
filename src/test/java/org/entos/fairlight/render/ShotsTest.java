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
}
