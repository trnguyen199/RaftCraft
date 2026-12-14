package com.raftcraft.thirst;

import com.raftcraft.Constants;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.world.storage.WorldSavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Persistent server-wide storage for player thirst levels across all loaders.
 */
public class ThirstSavedData extends WorldSavedData {
    private static final String DATA_NAME = Constants.MOD_ID + "_thirst";
    private final Map<UUID, Integer> playerThirst = new HashMap<>();

    public ThirstSavedData() {
        super(DATA_NAME);
    }

    public static ThirstSavedData get(MinecraftServer server) {
        ServerWorld overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(ThirstSavedData::new, DATA_NAME);
    }

    public int getThirst(UUID uuid) {
        return playerThirst.getOrDefault(uuid, ThirstData.MAX_THIRST);
    }

    public void setThirst(UUID uuid, int value) {
        playerThirst.put(uuid, Math.max(0, Math.min(ThirstData.MAX_THIRST, value)));
        setDirty();
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        CompoundNBT entries = new CompoundNBT();
        for (Map.Entry<UUID, Integer> entry : playerThirst.entrySet()) {
            entries.putInt(entry.getKey().toString(), entry.getValue());
        }
        tag.put("PlayerThirst", entries);
        return tag;
    }

    @Override
    public void load(CompoundNBT tag) {
        playerThirst.clear();
        CompoundNBT entries = tag.getCompound("PlayerThirst");
        for (String key : entries.getAllKeys()) {
            try {
                playerThirst.put(UUID.fromString(key), entries.getInt(key));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }
}
