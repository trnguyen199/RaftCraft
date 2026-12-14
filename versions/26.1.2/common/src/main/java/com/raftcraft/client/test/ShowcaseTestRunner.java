package com.raftcraft.client.test;

import com.raftcraft.Constants;
import com.raftcraft.block.AnchorBlock;
import com.raftcraft.block.GrillBlock;
import com.raftcraft.block.PlanterBoxBlock;
import com.raftcraft.block.SailBlock;
import com.raftcraft.block.WaterPurifierBlock;
import com.raftcraft.block.entity.CollectionNetBlockEntity;
import com.raftcraft.block.entity.GrillBlockEntity;
import com.raftcraft.block.entity.PlanterBoxBlockEntity;
import com.raftcraft.block.entity.WaterPurifierBlockEntity;
import com.raftcraft.client.ClientWorldState;
import com.raftcraft.client.screen.CollectionNetScreen;
import com.raftcraft.client.screen.GrillScreen;
import com.raftcraft.client.screen.SurvivalGuideScreen;
import com.raftcraft.client.screen.WaterPurifierScreen;
import com.raftcraft.entity.DeepGuardianBossEntity;
import com.raftcraft.entity.FloatingDebrisEntity;
import com.raftcraft.entity.ScrapHookEntity;
import com.raftcraft.entity.SharkEntity;
import com.raftcraft.platform.Services;
import com.raftcraft.registry.ModBlocks;
import com.raftcraft.registry.ModEntities;
import com.raftcraft.registry.ModItems;
import com.raftcraft.thirst.ThirstData;
import com.raftcraft.world.RaftWorldHelper;
import com.raftcraft.world.RaftWorldState;
import com.raftcraft.world.SleepWorldShiftManager;
import com.raftcraft.world.StructureBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Cross-loader automated end-to-end showcase & screenshot verification runner.
 * Activated ONLY when -Draftcraft.showcase=true is passed.
 */
public final class ShowcaseTestRunner {
    private static int stage = 0;
    private static int waitTicks = 0;
    private static String pendingHudShot = null;
    private static String pendingScreenShot = null;
    private static boolean worldCreateClicked = false;
    private static int worldPresetDelay = 0;
    private static boolean cleanedSave = false;
    private static FloatingDebrisEntity trackedDriftDebris = null;
    private static ItemEntity trackedDriftItem = null;
    private static double startDebrisZ = 0.0;
    private static double startItemZ = 0.0;

    private ShowcaseTestRunner() {}

    public static boolean isEnabled() {
        return Boolean.getBoolean("raftcraft.showcase");
    }

    public static void init() {
        Constants.LOG.info("[SHOWCASE:{}] Automated RaftCraft Showcase Runner ENABLED.", loaderTag());
    }

    public static void onScreenRender(Minecraft client) {
        if (!isEnabled() || pendingScreenShot == null) return;
        String name = pendingScreenShot;
        pendingScreenShot = null;
        captureScreenshot(client, name);
    }

    public static void onHudRender(Minecraft client) {
        if (!isEnabled() || pendingHudShot == null) return;
        String name = pendingHudShot;
        pendingHudShot = null;
        captureScreenshot(client, name);
    }

    public static void onClientTick(Minecraft client) {
        if (waitTicks > 0) {
            waitTicks--;
            return;
        }

        // Stage 0: TitleScreen -> CreateWorldScreen
        if (stage == 0) {
            if (!cleanedSave) {
                cleanedSave = true;
                deleteOldShowcaseSave(client);
                client.options.guiScale().set(3);
                client.options.fov().set(75);
                client.options.renderDistance().set(10);
            }
            if (client.getOverlay() == null && client.screen != null) {
                if (client.screen instanceof TitleScreen || client.screen.getClass().getSimpleName().contains("Accessibility")) {
                    client.options.onboardAccessibility = false;
                    CreateWorldScreen.openFresh(client, () -> client.setScreen(new TitleScreen()));
                    stage = 1;
                    waitTicks = 15;
                }
            }
            return;
        }

        // Stage 1: Select Raft Survival preset, screenshot CreateWorldScreen, create world
        if (stage == 1) {
            if (client.screen instanceof CreateWorldScreen cws && !worldCreateClicked) {
                WorldCreationUiState uiState = cws.getUiState();
                uiState.setName("raftcraft_showcase");
                uiState.setGameMode(WorldCreationUiState.SelectedGameMode.SURVIVAL);
                uiState.setAllowCommands(true);

                WorldCreationUiState.WorldTypeEntry raftType = null;
                var presetKey = ResourceKey.create(Registries.WORLD_PRESET, Constants.id("raft_survival"));
                for (WorldCreationUiState.WorldTypeEntry wt : uiState.getNormalPresetList()) {
                    if (wt.preset() != null && wt.preset().is(presetKey)) {
                        raftType = wt;
                        break;
                    }
                }
                assertCheck(raftType != null, "WorldPreset raftcraft:raft_survival found in CreateWorldScreen");
                if (raftType != null) {
                    uiState.setWorldType(raftType);
                }

                if (worldPresetDelay == 0) {
                    for (GuiEventListener el : cws.children()) {
                        if (el instanceof TabNavigationBar tabNav) {
                            tabNav.selectTab(1, false);
                            break;
                        }
                    }
                    pendingScreenShot = "01_create_world_preset.png";
                    worldPresetDelay = 1;
                    waitTicks = 10;
                    return;
                }

                worldCreateClicked = true;
                clickCreateButton(cws);
                stage = 2;
                waitTicks = 40;
            }
            return;
        }

        // Wait until world & integrated server are ready
        if (client.player == null || client.level == null || client.getSingleplayerServer() == null) {
            if (client.screen != null && client.getOverlay() == null) {
                String cls = client.screen.getClass().getSimpleName();
                if (!cls.equals("LevelLoadingScreen") && !cls.equals("ProgressScreen")) {
                    Constants.LOG.info("[SHOWCASE:{}] Waiting on screen: {}", loaderTag(), cls);
                }
                if (client.screen instanceof ConfirmScreen cs) {
                    Button btn = findButtonMatchingAny(cs, "Proceed", "Yes", "Continue", "Accept");
                    if (btn != null && btn.active) {
                        Constants.LOG.info("[SHOWCASE:{}] Clicking ConfirmScreen button: {}", loaderTag(), btn.getMessage().getString());
                        btn.onPress(new net.minecraft.client.input.KeyEvent(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, 0, 0));
                        waitTicks = 20;
                    }
                }
            }
            return;
        }

        MinecraftServer server = client.getSingleplayerServer();
        ServerLevel overworld = server.overworld();
        ServerPlayer sp = server.getPlayerList().getPlayer(client.player.getUUID());
        if (sp == null) return;

        switch (stage) {
            case 2 -> {
                client.setScreen(null);
                server.execute(() -> {
                    boolean isRaft = RaftWorldHelper.isRaftSurvivalWorld(overworld);
                    assertCheck(isRaft, "World detected as Raft Survival");
                    RaftWorldState state = RaftWorldState.get(overworld);
                    assertCheck(state.isStarterRaftSpawned(), "Starter 3x3 raft spawned");
                    assertCheck(overworld.getGameRules().get(GameRules.RESPAWN_RADIUS) == 0, "Multiplayer SPAWN_RADIUS set to 0 on starter raft");
                    assertCheck(RaftWorldHelper.findSafeRaftSpawn(overworld, state).getY() >= 63, "Safe multiplayer raft spawn found on platform");
                    assertCheck(overworld.getBlockState(new BlockPos(0, 62, 0)).is(ModBlocks.RAFT_PLANK), "Center block (0,62,0) is RAFT_PLANK");
                    assertCheck(overworld.getBlockEntity(new BlockPos(0, 63, -1)) instanceof ChestBlockEntity chest && !chest.isEmpty(), "Starter chest populated");

                    sp.getInventory().setItem(0, new ItemStack(ModItems.SCRAP_HOOK));
                    sp.getInventory().setSelectedSlot(0);
                    ThirstData.setThirst(sp, 15);
                    setOverworldClock(overworld, 6000L);
                    teleportAndLook(client, sp, overworld, 1.5, 63.0, 1.5, 0.5, 63.2, -1.0);
                });
                stage = 3;
                waitTicks = 45;
            }
            case 3 -> {
                assertCheck(ClientWorldState.getThirst() == 15, "Client received synced thirst=15");
                client.gui.getChat().clearMessages(false);
                client.options.hideGui = false;
                pendingHudShot = "02_starter_raft_and_hud.png";
                stage = 4;
                waitTicks = 10;
            }
            case 4 -> {
                server.execute(() -> {
                    setOverworldClock(overworld, 6000L);
                    RaftWorldState state = RaftWorldState.get(overworld);
                    for (int x = -3; x <= 3; x++) {
                        for (int z = -2; z <= 2; z++) {
                            BlockPos p = new BlockPos(x, 62, z);
                            boolean edge = (x == -3 || x == 3 || z == 2);
                            Block b = edge ? ModBlocks.REINFORCED_RAFT_PLANK : ModBlocks.RAFT_PLANK;
                            overworld.setBlock(p, b.defaultBlockState(), Block.UPDATE_ALL);
                            state.addRaftBlock(p);
                        }
                    }
                    for (int x = -2; x <= 2; x++) {
                        BlockPos np = new BlockPos(x, 62, -2);
                        overworld.setBlock(np, ModBlocks.COLLECTION_NET.defaultBlockState(), Block.UPDATE_ALL);
                        state.addRaftBlock(np);
                    }
                    overworld.setBlock(new BlockPos(-2, 63, 0), ModBlocks.WATER_PURIFIER.defaultBlockState().setValue(WaterPurifierBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
                    overworld.setBlock(new BlockPos(-1, 63, 0), ModBlocks.GRILL.defaultBlockState().setValue(GrillBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
                    overworld.setBlock(new BlockPos(1, 63, 0), ModBlocks.PLANTER_BOX.defaultBlockState().setValue(PlanterBoxBlock.STAGE, 3), Block.UPDATE_ALL);
                    if (overworld.getBlockEntity(new BlockPos(1, 63, 0)) instanceof PlanterBoxBlockEntity planter) {
                        planter.plant(PlanterBoxBlockEntity.CROP_COCONUT, overworld, new BlockPos(1, 63, 0));
                        planter.boostGrowth(overworld, new BlockPos(1, 63, 0));
                        planter.boostGrowth(overworld, new BlockPos(1, 63, 0));
                        planter.boostGrowth(overworld, new BlockPos(1, 63, 0));
                    }
                    overworld.setBlock(new BlockPos(2, 63, 0), ModBlocks.PLANTER_BOX.defaultBlockState().setValue(PlanterBoxBlock.STAGE, 3), Block.UPDATE_ALL);
                    if (overworld.getBlockEntity(new BlockPos(2, 63, 0)) instanceof PlanterBoxBlockEntity melonPlanter) {
                        melonPlanter.plant(PlanterBoxBlockEntity.CROP_MELON, overworld, new BlockPos(2, 63, 0));
                        melonPlanter.boostGrowth(overworld, new BlockPos(2, 63, 0));
                        melonPlanter.boostGrowth(overworld, new BlockPos(2, 63, 0));
                        melonPlanter.boostGrowth(overworld, new BlockPos(2, 63, 0));
                    }
                    overworld.setBlock(new BlockPos(2, 63, 1), ModBlocks.ANCHOR.defaultBlockState().setValue(AnchorBlock.ANCHORED, true), Block.UPDATE_ALL);
                    state.setAnchorState(new BlockPos(2, 63, 1), true);
                    overworld.setBlock(new BlockPos(-2, 63, 1), ModBlocks.SAIL.defaultBlockState().setValue(SailBlock.OPEN, true), Block.UPDATE_ALL);
                    state.setSailState(new BlockPos(-2, 63, 1), true);

                    if (overworld.getBlockEntity(new BlockPos(-2, 63, 0)) instanceof WaterPurifierBlockEntity wp) {
                        wp.setItem(0, new ItemStack(ModItems.SEA_WATER_BOTTLE, 4));
                        wp.setItem(1, new ItemStack(ModItems.RAFT_PLANK, 4));
                    }
                    if (overworld.getBlockEntity(new BlockPos(-1, 63, 0)) instanceof GrillBlockEntity gr) {
                        gr.setItem(0, new ItemStack(ModItems.RAW_SHARK_MEAT, 3));
                        gr.setItem(1, new ItemStack(ModItems.PALM_LEAF, 4));
                    }

                    for (int v = 0; v < 5; v++) {
                        FloatingDebrisEntity d = FloatingDebrisEntity.create(overworld, -3.5 + v * 1.8, 62.62, -6.5 - (v % 2) * 1.8, v);
                        overworld.addFreshEntity(d);
                        if (v == 2) {
                            trackedDriftDebris = d;
                            startDebrisZ = d.getZ();
                        }
                    }

                    trackedDriftItem = new ItemEntity(overworld, -1.2, 62.6, -7.2, new ItemStack(ModItems.COCONUT));
                    trackedDriftItem.setPickUpDelay(200);
                    overworld.addFreshEntity(trackedDriftItem);
                    startItemZ = trackedDriftItem.getZ();

                    overworld.setBlock(new BlockPos(3, 63, 2), ModBlocks.RAFT_PLANK.defaultBlockState(), Block.UPDATE_ALL);
                    teleportAndLook(client, sp, overworld, 6.5, 65.8, 5.5, -0.5, 62.9, -2.0, true);
                    sp.getInventory().setItem(0, new ItemStack(ModItems.SCRAP_HOOK));
                    sp.getInventory().setSelectedSlot(0);

                    ScrapHookEntity hook = new ScrapHookEntity(overworld, sp);
                    hook.setPos(-1.7, 62.75, -7.2);
                    overworld.addFreshEntity(hook);
                });
                stage = 5;
                waitTicks = 45;
            }
            case 5 -> {
                server.execute(() -> {
                    if (trackedDriftDebris != null) {
                        double dz = trackedDriftDebris.getZ() - startDebrisZ;
                        double y = trackedDriftDebris.getY();
                        assertCheck(dz > 2.0 && y >= 62.50,
                                String.format("FloatingDebris drifted +Z by %.2f blocks and floats at Y=%.2f", dz, y));
                    }
                    if (trackedDriftItem != null) {
                        double dz = trackedDriftItem.getZ() - startItemZ;
                        double y = trackedDriftItem.getY();
                        assertCheck(dz > 1.5 && y >= 62.50,
                                String.format("Dropped ItemEntity drifted +Z by %.2f blocks and floats at Y=%.2f", dz, y));
                    }
                });
                client.gui.getChat().clearMessages(false);
                client.options.hideGui = true;
                pendingHudShot = "03_raft_stations_debris_hook.png";
                stage = 6;
                waitTicks = 10;
            }
            case 6 -> {
                client.options.hideGui = false;
                server.execute(() -> {
                    setOverworldClock(overworld, 6000L);
                    RaftWorldState state = RaftWorldState.get(overworld);
                    BlockPos testPlank = new BlockPos(3, 62, -1);
                    BlockPos testTop = testPlank.above();
                    overworld.setBlock(testPlank, ModBlocks.RAFT_PLANK.defaultBlockState(), Block.UPDATE_ALL);
                    overworld.setBlock(testTop, ModBlocks.GRILL.defaultBlockState(), Block.UPDATE_ALL);
                    assertCheck(state.incrementRaftBite(testPlank) == 1, "Shark bite 1/3 recorded");
                    assertCheck(state.incrementRaftBite(testPlank) == 2, "Shark bite 2/3 recorded");
                    assertCheck(state.incrementRaftBite(testPlank) == 3, "Shark bite 3/3 reaches break threshold");
                    state.clearRaftBite(testPlank);
                    overworld.setBlock(testTop, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    overworld.setBlock(testPlank, ModBlocks.REINFORCED_RAFT_PLANK.defaultBlockState(), Block.UPDATE_ALL);

                    List<SharkEntity> sharks = overworld.getEntitiesOfClass(SharkEntity.class, new AABB(-64, 50, -64, 64, 70, 64), Entity::isAlive);
                    SharkEntity shark = sharks.isEmpty() ? new SharkEntity(ModEntities.SHARK, overworld) : sharks.get(0);
                    assertCheck(shark.getAttributeValue(Attributes.ATTACK_DAMAGE) == 10.0,
                            "Shark attack damage is 10.0 (2 bites kill player)");
                    assertCheck(shark.isNoGravity() && shark.getY() >= 61.0 && shark.getY() <= 62.5,
                            String.format("Shark swims smoothly at steady water depth Y=%.2f with no-gravity buoyancy", shark.getY()));
                    shark.setNoAi(true);
                    shark.setAiState(SharkEntity.STATE_CHASING_PLAYER);
                    shark.setPos(6.1, 62.42, 0.2);
                    shark.setDeltaMovement(Vec3.ZERO);
                    shark.setYRot(132.0f);
                    shark.yBodyRot = 132.0f;
                    shark.yHeadRot = 132.0f;
                    shark.setBiteAnim(10);
                    if (sharks.isEmpty()) overworld.addFreshEntity(shark);

                    sp.getInventory().setItem(0, new ItemStack(ModItems.IRON_SPEAR));
                    sp.getInventory().setSelectedSlot(0);
                    teleportAndLook(client, sp, overworld, 2.3, 63.1, 1.5, 5.9, 62.35, 0.2, false);
                });
                stage = 7;
                waitTicks = 10;
            }
            case 7 -> {
                client.gui.getChat().clearMessages(false);
                client.options.hideGui = true;
                pendingHudShot = "04_shark_and_spear.png";
                server.execute(() -> {
                    overworld.getEntitiesOfClass(SharkEntity.class, new AABB(-64, 50, -64, 64, 70, 64), Entity::isAlive)
                            .forEach(s -> s.setNoAi(false));
                    SharkEntity woundedTest = new SharkEntity(ModEntities.SHARK, overworld);
                    woundedTest.setPos(22.0, 61.65, 22.0);
                    woundedTest.setHealth(18.0f);
                    overworld.addFreshEntity(woundedTest);
                    woundedTest.hurtServer(overworld, overworld.damageSources().playerAttack(sp), 6.0f);
                    assertCheck(woundedTest.getAiState() == SharkEntity.STATE_RETREATING_HEAL,
                            "Wounded shark (<16 HP) entered STATE_RETREATING_HEAL");
                    woundedTest.discard();
                });
                stage = 8;
                waitTicks = 10;
            }
            case 8 -> {
                client.options.hideGui = false;
                client.gui.setOverlayMessage(Component.empty(), false);
                client.setScreen(new SurvivalGuideScreen());
                stage = 9;
                waitTicks = 12;
            }
            case 9 -> {
                assertCheck(client.screen instanceof SurvivalGuideScreen, "SurvivalGuideScreen opened");
                pendingScreenShot = "05_survival_guide_gui.png";
                stage = 10;
                waitTicks = 12;
            }
            case 10 -> {
                client.setScreen(null);
                server.execute(() -> {
                    if (overworld.getBlockEntity(new BlockPos(-2, 63, 0)) instanceof WaterPurifierBlockEntity wp) {
                        sp.openMenu(wp);
                    }
                });
                stage = 11;
                waitTicks = 15;
            }
            case 11 -> {
                assertCheck(client.screen instanceof WaterPurifierScreen, "WaterPurifierScreen opened");
                pendingScreenShot = "06_water_purifier_gui.png";
                stage = 12;
                waitTicks = 10;
            }
            case 12 -> {
                client.setScreen(null);
                server.execute(() -> {
                    if (overworld.getBlockEntity(new BlockPos(-1, 63, 0)) instanceof GrillBlockEntity gr) {
                        sp.openMenu(gr);
                    }
                });
                stage = 13;
                waitTicks = 15;
            }
            case 13 -> {
                assertCheck(client.screen instanceof GrillScreen, "GrillScreen opened");
                pendingScreenShot = "07_grill_gui.png";
                stage = 14;
                waitTicks = 10;
            }
            case 14 -> {
                client.setScreen(null);
                server.execute(() -> {
                    if (overworld.getBlockEntity(new BlockPos(0, 62, -2)) instanceof CollectionNetBlockEntity net) {
                        FloatingDebrisEntity testCrate = FloatingDebrisEntity.create(overworld, 0.5, 62.2, -2.0, FloatingDebrisEntity.VARIANT_SUPPLY_CRATE);
                        overworld.addFreshEntity(testCrate);
                        testCrate.collectIntoInventory(overworld, net);
                        assertCheck(!net.isEmpty(), "CollectionNet captured FloatingDebris loot into inventory");
                        sp.openMenu(net);
                    }
                });
                stage = 15;
                waitTicks = 15;
            }
            case 15 -> {
                assertCheck(client.screen instanceof CollectionNetScreen, "CollectionNetScreen opened");
                pendingScreenShot = "08_collection_net_gui.png";
                stage = 16;
                waitTicks = 10;
            }
            case 16 -> {
                client.setScreen(null);
                server.execute(() -> {
                    RaftWorldState state = RaftWorldState.get(overworld);
                    assertCheck(state.isAnchored(), "Anchor state active");
                    SleepWorldShiftManager.performWorldShift(overworld, state, 1L, false);
                    assertCheck(state.getLastIslandCenter() == null, "Anchor lock prevented world shift when lowered");

                    state.setAnchorState(new BlockPos(2, 63, 1), false);
                    overworld.setBlock(new BlockPos(2, 63, 1), ModBlocks.ANCHOR.defaultBlockState().setValue(AnchorBlock.ANCHORED, false), Block.UPDATE_ALL);
                    SleepWorldShiftManager.performWorldShift(overworld, state, 2L, true);

                    BlockPos island = state.getLastIslandCenter();
                    assertCheck(island != null, "Tier 1 island spawned on Day 2");
                    assertCheck(overworld.getBlockState(new BlockPos(0, 62, 0)).is(ModBlocks.RAFT_PLANK), "Raft Safe Zone preserved");

                    sp.getInventory().setItem(0, new ItemStack(ModItems.SIGNAL_COMPASS));
                    sp.getInventory().setSelectedSlot(0);
                    if (island != null) {
                        sp.getAbilities().mayfly = true;
                        sp.getAbilities().flying = true;
                        sp.onUpdateAbilities();
                        StructureBuilder.clearBoxToOcean(overworld, state.getLastIslandBox(), state);
                        StructureBuilder.spawnNamedStructure(overworld, state, island, 1, "sand_island");
                        teleportAndLook(client, sp, overworld, island.getX() + 36.0, 84.0, island.getZ() + 30.0, island.getX() - 2.0, 68.0, island.getZ() - 2.0, true);
                    }
                });
                stage = 17;
                waitTicks = 65;
            }
            case 17 -> {
                client.gui.getChat().clearMessages(false);
                client.options.hideGui = true;
                pendingHudShot = "09_tier1_sand_island.png";
                stage = 18;
                waitTicks = 10;
            }
            case 18 -> {
                server.execute(() -> {
                    setOverworldClock(overworld, 6000L);
                    RaftWorldState state = RaftWorldState.get(overworld);
                    BoundingBox prevBox = state.getLastIslandBox();
                    SleepWorldShiftManager.performWorldShift(overworld, state, 8L, true);
                    BlockPos island = state.getLastIslandCenter();
                    assertCheck(island != null, "Tier 2 structure spawned on Day 8");
                    if (prevBox != null) {
                        int cx = (prevBox.minX() + prevBox.maxX()) / 2;
                        int cz = (prevBox.minZ() + prevBox.maxZ()) / 2;
                        assertCheck(overworld.getBlockState(new BlockPos(cx, 62, cz)).is(Blocks.WATER), "Previous Tier 1 island cleared back to ocean water");
                    }
                    if (island != null) {
                        StructureBuilder.clearBoxToOcean(overworld, state.getLastIslandBox(), state);
                        StructureBuilder.spawnNamedStructure(overworld, state, island, 2, "pirate_shipwreck");
                        teleportAndLook(client, sp, overworld, island.getX() + 36.0, 84.0, island.getZ() + 34.0, island.getX() - 1.0, 73.0, island.getZ() + 0.5, true);
                    }
                });
                stage = 19;
                waitTicks = 65;
            }
            case 19 -> {
                client.gui.getChat().clearMessages(false);
                client.options.hideGui = true;
                pendingHudShot = "10_tier2_island_structure.png";
                stage = 20;
                waitTicks = 10;
            }
            case 20 -> {
                server.execute(() -> {
                    setOverworldClock(overworld, 6000L);
                    RaftWorldState state = RaftWorldState.get(overworld);
                    SleepWorldShiftManager.performWorldShift(overworld, state, 16L, true);
                    BlockPos island = state.getLastIslandCenter();
                    BoundingBox box = state.getLastIslandBox();
                    assertCheck(island != null, "Tier 3 Sea Rig spawned on Day 16");
                    if (island != null && box != null) {
                        List<DeepGuardianBossEntity> bosses = overworld.getEntitiesOfClass(
                                DeepGuardianBossEntity.class, AABB.of(box).inflate(12.0), Entity::isAlive);
                        assertCheck(!bosses.isEmpty(), "DeepGuardianBossEntity spawned at Tier 3 Sea Rig");
                        if (!bosses.isEmpty()) {
                            DeepGuardianBossEntity boss = bosses.get(0);
                            boss.setNoAi(true);
                            double bx = island.getX() + 0.5;
                            double by = 71.5;
                            double bz = island.getZ() + 3.5;
                            boss.setPos(bx, by, bz);
                            boss.setDeltaMovement(Vec3.ZERO);
                            boss.setYRot(0.0f);
                            boss.yBodyRot = 0.0f;
                            boss.yHeadRot = 0.0f;
                            teleportAndLook(client, sp, overworld, island.getX() + 18.0, 84.0, island.getZ() + 31.0, bx - 1.0, 74.0, island.getZ() - 2.0, true);
                        }
                    }
                });
                stage = 21;
                waitTicks = 65;
            }
            case 21 -> {
                client.gui.getChat().clearMessages(false);
                client.options.hideGui = true;
                pendingHudShot = "11_tier3_sea_rig_boss.png";
                stage = 22;
                waitTicks = 10;
            }
            case 22 -> {
                server.execute(() -> {
                    setOverworldClock(overworld, 6000L);
                    RaftWorldState state = RaftWorldState.get(overworld);
                    BlockPos island = state.getLastIslandCenter();
                    if (island != null) {
                        StructureBuilder.clearBoxToOcean(overworld, state.getLastIslandBox(), state);
                        StructureBuilder.spawnNamedStructure(overworld, state, island, 2, "lighthouse");
                        teleportAndLook(client, sp, overworld, island.getX() + 42.0, 88.0, island.getZ() + 38.0, island.getX() + 1.0, 75.0, island.getZ() + 0.5, true);
                    }
                });
                stage = 23;
                waitTicks = 65;
            }
            case 23 -> {
                client.gui.getChat().clearMessages(false);
                client.options.hideGui = true;
                pendingHudShot = "12_tier2_lighthouse_harbor.png";
                stage = 24;
                waitTicks = 15;
            }
            case 24 -> {
                server.execute(() -> {
                    setOverworldClock(overworld, 6000L);
                    RaftWorldState state = RaftWorldState.get(overworld);
                    BlockPos island = state.getLastIslandCenter();
                    if (island != null) {
                        StructureBuilder.clearBoxToOcean(overworld, state.getLastIslandBox(), state);
                        StructureBuilder.spawnNamedStructure(overworld, state, island, 1, "coconut_islet");
                        teleportAndLook(client, sp, overworld, island.getX() + 36.0, 86.0, island.getZ() + 38.0, island.getX(), 67.5, island.getZ(), true);
                    }
                });
                stage = 25;
                waitTicks = 65;
            }
            case 25 -> {
                client.gui.getChat().clearMessages(false);
                client.options.hideGui = true;
                pendingHudShot = "13_tier1_coconut_atoll.png";
                stage = 26;
                waitTicks = 15;
            }
            case 26 -> {
                client.options.hideGui = false;
                copyScreenshotsToTestFolder(client);
                Constants.LOG.info("[SHOWCASE:{}] ALL SHOWCASE TESTS & SCREENSHOTS COMPLETED!", loaderTag());
                client.stop();
                stage = 99;
            }
        }
    }

    private static void teleportAndLook(Minecraft client, ServerPlayer sp, ServerLevel level, double px, double py, double pz, double tx, double ty, double tz) {
        teleportAndLook(client, sp, level, px, py, pz, tx, ty, tz, false);
    }

    private static void teleportAndLook(Minecraft client, ServerPlayer sp, ServerLevel level, double px, double py, double pz, double tx, double ty, double tz, boolean hoverCamera) {
        double dx = tx - px;
        double dy = ty - (py + sp.getEyeHeight());
        double dz = tz - pz;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, horiz)));
        if (hoverCamera) {
            sp.setNoGravity(true);
            sp.setDeltaMovement(Vec3.ZERO);
            sp.getAbilities().mayfly = true;
            sp.getAbilities().flying = true;
            sp.onUpdateAbilities();
        } else {
            sp.setNoGravity(false);
        }
        sp.teleportTo(level, px, py, pz, java.util.Set.of(), yaw, pitch, false);
        client.execute(() -> {
            if (client.player != null) {
                client.player.setNoGravity(hoverCamera);
                client.player.setDeltaMovement(Vec3.ZERO);
                if (hoverCamera) {
                    client.player.getAbilities().mayfly = true;
                    client.player.getAbilities().flying = true;
                }
                client.player.setYRot(yaw);
                client.player.setXRot(pitch);
                client.player.yRotO = yaw;
                client.player.xRotO = pitch;
            }
        });
    }

    private static void clickCreateButton(Screen screen) {
        String createText = Component.translatable("selectWorld.create").getString();
        Button found = findButtonRecursive(screen, createText, "Create New World");
        if (found != null) {
            Constants.LOG.info("[SHOWCASE:{}] Clicking Create World button: {}", loaderTag(), found.getMessage().getString());
            found.onPress(new net.minecraft.client.input.KeyEvent(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, 0, 0));
        } else {
            Constants.LOG.error("[SHOWCASE:{}] Could not find Create World button!", loaderTag());
        }
    }

    private static Button findButtonRecursive(ContainerEventHandler parent, String exact, String fallbackContains) {
        for (GuiEventListener el : parent.children()) {
            if (el instanceof Button btn) {
                String msg = btn.getMessage().getString();
                if (msg.equals(exact) || msg.contains(fallbackContains)) {
                    return btn;
                }
            } else if (el instanceof ContainerEventHandler nested) {
                Button res = findButtonRecursive(nested, exact, fallbackContains);
                if (res != null) return res;
            }
        }
        return null;
    }

    private static Button findButtonMatchingAny(ContainerEventHandler parent, String... keywords) {
        for (GuiEventListener el : parent.children()) {
            if (el instanceof Button btn) {
                String msg = btn.getMessage().getString();
                for (String kw : keywords) {
                    if (msg.contains(kw)) return btn;
                }
            } else if (el instanceof ContainerEventHandler nested) {
                Button res = findButtonMatchingAny(nested, keywords);
                if (res != null) return res;
            }
        }
        return null;
    }

    private static void captureScreenshot(Minecraft client, String filename) {
        File dir = new File(client.gameDirectory, "screenshots/raftcraft");
        dir.mkdirs();
        Screenshot.grab(client.gameDirectory, "raftcraft/" + filename, client.getMainRenderTarget(), 1, msg ->
                Constants.LOG.info("[SHOWCASE:{}] Saved screenshot: {} ({})", loaderTag(), filename, msg.getString()));
    }

    private static void copyScreenshotsToTestFolder(Minecraft client) {
        Path srcDir = client.gameDirectory.toPath().resolve("screenshots/raftcraft");
        String customTestDir = System.getProperty("raftcraft.testDir");
        Path dstDir;
        if (customTestDir != null && !customTestDir.isBlank()) {
            dstDir = Path.of(customTestDir);
        } else {
            Path subprojectDir = client.gameDirectory.toPath().toAbsolutePath().normalize().getParent();
            Path rootDir = subprojectDir != null && subprojectDir.getParent() != null ? subprojectDir.getParent() : client.gameDirectory.toPath();
            dstDir = rootDir.resolve("test/1.21.1-" + loaderTag());
        }

        try {
            Files.createDirectories(dstDir);
            if (Files.exists(srcDir)) {
                try (var stream = Files.list(srcDir)) {
                    stream.filter(p -> p.toString().endsWith(".png")).forEach(p -> {
                        try {
                            Files.copy(p, dstDir.resolve(p.getFileName()), StandardCopyOption.REPLACE_EXISTING);
                        } catch (IOException e) {
                            Constants.LOG.warn("Failed copying screenshot {}", p, e);
                        }
                    });
                }
            }
        } catch (IOException e) {
            Constants.LOG.warn("Failed creating screenshot output dir {}", dstDir, e);
        }
    }

    private static void deleteOldShowcaseSave(Minecraft client) {
        Path saveDir = client.gameDirectory.toPath().resolve("saves/raftcraft_showcase");
        if (Files.exists(saveDir)) {
            try (var walk = Files.walk(saveDir)) {
                walk.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
            } catch (IOException ignored) {
            }
        }
    }

    private static void setOverworldClock(ServerLevel level, long ticks) {
        level.dimensionType().defaultClock().ifPresent(clock -> level.clockManager().setTotalTicks(clock, ticks));
    }

    private static String loaderTag() {
        return System.getProperty("raftcraft.loader", Services.PLATFORM.getPlatformName().toLowerCase(Locale.ROOT));
    }

    private static void assertCheck(boolean condition, String description) {
        if (condition) {
            Constants.LOG.info("[SHOWCASE PASS:{}] {}", loaderTag(), description);
        } else {
            Constants.LOG.error("[SHOWCASE FAIL:{}] {}", loaderTag(), description);
        }
    }
}
