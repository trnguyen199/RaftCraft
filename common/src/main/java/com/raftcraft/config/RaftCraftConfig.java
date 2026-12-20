package com.raftcraft.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.raftcraft.Constants;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Cross-loader JSON configuration stored at config/raftcraft.json.
 */
public final class RaftCraftConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = Path.of("config", "raftcraft.json");

    private static ConfigData data = new ConfigData();

    private RaftCraftConfig() {}

    public static void load() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            if (Files.exists(CONFIG_PATH)) {
                try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
                    ConfigData loaded = GSON.fromJson(reader, ConfigData.class);
                    if (loaded != null) {
                        data = loaded;
                    }
                }
            } else {
                save();
            }
        } catch (IOException e) {
            Constants.LOG.warn("Failed to load RaftCraft config, using defaults: {}", e.getMessage());
        }
    }

    public static void save() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
                GSON.toJson(data, writer);
            }
        } catch (IOException e) {
            Constants.LOG.warn("Failed to save RaftCraft config: {}", e.getMessage());
        }
    }

    public static ConfigData get() {
        return data;
    }

    public static final class ConfigData {
        public float thirstDrainMultiplier = 1.0f;
        public float debrisSpawnIntervalMultiplier = 1.0f;
        public int sharkBiteCooldownTicks = 4800;
        public float sharkPlayerBiteDamage = 10.0f;
        public int thirstHudOffsetX = 0;
        public int thirstHudOffsetY = 0;
    }
}
