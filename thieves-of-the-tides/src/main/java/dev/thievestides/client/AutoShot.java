package dev.thievestides.client;

import dev.thievestides.ThievesTides;
import dev.thievestides.block.DecorBlock;
import dev.thievestides.entity.CopixEntity;
import dev.thievestides.entity.SeaLordEntity;
import dev.thievestides.entity.SeatEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Pictures of the mod in the game, taken on its own by the CI (gradlew runClient -Pautoshot=1 under a virtual screen):
 * a flat world is made, the Lord of the Seas stands there beside Copix, Copix sits on his throne further on, and the
 * camera goes round them (day, night with the aura and the sabre out), a screenshot each time; then the game quits.
 * Only when the system property thieves_tides.autoshot is set.
 */
public final class AutoShot {
    private record Shot(String name, double dx, double dy, double dz, float yaw, float pitch, long time, Runnable setup) {}

    private final List<Shot> shots = new ArrayList<>();
    private int ticks, state, index, wait;
    private BlockPos origin;
    private SeaLordEntity lord;

    public static void init() {
        String p = System.getProperty("thieves_tides.autoshot", "");
        if (!p.isEmpty() && !p.equals("0")) MinecraftForge.EVENT_BUS.register(new AutoShot());
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ticks++;
        try {
            switch (state) {
                case 0 -> {
                    // the game has loaded: make the world
                    if (mc.getOverlay() != null || ticks < 60) return;
                    log("creating the world");
                    // not peaceful: the pirates are monsters, peaceful would take them away at once
                    LevelSettings settings = new LevelSettings("autoshot", GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(),
                            WorldDataConfiguration.DEFAULT);
                    mc.createWorldOpenFlows().createFreshLevel("autoshot" + System.currentTimeMillis() % 100000, settings, new WorldOptions(42L, false, false),
                            reg -> reg.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
                    state = 1;
                    ticks = 0;
                }
                case 1 -> {
                    if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null || mc.screen != null && ticks < 400) {
                        if (ticks > 3000) quit(mc, "the world never opened");
                        return;
                    }
                    if (ticks < 100) return;
                    mc.options.hideGui = true;
                    mc.mouseHandler.releaseMouse();
                    origin = mc.player.blockPosition();
                    log("in the world at " + origin);
                    MinecraftServer server = mc.getSingleplayerServer();
                    server.execute(() -> setUp(server.overworld()));
                    plan();
                    state = 2;
                    wait = 80;
                }
                case 2 -> {
                    if (--wait > 0) return;
                    if (index >= shots.size()) {
                        quit(mc, "all pictures taken");
                        return;
                    }
                    Shot s = shots.get(index);
                    MinecraftServer server = mc.getSingleplayerServer();
                    server.execute(() -> {
                        ServerLevel level = server.overworld();
                        level.setDayTime(s.time());
                        level.getEntities(net.minecraft.world.entity.EntityType.SLIME, e -> true).forEach(net.minecraft.world.entity.Entity::discard);
                        if (s.setup() != null) s.setup().run();
                        var p = server.getPlayerList().getPlayers().get(0);
                        p.getAbilities().flying = true;
                        p.onUpdateAbilities();
                        p.teleportTo(level, origin.getX() + 0.5 + s.dx(), origin.getY() + s.dy(), origin.getZ() + 0.5 + s.dz(), s.yaw(), s.pitch());
                    });
                    state = 3;
                    wait = 70;
                }
                case 3 -> {
                    Shot s = shots.get(index);
                    // the camera looks exactly where it should (whatever the mouse of the virtual screen does)
                    if (mc.player != null) {
                        mc.player.getAbilities().flying = true;
                        mc.player.setDeltaMovement(0.0, 0.0, 0.0);
                        mc.player.setPos(origin.getX() + 0.5 + s.dx(), origin.getY() + s.dy(), origin.getZ() + 0.5 + s.dz());
                        mc.player.setYRot(s.yaw());
                        mc.player.setXRot(s.pitch());
                        mc.player.yRotO = s.yaw();
                        mc.player.xRotO = s.pitch();
                        mc.player.setYHeadRot(s.yaw());
                    }
                    if (--wait > 0) return;
                    Screenshot.grab(mc.gameDirectory, "tides_" + s.name() + ".png", mc.getMainRenderTarget(), msg -> log(msg.getString()));
                    log("picture " + s.name());
                    index++;
                    state = 2;
                    wait = 5;
                }
                default -> {
                }
            }
        } catch (Exception ex) {
            log("failed: " + ex);
            ex.printStackTrace();
            quit(mc, "error");
        }
    }

    /** On the server: a clear sky, nothing else about, the Lord and Copix side by side, Copix's throne further on. */
    private void setUp(ServerLevel level) {
        level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
        level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, level.getServer());
        level.setWeatherParameters(6000, 0, false, false);
        BlockPos at = origin.offset(0, 0, 12);
        lord = ThievesTides.SEA_LORD.get().create(level);
        place(level, lord, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        CopixEntity copix = ThievesTides.COPIX.get().create(level);
        place(level, copix, at.getX() + 4.5, at.getY(), at.getZ() + 0.5);
        // the throne, 24 blocks east, on a dais of dark bricks, a gold wall behind it, and Copix on it
        BlockPos t = origin.offset(24, 0, 12);
        for (int x = -3; x <= 3; x++) for (int z = -1; z <= 2; z++) level.setBlockAndUpdate(t.offset(x, 0, z), Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState());
        for (int x = -2; x <= 2; x++) for (int y = 1; y <= 3; y++) level.setBlockAndUpdate(t.offset(x, y, -1), Blocks.GOLD_BLOCK.defaultBlockState());
        BlockPos seat = t.offset(0, 1, 0);
        level.setBlockAndUpdate(seat, ThievesTides.COPIX_THRONE.get().defaultBlockState().setValue(DecorBlock.FACING, Direction.SOUTH));
        CopixEntity sitter = ThievesTides.COPIX.get().create(level);
        place(level, sitter, seat.getX() + 0.5, seat.getY(), seat.getZ() + 1.5);
        SeatEntity.sit(sitter, seat);
    }

    private static void place(ServerLevel level, Mob mob, double x, double y, double z) {
        mob.moveTo(x, y, z, 0.0F, 0.0F);
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.COMMAND, null, null);
        mob.setNoAi(true);
        mob.setPersistenceRequired();
        mob.setYRot(0.0F);
        mob.setYBodyRot(0.0F);
        mob.setYHeadRot(0.0F);
        level.addFreshEntity(mob);
    }

    /** The camera: (offset from the world's spawn, then yaw and pitch); the Lord stands at +12 south of it, Copix 4 east of him. */
    private void plan() {
        double lx = 2.0, lz = 12.0;          // between the two
        shots.add(new Shot("pair_front", lx, 1.3, lz + 7.5, 180.0F, 0.0F, 6000L, null));
        shots.add(new Shot("pair_34", lx + 5.5, 1.3, lz + 6.0, 137.0F, 0.0F, 6000L, null));
        shots.add(new Shot("lord_side", -7.0, 1.3, lz, -90.0F, 0.0F, 6000L, null));
        shots.add(new Shot("lord_back", 0.0, 1.3, lz - 7.0, 0.0F, 0.0F, 6000L, null));
        shots.add(new Shot("lord_face", 0.0, 3.3, lz + 2.7, 180.0F, 0.0F, 6000L, null));
        shots.add(new Shot("night_aura", lx, 1.3, lz + 8.0, 180.0F, 0.0F, 18000L, () -> {
            if (lord != null) {
                lord.setAura(2);
                lord.play(SeaLordEntity.DRAW);
            }
        }));
        shots.add(new Shot("night_aura_34", lx - 6.0, 1.3, lz + 6.0, -135.0F, 0.0F, 18000L, null));
        shots.add(new Shot("night_blade", -1.5, 2.4, lz + 4.0, 200.0F, 8.0F, 18000L, null));
        shots.add(new Shot("day_guard", lx - 0.5, 1.3, lz + 7.0, 186.0F, 0.0F, 6000L, null));
        shots.add(new Shot("throne", 24.0 + 3.5, 1.8, 12.0 + 6.5, 152.0F, 6.0F, 6000L, () -> {
            if (lord != null) {
                lord.setAura(1);
                lord.play(SeaLordEntity.SHEATHE);
            }
        }));
        shots.add(new Shot("throne_side", 24.0 + 5.5, 1.4, 12.0 + 3.0, 119.0F, 4.0F, 6000L, null));
    }

    private static void quit(Minecraft mc, String why) {
        log("done: " + why);
        mc.stop();
    }

    private static final org.slf4j.Logger LOG = com.mojang.logging.LogUtils.getLogger();

    private static void log(String s) {
        LOG.info("[autoshot] " + s);
    }
}
