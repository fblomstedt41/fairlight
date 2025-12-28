package org.entos.fairlight.core.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * Configuration loader for game assets
 */
public class GameConfig {
    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    
    public static <T> T loadJson(String resourcePath, Class<T> clazz) {
        try {
            InputStream is = GameConfig.class.getResourceAsStream(resourcePath);
            if (is == null) {
                throw new RuntimeException("Resource not found: " + resourcePath);
            }
            InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8);
            return gson.fromJson(reader, clazz);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load JSON: " + resourcePath, e);
        }
    }
}

