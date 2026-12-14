package com.raftcraft.world;

import net.minecraft.util.Util;

import com.raftcraft.Constants;
import com.raftcraft.entity.FloatingDebrisEntity;
import com.raftcraft.entity.SharkEntity;
import com.raftcraft.item.ScrapHookItem;
import com.raftcraft.network.RaftPayloads;
import com.raftcraft.registry.ModBlocks;
import com.raftcraft.registry.ModEntities;
import com.raftcraft.registry.ModItems;
import com.raftcraft.thirst.ThirstData;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.tags.FluidTags;
import net.minecraft.tileentity.ChestTileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.FlatChunkGenerator;
import net.minecraft.world.server.ServerWorld;

import java.util.List;
import java.util.Random;

/**
 * Core world manager: detects Raft Survival world type, builds starter 3x3 raft + chest,
 * spawns FloatingDebrisEntity in Raft Survival & Default ocean biomes, and maintains the Shark.
 */
public final class RaftWorldHelper {
    private static int debrisTicker = 0;
    private static int sharkTicker = 0;

    private RaftWorldHelper() {}

    public static boolean isRaftSurvivalWorld(ServerWorld level) {
        if (level.dimension() != World.OVERWORLD) return false;
        if (!(level.getChunkSource().getGenerator() instanceof FlatChunkGenerator)) return false;
        FlatChunkGenerator fcg = (FlatChunkGenerator) level.getChunkSource().getGenerator();
        return fcg.settings().getBiome().getBiomeCategory() == Biome.Category.OCEAN;
    }

    public static void onPlayerJoin(ServerPlayerEntity player) {
        ServerWorld overworld = player.server.overworld();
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
                player.sendMessage(new TranslationTextComponent("message.raftcraft.welcome_coop"), Util.NIL_UUID);
            } else {
                player.sendMessage(new TranslationTextComponent("message.raftcraft.welcome"), Util.NIL_UUID);
            }
        }
    }

    public static void onPlayerDisconnect(ServerPlayerEntity player) {
        ScrapHookItem.clearPlayer(player.getUUID());
        ThirstData.clearPlayer(player.getUUID());
    }

    public static void onPlayerRespawn(ServerPlayerEntity newPlayer, boolean endConquered) {
        ServerWorld overworld = newPlayer.server.overworld();
        RaftWorldState state = RaftWorldState.get(overworld);
        RaftPayloads.sendIslandTarget(newPlayer, state.getLastIslandCenter() != null, state.getLastIslandCenter(), state.isAnchored());
        if (!endConquered && isRaftSurvivalWorld(overworld) && newPlayer.getRespawnPosition() == null) {
            BlockPos safeSpawn = findSafeRaftSpawn(overworld, state);
            newPlayer.teleportTo(overworld, safeSpawn.getX() + 0.5, safeSpawn.getY() + 0.1, safeSpawn.getZ() + 0.5, 180.0f, 0.0f);
        }
    }

    public static void onPlayerChangedDimension(ServerPlayerEntity player) {
        ServerWorld overworld = player.server.overworld();
        RaftWorldState state = RaftWorldState.get(overworld);
        RaftPayloads.sendIslandTarget(player, state.getLastIslandCenter() != null, state.getLastIslandCenter(), state.isAnchored());
        RaftPayloads.sendThirst(player, ThirstData.getThirst(player));
    }

    public static void onLevelTick(ServerWorld level) {
        if (level.dimension() != World.OVERWORLD) return;
        if (level.players().isEmpty()) return;

        boolean raftWorld = isRaftSurvivalWorld(level);
        RaftWorldState state = RaftWorldState.get(level);
        int interval = (raftWorld && state.hasActiveSail()) ? 100 : (raftWorld ? 130 : 180);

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

    public static void spawnStarterRaft(ServerWorld level, RaftWorldState state) {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                for (int y = 63; y <= 67; y++) {
                    level.setBlock(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }

        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos pos = new BlockPos(x, RaftWorldState.RAFT_WATER_Y, z);
                level.setBlock(pos, ModBlocks.RAFT_PLANK.defaultBlockState(), 3);
                state.addRaftBlock(pos);
            }
        }

        BlockPos chestPos = new BlockPos(0, 63, -1);
        level.setBlock(chestPos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH), 3);
        if (level.getBlockEntity(chestPos) instanceof ChestTileEntity) {
            ChestTileEntity chest = (ChestTileEntity) level.getBlockEntity(chestPos);
            chest.setItem(0, new ItemStack(ModItems.SCRAP_HOOK));
            chest.setItem(1, new ItemStack(ModItems.SURVIVAL_GUIDE));
            chest.setItem(2, new ItemStack(ModItems.RAFT_PLANK, 8));
            chest.setItem(3, new ItemStack(ModItems.PALM_LEAF, 4));
            chest.setItem(4, new ItemStack(ModItems.WOODEN_SPEAR));
            chest.setItem(5, new ItemStack(Items.GLASS_BOTTLE, 2));
            chest.setChanged();
        }

        level.setDefaultSpawnPos(new BlockPos(0, 63, 0), 0.0f);
        level.getServer().getCommands().performCommand(level.getServer().createCommandSourceStack(), "gamerule spawnRadius 0");
        state.setStarterRaftSpawned(true);

        Random r = level.random;
        level.addFreshEntity(FloatingDebrisEntity.create(level, -6.0 + r.nextDouble() * 12.0, 62.62, -24.0, pickVariant(r)));
        level.addFreshEntity(FloatingDebrisEntity.create(level, -10.0 + r.nextDouble() * 20.0, 62.62, -44.0, pickVariant(r)));

        SharkEntity shark = new SharkEntity(ModEntities.SHARK, level);
        shark.setPos(18.0, 61.85, 0.0);
        level.addFreshEntity(shark);
    }

    private static void applyOceanCurrentToItems(ServerWorld level, boolean raftWorld, boolean sailBoost) {
        double driftZ = sailBoost ? 0.068 : 0.05;
        boolean syncTick = (level.getGameTime() % 6L == 0L);
        for (ServerPlayerEntity player : level.players()) {
            AxisAlignedBB scan = player.getBoundingBox().inflate(48.0, 12.0, 48.0);
            List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, scan, e -> !e.removed);
            for (ItemEntity item : items) {
                BlockPos bp = item.blockPosition();
                boolean inOceanWater = item.isInWater()
                        || level.getBlockState(bp).is(Blocks.WATER)
                        || level.getBlockState(bp.below()).is(Blocks.WATER);
                if (!inOceanWater || (!raftWorld && level.getBiome(bp).getBiomeCategory() != Biome.Category.OCEAN)) {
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

    private static void spawnRaftWorldDebris(ServerWorld level) {
        AxisAlignedBB area = new AxisAlignedBB(-45, 58, -80, 45, 66, 90);
        List<FloatingDebrisEntity> active = level.getEntitiesOfClass(FloatingDebrisEntity.class, area, e -> !e.removed);
        if (active.size() >= 10) return;

        Random r = level.random;
        double x = -22.0 + r.nextDouble() * 44.0;
        double z = -58.0;
        AxisAlignedBB spacingBox = new AxisAlignedBB(x - 6.0, 60.0, z - 6.0, x + 6.0, 66.0, z + 6.0);
        if (!level.getEntitiesOfClass(FloatingDebrisEntity.class, spacingBox, e -> !e.removed).isEmpty()) {
            return;
        }
        FloatingDebrisEntity debris = FloatingDebrisEntity.create(level, x, 62.62, z, pickVariant(r));
        level.addFreshEntity(debris);
    }

    private static void spawnDefaultOceanDebris(ServerWorld level) {
        List<ServerPlayerEntity> players = level.players();
        if (players.isEmpty()) return;
        Random r = level.random;
        ServerPlayerEntity p = players.get(r.nextInt(players.size()));
        if (level.getBiome(p.blockPosition()).getBiomeCategory() != Biome.Category.OCEAN) return;

        AxisAlignedBB nearby = p.getBoundingBox().inflate(64.0, 12.0, 64.0);
        if (level.getEntitiesOfClass(FloatingDebrisEntity.class, nearby, e -> !e.removed).size() >= 5) return;

        double x = p.getX() + (-20.0 + r.nextDouble() * 40.0);
        double z = p.getZ() - 48.0;
        BlockPos waterCheck = new BlockPos(x, 62, z);
        if (level.getBlockState(waterCheck).is(Blocks.WATER) && level.isEmptyBlock(waterCheck.above())) {
            level.addFreshEntity(FloatingDebrisEntity.create(level, x, 62.62, z, pickVariant(r)));
        }
    }

    private static void maintainRaftShark(ServerWorld level) {
        AxisAlignedBB area = new AxisAlignedBB(-110, 32, -110, 110, 75, 110);
        List<SharkEntity> sharks = level.getEntitiesOfClass(SharkEntity.class, area, SharkEntity::isAlive);
        if (sharks.isEmpty()) {
            SharkEntity shark = new SharkEntity(ModEntities.SHARK, level);
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            shark.setPos(Math.cos(angle) * 20.0, 61.65, Math.sin(angle) * 20.0);
            level.addFreshEntity(shark);
        }
    }

    public static BlockPos findSafeRaftSpawn(ServerWorld level, RaftWorldState state) {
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

    private static boolean isStandableSpot(ServerWorld level, BlockPos feet) {
        BlockPos below = feet.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                && level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
                && !level.getBlockState(feet).is(Blocks.WATER)
                && level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty();
    }

    private static void giveCoopStarterKit(ServerPlayerEntity player) {
        if (!player.inventory.contains(new ItemStack(ModItems.SCRAP_HOOK))) {
            player.inventory.add(new ItemStack(ModItems.SCRAP_HOOK));
        }
        if (!player.inventory.contains(new ItemStack(ModItems.SURVIVAL_GUIDE))) {
            player.inventory.add(new ItemStack(ModItems.SURVIVAL_GUIDE));
        }
        player.inventory.add(new ItemStack(ModItems.FRESH_WATER_BOTTLE));
        player.inventory.add(new ItemStack(ModItems.RAFT_PLANK, 4));
    }

    private static int pickVariant(Random r) {
        float f = r.nextFloat();
        if (f < 0.34f) return FloatingDebrisEntity.VARIANT_CRATE;
        if (f < 0.58f) return FloatingDebrisEntity.VARIANT_BARREL;
        if (f < 0.78f) return FloatingDebrisEntity.VARIANT_DRIFTWOOD;
        if (f < 0.92f) return FloatingDebrisEntity.VARIANT_PLASTIC;
        return FloatingDebrisEntity.VARIANT_SUPPLY_CRATE;
    }
}
