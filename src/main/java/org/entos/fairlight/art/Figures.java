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
        String[] st = it.state().split(":");
        String pose = st[0];
        int frame = st.length > 1 ? Integer.parseInt(st[1]) : 0, mod = st.length > 2 ? Integer.parseInt(st[2]) : 0;
        Bounds3D b = it.box();
        Rig g = new Rig(r, b.centreX(), b.centreY(), b.minZ(), it.facing().dx, it.facing().dy, reach(it.sprite()), b.sizeZ() + 0.4);
        try {
            switch (it.sprite()) {
                case "hound" -> hound(g, pose, frame);
                case "guard" -> human(g, SOLDIER, pose, frame, mod, it.flags());
                case "captain" -> human(g, CAPTAIN, pose, frame, mod, it.flags());
                default -> human(g, TYRA, pose, frame, mod, it.flags());
            }
        } finally {
            g.close();
        }
    }

    // ---- people ----------------------------------------------------------------

    private static final double[] PICK_CROUCH = { 0.08, 0.16, 0.22, 0.24, 0.18, 0.10, 0.03 }, PICK_LEAN = { 0.06, 0.12, 0.16, 0.16, 0.12, 0.06, 0.02 };
    private static final double[] HURT = { 0.7, 1.0, 0.6, 0.25 }, LAND_DEPTH = { 0.06, 0.12, 0.2 }, LAND_EASE = { 1, 0.75, 0.4, 0.12 };

    /**
     * A person in a pose. The frame and a modifier come from the state ("walk:3:1"). Poses: idle, walk and run (the
     * modifier says uphill 1, downhill 2 or setting off 3), push, pull, jump (0 rising, 1 at the top, 2 falling),
     * fall (arms flailing), land (frame = 4 * how hard + 0..3), attack (nine frames along SwordPath), hurt (0..3,
     * modifier 1 when struck from behind), pick, eat, drink, well, use, climb (six frames), stagger, alert, dead.
     */
    private static void human(Rig g, Look k, String pose, int f, int mod, int flags) {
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
        boolean walk = "walk".equals(pose), run = "run".equals(pose), push = "push".equals(pose), pull = "pull".equals(pose);
        boolean moving = walk || run || ((push || pull) && f > 0);
        double s = moving ? SIN[f & 7] : 0, co = moving ? COS[f & 7] : 1;
        double stride = run ? 0.16 : walk ? 0.11 : push || pull ? 0.07 : 0;
        double lean = run ? 0.05 : push ? 0.08 : pull ? -0.1 : "stagger".equals(pose) ? -0.06 : 0;
        double knee = 1;
        if (walk || run) {
            if (mod == 1) { lean += 0.06; knee = 2.2; }        // uphill: lean in and lift the knee onto the next step
            else if (mod == 2) { lean -= 0.03; knee = 0.6; }   // downhill: lean back a little
            else if (mod == 3) lean += 0.06;                  // setting off: lean into the movement
        }
        double bob = moving ? (run ? 0.03 : 0.015) * Math.abs(co) : 0;
        double breathe = "idle".equals(pose) ? 0.006 * SIN[(f * 2) & 7] : 0;
        boolean jump = "jump".equals(pose), fall = "fall".equals(pose), attack = "attack".equals(pose);
        double lift = jump ? 0.08 : fall ? 0.06 : 0;
        double crouch = 0, twist = 0, headBack = 0;
        double[] footStep = { 0, 0 };
        double[][] handAt = new double[2][], ankleAt = new double[2][];
        switch (pose) {
            case "attack" -> {
                lean += SwordPath.lean(f);
                twist = SwordPath.twist(f);
                footStep[1] = SwordPath.step(f);
                crouch = 0.03 * Math.max(0, 1 - Math.abs(f - 4.5) / 2);
                handAt[0] = SwordPath.hand(f, H);
                handAt[1] = SwordPath.offHand(f, H);
            }
            case "hurt" -> {
                // the body gives way from the blow: back if struck from the front, forward if from behind
                double a = HURT[f & 3];
                boolean behind = mod == 1;
                lean += (behind ? 0.12 : -0.12) * a;
                headBack = (behind ? 0.04 : -0.05) * a;
                crouch = 0.03 * a;
                if (behind) {
                    handAt[0] = new double[] { -0.12, -0.26, 0.62 * H };
                    handAt[1] = new double[] { -0.12, 0.26, 0.62 * H };
                } else {
                    handAt[0] = new double[] { 0.14, -0.12, (0.78 + 0.12 * a) * H };
                    handAt[1] = new double[] { -0.02, 0.27, (0.6 + 0.06 * a) * H };
                }
            }
            case "land" -> {
                // knees give under the weight; after a long fall the hands go to the ground
                int power = Math.min(2, f / 4), step = f % 4;
                crouch = LAND_DEPTH[power] * LAND_EASE[step];
                lean += crouch * 0.5;
                if (power == 2 && step <= 1) {
                    handAt[0] = new double[] { 0.2, -0.17, 0.25 * H };
                    handAt[1] = new double[] { 0.2, 0.17, 0.25 * H };
                } else if (power >= 1) {
                    handAt[0] = new double[] { 0.06, -0.25, 0.55 * H - crouch };
                    handAt[1] = new double[] { 0.06, 0.25, 0.55 * H - crouch };
                }
            }
            case "pick" -> {
                int i = Math.min(6, f);
                crouch = PICK_CROUCH[i];
                lean += PICK_LEAN[i];
                handAt[0] = i <= 3 ? new double[] { 0.12 + 0.05 * i, -0.08, (0.5 - 0.1 * i) * H } : new double[] { 0.18 - 0.03 * (i - 3), -0.1, (0.3 + 0.12 * (i - 3)) * H };
                handAt[1] = new double[] { 0.12, 0.12, 0.45 * H - crouch };
            }
            case "eat" -> {
                handAt[0] = f >= 4 ? new double[] { 0.1, -0.15, 0.55 * H } : (f & 1) == 1 ? new double[] { 0.15, -0.04, 0.83 * H } : new double[] { 0.17, -0.08, 0.68 * H };
                if (f < 4) handAt[1] = new double[] { 0.14, 0.06, 0.66 * H };
            }
            case "drink" -> {
                boolean up = f >= 1 && f <= 4;
                handAt[0] = up ? new double[] { 0.12, -0.03, 0.9 * H } : new double[] { 0.15, -0.08, 0.7 * H };
                headBack = up ? -0.035 : 0;
            }
            case "well" -> {
                boolean down = f < 3;
                lean += down ? 0.14 : 0.04;
                crouch = down ? 0.06 : 0.02;
                for (int i = 0; i < 2; i++) {
                    double side = i == 0 ? -1 : 1;
                    handAt[i] = down ? new double[] { 0.32, side * 0.1, 0.48 * H } : new double[] { 0.14, side * 0.04, 0.84 * H };
                }
            }
            case "use" -> {
                boolean out = f >= 1 && f <= 3;
                lean += out ? 0.04 : 0;
                handAt[0] = out ? new double[] { 0.3, -0.1, 0.72 * H } : new double[] { 0.2, -0.12, 0.68 * H };
            }
            case "pull" -> {
                handAt[0] = new double[] { 0.32, -0.12, 0.6 * H };
                handAt[1] = new double[] { 0.32, 0.12, 0.6 * H };
            }
            case "jump" -> {
                if (f == 0) {
                    // pushing off: stretched, arms up
                    ankleAt[0] = new double[] { -0.04, -0.06, 0.03 + lift };
                    ankleAt[1] = new double[] { -0.02, 0.06, 0.04 + lift };
                    handAt[0] = new double[] { 0.06, -0.2, 0.96 * H };
                    handAt[1] = new double[] { 0.06, 0.2, 0.96 * H };
                } else if (f == 1) {
                    // at the top: knees drawn up
                    ankleAt[0] = new double[] { 0.06, -0.07, 0.27 + lift };
                    ankleAt[1] = new double[] { 0.04, 0.07, 0.24 + lift };
                    handAt[0] = new double[] { 0.14, -0.2, 0.74 * H };
                    handAt[1] = new double[] { 0.14, 0.2, 0.74 * H };
                } else {
                    // coming down: legs reaching for the ground, arms out for balance
                    ankleAt[0] = new double[] { 0.05, -0.07, 0.05 + lift };
                    ankleAt[1] = new double[] { -0.03, 0.07, 0.1 + lift };
                    handAt[0] = new double[] { 0.04, -0.27, 0.78 * H };
                    handAt[1] = new double[] { 0.04, 0.27, 0.78 * H };
                }
            }
            case "fall" -> {
                // a long fall: the arms flail round
                double a = (f & 3) * Math.PI / 2;
                handAt[0] = new double[] { 0.08 * StrictMath.cos(a), -0.27, (0.82 + 0.12 * StrictMath.sin(a)) * H };
                handAt[1] = new double[] { -0.08 * StrictMath.cos(a), 0.27, (0.82 - 0.12 * StrictMath.sin(a)) * H };
                boolean odd = (f & 1) == 1;
                ankleAt[0] = new double[] { odd ? 0.08 : -0.04, -0.08, (odd ? 0.1 : 0.2) + lift };
                ankleAt[1] = new double[] { odd ? -0.04 : 0.08, 0.08, (odd ? 0.2 : 0.1) + lift };
            }
            case "climb" -> {
                // hands on the ledge, pull up, a knee over, stand
                int i = Math.min(5, f);
                double[] handW = { 1.08, 0.98, 0.8, 0.62, 0.55, 0.47 }, leanBy = { 0.04, 0.05, 0.08, 0.12, 0.08, 0.03 };
                lean += leanBy[i];
                crouch = i == 3 ? 0.04 : 0;
                if (i < 5) {
                    handAt[0] = new double[] { 0.2 - 0.02 * i, -0.13 - (i == 4 ? 0.02 : 0), handW[i] * H };
                    handAt[1] = new double[] { 0.2 - 0.02 * i, 0.13 + (i == 4 ? 0.02 : 0), handW[i] * H };
                }
                if (i == 1) ankleAt[0] = new double[] { 0.06, -0.07, 0.16 };
                if (i == 2) ankleAt[1] = new double[] { 0.14, 0.07, 0.32 };
                if (i == 3) ankleAt[1] = new double[] { 0.18, 0.07, 0.45 };
                if (i == 4) {
                    ankleAt[1] = new double[] { 0.16, 0.07, 0.12 };
                    ankleAt[0] = new double[] { -0.12, -0.07, 0.14 };
                }
            }
            default -> { }
        }

        // legs: hip to knee to ankle, the knee always bent forward
        double hipW = 0.47 * H + bob + lift - crouch;
        for (int side = -1; side <= 1; side += 2) {
            int i = side < 0 ? 0 : 1;
            double phase = side < 0 ? s : -s, up = side < 0 ? co : -co;
            double fu = stride * phase + footStep[i], fl = moving && up > 0 ? (run ? 0.09 : 0.05) * up * knee : 0;
            if (pull) fu += 0.06;
            double[] hip = { lean * 0.4, side * 0.065, hipW };
            double[] ankle = ankleAt[i] != null ? ankleAt[i] : new double[] { fu, side * 0.07, 0.07 + fl + lift };
            double[] kn = { (hip[0] + ankle[0]) / 2 + 0.05 + fl * 0.4 + crouch * 1.3, side * 0.068, (hip[2] + ankle[2]) / 2 + 0.01 };
            g.limb(hip, 0.066, kn, 0.052, k.legs);
            g.limb(kn, 0.052, ankle, 0.043, k.legs);
            g.egg(ankle[0] + 0.035, side * 0.07, ankle[2] - 0.025, 0.08, 0.052, 0.048, k.boots);
        }
        // body
        double chestW = 0.66 * H + bob + lift + breathe - crouch, hipC = 0.5 * H + bob + lift - crouch;
        g.egg(lean * 0.6, 0, hipC, 0.095, 0.13, 0.09, k.skirt);
        g.limb(lean * 0.6, 0, 0.56 * H + bob + lift - crouch, 0.112, lean * 0.4, 0, 0.36 * H + bob + lift - crouch, k.armoured ? 0.13 : 0.15, k.skirt);
        if (k.cape != null) g.limb(-0.07 + lean, 0, 0.74 * H + bob - crouch, 0.1, -0.12 + lean * 0.3, 0, 0.2 * H, 0.16, k.cape);
        g.egg(lean, 0, chestW, 0.1, 0.15, 0.14 * H, k.tunic);
        g.egg(lean * 0.8, 0, hipC + 0.02, 0.1, 0.136, 0.024, wood(LEATHER, 0.35, true, 4));
        double shoulderW = 0.76 * H + bob + lift + breathe - crouch, sin = StrictMath.sin(twist), cos = StrictMath.cos(twist);
        if (k.armoured) {
            g.ball(lean + 0.16 * sin, -0.16 * cos, shoulderW - 0.01, 0.072, k.helm);
            g.ball(lean - 0.16 * sin, 0.16 * cos, shoulderW - 0.01, 0.072, k.helm);
        }
        // arms: shoulder to elbow to hand
        double swing = moving ? -0.1 * s * (run ? 1.3 : 1) : 0;
        double[][] hands = new double[2][];
        for (int side = -1; side <= 1; side += 2) {
            int i = side < 0 ? 0 : 1;
            double[] sh = { lean - side * 0.165 * sin, side * 0.165 * cos, shoulderW };
            double[] hand = { lean + (side < 0 ? swing : -swing), side * 0.17, 0.47 * H + bob + lift - crouch };
            if (push) hand = new double[] { lean + 0.2, side * 0.12, 0.62 * H };
            if ("stagger".equals(pose)) hand = new double[] { lean - 0.02, side * 0.26, 0.62 * H };
            if ("alert".equals(pose) && side < 0) hand = new double[] { 0.12, -0.16, 0.62 * H };
            if (handAt[i] != null) hand = handAt[i];
            hands[i] = hand;
            double raised = hand[2] > sh[2] ? 0.04 : -0.02;
            double[] elbow = { (sh[0] + hand[0]) / 2 - 0.035, (sh[1] + hand[1]) / 2 + side * 0.03, (sh[2] + hand[2]) / 2 + raised };
            g.limb(sh, 0.052, elbow, 0.044, k.arms);
            g.limb(elbow, 0.044, hand, 0.037, k.arms);
            g.ball(hand[0], hand[1], hand[2], 0.041, k.hands);
        }
        // the sword: in the right hand when striking, otherwise in the hand (soldiers) or at the hip (Tyra)
        Surface steel = metal(STEEL, 0.62, 0.05), hilt = wood(LEATHER, 0.3, false, 7);
        if (attack) {
            double[] h = hands[0], tip = SwordPath.tip(f, H);
            g.limb(h, 0.018, tip, 0.012, steel);
            g.limb(h[0] - (tip[0] - h[0]) * 0.18, h[1] - (tip[1] - h[1]) * 0.18, h[2] - (tip[2] - h[2]) * 0.18, 0.016, h[0], h[1], h[2], 0.016,
                hilt);
        } else if (k.armoured) {
            double[] h = hands[0];
            g.limb(h, 0.016, new double[] { h[0] + 0.12, h[1] - 0.02, h[2] - 0.3 * H }, 0.01, metal(STEEL, 0.42, 0.05));
        } else if ((flags & DrawItem.SWORD) != 0) {
            g.limb(-0.04, 0.13, 0.5 * H - crouch, 0.02, -0.15, 0.15, 0.17 * H - crouch, 0.016, wood(LEATHER, 0.28, false, 8));
            g.ball(-0.02, 0.13, 0.55 * H - crouch, 0.022, metal(BRONZE, 0.6, 0.05));
        }
        if ((flags & DrawItem.LANTERN) != 0) {
            Surface iron = metal(IRON, 0.4, 0.05);
            double lz = -crouch;
            g.cyl(0.03, 0.15, 0.36 * H + lz, 0.03, 0.15, 0.44 * H + lz, 0.032, iron);
            g.ball(0.03, 0.15, 0.405 * H + lz, 0.03, LAMP);
            g.cyl(0.03, 0.15, 0.44 * H + lz, 0.03, 0.15, 0.46 * H + lz, 0.02, iron);
        }
        // neck and head
        double headW = 0.885 * H + bob + lift + breathe - crouch + (headBack < 0 ? -headBack * 0.3 : 0);
        double hu = lean + headBack + ("stagger".equals(pose) ? -0.03 : 0);
        g.limb(lean, 0, shoulderW, 0.038, hu, 0, headW - 0.06, 0.035, k.skin);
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
            // the braid swings a little as she moves, and flies up in a fall
            double sway = moving ? 0.025 * s : 0, fly = fall || (jump && f == 2) ? 0.12 : 0;
            g.limb(hu - 0.1, sway * 0.3, headW - 0.02, 0.034, hu - 0.13 - fly * 0.3, sway, headW - 0.17 + fly, 0.026, k.hair);
            g.ball(hu - 0.135 - fly * 0.3, sway * 1.2, headW - 0.2 + fly * 1.2, 0.024, wood(LEATHER, 0.35, false, 9));
            if (g.facesViewer()) {
                g.dot(hu + 0.113, -0.04, headW - 0.005, EYE, 1);
                g.dot(hu + 0.113, 0.04, headW - 0.005, EYE, 1);
            }
        }
        if ("alert".equals(pose)) g.dot(0, 0, H + 0.2, MARK, 2);
    }

    // ---- hounds ------------------------------------------------------------------

    private static void hound(Rig g, String pose, int f) {
        Surface fur = strands(FUR, 0.52, 19), dark = strands(FUR, 0.32, 20), belly = strands(FUR, 0.42, 21);
        boolean run = "run".equals(pose) || "walk".equals(pose) || "jump".equals(pose) || "fall".equals(pose), attack = "attack".equals(pose);
        boolean stagger = "stagger".equals(pose) || "hurt".equals(pose) || "land".equals(pose);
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
