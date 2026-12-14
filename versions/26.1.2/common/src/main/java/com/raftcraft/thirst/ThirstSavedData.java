package com.raftcraft.thirst;

import com.raftcraft.Constants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Persistent server-wide storage for player thirst levels across all loaders.
 */
public class ThirstSavedData extends SavedData {
    private static final String DATA_NAME = Constants.MOD_ID + "_thirst";
    private static final SavedDataType<ThirstSavedData> TYPE = new SavedDataType<>(
            Constants.id(DATA_NAME),
            ThirstSavedData::new,
            CompoundTag.CODEC.xmap(ThirstSavedData::load, ThirstSavedData::saveToTag),
            null
    );
    private final Map<UUID, Integer> playerThirst = new HashMap<>();

    public static ThirstSavedData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(TYPE);
    }

    public int getThirst(UUID uuid) {
        return playerThirst.getOrDefault(uuid, ThirstData.MAX_THIRST);
    }

    public void setThirst(UUID uuid, int value) {
        playerThirst.put(uuid, Math.max(0, Math.min(ThirstData.MAX_THIRST, value)));
        setDirty();
    }

    public CompoundTag saveToTag() {
        CompoundTag tag = new CompoundTag();
        CompoundTag entries = new CompoundTag();
        for (Map.Entry<UUID, Integer> entry : playerThirst.entrySet()) {
            entries.putInt(entry.getKey().toString(), entry.getValue());
        }
        tag.put("PlayerThirst", entries);
        return tag;
    }

    public static ThirstSavedData load(CompoundTag tag) {
        ThirstSavedData data = new ThirstSavedData();
        CompoundTag entries = tag.getCompoundOrEmpty("PlayerThirst");
        for (String key : entries.keySet()) {
            try {
                data.playerThirst.put(UUID.fromString(key), entries.getIntOr(key, ThirstData.MAX_THIRST));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return data;
    }
}
