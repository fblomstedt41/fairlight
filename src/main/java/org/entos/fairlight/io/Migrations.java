package org.entos.fairlight.io;

import org.entos.fairlight.core.level.LevelDef;

/** Brings older levels up to the current format. Each new version adds a step here. */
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
