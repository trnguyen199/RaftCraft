package com.raftcraft.world;

import com.raftcraft.Constants;
import net.minecraft.util.math.BlockPos;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.ListNBT;
import net.minecraft.nbt.LongNBT;
import net.minecraft.nbt.StringNBT;
import net.minecraft.world.server.ServerWorld;
import net.minecraft.util.math.MutableBoundingBox;
import net.minecraft.world.storage.WorldSavedData;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Persistent state storing the player's raft Safe Zone, active island MutableBoundingBox,
 * anchors/sails, welcomed players, and sleep cycle reset tracking.
 */
public class RaftWorldState extends WorldSavedData {
    public static final String STATE_KEY = Constants.MOD_ID + "_world_state";
    public static final int RAFT_WATER_Y = 62;
    public static final int CORE_SAFE_RADIUS = 10;

    private boolean starterRaftSpawned = false;
    private long lastResetDay = -1L;
    private MutableBoundingBox lastIslandBox = null;
    private BlockPos lastIslandCenter = null;
    private int currentIslandTier = 0;

    private final Set<UUID> welcomedPlayers = new HashSet<>();
    private final Set<BlockPos> raftBlocks = new HashSet<>();
    private final Set<BlockPos> activeAnchors = new HashSet<>();
    private final Set<BlockPos> activeSails = new HashSet<>();
    private final Map<BlockPos, Integer> raftBiteHits = new HashMap<>();

    public RaftWorldState() {
        super(STATE_KEY);
    }

    public static RaftWorldState get(ServerWorld level) {
        return level.getDataStorage().computeIfAbsent(RaftWorldState::new, STATE_KEY);
    }

    public boolean isStarterRaftSpawned() {
        return starterRaftSpawned;
    }

    public void setStarterRaftSpawned(boolean spawned) {
        this.starterRaftSpawned = spawned;
        setDirty();
    }

    public boolean hasWelcomed(UUID uuid) {
        return welcomedPlayers.contains(uuid);
    }

    public int getWelcomedCount() {
        return welcomedPlayers.size();
    }

    public void markWelcomed(UUID uuid) {
        if (welcomedPlayers.add(uuid)) {
            setDirty();
        }
    }

    public long getLastResetDay() {
        return lastResetDay;
    }

    public void setLastResetDay(long day) {
        this.lastResetDay = day;
        setDirty();
    }

    public MutableBoundingBox getLastIslandBox() {
        return lastIslandBox;
    }

    public BlockPos getLastIslandCenter() {
        return lastIslandCenter;
    }

    public int getCurrentIslandTier() {
        return currentIslandTier;
    }

    public void setLastIsland(MutableBoundingBox box, BlockPos center, int tier) {
        this.lastIslandBox = box;
        this.lastIslandCenter = center == null ? null : center.immutable();
        this.currentIslandTier = tier;
        setDirty();
    }

    public void clearLastIsland() {
        this.lastIslandBox = null;
        this.lastIslandCenter = null;
        this.currentIslandTier = 0;
        setDirty();
    }

    public void addRaftBlock(BlockPos pos) {
        if (raftBlocks.add(pos.immutable())) {
            setDirty();
        }
    }

    public void removeRaftBlock(BlockPos pos) {
        boolean changed = raftBlocks.remove(pos);
        changed |= activeAnchors.remove(pos);
        changed |= activeSails.remove(pos);
        changed |= (raftBiteHits.remove(pos) != null);
        if (changed) {
            setDirty();
        }
    }

    public int incrementRaftBite(BlockPos pos) {
        BlockPos imm = pos.immutable();
        int next = raftBiteHits.getOrDefault(imm, 0) + 1;
        raftBiteHits.put(imm, next);
        setDirty();
        return next;
    }

    public int getRaftBiteHits(BlockPos pos) {
        return raftBiteHits.getOrDefault(pos, 0);
    }

    public void clearRaftBite(BlockPos pos) {
        if (raftBiteHits.remove(pos) != null) {
            setDirty();
        }
    }

    public Set<BlockPos> getRaftBlocks() {
        return Collections.unmodifiableSet(raftBlocks);
    }

    public void setAnchorState(BlockPos pos, boolean lowered) {
        BlockPos immutable = pos.immutable();
        boolean changed = lowered ? activeAnchors.add(immutable) : activeAnchors.remove(immutable);
        if (changed) {
            setDirty();
        }
    }

    public boolean isAnchored() {
        return !activeAnchors.isEmpty();
    }

    public void setSailState(BlockPos pos, boolean open) {
        BlockPos immutable = pos.immutable();
        boolean changed = open ? activeSails.add(immutable) : activeSails.remove(immutable);
        if (changed) {
            setDirty();
        }
    }

    public boolean hasActiveSail() {
        return !activeSails.isEmpty();
    }

    public int getActiveSailCount() {
        return activeSails.size();
    }

    public boolean isProtectedSafeZone(BlockPos pos) {
        if (Math.abs(pos.getX()) <= CORE_SAFE_RADIUS && Math.abs(pos.getZ()) <= CORE_SAFE_RADIUS && pos.getY() >= RAFT_WATER_Y - 3) {
            return true;
        }
        if (raftBlocks.contains(pos)) {
            return true;
        }
        for (BlockPos raftPos : raftBlocks) {
            if (Math.abs(pos.getX() - raftPos.getX()) <= 2
                    && Math.abs(pos.getZ() - raftPos.getZ()) <= 2
                    && Math.abs(pos.getY() - raftPos.getY()) <= 4) {
                return true;
            }
        }
        return false;
    }

    @Override
    public CompoundNBT save(CompoundNBT tag) {
        tag.putBoolean("StarterRaftSpawned", starterRaftSpawned);
        tag.putLong("LastResetDay", lastResetDay);
        tag.putInt("CurrentIslandTier", currentIslandTier);

        if (lastIslandBox != null) {
            tag.putIntArray("LastIslandBox", new int[]{
                    lastIslandBox.x0, lastIslandBox.y0, lastIslandBox.z0,
                    lastIslandBox.x1, lastIslandBox.y1, lastIslandBox.z1
            });
        }
        if (lastIslandCenter != null) {
            tag.putLong("LastIslandCenter", lastIslandCenter.asLong());
        }

        ListNBT playerList = new ListNBT();
        for (UUID uuid : welcomedPlayers) {
            playerList.add(StringNBT.valueOf(uuid.toString()));
        }
        tag.put("WelcomedPlayers", playerList);

        tag.put("RaftBlocks", writePosList(raftBlocks));
        tag.put("ActiveAnchors", writePosList(activeAnchors));
        tag.put("ActiveSails", writePosList(activeSails));

        ListNBT biteList = new ListNBT();
        for (Map.Entry<BlockPos, Integer> entry : raftBiteHits.entrySet()) {
            CompoundNBT c = new CompoundNBT();
            c.putLong("Pos", entry.getKey().asLong());
            c.putInt("Hits", entry.getValue());
            biteList.add(c);
        }
        tag.put("RaftBiteHits", biteList);
        return tag;
    }

    private static ListNBT writePosList(Set<BlockPos> positions) {
        ListNBT list = new ListNBT();
        for (BlockPos pos : positions) {
            list.add(LongNBT.valueOf(pos.asLong()));
        }
        return list;
    }

    private static void readPosList(CompoundNBT tag, String key, Set<BlockPos> target) {
        if (!tag.contains(key, net.minecraftforge.common.util.Constants.NBT.TAG_LIST)) return;
        ListNBT list = tag.getList(key, net.minecraftforge.common.util.Constants.NBT.TAG_LONG);
        for (int i = 0; i < list.size(); i++) {
            target.add(BlockPos.of(((LongNBT) list.get(i)).getAsLong()));
        }
    }

    @Override
    public void load(CompoundNBT tag) {
        starterRaftSpawned = tag.getBoolean("StarterRaftSpawned");
        lastResetDay = tag.getLong("LastResetDay");
        currentIslandTier = tag.getInt("CurrentIslandTier");
        welcomedPlayers.clear();
        raftBlocks.clear();
        activeAnchors.clear();
        activeSails.clear();
        raftBiteHits.clear();

        if (tag.contains("LastIslandBox", net.minecraftforge.common.util.Constants.NBT.TAG_INT_ARRAY)) {
            int[] arr = tag.getIntArray("LastIslandBox");
            if (arr.length == 6) {
                lastIslandBox = new MutableBoundingBox(arr[0], arr[1], arr[2], arr[3], arr[4], arr[5]);
            }
        }
        if (tag.contains("LastIslandCenter", net.minecraftforge.common.util.Constants.NBT.TAG_LONG)) {
            lastIslandCenter = BlockPos.of(tag.getLong("LastIslandCenter"));
        }

        if (tag.contains("WelcomedPlayers", net.minecraftforge.common.util.Constants.NBT.TAG_LIST)) {
            ListNBT list = tag.getList("WelcomedPlayers", net.minecraftforge.common.util.Constants.NBT.TAG_STRING);
            for (int i = 0; i < list.size(); i++) {
                try {
                    welcomedPlayers.add(UUID.fromString(list.getString(i)));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }

        readPosList(tag, "RaftBlocks", raftBlocks);
        readPosList(tag, "ActiveAnchors", activeAnchors);
        readPosList(tag, "ActiveSails", activeSails);
        if (tag.contains("RaftBiteHits", net.minecraftforge.common.util.Constants.NBT.TAG_LIST)) {
            ListNBT list = tag.getList("RaftBiteHits", net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < list.size(); i++) {
                CompoundNBT c = list.getCompound(i);
                raftBiteHits.put(BlockPos.of(c.getLong("Pos")), c.getInt("Hits"));
            }
        }
    }
}
