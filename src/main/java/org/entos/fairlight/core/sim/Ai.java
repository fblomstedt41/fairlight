package org.entos.fairlight.core.sim;

import org.entos.fairlight.core.def.Catalog;
import org.entos.fairlight.core.def.Catalog.Dragon;
import org.entos.fairlight.core.def.Rules;
import org.entos.fairlight.core.event.GameEvent;
import org.entos.fairlight.core.geom.Axis;
import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.geom.Dir8;
import org.entos.fairlight.core.model.Actor;
import org.entos.fairlight.core.model.Body;
import org.entos.fairlight.core.model.Brain;
import org.entos.fairlight.core.model.Brain.State;
import org.entos.fairlight.core.model.Space;
import org.entos.fairlight.core.model.World;

/**
 * The enemies' behaviour. Nothing is random: all times are fixed and targets lock onto the player's
 * position at a set moment, so every fight can be replayed exactly.
 */
final class Ai {
    private final Simulation sim;
    private final World world;

    Ai(Simulation sim) {
        this.sim = sim;
        this.world = sim.world;
    }

    void update() {
        Body p = world.player();
        for (Body b : world.bodies.values()) {
            if (b.brain == null || !b.present() || b.actor == null) continue;
            if ("dragon".equals(b.kind)) dragon(b, p);
            else enemy(b, p);
        }
    }

    private static boolean alive(Body p) { return p != null && p.alive && p.actor.health > 0; }

    // ---- soldiers, captain and hounds ------------------------------------

    private void enemy(Body b, Body p) {
        Catalog.Enemy def = Catalog.enemy(b.kind);
        Brain br = b.brain;
        b.vx = 0;
        b.vy = 0;
        if (b.actor.stun > 0 || def == null) return;
        boolean pl = alive(p) && !world.won;
        boolean same = pl && b.spaceId != null && b.spaceId.equals(p.spaceId);
        double dx = pl ? p.x - b.x : 0, dy = pl ? p.y - b.y : 0, dist = Math.sqrt(dx * dx + dy * dy);
        switch (br.state) {
            case IDLE -> {
                patrol(b, br, def);
                if (same && sees(b, p, def, dist, dx, dy)) {
                    br.state = State.ALERT;
                    br.timer = Rules.ticks(0.3);
                    sim.events.add(new GameEvent.Noticed(b.id));
                }
            }
            case ALERT -> {
                face(b, br, dx, dy);
                if (--br.timer <= 0) {
                    br.state = State.CHASE;
                    br.lostFor = 0;
                }
            }
            case CHASE -> {
                if (!same) {
                    br.state = State.RETURN;
                    break;
                }
                if (dist > 7) {
                    if (++br.lostFor > Rules.ticks(6)) {
                        br.state = State.RETURN;
                        break;
                    }
                } else br.lostFor = 0;
                face(b, br, dx, dy);
                double gap = Actions.gapXY(b.bounds(), p.bounds());
                if (gap <= def.reach() * 0.6 && Math.abs(p.z - b.z) < 1.0) {
                    br.state = State.ATTACK;
                    br.timer = 0;
                    break;
                }
                seek(b, br, p.x, p.y, def.speed());
            }
            case ATTACK -> {
                br.timer++;
                if (br.timer == Rules.ticks(def.windup())) {
                    sim.events.add(new GameEvent.Swing(b.id));
                    double gap = pl ? Actions.gapXY(b.bounds(), p.bounds()) : 99;
                    boolean front = dx * br.faceX + dy * br.faceY >= -0.1;
                    if (same && gap <= def.reach() && Math.abs(p.z - b.z) < 1.0 && front) {
                        if (sim.hurt(p, def.damage(), b.kind) > 0) {
                            sim.events.add(new GameEvent.Hit(b.id, p.id, def.damage(), "player"));
                            sim.knockBack(p, b.x, b.y, 0.5);
                        }
                    }
                }
                if (br.timer >= Rules.ticks(def.windup() + def.cooldown())) br.state = State.CHASE;
            }
            case RETURN -> {
                if (same && sees(b, p, def, dist, dx, dy)) {
                    br.state = State.CHASE;
                    br.lostFor = 0;
                    break;
                }
                double hx = br.homeX - b.x, hy = br.homeY - b.y;
                if (Math.sqrt(hx * hx + hy * hy) < 0.15) {
                    br.state = State.IDLE;
                    break;
                }
                seek(b, br, br.homeX, br.homeY, def.speed() * 0.7);
            }
            default -> { }
        }
    }

    private boolean sees(Body b, Body p, Catalog.Enemy def, double dist, double dx, double dy) {
        if (Math.abs(p.z - b.z) > 1.5) return false;
        boolean near = dist <= def.closeNotice();
        if (!near) {
            if (dist > def.notice()) return false;
            if (def.cone() < 360) {
                double dot = (dx * b.brain.faceX + dy * b.brain.faceY) / Math.max(1e-9, dist);
                double flen = Math.sqrt(b.brain.faceX * b.brain.faceX + b.brain.faceY * b.brain.faceY);
                if (dot / Math.max(1e-9, flen) < Math.cos(Math.toRadians(def.cone() / 2))) return false;
            }
        }
        return Los.clear(world, b.x, b.y, b.z + b.sz * 0.8, p.x, p.y, p.z + p.sz * 0.6);
    }

    private void patrol(Body b, Brain br, Catalog.Enemy def) {
        if (br.patrol.length < 4) {
            double hx = br.homeX - b.x, hy = br.homeY - b.y;
            if (Math.sqrt(hx * hx + hy * hy) > 0.2) seek(b, br, br.homeX, br.homeY, def.speed() * 0.5);
            return;
        }
        int n = br.patrol.length / 2;
        double tx = br.patrol[2 * (br.patrolIndex % n)], ty = br.patrol[2 * (br.patrolIndex % n) + 1];
        if (Math.hypot(tx - b.x, ty - b.y) < 0.15) {
            br.patrolIndex = (br.patrolIndex + 1) % n;
            return;
        }
        seek(b, br, tx, ty, def.speed() * 0.5);
    }

    private static void face(Body b, Brain br, double dx, double dy) {
        if (Math.abs(dx) < 1e-9 && Math.abs(dy) < 1e-9) return;
        if (Math.abs(dx) >= Math.abs(dy)) {
            br.faceX = (int) Math.signum(dx);
            br.faceY = 0;
        } else {
            br.faceX = 0;
            br.faceY = (int) Math.signum(dy);
        }
        b.facing = Dir8.of(br.faceX, br.faceY, b.facing);
    }

    /** Walks towards a point. If the figure gets stuck it steps aside for a while. It never leaves its space. */
    private void seek(Body b, Brain br, double tx, double ty, double speed) {
        double dx = tx - b.x, dy = ty - b.y, d = Math.sqrt(dx * dx + dy * dy);
        if (d < 0.05) return;
        double vx = dx / d * speed, vy = dy / d * speed;
        if (Math.hypot(b.x - br.lastX, b.y - br.lastY) < speed * Rules.DT * 0.3) br.blocked++;
        else br.blocked = 0;
        br.lastX = b.x;
        br.lastY = b.y;
        if (br.blocked > 12 && br.sidestep == 0) {
            br.sidestep = 25;
            br.preferY = !br.preferY;
            br.blocked = 0;
        }
        if (br.sidestep > 0) {
            br.sidestep--;
            double t = vx;
            vx = br.preferY ? -vy : vy;
            vy = br.preferY ? t : -t;
        }
        Space s = world.spaces.get(b.spaceId);
        if (s != null) {
            double m = 0.3 + b.sx / 2;
            double nx = b.x + vx * Rules.DT, ny = b.y + vy * Rules.DT;
            if ((nx < s.minX + m && vx < 0) || (nx > s.maxX - m && vx > 0)) vx = 0;
            if ((ny < s.minY + m && vy < 0) || (ny > s.maxY - m && vy > 0)) vy = 0;
        }
        b.vx = vx;
        b.vy = vy;
        face(b, br, dx, dy);
    }

    // ---- the dragon -------------------------------------------------------

    private void to(Brain br, State s) {
        br.state = s;
        br.timer = 0;
    }

    private void dragon(Body d, Body p) {
        Brain br = d.brain;
        Body head = world.bodies.get(br.headId);
        if (br.state == State.DEAD) {
            if (br.deathTimer > 0 && --br.deathTimer == 0) {
                world.won = true;
                sim.events.add(new GameEvent.Won());
            }
            return;
        }
        boolean pl = alive(p) && d.spaceId != null && d.spaceId.equals(p.spaceId);
        br.timer++;
        switch (br.state) {
            case SLEEP -> {
                placeHead(d, head, true);
                if (pl && Math.hypot(p.x - head.x, p.y - head.y) <= Dragon.WAKE_RANGE) wake(d);
            }
            case AIM -> {
                placeHead(d, head, false);
                if (pl) lockAim(br, p);
                if (br.timer >= Rules.ticks(Dragon.AIM)) {
                    to(br, State.INHALE);
                    sim.events.add(new GameEvent.Dragon("inhale"));
                }
            }
            case INHALE -> {
                placeHead(d, head, false);
                if (br.timer >= Rules.ticks(Dragon.INHALE)) {
                    to(br, State.FIRE);
                    sim.events.add(new GameEvent.Dragon("fire"));
                }
            }
            case FIRE -> {
                placeHead(d, head, false);
                if ((br.timer - 1) % Rules.ticks(Dragon.FIRE_EVERY) == 0 && pl) burn(d, head, p);
                if (br.timer >= Rules.ticks(Dragon.FIRE)) {
                    to(br, State.REST);
                    br.subStep = Rules.ticks(br.phase == 1 ? Dragon.REST : Dragon.REST_SHORT);
                    br.afterRest = 1;
                    placeHead(d, head, true);
                    sim.events.add(new GameEvent.Dragon("rest"));
                }
            }
            case REST -> {
                placeHead(d, head, true);
                if (br.timer >= br.subStep) {
                    br.rests++;
                    // in the first phase the dragon takes to the air after every second rest; in the second, after every charge
                    if (br.phase == 1) {
                        if (br.rests % 2 == 0) takeOff(d);
                        else to(br, State.AIM);
                    } else if (br.afterRest == 0) takeOff(d);
                    else to(br, State.TURN);
                }
            }
            case TURN -> {
                placeHead(d, head, false);
                if (br.timer == Rules.ticks(Dragon.TURN_DECIDE) && pl) {
                    // the new direction is chosen halfway, so the body can be seen turning towards it
                    double dx = p.x - d.x, dy = p.y - d.y;
                    if (Math.abs(dx) >= Math.abs(dy)) { br.turnX = (int) Math.signum(dx); br.turnY = 0; }
                    else { br.turnX = 0; br.turnY = (int) Math.signum(dy); }
                    if (br.turnX == 0 && br.turnY == 0) br.turnY = 1;
                }
                if (br.timer >= Rules.ticks(Dragon.TURN)) {
                    if (br.turnX != 0 || br.turnY != 0) {
                        br.faceX = br.turnX;
                        br.faceY = br.turnY;
                        d.facing = Dir8.of(br.faceX, br.faceY, d.facing);
                    }
                    br.turnX = 0;
                    br.turnY = 0;
                    br.headSide = 0;
                    to(br, State.CROUCH);
                    sim.events.add(new GameEvent.Dragon("crouch"));
                }
            }
            case CROUCH -> {
                placeHead(d, head, false);
                if (br.timer >= Rules.ticks(Dragon.CROUCH)) {
                    to(br, State.CHARGE);
                    br.chargeLeft = Dragon.CHARGE_LENGTH;
                    br.chargeHit = false;
                    sim.events.add(new GameEvent.Dragon("charge"));
                }
            }
            case CHARGE -> charge(d, head, p);
            case STUNNED -> {
                if (br.timer >= Rules.ticks(Dragon.STUN)) startBreath(br, p, pl);
            }
            case TAKEOFF -> {
                d.z = br.groundZ + Dragon.FLY_HEIGHT * ease(Math.min(1.0, br.timer / (double) Rules.ticks(Dragon.TAKEOFF)));
                placeHeadFlying(d, head, br.faceX, br.faceY);
                if (br.timer >= Rules.ticks(Dragon.TAKEOFF)) {
                    // up in the air it chooses its line through where the player stands, and hangs a moment facing along it
                    lockLine(d, p, pl);
                    to(br, State.HOVER);
                    sim.events.add(new GameEvent.Dragon("flap"));
                }
            }
            case HOVER -> {
                // hanging in the air facing along its line: the moment to get out of the way
                double dx = br.flyX1 - br.flyX0, dy = br.flyY1 - br.flyY0, l = Math.hypot(dx, dy);
                double ux = l > 1e-9 ? dx / l : br.faceX, uy = l > 1e-9 ? dy / l : br.faceY;
                d.facing = Dir8.nearest(ux, uy, d.facing);
                placeHeadFlying(d, head, ux, uy);
                if (br.timer % 30 == 0) sim.events.add(new GameEvent.Dragon("flap"));
                if (br.timer >= Rules.ticks(Dragon.HOVER)) {
                    br.flown = 0;
                    to(br, State.STRAFE);
                    sim.events.add(new GameEvent.Dragon("strafe"));
                }
            }
            case STRAFE -> {
                double len = Math.hypot(br.flyX1 - br.flyX0, br.flyY1 - br.flyY0);
                double ux = len > 1e-9 ? (br.flyX1 - br.flyX0) / len : br.faceX, uy = len > 1e-9 ? (br.flyY1 - br.flyY0) / len : br.faceY;
                br.flown = Math.min(len, br.flown + Dragon.STRAFE_SPEED * Rules.DT);
                d.x = br.flyX0 + ux * br.flown;
                d.y = br.flyY0 + uy * br.flown;
                d.facing = Dir8.nearest(ux, uy, d.facing);
                placeHeadFlying(d, head, ux, uy);
                // the fire takes a fifth of a second to reach the ground, then burns twice a second
                int reach = Rules.ticks(Dragon.STRAFE_DELAY);
                if (br.timer >= reach && (br.timer - reach) % Rules.ticks(Dragon.FIRE_EVERY) == 0 && pl) burnFromAir(d, head, p, ux, uy);
                if (br.timer % 30 == 0) sim.events.add(new GameEvent.Dragon("flap"));
                if (br.flown >= len - 1e-9) {
                    to(br, State.LAND);
                    br.landHit = false;
                }
            }
            case LAND -> {
                double q = Math.min(1.0, br.timer / (double) Rules.ticks(Dragon.LAND));
                d.z = br.groundZ + Dragon.FLY_HEIGHT * (1 - q * q);
                double len = Math.hypot(br.flyX1 - br.flyX0, br.flyY1 - br.flyY0);
                double ux = len > 1e-9 ? (br.flyX1 - br.flyX0) / len : br.faceX, uy = len > 1e-9 ? (br.flyY1 - br.flyY0) / len : br.faceY;
                placeHeadFlying(d, head, ux, uy);
                // whoever stands where it comes down is struck once and thrown clear
                if (alive(p) && d.bounds().intersects(p.bounds(), 1e-6)) {
                    if (!br.landHit) {
                        br.landHit = true;
                        p.actor.invulnerable = 0;
                        if (sim.hurt(p, Dragon.LAND_DAMAGE, "land") > 0) sim.events.add(new GameEvent.Hit(d.id, p.id, Dragon.LAND_DAMAGE, "player"));
                    }
                    ejectFrom(p, d);
                }
                if (br.timer >= Rules.ticks(Dragon.LAND)) {
                    d.z = br.groundZ;
                    // on the ground it faces along one of the four axes again, as its other moves need
                    if (Math.abs(ux) >= Math.abs(uy)) { br.faceX = ux >= 0 ? 1 : -1; br.faceY = 0; }
                    else { br.faceX = 0; br.faceY = uy >= 0 ? 1 : -1; }
                    d.facing = Dir8.of(br.faceX, br.faceY, d.facing);
                    sim.events.add(new GameEvent.Dragon("land"));
                    to(br, State.REST);
                    br.subStep = Rules.ticks(Dragon.REST_FLIGHT);
                    br.afterRest = 2;
                    chooseHeadSide(d, head, p);
                    placeHead(d, head, true);
                    sim.events.add(new GameEvent.Dragon("rest"));
                }
            }
            default -> { }
        }
        if (br.state != State.DEAD) limbs(d, p, pl);
    }

    /**
     * The claw and the tail. While the head is up, someone in front of the body draws a claw blow and someone
     * behind it a tail blow. The paw or tail is drawn back first, and the blow lands only on whoever is still there.
     */
    private void limbs(Body d, Body p, boolean pl) {
        Brain br = d.brain;
        if (br.limbCool > 0) br.limbCool--;
        if (!DragonReach.headUp(br)) {
            br.limb = 0;
            br.limbTimer = 0;
            return;
        }
        if (br.limb == 0) {
            if (br.limbCool > 0 || !pl) return;
            if (DragonReach.inClaw(d, p)) {
                br.limb = 1;
                sim.events.add(new GameEvent.Dragon("claw_raise"));
            } else if (DragonReach.inTail(d, p)) {
                br.limb = 2;
                sim.events.add(new GameEvent.Dragon("tail_coil"));
            }
            br.limbTimer = 0;
            return;
        }
        br.limbTimer++;
        boolean claw = br.limb == 1;
        int windup = Rules.ticks(claw ? Dragon.CLAW_WINDUP : Dragon.TAIL_WINDUP);
        int recover = Rules.ticks(claw ? Dragon.CLAW_RECOVER : Dragon.TAIL_RECOVER);
        if (br.limbTimer == windup) {
            sim.events.add(new GameEvent.Dragon(claw ? "claw" : "tail"));
            if (pl && (claw ? DragonReach.inClaw(d, p) : DragonReach.inTail(d, p))) {
                int dmg = claw ? Dragon.CLAW_DAMAGE : Dragon.TAIL_DAMAGE;
                if (sim.hurt(p, dmg, claw ? "claw" : "tail") > 0) sim.events.add(new GameEvent.Hit(d.id, p.id, dmg, "player"));
                sim.knockBack(p, d.x, d.y, claw ? Dragon.CLAW_PUSH : Dragon.TAIL_PUSH);
            }
        }
        if (br.limbTimer >= windup + recover) {
            br.limb = 0;
            br.limbTimer = 0;
            br.limbCool = Rules.ticks(claw ? Dragon.CLAW_COOLDOWN : Dragon.TAIL_COOLDOWN);
        }
    }

    private static double ease(double t) { return t * t * (3 - 2 * t); }

    /** Rises from where it stands. */
    private void takeOff(Body d) {
        Brain br = d.brain;
        br.groundZ = d.z;
        br.headSide = 0;
        br.limb = 0;
        br.limbTimer = 0;
        to(br, State.TAKEOFF);
        sim.events.add(new GameEvent.Dragon("takeoff"));
    }

    /** In the air the neck stretches forward and the head flies level with the body. */
    private void placeHeadFlying(Body d, Body head, double ux, double uy) {
        double l = Math.hypot(ux, uy);
        if (l < 1e-9) { ux = d.brain.faceX; uy = d.brain.faceY; l = 1; }
        head.x = d.x + ux / l * Dragon.HEAD_OFFSET;
        head.y = d.y + uy / l * Dragon.HEAD_OFFSET;
        head.z = d.z + 0.4;
        head.spaceId = d.spaceId;
        head.facing = d.facing;
    }

    /**
     * Chooses the line of the pass: from where the dragon hangs, through where the player stands, on past her, but
     * not out of the field, and ending where its body has room to land.
     */
    private void lockLine(Body d, Body p, boolean pl) {
        Brain br = d.brain;
        Space s = world.spaces.get(d.spaceId);
        double dx = pl ? p.x - d.x : br.faceX, dy = pl ? p.y - d.y : br.faceY, l = Math.hypot(dx, dy);
        double want;
        if (l < 2) {
            // she is right under it: it flies on the way it faces
            dx = br.faceX;
            dy = br.faceY;
            l = 1;
            want = 8;
        } else {
            want = l + Dragon.STRAFE_PAST;
        }
        double ex = d.x + dx / l * want, ey = d.y + dy / l * want;
        if (s != null) {
            // the end is kept inside the field; near an edge the line bends along it
            double m = d.sx / 2 + 0.3, cx = (s.minX + s.maxX) / 2, cy = (s.minY + s.maxY) / 2;
            ex = Math.max(s.minX + m, Math.min(s.maxX - m, ex));
            ey = Math.max(s.minY + m, Math.min(s.maxY - m, ey));
            if (Math.hypot(ex - d.x, ey - d.y) < 3) {
                // no room that way: it flies out over the middle of the field instead
                double gx = cx - d.x, gy = cy - d.y, g = Math.max(1e-6, Math.hypot(gx, gy));
                ex = Math.max(s.minX + m, Math.min(s.maxX - m, d.x + gx / g * 8));
                ey = Math.max(s.minY + m, Math.min(s.maxY - m, d.y + gy / g * 8));
            }
        }
        double len = Math.hypot(ex - d.x, ey - d.y), ux = len > 1e-9 ? (ex - d.x) / len : br.faceX, uy = len > 1e-9 ? (ey - d.y) / len : br.faceY;
        while (len > 0.25 && !fitsOnGround(d, d.x + ux * len, d.y + uy * len)) len -= 0.25;
        if (len <= 0.25) len = 0;
        br.flyX0 = d.x;
        br.flyY0 = d.y;
        br.flyX1 = d.x + ux * len;
        br.flyY1 = d.y + uy * len;
        br.aimX = br.flyX1 + ux * 3;
        br.aimY = br.flyY1 + uy * 3;
    }

    /** True if the dragon's body has room to stand on the ground at (x, y). */
    private boolean fitsOnGround(Body d, double x, double y) {
        Space s = world.spaces.get(d.spaceId);
        Bounds3D box = Bounds3D.ofCentre(x, y, d.brain.groundZ, d.sx, d.sy, d.sz);
        if (s != null && (box.minX() < s.minX + 0.25 || box.maxX() > s.maxX - 0.25 || box.minY() < s.minY + 0.25 || box.maxY() > s.maxY - 0.25)) {
            return false;
        }
        for (var piece : world.statics()) {
            if (piece.part() != org.entos.fairlight.core.model.Piece.Part.FLOOR && box.intersects(piece.box(), 1e-6)) return false;
        }
        for (Body b : world.bodies.values()) {
            if (b == d || b.id == d.brain.headId || !b.solidNow() || b.actor != null || b.layer != org.entos.fairlight.core.model.Layer.SOLID) continue;
            if (box.intersects(b.bounds(), 1e-6)) return false;
        }
        return true;
    }

    /**
     * Fire from the air: it meets the ground a little ahead of the head and burns a circle there, in front of the
     * mouth. A stone shelters only whoever stands close behind it, since the fire comes from above.
     */
    private void burnFromAir(Body d, Body head, Body p, double ux, double uy) {
        double[] g = DragonReach.strafeGround(head, new double[] { ux, uy });
        double gx = g[0], gy = g[1];
        if (Math.hypot(p.x - gx, p.y - gy) > Dragon.STRAFE_RADIUS + p.sx / 2) return;
        // the fire pours forward and down from the mouth: whoever the head has already passed is behind it
        if ((p.x - head.x) * ux + (p.y - head.y) * uy < 0) return;
        double z = d.z + 0.5;
        if (Los.covered(world, head.x, head.y, z, p.x, p.y, p.z + 0.5, Dragon.COVER_HEIGHT, d, head)) return;
        if (!Los.clear(world, head.x, head.y, z, p.x, p.y, p.z + 0.5)) return;
        if (sim.hurt(p, Dragon.FIRE_DAMAGE, "fire") > 0) sim.events.add(new GameEvent.Hit(d.id, p.id, Dragon.FIRE_DAMAGE, "player"));
    }

    /** Moves the player out from under a landing dragon, the shortest way that is free. */
    private void ejectFrom(Body p, Body d) {
        Bounds3D db = d.bounds();
        double[][] tries = { { db.minX() - p.sx / 2 - 0.01, p.y }, { db.maxX() + p.sx / 2 + 0.01, p.y }, { p.x, db.minY() - p.sy / 2 - 0.01 },
            { p.x, db.maxY() + p.sy / 2 + 0.01 } };
        java.util.Arrays.sort(tries, java.util.Comparator.comparingDouble(t -> Math.hypot(t[0] - p.x, t[1] - p.y)));
        for (double[] t : tries) {
            if (sim.mover.free(p, Bounds3D.ofCentre(t[0], t[1], p.z, p.sx, p.sy, p.sz))) {
                p.x = t[0];
                p.y = t[1];
                return;
            }
        }
    }

    private void startBreath(Brain br, Body p, boolean pl) {
        if (pl) lockAim(br, p);
        to(br, State.INHALE);
        sim.events.add(new GameEvent.Dragon("inhale"));
    }

    private static void lockAim(Brain br, Body p) {
        br.aimX = p.x;
        br.aimY = p.y;
    }

    private void wake(Body d) {
        Brain br = d.brain;
        br.phase = 1;
        to(br, State.AIM);
        sim.events.add(new GameEvent.Dragon("wake"));
    }

    /**
     * Places the head. Normally it lies straight in front of the body. When something is in the way there,
     * such as a stone or the edge of the field, it lies against the side of the body instead, so it can be reached.
     */
    private void placeHead(Body d, Body head, boolean lowered) {
        Brain br = d.brain;
        double[] at = headSpot(d, br.headSide);
        head.x = at[0];
        head.y = at[1];
        head.z = d.z + (lowered ? 0 : Dragon.HEAD_RAISED_Z);
        head.spaceId = d.spaceId;
        head.facing = d.facing;
    }

    private static double[] headSpot(Body d, int side) {
        Brain br = d.brain;
        if (side == 0) {
            return new double[] { d.x + br.faceX * Dragon.HEAD_OFFSET, d.y + br.faceY * Dragon.HEAD_OFFSET };
        }
        double fwd = d.sx / 2 - 0.5, lat = d.sx / 2 + 0.6;
        return new double[] { d.x + br.faceX * fwd - br.faceY * side * lat, d.y + br.faceY * fwd + br.faceX * side * lat };
    }

    /** True if the head fits on the ground in that place. */
    private boolean headFits(Body d, Body head, int side) {
        double[] at = headSpot(d, side);
        Space s = world.spaces.get(d.spaceId);
        Bounds3D box = Bounds3D.ofCentre(at[0], at[1], d.z, head.sx, head.sy, head.sz);
        if (s != null && (box.minX() < s.minX + 0.25 || box.maxX() > s.maxX - 0.25
            || box.minY() < s.minY + 0.25 || box.maxY() > s.maxY - 0.25)) return false;
        for (var p : world.statics()) if (box.intersects(p.box(), 1e-6)) return false;
        for (Body b : world.bodies.values()) {
            if (b == d || b == head || !b.solidNow() || b.actor != null || b.layer != org.entos.fairlight.core.model.Layer.SOLID) continue;
            if (box.intersects(b.bounds(), 1e-6)) return false;
        }
        return true;
    }

    /** Chooses where the head lies while the dragon rests: straight ahead if possible, otherwise on the player's side. */
    private void chooseHeadSide(Body d, Body head, Body p) {
        Brain br = d.brain;
        if (headFits(d, head, 0)) {
            br.headSide = 0;
            return;
        }
        int toward = p != null && ((p.x - d.x) * -br.faceY + (p.y - d.y) * br.faceX) < 0 ? -1 : 1;
        br.headSide = headFits(d, head, toward) ? toward : headFits(d, head, -toward) ? -toward : toward;
    }

    private void burn(Body d, Body head, Body p) {
        Brain br = d.brain;
        double ox = head.x, oy = head.y;
        double ax = br.aimX - ox, ay = br.aimY - oy, al = Math.sqrt(ax * ax + ay * ay);
        if (al < 1e-9) return;
        ax /= al;
        ay /= al;
        double px = p.x - ox, py = p.y - oy;
        double along = px * ax + py * ay, perp = Math.abs(px * ay - py * ax);
        if (along < 0 || along > Dragon.FIRE_LENGTH) return;
        if (perp > Math.tan(Math.toRadians(Dragon.FIRE_HALF_ANGLE)) * along + p.sx / 2) return;
        double z = d.z + 0.5;
        if (Los.covered(world, ox, oy, z, p.x, p.y, p.z + 0.5, Dragon.COVER_HEIGHT, d, head)) return;
        if (!Los.clear(world, ox, oy, z, p.x, p.y, p.z + 0.5)) return;
        if (sim.hurt(p, Dragon.FIRE_DAMAGE, "fire") > 0) {
            sim.events.add(new GameEvent.Hit(d.id, p.id, Dragon.FIRE_DAMAGE, "player"));
        }
    }

    private void charge(Body d, Body head, Body p) {
        Brain br = d.brain;
        Axis axis = br.faceX != 0 ? Axis.X : Axis.Y;
        int sign = br.faceX != 0 ? br.faceX : br.faceY;
        double step = Math.min(Dragon.CHARGE_SPEED * Rules.DT, br.chargeLeft);
        MoveResolver.Hit h = sim.mover.sweep(d, d.bounds(), axis, sign * step, p);
        // the dragon never leaves its space: the edge counts as a wall
        Space home = world.spaces.get(d.spaceId);
        boolean edge = false;
        if (home != null) {
            Bounds3D db = d.bounds();
            double room = sign > 0
                ? (axis == Axis.X ? home.maxX : home.maxY) - 0.25 - db.max(axis)
                : db.min(axis) - ((axis == Axis.X ? home.minX : home.minY) + 0.25);
            if (room < Math.abs(h.allowed)) {
                h.allowed = sign * Math.max(0, room);
                h.box = null;
                h.body = null;
                edge = true;
            }
        }
        MoveResolver.shift(d, axis, h.allowed);
        br.chargeLeft -= Math.abs(h.allowed);
        placeHead(d, head, false);
        if (alive(p) && d.bounds().intersects(p.bounds(), 1e-6)) {
            if (!br.chargeHit) {
                br.chargeHit = true;
                p.actor.invulnerable = 0;
                if (sim.hurt(p, Dragon.CHARGE_DAMAGE, "charge") > 0) {
                    sim.events.add(new GameEvent.Hit(d.id, p.id, Dragon.CHARGE_DAMAGE, "player"));
                }
            }
            eject(p, d, axis);
        }
        if (h.box != null) {
            boolean stone = h.body != null && ("menhir".equals(h.body.kind) || "stoneblock".equals(h.body.kind));
            sim.events.add(new GameEvent.Dragon(stone ? "stunned" : "thud"));
            if (stone) {
                if ("stoneblock".equals(h.body.kind)) sim.shove(h.body, axis, sign * Dragon.BLOCK_SLIDE);
                to(br, State.STUNNED);
                chooseHeadSide(d, head, p);
                placeHead(d, head, true);
            } else {
                restAfterCharge(d, head, p);
            }
        } else if (br.chargeLeft <= 1e-9 || edge) {
            if (edge) sim.events.add(new GameEvent.Dragon("thud"));
            restAfterCharge(d, head, p);
        }
    }

    private void restAfterCharge(Body d, Body head, Body p) {
        Brain br = d.brain;
        to(br, State.REST);
        br.subStep = Rules.ticks(Dragon.REST_SHORT);
        br.afterRest = 0;
        chooseHeadSide(d, head, p);
        placeHead(d, head, true);
        sim.events.add(new GameEvent.Dragon("rest"));
    }

    /** Moves the player out of the dragon's body, sideways if possible. */
    private void eject(Body p, Body d, Axis chargeAxis) {
        Bounds3D db = d.bounds();
        Axis side = chargeAxis == Axis.X ? Axis.Y : Axis.X;
        double centre = side == Axis.X ? p.x : p.y, half = (side == Axis.X ? p.sx : p.sy) / 2;
        double a = db.min(side) - half - 0.01, b = db.max(side) + half + 0.01;
        double[] tries = Math.abs(centre - a) <= Math.abs(centre - b) ? new double[] { a, b } : new double[] { b, a };
        for (double t : tries) {
            Bounds3D box = side == Axis.X
                ? Bounds3D.ofCentre(t, p.y, p.z, p.sx, p.sy, p.sz) : Bounds3D.ofCentre(p.x, t, p.z, p.sx, p.sy, p.sz);
            if (sim.mover.free(p, box)) {
                if (side == Axis.X) p.x = t; else p.y = t;
                return;
            }
        }
        int sign = d.brain.faceX != 0 ? d.brain.faceX : d.brain.faceY;
        double front = (sign > 0 ? db.max(chargeAxis) : db.min(chargeAxis)) + sign * ((chargeAxis == Axis.X ? p.sx : p.sy) / 2 + 0.01);
        Bounds3D box = chargeAxis == Axis.X
            ? Bounds3D.ofCentre(front, p.y, p.z, p.sx, p.sy, p.sz) : Bounds3D.ofCentre(p.x, front, p.z, p.sx, p.sy, p.sz);
        if (sim.mover.free(p, box)) {
            if (chargeAxis == Axis.X) p.x = front; else p.y = front;
        }
    }

    /** A sword blow at the dragon's head. Only a lowered head takes damage. */
    void strikeHead(Body attacker, Body head) {
        Body d = null;
        for (Body b : world.bodies.values()) {
            if (b.brain != null && b.brain.headId == head.id) d = b;
        }
        if (d == null) return;
        Brain br = d.brain;
        Actor a = d.actor;
        boolean open = br.state == State.REST || br.state == State.STUNNED || br.state == State.SLEEP;
        if (!open || a.health <= 0) {
            sim.events.add(new GameEvent.Blocked(attacker.id, d.id));
            return;
        }
        int dmg = Math.min(a.health, sim.rules.attackDamage * (br.state == State.STUNNED ? 2 : 1));
        a.health -= dmg;
        sim.events.add(new GameEvent.Hit(attacker.id, d.id, dmg, "dragon"));
        if (a.health == 0) {
            br.state = State.DEAD;
            br.deathTimer = Rules.ticks(Dragon.DEATH);
            sim.events.add(new GameEvent.Died(d.id, d.kind));
            sim.events.add(new GameEvent.Dragon("death"));
            return;
        }
        if (br.state == State.SLEEP) {
            wake(d);
        } else if (br.phase == 1 && a.health <= Dragon.PHASE_TWO_AT) {
            // its fury: it roars and takes to the air at once
            br.phase = 2;
            sim.events.add(new GameEvent.Dragon("rage"));
            takeOff(d);
        }
    }
}
