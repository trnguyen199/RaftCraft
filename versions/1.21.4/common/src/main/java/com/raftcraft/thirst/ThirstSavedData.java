package com.raftcraft.thirst;

import com.raftcraft.Constants;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Persistent server-wide storage for player thirst levels across all loaders.
 */
public class ThirstSavedData extends SavedData {
    private static final String DATA_NAME = Constants.MOD_ID + "_thirst";
    private final Map<UUID, Integer> playerThirst = new HashMap<>();

    public static ThirstSavedData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new Factory<>(ThirstSavedData::new, ThirstSavedData::load, null),
                DATA_NAME
        );
    }

    public int getThirst(UUID uuid) {
        return playerThirst.getOrDefault(uuid, ThirstData.MAX_THIRST);
    }

    public void setThirst(UUID uuid, int value) {
        playerThirst.put(uuid, Math.max(0, Math.min(ThirstData.MAX_THIRST, value)));
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag entries = new CompoundTag();
        for (Map.Entry<UUID, Integer> entry : playerThirst.entrySet()) {
            entries.putInt(entry.getKey().toString(), entry.getValue());
        }
        tag.put("PlayerThirst", entries);
        return tag;
    }

    public static ThirstSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        ThirstSavedData data = new ThirstSavedData();
        CompoundTag entries = tag.getCompound("PlayerThirst");
        for (String key : entries.getAllKeys()) {
            try {
                data.playerThirst.put(UUID.fromString(key), entries.getInt(key));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return data;
    }
}
