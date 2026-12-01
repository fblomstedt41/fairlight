package org.entos.fairlight.testkit;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * Jämför en ritad bild med en sparad referensbild.
 * -Dgolden.update=true skriver om referenserna, -Dgolden.only=namn begränsar det till en bild.
 */
public final class Golden {
    private static final Path DIR = Path.of("src/test/resources/golden");
    private static final Path DIFF = Path.of("target/golden-diff");

    private Golden() { }

    public static void assertMatches(String name, BufferedImage actual) { assertMatches(name, actual, 0, 0); }

    /**
     * @param channelTolerance största tillåtna skillnad per färgkanal
     * @param maxBadFraction   andel bildpunkter som får avvika mer än så
     */
    public static void assertMatches(String name, BufferedImage actual, int channelTolerance, double maxBadFraction) {
        Path ref = DIR.resolve(name + ".png");
        String only = System.getProperty("golden.only");
        boolean update = Boolean.getBoolean("golden.update") && (only == null || only.equals(name));
        try {
            if (update) {
                Files.createDirectories(DIR);
                ImageIO.write(actual, "png", ref.toFile());
                return;
            }
            if (!Files.exists(ref)) {
                throw new AssertionError("Referensbilden " + ref + " saknas. Kör med -Dgolden.update=true och granska bilden.");
            }
            BufferedImage expected = ImageIO.read(ref.toFile());
            String problem = null;
            BufferedImage diff = null;
            if (expected.getWidth() != actual.getWidth() || expected.getHeight() != actual.getHeight()) {
                problem = "storleken skiljer: " + actual.getWidth() + "x" + actual.getHeight() + " mot "
                    + expected.getWidth() + "x" + expected.getHeight();
            } else {
                int bad = 0;
                diff = new BufferedImage(actual.getWidth(), actual.getHeight(), BufferedImage.TYPE_INT_RGB);
                for (int y = 0; y < actual.getHeight(); y++) {
                    for (int x = 0; x < actual.getWidth(); x++) {
                        int a = actual.getRGB(x, y), e = expected.getRGB(x, y);
                        int d = Math.max(Math.abs((a >> 16 & 255) - (e >> 16 & 255)),
                            Math.max(Math.abs((a >> 8 & 255) - (e >> 8 & 255)), Math.abs((a & 255) - (e & 255))));
                        if (d > channelTolerance) {
                            bad++;
                            diff.setRGB(x, y, 0xff00ff);
                        } else {
                            int grey = ((e >> 16 & 255) + (e >> 8 & 255) + (e & 255)) / 6;
                            diff.setRGB(x, y, grey << 16 | grey << 8 | grey);
                        }
                    }
                }
                double fraction = bad / (double) (actual.getWidth() * actual.getHeight());
                if (fraction > maxBadFraction) problem = bad + " bildpunkter avviker";
            }
            if (problem != null) {
                Files.createDirectories(DIFF);
                ImageIO.write(actual, "png", DIFF.resolve(name + ".actual.png").toFile());
                ImageIO.write(expected, "png", DIFF.resolve(name + ".expected.png").toFile());
                if (diff != null) ImageIO.write(diff, "png", DIFF.resolve(name + ".diff.png").toFile());
                Files.writeString(DIFF.resolve("index.html"),
                    "<h3>" + name + ": " + problem + "</h3><p>faktisk, förväntad, skillnad</p>"
                        + "<img src='" + name + ".actual.png'> <img src='" + name + ".expected.png'> <img src='"
                        + name + ".diff.png'><hr>\n",
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                throw new AssertionError("Bilden " + name + " stämmer inte med referensen: " + problem
                    + ". Se target/golden-diff/index.html");
            }
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }
}
