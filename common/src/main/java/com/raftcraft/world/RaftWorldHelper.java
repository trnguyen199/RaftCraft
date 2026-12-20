package com.raftcraft.world;

import com.raftcraft.Constants;
import com.raftcraft.config.RaftCraftConfig;
import com.raftcraft.entity.FloatingDebrisEntity;
import com.raftcraft.entity.SharkEntity;
import com.raftcraft.item.ScrapHookItem;
import com.raftcraft.network.RaftPayloads;
import com.raftcraft.registry.ModBlocks;
import com.raftcraft.registry.ModEntities;
import com.raftcraft.registry.ModItems;
import com.raftcraft.thirst.ThirstData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Core world manager: detects Raft Survival preset, builds starter 3x3 raft + chest,
 * spawns FloatingDebrisEntity in Raft Survival & Default ocean biomes, and maintains the Shark.
 */
public final class RaftWorldHelper {
    public static final ResourceKey<NoiseGeneratorSettings> RAFT_OCEAN_SETTINGS_KEY =
            ResourceKey.create(Registries.NOISE_SETTINGS, Constants.id("raft_ocean"));

    private static int debrisTicker = 0;
    private static int sharkTicker = 0;

    private RaftWorldHelper() {}

    public static boolean isRaftSurvivalWorld(ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD) return false;
        return level.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator ncg
                && ncg.generatorSettings().is(RAFT_OCEAN_SETTINGS_KEY);
    }

    public static void onPlayerJoin(ServerPlayer player) {
        ServerLevel overworld = player.server.overworld();
        RaftWorldState state = RaftWorldState.get(overworld);

        RaftPayloads.sendIslandTarget(player, state.getLastIslandCenter() != null, state.getLastIslandCenter(), state.isAnchored());

        if (!isRaftSurvivalWorld(overworld)) return;

        if (!state.isStarterRaftSpawned()) {
            spawnStarterRaft(overworld, state);
        }

        if (!state.hasWelcomed(player.getUUID())) {
            boolean isCoopFriend = state.getWelcomedCount() > 0;
            state.markWelcomed(player.getUUID());
            BlockPos safeSpawn = findSafeRaftSpawn(overworld, state);
            player.teleportTo(overworld, safeSpawn.getX() + 0.5, safeSpawn.getY() + 0.1, safeSpawn.getZ() + 0.5, 180.0f, 0.0f);
            if (isCoopFriend) {
                giveCoopStarterKit(player);
                player.sendSystemMessage(Component.translatable("message.raftcraft.welcome_coop"));
            } else {
                player.sendSystemMessage(Component.translatable("message.raftcraft.welcome"));
            }
        }
    }

    public static void onPlayerDisconnect(ServerPlayer player) {
        ScrapHookItem.clearPlayer(player.getUUID());
        ThirstData.clearPlayer(player.getUUID());
    }

    public static void onPlayerRespawn(ServerPlayer newPlayer, boolean endConquered) {
        ServerLevel overworld = newPlayer.server.overworld();
        RaftWorldState state = RaftWorldState.get(overworld);
        RaftPayloads.sendIslandTarget(newPlayer, state.getLastIslandCenter() != null, state.getLastIslandCenter(), state.isAnchored());
        if (!endConquered && isRaftSurvivalWorld(overworld) && newPlayer.getRespawnPosition() == null) {
            BlockPos safeSpawn = findSafeRaftSpawn(overworld, state);
            newPlayer.teleportTo(overworld, safeSpawn.getX() + 0.5, safeSpawn.getY() + 0.1, safeSpawn.getZ() + 0.5, 180.0f, 0.0f);
        }
    }

    public static void onPlayerChangedDimension(ServerPlayer player) {
        ServerLevel overworld = player.server.overworld();
        RaftWorldState state = RaftWorldState.get(overworld);
        RaftPayloads.sendIslandTarget(player, state.getLastIslandCenter() != null, state.getLastIslandCenter(), state.isAnchored());
        RaftPayloads.sendThirst(player, ThirstData.getThirst(player));
    }

    public static void onLevelTick(ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD) return;
        if (level.players().isEmpty()) return;

        boolean raftWorld = isRaftSurvivalWorld(level);
        RaftWorldState state = RaftWorldState.get(level);
        int baseInterval = (raftWorld && state.hasActiveSail()) ? 100 : (raftWorld ? 130 : 180);
        int interval = Math.max(20, Math.round(baseInterval * Math.max(0.25f, RaftCraftConfig.get().debrisSpawnIntervalMultiplier)));

        applyOceanCurrentToItems(level, raftWorld, state.hasActiveSail());

        debrisTicker++;
        if (debrisTicker >= interval) {
            debrisTicker = 0;
            if (raftWorld) {
                spawnRaftWorldDebris(level);
            } else {
                spawnDefaultOceanDebris(level);
            }
        }

        if (raftWorld) {
            sharkTicker++;
            if (sharkTicker >= 300) {
                sharkTicker = 0;
                maintainRaftShark(level);
            }
        }
    }

    public static void spawnStarterRaft(ServerLevel level, RaftWorldState state) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                for (int y = 63; y <= 67; y++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }

        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos pos = new BlockPos(x, RaftWorldState.RAFT_WATER_Y, z);
                level.setBlock(pos, ModBlocks.RAFT_PLANK.defaultBlockState(), Block.UPDATE_ALL);
                state.addRaftBlock(pos);
            }
        }

        BlockPos chestPos = new BlockPos(0, 63, -1);
        level.setBlock(chestPos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            chest.setItem(0, new ItemStack(ModItems.SCRAP_HOOK));
            chest.setItem(1, new ItemStack(ModItems.SURVIVAL_GUIDE));
            chest.setItem(2, new ItemStack(ModItems.RAFT_PLANK, 8));
            chest.setItem(3, new ItemStack(ModItems.PALM_LEAF, 4));
            chest.setItem(4, new ItemStack(ModItems.WOODEN_SPEAR));
            chest.setItem(5, new ItemStack(Items.GLASS_BOTTLE, 2));
            chest.setChanged();
        }

        level.setDefaultSpawnPos(new BlockPos(0, 63, 0), 0.0f);
        level.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(0, level.getServer());
        state.setStarterRaftSpawned(true);

        RandomSource r = level.getRandom();
        level.addFreshEntity(FloatingDebrisEntity.create(level, -6.0 + r.nextDouble() * 12.0, 62.62, -24.0, pickVariant(r)));
        level.addFreshEntity(FloatingDebrisEntity.create(level, -10.0 + r.nextDouble() * 20.0, 62.62, -44.0, pickVariant(r)));

        SharkEntity shark = new SharkEntity(ModEntities.SHARK, level);
        shark.setPos(18.0, 61.85, 0.0);
        level.addFreshEntity(shark);
    }

    private static void applyOceanCurrentToItems(ServerLevel level, boolean raftWorld, boolean sailBoost) {
        double driftZ = sailBoost ? 0.068 : 0.05;
        boolean syncTick = (level.getGameTime() % 6L == 0L);
        for (ServerPlayer player : level.players()) {
            AABB scan = player.getBoundingBox().inflate(48.0, 12.0, 48.0);
            List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, scan, e -> !e.isRemoved());
            for (ItemEntity item : items) {
                BlockPos bp = item.blockPosition();
                boolean inOceanWater = item.isInWater()
                        || level.getBlockState(bp).is(Blocks.WATER)
                        || level.getBlockState(bp.below()).is(Blocks.WATER);
                if (!inOceanWater || (!raftWorld && !level.getBiome(bp).is(BiomeTags.IS_OCEAN))) {
                    if (item.isNoGravity()) item.setNoGravity(false);
                    continue;
                }

                if (item.getY() >= 54.0 && item.getY() <= 63.3) {
                    if (!item.isNoGravity()) item.setNoGravity(true);
                    double dy = Math.max(-0.03, Math.min(0.10, (62.78 - item.getY()) * 0.18));
                    item.setDeltaMovement(item.getDeltaMovement().x * 0.8, dy, driftZ);
                    if (syncTick || Math.abs(item.getDeltaMovement().z - driftZ) > 0.02) {
                        item.hasImpulse = true;
                    }
                }
            }
        }
    }

    private static void spawnRaftWorldDebris(ServerLevel level) {
        AABB area = new AABB(-45, 58, -80, 45, 66, 90);
        List<FloatingDebrisEntity> active = level.getEntitiesOfClass(FloatingDebrisEntity.class, area, e -> !e.isRemoved());
        if (active.size() >= 10) return;

        RandomSource r = level.getRandom();
        double x = -22.0 + r.nextDouble() * 44.0;
        double z = -58.0;
        AABB spacingBox = new AABB(x - 6.0, 60.0, z - 6.0, x + 6.0, 66.0, z + 6.0);
        if (!level.getEntitiesOfClass(FloatingDebrisEntity.class, spacingBox, e -> !e.isRemoved()).isEmpty()) {
            return;
        }
        FloatingDebrisEntity debris = FloatingDebrisEntity.create(level, x, 62.62, z, pickVariant(r));
        level.addFreshEntity(debris);
    }

    private static void spawnDefaultOceanDebris(ServerLevel level) {
        List<ServerPlayer> players = level.players();
        if (players.isEmpty()) return;
        RandomSource r = level.getRandom();
        ServerPlayer p = players.get(r.nextInt(players.size()));
        if (!level.getBiome(p.blockPosition()).is(BiomeTags.IS_OCEAN)) return;

        AABB nearby = p.getBoundingBox().inflate(64.0, 12.0, 64.0);
        if (level.getEntitiesOfClass(FloatingDebrisEntity.class, nearby, e -> !e.isRemoved()).size() >= 5) return;

        double x = p.getX() + (-20.0 + r.nextDouble() * 40.0);
        double z = p.getZ() - 48.0;
        BlockPos waterCheck = BlockPos.containing(x, 62, z);
        if (level.getBlockState(waterCheck).is(Blocks.WATER) && level.getBlockState(waterCheck.above()).isAir()) {
            level.addFreshEntity(FloatingDebrisEntity.create(level, x, 62.62, z, pickVariant(r)));
        }
    }

    private static void maintainRaftShark(ServerLevel level) {
        AABB area = new AABB(-110, 32, -110, 110, 75, 110);
        List<SharkEntity> sharks = level.getEntitiesOfClass(SharkEntity.class, area, SharkEntity::isAlive);
        if (sharks.isEmpty()) {
            SharkEntity shark = new SharkEntity(ModEntities.SHARK, level);
            double angle = level.getRandom().nextDouble() * Math.PI * 2.0;
            shark.setPos(Math.cos(angle) * 20.0, 61.65, Math.sin(angle) * 20.0);
            level.addFreshEntity(shark);
        }
    }

    public static BlockPos findSafeRaftSpawn(ServerLevel level, RaftWorldState state) {
        BlockPos origin = new BlockPos(0, RaftWorldState.RAFT_WATER_Y + 1, 0);
        if (isStandableSpot(level, origin)) {
            return origin;
        }
        for (int r = 1; r <= 4; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    BlockPos candidate = new BlockPos(dx, RaftWorldState.RAFT_WATER_Y + 1, dz);
                    if (isStandableSpot(level, candidate)) {
                        return candidate;
                    }
                }
            }
        }
        for (BlockPos raftPos : state.getRaftBlocks()) {
            BlockPos above = raftPos.above();
            if (isStandableSpot(level, above)) {
                return above;
            }
        }
        return new BlockPos(0, RaftWorldState.RAFT_WATER_Y + 2, 0);
    }

    private static boolean isStandableSpot(ServerLevel level, BlockPos feet) {
        BlockPos below = feet.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && !level.getBlockState(feet).is(Blocks.WATER)
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty();
    }

    private static void giveCoopStarterKit(ServerPlayer player) {
        if (!player.getInventory().contains(new ItemStack(ModItems.SCRAP_HOOK))) {
            player.getInventory().add(new ItemStack(ModItems.SCRAP_HOOK));
        }
        if (!player.getInventory().contains(new ItemStack(ModItems.SURVIVAL_GUIDE))) {
            player.getInventory().add(new ItemStack(ModItems.SURVIVAL_GUIDE));
        }
        player.getInventory().add(new ItemStack(ModItems.FRESH_WATER_BOTTLE));
        player.getInventory().add(new ItemStack(ModItems.RAFT_PLANK, 4));
    }

    private static int pickVariant(RandomSource r) {
        float f = r.nextFloat();
        if (f < 0.34f) return FloatingDebrisEntity.VARIANT_CRATE;
        if (f < 0.58f) return FloatingDebrisEntity.VARIANT_BARREL;
        if (f < 0.78f) return FloatingDebrisEntity.VARIANT_DRIFTWOOD;
        if (f < 0.92f) return FloatingDebrisEntity.VARIANT_PLASTIC;
        return FloatingDebrisEntity.VARIANT_SUPPLY_CRATE;
    }
}
