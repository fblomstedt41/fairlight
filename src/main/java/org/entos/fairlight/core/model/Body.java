package org.entos.fairlight.core.model;

import org.entos.fairlight.core.geom.Bounds3D;
import org.entos.fairlight.core.geom.Dir8;

/** En rörlig eller flyttbar låda i världen: figur, möbel eller föremål. */
public final class Body {
    public final int id;
    /** Arketyp, till exempel "player", "barrel", "key". Styr bild och ljud. */
    public String kind;
    /** Unikt namn i kartan, eller null. Används av mekanismer, manus och sparning. */
    public String name;

    /** Mittpunkt i golvplanet och botten i höjdled. */
    public double x, y, z;
    public double sx, sy, sz;
    public double vx, vy, vz;
    public double massKg;
    public Layer layer = Layer.SOLID;
    /** Orubblig: flyttas aldrig av fysiken. */
    public boolean fixed;
    public boolean grounded;
    /** Id för lådan som denna står på, eller -1. */
    public int supportId = -1;
    /** Högsta höjd sedan lådan senast stod på något. Ger fallhöjden vid landning. */
    public double airPeakZ;
    public String spaceId;
    /** Underlaget lådan senast stod på: golvmaterial eller arketyp. */
    public String surface = "";
    public Dir8 facing = Dir8.S;
    /** Bärs av denna figur och finns då inte i världen. -1 om den inte bärs. */
    public int heldBy = -1;
    /** Falskt när lådan är borttagen ur spelet (död fiende, förbrukad sak). */
    public boolean alive = true;

    public Actor actor;
    public Item item;
    public Door door;
    public Brain brain;

    public Body(int id, String kind, double x, double y, double z, double sx, double sy, double sz, double massKg) {
        this.id = id;
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.z = z;
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
        this.massKg = massKg;
        this.airPeakZ = z;
    }

    public Bounds3D bounds() { return Bounds3D.ofCentre(x, y, z, sx, sy, sz); }

    /** Sant om lådan finns i världen och kan stå i vägen eller ritas. */
    public boolean present() { return alive && heldBy < 0; }

    /** Sant om lådan tar plats: finns, och är inte en öppen dörr. */
    public boolean solidNow() { return present() && (door == null || !door.open); }

    public double top() { return z + sz; }
}
