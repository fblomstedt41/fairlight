package org.entos.fairlight.io;

import org.entos.fairlight.core.level.LevelDef;

/** Lyfter äldre kartor till dagens format. Varje ny version lägger ett steg här. */
final class Migrations {
    private Migrations() { }

    static LevelDef upgrade(LevelDef def) {
        // version 1 är den första; inget att göra ännu
        def.version = LevelDef.VERSION;
        return def;
    }
}
