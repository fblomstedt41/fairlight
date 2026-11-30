package org.entos.fairlight.io;

import org.entos.fairlight.core.level.LevelDef;

/** Lyfter äldre kartor till dagens format. Varje ny version lägger ett steg här. */
final class Migrations {
    private Migrations() { }

    static LevelDef upgrade(LevelDef def) {
        if (def.version < 2) {
            // version 2 added the clock, the weather and the atmosphere of each space
            if (def.day == null) def.day = new LevelDef.DayDef();
            if (def.weather == null) def.weather = new LevelDef.WeatherDef();
        }
        if (def.day == null) def.day = new LevelDef.DayDef();
        if (def.weather == null) def.weather = new LevelDef.WeatherDef();
        def.version = LevelDef.VERSION;
        return def;
    }
}
