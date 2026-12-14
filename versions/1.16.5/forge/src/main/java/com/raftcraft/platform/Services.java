package com.raftcraft.platform;

import com.raftcraft.platform.services.IPlatformHelper;

public final class Services {
    public static final IPlatformHelper PLATFORM = new ForgePlatformHelper();

    private Services() {}
}
