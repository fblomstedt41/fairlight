package org.entos.fairlight.art;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.render.Surface;
import org.entos.fairlight.render.TexelRaster;
import org.entos.fairlight.scene.DrawItem;

import static org.entos.fairlight.art.Materials.*;

/**
 * People and hounds, built from round shapes in the figure's own frame and posed per animation frame. The pose
 * and frame come in the item's state as "pose:frame", for example "walk:3"; see SceneBuilder.
 */
final class Figures {
    private Figures() { }

    private static final double[] SIN = new double[8], COS = new double[8];

    static {
        for (int i = 0; i < 8; i++) {
            SIN[i] = StrictMath.sin(i * Math.PI / 4);
            COS[i] = StrictMath.cos(i * Math.PI / 4);
        }
    }

    static boolean is(String kind) {
        return "player".equals(kind) || "guard".equals(kind) || "captain".equals(kind) || "hound".equals(kind);
    }

    /** How far a figure's parts may reach from its foot, and how tall it may be drawn. */
    static double reach(String kind) { return "hound".equals(kind) ? 0.75 : 0.85; }

    private static final Surface EYE = flat(new int[] { 0x1a1010 }, 0, 0);
    private static final Surface EMBER_EYE = emissive(new int[] { 0xff6a20, 0xffb040 }, 0.7);
    private static final Surface MARK = emissive(GOLD, 0.9);
    private static final Surface LAMP = emissive(new int[] { 0xffb860, 0xffe0a0, 0xfff4d0 }, 0.6);
    private static final Surface SMEAR = emissive(new int[] { 0xb8c4d0, 0xe8eef4 }, 0.5);

    record Look(Surface tunic, Surface skirt, Surface legs, Surface boots, Surface skin, Surface hair, Surface arms, Surface hands,
                Surface helm, Surface plume, Surface cape, boolean armoured, double height) { }

    static final Look TYRA = new Look(cloth(CLOTH_GREEN, 0.55), cloth(CLOTH_GREEN, 0.45), wood(LEATHER, 0.42, false, 5),
        wood(LEATHER, 0.22, false, 6), flat(SKIN, 0.62, 0.1), strands(HAIR, 0.55, 3), cloth(CLOTH_GREEN, 0.5), flat(SKIN, 0.6, 0.1),
        null, null, null, false, 1.0);
    static final Look SOLDIER = new Look(plates(ARMOUR, 0.52), plates(ARMOUR, 0.4), plates(ARMOUR, 0.42), plates(ARMOUR, 0.3),
        flat(SKIN, 0.5, 0.1), null, plates(ARMOUR, 0.46), plates(ARMOUR, 0.36), metal(ARMOUR, 0.58, 0.12), null, null, true, 1.1);
    static final Look CAPTAIN = new Look(cloth(CLOTH_RED, 0.55), plates(ARMOUR, 0.4), plates(ARMOUR, 0.42), plates(ARMOUR, 0.3),
        flat(SKIN, 0.5, 0.1), null, plates(ARMOUR, 0.48), plates(ARMOUR, 0.36), metal(ARMOUR, 0.62, 0.12), cloth(CLOTH_RED, 0.72),
        cloth(CLOTH_RED, 0.42), true, 1.25);

    static void paint(TexelRaster r, DrawItem it) {
        String st = it.state();
        int c = st.indexOf(':');
        String pose = c < 0 ? st : st.substring(0, c);
        int frame = c < 0 ? 0 : Integer.parseInt(st.substring(c + 1));
        Bounds3D b = it.box();
        Rig g = new Rig(r, b.centreX(), b.centreY(), b.minZ(), it.facing().dx, it.facing().dy, reach(it.sprite()), b.sizeZ() + 0.4);
        try {
            switch (it.sprite()) {
                case "hound" -> hound(g, pose, frame);
                case "guard" -> human(g, SOLDIER, pose, frame, it.flags());
                case "captain" -> human(g, CAPTAIN, pose, frame, it.flags());
                default -> human(g, TYRA, pose, frame, it.flags());
            }
        } finally {
            g.close();
        }
    }

    // ---- people ----------------------------------------------------------------

    private static void human(Rig g, Look k, String pose, int f, int flags) {
        double H = k.height;
        if ("dead".equals(pose)) {
            // lying on the back along the forward axis
            g.egg(-0.05, 0, 0.08, 0.3 * H, 0.13, 0.08, k.tunic);
            g.ball(0.33 * H, 0, 0.08, 0.1, k.armoured ? k.helm : k.skin);
            if (k.hair != null) g.egg(0.37 * H, 0, 0.09, 0.09, 0.11, 0.09, k.hair);
            g.limb(-0.3 * H, 0.06, 0.05, 0.045, -0.62 * H, 0.08, 0.05, 0.035, k.legs);
            g.limb(-0.3 * H, -0.06, 0.05, 0.045, -0.6 * H, -0.12, 0.05, 0.035, k.legs);
            return;
        }
        boolean walk = "walk".equals(pose), run = "run".equals(pose), push = "push".equals(pose);
        boolean moving = walk || run || (push && f > 0);
        double s = moving ? SIN[f & 7] : 0, co = moving ? COS[f & 7] : 1;
        double stride = run ? 0.16 : walk ? 0.11 : push ? 0.07 : 0;
        double lean = run ? 0.05 : push ? 0.08 : "stagger".equals(pose) ? -0.06 : 0;
        double bob = moving ? (run ? 0.03 : 0.015) * Math.abs(co) : 0;
        double breathe = "idle".equals(pose) ? 0.006 * SIN[(f * 2) & 7] : 0;
        boolean jump = "jump".equals(pose), climb = "climb".equals(pose);
        double lift = jump ? 0.08 : 0;

        // legs: hip to knee to ankle, the knee always bent forward
        double hipW = 0.47 * H + bob + lift;
        for (int side = -1; side <= 1; side += 2) {
            double phase = side < 0 ? s : -s, up = side < 0 ? co : -co;
            double fu = stride * phase, fl = moving && up > 0 ? (run ? 0.09 : 0.05) * up : 0;
            if (jump) { fu = side * 0.04; fl = f == 0 ? 0.16 : 0.08; }
            if (climb) { fu = side < 0 == (f == 0) ? 0.12 : -0.02; fl = side < 0 == (f == 0) ? 0.28 : 0.02; }
            double[] hip = { lean * 0.4, side * 0.065, hipW }, ankle = { fu, side * 0.07, 0.07 + fl + lift };
            double[] knee = { (hip[0] + ankle[0]) / 2 + 0.05 + fl * 0.4, side * 0.068, (hip[2] + ankle[2]) / 2 + 0.01 };
            g.limb(hip, 0.066, knee, 0.052, k.legs);
            g.limb(knee, 0.052, ankle, 0.043, k.legs);
            g.egg(ankle[0] + 0.035, side * 0.07, ankle[2] - 0.025, 0.08, 0.052, 0.048, k.boots);
        }
        // body
        double chestW = 0.66 * H + bob + lift + breathe, hipC = 0.5 * H + bob + lift;
        g.egg(lean * 0.6, 0, hipC, 0.095, 0.13, 0.09, k.skirt);
        g.limb(lean * 0.6, 0, 0.56 * H + bob + lift, 0.112, lean * 0.4, 0, 0.36 * H + bob + lift, k.armoured ? 0.13 : 0.15, k.skirt);
        if (k.cape != null) g.limb(-0.07 + lean, 0, 0.74 * H + bob, 0.1, -0.12, 0, 0.2 * H, 0.16, k.cape);
        g.egg(lean, 0, chestW, 0.1, 0.15, 0.14 * H, k.tunic);
        g.egg(lean * 0.8, 0, hipC + 0.02, 0.1, 0.136, 0.024, wood(LEATHER, 0.35, true, 4));
        double shoulderW = 0.76 * H + bob + lift + breathe;
        if (k.armoured) {
            g.ball(lean, -0.16, shoulderW - 0.01, 0.072, k.helm);
            g.ball(lean, 0.16, shoulderW - 0.01, 0.072, k.helm);
        }
        // arms: shoulder to elbow to hand
        boolean attack = "attack".equals(pose);
        double swing = moving ? -0.1 * s * (run ? 1.3 : 1) : 0;
        double[][] hands = new double[2][];
        for (int side = -1; side <= 1; side += 2) {
            double[] sh = { lean, side * 0.165, shoulderW };
            double[] hand = { lean + (side < 0 ? swing : -swing), side * 0.17, 0.47 * H + bob + lift };
            if (push) { hand = new double[] { lean + 0.2, side * 0.12, 0.62 * H }; }
            if ("stagger".equals(pose)) hand = new double[] { lean - 0.02, side * 0.26, 0.62 * H };
            if (jump) hand = new double[] { 0.04, side * 0.2, 0.86 * H };
            if (climb) hand = new double[] { 0.12, side * 0.13, (side < 0 == (f == 0) ? 1.05 : 0.92) * H };
            if ("alert".equals(pose) && side < 0) hand = new double[] { 0.12, -0.16, 0.62 * H };
            if (attack && side < 0) hand = swordHand(f, H);
            hands[side < 0 ? 0 : 1] = hand;
            double[] elbow = { (sh[0] + hand[0]) / 2 - 0.035, side * 0.175, (sh[2] + hand[2]) / 2 - 0.02 };
            if (attack && side < 0) elbow = new double[] { (sh[0] + hand[0]) / 2, -0.2, (sh[2] + hand[2]) / 2 + 0.02 };
            g.limb(sh, 0.052, elbow, 0.044, k.arms);
            g.limb(elbow, 0.044, hand, 0.037, k.arms);
            g.ball(hand[0], hand[1], hand[2], 0.041, k.hands);
        }
        // the sword: in the right hand when striking, otherwise in the hand (soldiers) or at the hip (Tyra)
        Surface steel = metal(STEEL, 0.62, 0.05), hilt = wood(LEATHER, 0.3, false, 7);
        if (attack) {
            double[] h = hands[0], tip = swordTip(f, H);
            g.limb(h, 0.018, tip, 0.012, steel);
            g.limb(h[0] - (tip[0] - h[0]) * 0.18, h[1] - (tip[1] - h[1]) * 0.18, h[2] - (tip[2] - h[2]) * 0.18, 0.016, h[0], h[1], h[2], 0.016,
                hilt);
            if (f == 2 || f == 3) {
                // the blade's sweep, a pale arc trailing behind it
                double[] prev = swordTip(f - 1, H), ph = swordHand(f - 1, H);
                double[] pm = mid(ph, prev, 0.45), cm = mid(h, tip, 0.45);
                g.sheet(new double[][] { pm, prev, tip, cm }, SMEAR, SMEAR);
            }
        } else if (k.armoured) {
            double[] h = hands[0];
            g.limb(h, 0.016, new double[] { h[0] + 0.12, h[1] - 0.02, h[2] - 0.3 * H }, 0.01, metal(STEEL, 0.42, 0.05));
        } else if ((flags & DrawItem.SWORD) != 0) {
            g.limb(-0.04, 0.13, 0.5 * H, 0.02, -0.15, 0.15, 0.17 * H, 0.016, wood(LEATHER, 0.28, false, 8));
            g.ball(-0.02, 0.13, 0.55 * H, 0.022, metal(BRONZE, 0.6, 0.05));
        }
        if ((flags & DrawItem.LANTERN) != 0) {
            Surface iron = metal(IRON, 0.4, 0.05);
            g.cyl(0.03, 0.15, 0.36 * H, 0.03, 0.15, 0.44 * H, 0.032, iron);
            g.ball(0.03, 0.15, 0.405 * H, 0.03, LAMP);
            g.cyl(0.03, 0.15, 0.44 * H, 0.03, 0.15, 0.46 * H, 0.02, iron);
        }
        // neck and head
        double headW = 0.885 * H + bob + lift + breathe;
        g.limb(lean, 0, shoulderW, 0.038, lean, 0, headW - 0.06, 0.035, k.skin);
        double hu = lean + ("stagger".equals(pose) ? -0.03 : 0);
        if (k.armoured) {
            g.ball(hu, 0, headW, 0.106, k.skin);
            g.egg(hu - 0.012, 0, headW + 0.022, 0.12, 0.117, 0.108, k.helm);
            g.egg(hu - 0.005, 0, headW - 0.02, 0.1, 0.112, 0.02, metal(ARMOUR, 0.4, 0.05));
            if (k.plume != null) g.egg(hu - 0.04, 0, headW + 0.15, 0.1, 0.025, 0.05, k.plume);
            if (g.facesViewer()) {
                g.dot(hu + 0.125, -0.04, headW - 0.005, EMBER_EYE, 1);
                g.dot(hu + 0.125, 0.04, headW - 0.005, EMBER_EYE, 1);
            }
        } else {
            g.ball(hu, 0, headW, 0.106, k.skin);
            g.egg(hu - 0.034, 0, headW + 0.012, 0.104, 0.116, 0.112, k.hair);
            g.egg(hu - 0.005, 0, headW + 0.055, 0.093, 0.11, 0.065, k.hair);
            // the braid swings a little as she moves
            double sway = moving ? 0.025 * s : 0;
            g.limb(hu - 0.1, sway * 0.3, headW - 0.02, 0.034, hu - 0.13, sway, headW - 0.17, 0.026, k.hair);
            g.ball(hu - 0.135, sway * 1.2, headW - 0.2, 0.024, wood(LEATHER, 0.35, false, 9));
            if (g.facesViewer()) {
                g.dot(hu + 0.113, -0.04, headW - 0.005, EYE, 1);
                g.dot(hu + 0.113, 0.04, headW - 0.005, EYE, 1);
            }
        }
        if ("alert".equals(pose)) g.dot(0, 0, H + 0.2, MARK, 2);
    }

    private static double[] mid(double[] a, double[] b, double t) {
        return new double[] { a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t };
    }

    /** Where the right hand is in each frame of a stroke: raised behind, swept across, and back. */
    private static double[] swordHand(int f, double H) {
        return switch (f) {
            case 0 -> new double[] { -0.04, -0.19, 0.86 * H };
            case 1 -> new double[] { 0.02, -0.21, 0.9 * H };
            case 2 -> new double[] { 0.2, -0.12, 0.72 * H };
            case 3 -> new double[] { 0.22, 0.04, 0.55 * H };
            case 4 -> new double[] { 0.16, 0.06, 0.5 * H };
            default -> new double[] { 0.08, -0.12, 0.5 * H };
        };
    }

    private static double[] swordTip(int f, double H) {
        return switch (f) {
            case 0 -> new double[] { -0.3, -0.22, 1.12 * H };
            case 1 -> new double[] { -0.12, -0.3, 1.25 * H };
            case 2 -> new double[] { 0.62, -0.24, 0.84 * H };
            case 3 -> new double[] { 0.55, 0.42, 0.42 * H };
            case 4 -> new double[] { 0.4, 0.4, 0.3 * H };
            default -> new double[] { 0.45, -0.1, 0.32 * H };
        };
    }

    // ---- hounds ------------------------------------------------------------------

    private static void hound(Rig g, String pose, int f) {
        Surface fur = strands(FUR, 0.52, 19), dark = strands(FUR, 0.32, 20), belly = strands(FUR, 0.42, 21);
        boolean run = "run".equals(pose) || "walk".equals(pose), attack = "attack".equals(pose), stagger = "stagger".equals(pose);
        double s = run ? SIN[f & 7] : 0, co = run ? COS[f & 7] : 1;
        double stretch = run ? 0.035 * s : 0, rise = run ? 0.025 * Math.abs(co) : 0;
        double lunge = attack ? (f <= 2 ? -0.04 * f : f == 3 ? 0.12 : 0.06) : 0;
        double dip = attack && f == 3 ? -0.04 : 0;
        // legs: a gallop, front and back pairs out of step
        double[][] legs = { { 0.15, -0.075, 0 }, { 0.15, 0.075, 0.25 }, { -0.17, -0.075, 0.5 }, { -0.17, 0.075, 0.75 } };
        for (double[] l : legs) {
            int k = (f + (int) (l[2] * 8)) & 7;
            double ph = run ? SIN[k] : 0, up = run ? Math.max(0, COS[k]) : 0;
            double hipU = l[0] + lunge + (l[0] > 0 ? stretch : -stretch);
            double[] hip = { hipU, l[1], 0.36 + rise + dip }, foot = { hipU + 0.11 * ph, l[1] * 1.05, 0.03 + 0.07 * up };
            double[] knee = { (hip[0] + foot[0]) / 2 + (l[0] > 0 ? -0.03 : 0.04), l[1], (hip[2] + foot[2]) / 2 };
            g.limb(hip, 0.05, knee, 0.036, dark);
            g.limb(knee, 0.036, foot, 0.028, dark);
            g.ball(foot[0] + 0.02, foot[1], foot[2], 0.03, dark);
        }
        // body, chest and neck
        g.egg(-0.02 + lunge, 0, 0.4 + rise + dip, 0.25 + Math.abs(stretch), 0.11, 0.1, fur);
        g.egg(-0.03 + lunge, 0, 0.34 + rise + dip, 0.2, 0.09, 0.06, belly);
        g.ball(0.15 + lunge, 0, 0.44 + rise + dip, 0.125, fur);
        double hw = 0.6 + rise + (attack ? (f == 3 ? -0.1 : -0.04) : 0) + (stagger ? 0.04 : 0);
        double hu = 0.33 + lunge + (attack && f == 3 ? 0.06 : 0);
        g.limb(0.2 + lunge, 0, 0.47 + rise + dip, 0.08, hu - 0.02, 0, hw - 0.03, 0.065, fur);
        // head, snout, jaw and ears
        g.ball(hu, 0, hw, 0.083, fur);
        boolean open = attack && f >= 2 && f <= 4;
        g.limb(hu + 0.04, 0, hw - 0.01, 0.055, hu + 0.17, 0, hw - 0.04, 0.035, fur);
        g.limb(hu + 0.03, 0, hw - 0.05, 0.04, hu + 0.15, 0, hw - (open ? 0.13 : 0.07), 0.026, dark);
        if (open) g.ball(hu + 0.12, 0, hw - 0.07, 0.025, emissive(new int[] { 0x801010, 0xc02818 }, 0.4));
        g.ball(hu + 0.18, 0, hw - 0.035, 0.018, flat(new int[] { 0x100c0c }, 0, 0));
        for (int side = -1; side <= 1; side += 2) {
            g.limb(hu - 0.03, side * 0.05, hw + 0.05, 0.026, hu - 0.06, side * 0.065, hw + 0.13, 0.008, dark);
        }
        // tail, wagging when it stands and streaming out when it runs
        double wag = run ? 0.02 * s : 0.05 * SIN[(f * 3) & 7];
        g.limb(-0.25, 0, 0.44 + rise, 0.035, -0.37, wag, 0.52 + rise, 0.022, fur);
        g.limb(-0.37, wag, 0.52 + rise, 0.022, -0.46, wag * 2, run ? 0.5 : 0.6, 0.012, fur);
        if (g.facesViewer()) {
            g.dot(hu + 0.075, -0.04, hw + 0.02, EMBER_EYE, 1);
            g.dot(hu + 0.075, 0.04, hw + 0.02, EMBER_EYE, 1);
        }
    }
}
