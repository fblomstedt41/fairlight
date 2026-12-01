package org.entos.fairlight.io;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/** Gemensam JSON-hantering: indragen text, fast fältordning och inga specialtecken som skrivs om. */
public final class Json {
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private Json() { }

    public static String write(Object o) { return GSON.toJson(o) + "\n"; }

    public static <T> T read(String text, Class<T> type) { return GSON.fromJson(text, type); }
}
