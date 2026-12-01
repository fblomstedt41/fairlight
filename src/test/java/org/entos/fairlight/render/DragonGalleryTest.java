package org.entos.fairlight.render;

import org.entos.fairlight.core.def.Catalog;
import org.entos.fairlight.core.level.WorldBuilder;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Brain;
import org.entos.fairlight.core.model.DaySettings;
import org.entos.fairlight.core.model.SpaceKind;
import org.entos.fairlight.core.model.WeatherSettings;
import org.entos.fairlight.core.model.World;
import org.entos.fairlight.game.Session;
import org.entos.fairlight.scene.Camera;
import org.entos.fairlight.scene.Projection;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pictures of the dragon in every state, and of its fire against a stone, to look through without playing. */
public class DragonGalleryTest {
    /** States in the order the gallery shows them, with the tick inside the state to show. */
    public static final String[][] POSES = {
        { "sleep", "0" }, { "aim", "40" }, { "inhale", "20" }, { "fire", "40" }, { "rest", "60" },
        { "turn", "45" }, { "crouch", "30" }, { "charge", "10" }, { "stunned", "60" }, { "dead", "60" },
        { "aim", "20", "claw", "36" }, { "aim", "20", "claw", "45" }, { "aim", "20", "tail", "40" }, { "aim", "20", "tail", "54" },
        { "turn", "50", "turn", "0" }, { "takeoff", "40" }, { "hover", "30" }, { "hover", "42" }, { "strafe", "24" }, { "land", "24" } };

    public record Arena(World world, Body dragon, Body player, Body stone) {}

    /** A field with the dragon facing south, a stone block in front of it and the player beside it. */
    public static Arena arena(double hour) {
        WorldBuilder b = new WorldBuilder();
        b.room("F", SpaceKind.FIELD, 0, 0, 22, 16, 0, 6, 2.5);
        Body p = b.player(14.6, 9.6, 0);
        Body d = b.dragon("askvinge", 11, 5, 0);
        Body stone = b.thing("stoneblock", 11, 10.6, 0);
        World w = b.build();
        w.day = DaySettings.fixed(hour);
        w.weather = WeatherSettings.CLEAR;
        w.tick = 600;
        return new Arena(w, d, p, stone);
    }

    /** Puts the dragon in a state as the rules would, at the given tick of that state, aiming at the player. */
    public static void pose(Arena a, String state, int timer) {
        Body d = a.dragon();
        Brain br = d.brain;
        br.state = Brain.State.valueOf(state.toUpperCase());
        br.timer = timer;
        br.phase = "sleep".equals(state) ? 0 : 1;
        br.aimX = a.player().x;
        br.aimY = a.player().y;
        if ("dead".equals(state)) d.actor.health = 0;
        boolean lowered = Set.of("sleep", "rest", "stunned", "dead").contains(state);
        Body head = a.world().bodies.get(br.headId);
        head.x = d.x + br.faceX * Catalog.Dragon.HEAD_OFFSET;
        head.y = d.y + br.faceY * Catalog.Dragon.HEAD_OFFSET;
        head.z = d.z + (lowered ? 0 : Catalog.Dragon.HEAD_RAISED_Z);
        head.facing = d.facing;
        if (org.entos.fairlight.core.sim.DragonReach.flying(br)) {
            // in the air over a line south past the player, as the rules fly it
            double fly = Catalog.Dragon.FLY_HEIGHT;
            br.groundZ = 0;
            br.flyX0 = 11;
            br.flyY0 = 5;
            br.flyX1 = 11;
            br.flyY1 = 13;
            br.flown = "strafe".equals(state) ? timer * Catalog.Dragon.STRAFE_SPEED / 60.0 : 0;
            d.y = 5 + br.flown;
            d.z = switch (state) {
                case "takeoff" -> fly * ease(timer / 60.0);
                case "land" -> fly * (1 - Math.pow(timer / 45.0, 2));
                default -> fly;
            };
            head.x = d.x;
            head.y = d.y + Catalog.Dragon.HEAD_OFFSET;
            head.z = d.z + 0.4;
            br.aimX = 11;
            br.aimY = 16;
        }
    }

    private static double ease(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** The window's picture with the camera on the dragon, cut to w x h around it. */
    public static BufferedImage picture(Arena a, int w, int h) {
        Session s = new Session(a.world());
        Body d = a.dragon();
        Camera cam = new Camera();
        cam.cx = Projection.sx(d.x + 0.8, d.y + 0.8);
        cam.cy = Projection.sy(d.x + 0.8, d.y + 0.8, 1.0 + d.z * 0.8);
        cam.zoom = 0.6;
        BufferedImage full = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = full.createGraphics();
        new FrameComposer().draw(g, 1280, 720, s.scene(), cam, GalleryTest.ART);
        g.dispose();
        return full.getSubimage((1280 - w) / 2, (720 - h) / 2, w, h);
    }

    @Test
    void everyPoseAndTheFire() throws Exception {
        Path dir = Path.of("target/gallery");
        Files.createDirectories(dir);
        int cw = 420, ch = 330, cols = 5;
        BufferedImage sheet = new BufferedImage(cw * cols, ch * ((POSES.length + cols - 1) / cols), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        for (int i = 0; i < POSES.length; i++) {
            Arena a = arena(13);
            String[] ps = POSES[i];
            pose(a, ps[0], Integer.parseInt(ps[1]));
            String label = ps[0];
            if (ps.length > 2) {
                Brain br = a.dragon().brain;
                if ("turn".equals(ps[2])) {
                    br.turnX = 1;
                    br.turnY = 0;
                    label = "turn to east";
                } else {
                    br.limb = "claw".equals(ps[2]) ? 1 : 2;
                    br.limbTimer = Integer.parseInt(ps[3]);
                    label = ps[2] + " " + ps[3];
                }
            }
            int x = i % cols * cw, y = i / cols * ch;
            g.drawImage(picture(a, cw, ch), x, y, null);
            BitmapFont.draw(g, label, x + 8, y + 8, 2, Color.WHITE);
        }
        g.dispose();
        ImageIO.write(sheet, "png", dir.resolve("dragon_poses.png").toFile());
        for (double hour : new double[] { 13, 1 }) {
            Arena a = arena(hour);
            a.player().x = 11;
            a.player().y = 13.2;
            pose(a, "fire", 40);
            ImageIO.write(picture(a, 900, 600), "png", dir.resolve(hour > 6 ? "dragon_fire_day.png" : "dragon_fire_night.png").toFile());
            // the fire from the air, halfway along its pass, with the trail burning behind it
            Arena air = arena(hour);
            air.player().x = 13.4;
            air.player().y = 11;
            pose(air, "strafe", 60);
            ImageIO.write(picture(air, 900, 600), "png", dir.resolve(hour > 6 ? "dragon_fire_air_day.png" : "dragon_fire_air_night.png").toFile());
        }
        assertTrue(Files.size(dir.resolve("dragon_poses.png")) > 5000);
    }
}
