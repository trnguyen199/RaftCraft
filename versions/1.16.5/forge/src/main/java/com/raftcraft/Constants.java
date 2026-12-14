package com.raftcraft;

import net.minecraft.util.ResourceLocation;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

public final class Constants {
    public static final String MOD_ID = "raftcraft";
    public static final String MOD_NAME = "RaftCraft";
    public static final Logger LOG = LogManager.getLogger(MOD_NAME);

    private Constants() {}

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
