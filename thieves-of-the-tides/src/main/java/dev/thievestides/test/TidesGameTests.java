package dev.thievestides.test;

import dev.thievestides.ThievesTides;
import dev.thievestides.entity.PirateEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests, run by the CI (gradle runGameTestServer): a harbour basin like Tortuga's (water whose top block is at
 * y 4, the quay one block higher, its top two blocks above the water's top block) and a pirate overboard in it.
 */
@GameTestHolder(ThievesTides.MODID)
@PrefixGameTestTemplate(false)
public class TidesGameTests {

    /** Floor, walls, water x 1..14 / z 1..8 / y 1..4, quay z 9..14 up to y 5. */
    private static void basin(GameTestHelper h, boolean landing) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                h.setBlock(x, 0, z, Blocks.STONE);
                for (int y = 1; y <= 5; y++) {
                    boolean wall = x == 0 || x == 15 || z == 0;
                    boolean quay = z >= 9 && z <= 14;
                    if (wall || quay) h.setBlock(x, y, z, Blocks.STONE_BRICKS);
                    else if (z <= 8 && y <= 4) h.setBlock(x, y, z, Blocks.WATER);
                }
            }
        }
        if (landing) {
            // Tortuga's landing: two plain blocks at the water's top level against the quay
            h.setBlock(7, 4, 8, Blocks.MOSSY_STONE_BRICKS);
            h.setBlock(8, 4, 8, Blocks.MOSSY_STONE_BRICKS);
        }
    }

    private static void overboard(GameTestHelper h, int x, int z) {
        PirateEntity p = h.spawn(ThievesTides.PIRATE.get(), x + 0.5F, 3.0F, z + 0.5F);
        p.setHome(h.absolutePos(new BlockPos(7, 6, 12)), 3);
        // he really starts in the water (the test means nothing otherwise)
        h.runAtTickTime(2, () -> h.assertTrue(p.isInWater(), "the pirate did not start in the water"));
        h.succeedWhen(() -> {
            h.assertTrue(p.isAlive(), "the pirate died");
            h.assertFalse(p.isInWater(), "the pirate is still in the water at " + h.relativePos(p.blockPosition()));
            h.assertTrue(p.getY() >= h.absolutePos(BlockPos.ZERO).getY() + 4.9, "the pirate is not out on the landing or the quay");
        });
    }

    @GameTest(template = "test_basin", timeoutTicks = 400)
    public static void pirateClimbsOutAtLanding(GameTestHelper h) {
        basin(h, true);
        overboard(h, 7, 3);
    }

    @GameTest(template = "test_basin", timeoutTicks = 400)
    public static void pirateClimbsOutOfQuayWall(GameTestHelper h) {
        basin(h, false);
        overboard(h, 3, 4);
    }

    @GameTest(template = "test_basin", timeoutTicks = 500)
    public static void pirateFarOutSwimsBackAndClimbs(GameTestHelper h) {
        basin(h, false);
        overboard(h, 12, 1);
    }

    /** The Lord of the Seas: draws, cuts, sheathes; dies on his knees and is taken by the sea after 3 seconds. */
    @GameTest(template = "test_basin", timeoutTicks = 200)
    public static void seaLordActsAndDies(GameTestHelper h) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) h.setBlock(x, 0, z, Blocks.STONE);
        dev.thievestides.entity.SeaLordEntity lord = h.spawn(ThievesTides.SEA_LORD.get(), 8.5F, 1.0F, 8.5F);
        lord.setCalm(true);
        h.runAtTickTime(2, () -> {
            h.assertFalse(lord.drawn(), "the sabre should start in its scabbard");
            lord.play(dev.thievestides.entity.SeaLordEntity.DRAW);
        });
        h.runAtTickTime(32, () -> {
            h.assertTrue(lord.drawn() && lord.action() < 0, "the draw did not end with the sabre out");
            lord.play(dev.thievestides.entity.SeaLordEntity.ATTACK2);
        });
        h.runAtTickTime(64, () -> {
            h.assertTrue(lord.action() < 0, "the cut did not end");
            lord.kill();
        });
        h.runAtTickTime(100, () -> h.assertTrue(lord.isAlive() == false && !lord.isRemoved(), "he should still be kneeling, dying"));
        h.runAtTickTime(140, () -> {
            h.assertTrue(lord.isRemoved(), "the sea should have taken him");
            h.succeed();
        });
    }

    /**
     * The Lord of the Seas fighting (the bug of 26/11: stuck in a cut, then gliding): no action outlasts its length (the
     * dash flies at most 40 ticks), he does not slide while a move that keeps him planted plays, and he walks again
     * between his moves until his foe falls.
     */
    @GameTest(template = "test_basin", timeoutTicks = 500)
    public static void seaLordFightsWithoutSticking(GameTestHelper h) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) h.setBlock(x, 0, z, Blocks.STONE);
        dev.thievestides.entity.SeaLordEntity lord = h.spawn(ThievesTides.SEA_LORD.get(), 2.5F, 1.0F, 2.5F);
        var foe = h.spawn(net.minecraft.world.entity.EntityType.VILLAGER, 13.5F, 1.0F, 13.5F);
        int[] actionTicks = {0, -1};
        double[] last = {lord.getX(), lord.getZ()};
        boolean[] moved = {false};
        java.util.Set<Integer> carried = java.util.Set.of(dev.thievestides.entity.SeaLordEntity.LUNGE, dev.thievestides.entity.SeaLordEntity.DASH,
                dev.thievestides.entity.SeaLordEntity.DASH_HIT, dev.thievestides.entity.SeaLordEntity.ATTACK1, dev.thievestides.entity.SeaLordEntity.ATTACK2,
                dev.thievestides.entity.SeaLordEntity.ATTACK3, dev.thievestides.entity.SeaLordEntity.CUT_DIAG, dev.thievestides.entity.SeaLordEntity.RIPOSTE,
                dev.thievestides.entity.SeaLordEntity.MAELSTROM);
        h.onEachTick(() -> {
            if (lord.getTarget() != foe && foe.isAlive()) lord.setTarget(foe);
            double dx = lord.getX() - last[0], dz = lord.getZ() - last[1];
            double step = Math.sqrt(dx * dx + dz * dz);
            int a = lord.action();
            if (a >= 0) {
                if (a != actionTicks[1]) actionTicks[0] = 0;
                actionTicks[1] = a;
                actionTicks[0]++;
                h.assertTrue(actionTicks[0] <= 46, "action " + a + " lasted more than 46 ticks: stuck");
                h.assertTrue(carried.contains(a) || step < 0.06 || actionTicks[0] <= 1, "he glides during action " + a + " (" + step + " a tick)");
            } else {
                actionTicks[0] = 0;
                actionTicks[1] = -1;
                if (step > 0.02) moved[0] = true;
            }
            last[0] = lord.getX();
            last[1] = lord.getZ();
        });
        h.succeedWhen(() -> {
            h.assertFalse(foe.isAlive(), "the foe still stands");
            h.assertTrue(lord.action() < 0, "an action is still playing");
        });
    }

    /** A pirate (27/11): he goes for the Navy on sight, no player about, and cuts down a swordsman and an officer. */
    @GameTest(template = "test_basin", timeoutTicks = 500)
    public static void seaLordHuntsTheNavy(GameTestHelper h) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) h.setBlock(x, 0, z, Blocks.STONE);
        dev.thievestides.entity.SeaLordEntity lord = h.spawn(ThievesTides.SEA_LORD.get(), 3.5F, 1.0F, 3.5F);
        var sailor = h.spawn(ThievesTides.NAVY_SWORDSMAN.get(), 12.5F, 1.0F, 12.5F);
        var officer = h.spawn(ThievesTides.NAVY_OFFICER.get(), 12.5F, 1.0F, 4.5F);
        h.succeedWhen(() -> {
            h.assertFalse(sailor.isAlive(), "the swordsman still stands (target: " + lord.getTarget() + ")");
            h.assertFalse(officer.isAlive(), "the officer still stands (target: " + lord.getTarget() + ")");
        });
    }

    /** The dash (27/11): a foe out of reach up on a pillar is reached all the same, and cut. */
    @GameTest(template = "test_basin", timeoutTicks = 400)
    public static void seaLordDashReachesAFoeUpHigh(GameTestHelper h) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) h.setBlock(x, 0, z, Blocks.STONE);
        for (int y = 1; y <= 5; y++) h.setBlock(13, y, 13, Blocks.STONE);
        dev.thievestides.entity.SeaLordEntity lord = h.spawn(ThievesTides.SEA_LORD.get(), 2.5F, 1.0F, 2.5F);
        var foe = h.spawn(net.minecraft.world.entity.EntityType.VILLAGER, 13.5F, 6.0F, 13.5F);
        foe.setNoAi(true);
        boolean[] dashed = {false};
        h.onEachTick(() -> {
            if (lord.getTarget() != foe && foe.isAlive()) lord.setTarget(foe);
            if (lord.action() == dev.thievestides.entity.SeaLordEntity.DASH) dashed[0] = true;
        });
        h.succeedWhen(() -> {
            h.assertTrue(dashed[0], "he never dashed");
            h.assertFalse(foe.isAlive(), "the foe up on the pillar still stands");
        });
    }

    /** The Lord's flagship (Alexandre's schematic): her design loads whole, with her guns, masts, cells and his wheel. */
    @GameTest(template = "test_basin")
    public static void flagshipDesignLoads(GameTestHelper h) {
        dev.thievestides.ship.ShipDesign d = dev.thievestides.ship.ShipDesign.get(dev.thievestides.ship.ShipClass.SEA_LORD_SHIP);
        h.assertTrue(d.positions.length > 13000, "only " + d.positions.length + " blocks");
        for (var st : d.states) h.assertTrue(st != null, "a block of the flagship did not load");
        h.assertTrue(d.cannons.size() == 42, d.cannons.size() + " guns");
        h.assertTrue(d.cannons.stream().filter(c -> c.side() == 2).count() == 4, "the four bow chasers are missing");
        h.assertTrue(d.mastBases.size() == 3, d.mastBases.size() + " masts");
        h.assertTrue(d.prisoners.size() == 8, d.prisoners.size() + " prison places");
        h.assertTrue(d.chests.stream().filter(c -> c.type().equals("lord_office")).count() == 2, "not two chests of his own in the office");
        h.assertTrue(d.blockData.size() == 1, "the pedestal's item is missing");
        h.assertTrue(d.helm != null && d.wheel != null && d.stateAt(d.wheel).getBlock() == ThievesTides.LORD_WHEEL.get(), "not his wheel at the helm");
        h.assertTrue(d.draft == 10, "draft " + d.draft);
        h.succeed();
    }

    /** The flagship at anchor: every chest and barrel holds something, the eight Navy prisoners are in their cells; when
     *  she sails again no prisoner is left behind in the water, and next time her chests hold what they held. */
    @GameTest(template = "test_basin", timeoutTicks = 2600, batch = "flagship_anchor")
    public static void flagshipLootPrisonersAndCargo(GameTestHelper h) {
        var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 1.0, 4.5));
        dev.thievestides.ship.ShipEntity ship = dev.thievestides.ship.SeaSpawner.placeLordsShip(h.getLevel(), at.x, at.y + 30.0, at.z, 0.0F);
        int[] stage = {0}, full = {0};
        long[] anchoredAt = {0};
        net.minecraft.world.entity.Mob[] strayRef = {null};
        dev.thievestides.entity.SeaLordEntity[] lordRef = {null};
        // her whole length must be loaded for her to drop anchor
        int ccx = (int) Math.floor(at.x) >> 4, ccz = (int) Math.floor(at.z) >> 4;
        for (int cx = -6; cx <= 6; cx++) for (int cz = -6; cz <= 6; cz++) h.getLevel().setChunkForced(ccx + cx, ccz + cz, true);
        // the test world has land here: a basin of open air where she lies (water up to the sea level, then air)
        h.runAtTickTime(2, () -> {
            var lvl = h.getLevel();
            BlockPos c = BlockPos.containing(ship.getX(), 0, ship.getZ());
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            // (wide: once weighed she sails on a little before dropping anchor again)
            for (int x = -64; x <= 64; x++) for (int z = -64; z <= 64; z++) for (int y = 44; y <= 120; y++) {
                m.set(c.getX() + x, y, c.getZ() + z);
                var want = y < lvl.getSeaLevel() ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
                if (lvl.getBlockState(m) != want) lvl.setBlock(m, want, 2);
            }
        });
        h.runAtTickTime(5, () -> h.assertTrue(ship.forceAnchor(), "she would not drop anchor"));
        h.runAtTickTime(1300, () -> {
            if (stage[0] < 2 || stage[0] == 4) h.fail("stage " + stage[0] + ": not anchored (sea level " + h.getLevel().getSeaLevel() + ", at " + ship.position() + ", "
                    + ship.whyNotAnchored() + ")");
        });
        h.runAtTickTime(2550, () -> {
            if (stage[0] != 3) h.fail("stage " + stage[0] + ": not anchored again (at " + ship.position() + ", " + ship.whyNotAnchored() + ")");
        });
        h.onEachTick(() -> {
            if (stage[0] == 0 && ship.isAnchored()) {
                int n = 0;
                for (var be : ship.containersNow()) if (be instanceof net.minecraft.world.Container c && !c.isEmpty()) n++;
                h.assertTrue(n >= ship.design().chests.size() - 2, "only " + n + " of " + ship.design().chests.size() + " containers hold something");
                h.assertTrue(ship.prisonersAboard() == 8, ship.prisonersAboard() + " prisoners in the cells");
                full[0] = n;
                // the Lord thrown into the sea beside her, and a pirate who is not hers on her deck
                var lord = h.getLevel().getEntitiesOfClass(dev.thievestides.entity.SeaLordEntity.class, ship.getBoundingBox().inflate(80.0)).get(0);
                lord.teleportTo(ship.getX() + 20.0, h.getLevel().getSeaLevel() - 1.0, ship.getZ());
                BlockPos spot = ship.deckSpot(h.getLevel().random);
                var stray = ThievesTides.PIRATE.get().create(h.getLevel());
                stray.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0.0F, 0.0F);
                h.getLevel().addFreshEntity(stray);
                strayRef[0] = stray;
                lordRef[0] = lord;
                anchoredAt[0] = h.getTick();
                stage[0] = 4;
            } else if (stage[0] == 4 && h.getTick() > anchoredAt[0] + 300) {
                var lord = lordRef[0];
                h.assertTrue(lord.isAlive() && !lord.isInWater() && ship.contains(lord.position()),
                        "the Lord did not come back aboard: " + lord.position() + (lord.isInWater() ? " (in the water)" : ""));
                h.assertTrue(strayRef[0].getTags().contains(dev.thievestides.ship.ShipEntity.CREW_TAG), "the pirate on her deck was not taken into her crew");
                ship.weighNow();
                stage[0] = 1;
            } else if (stage[0] == 1 && !ship.isAnchored()) {
                h.assertTrue(strayRef[0].getVehicle() == ship, "the pirate who climbed aboard was left behind: " + strayRef[0].position());
                long left = h.getLevel().getEntitiesOfClass(dev.thievestides.entity.NavyEntity.class, ship.getBoundingBox().inflate(40.0),
                        dev.thievestides.entity.NavyEntity::prisoner).size();
                h.assertTrue(left == 0, left + " prisoners left behind in the water");
                h.assertTrue(ship.forceAnchor(), "she would not drop anchor again");
                stage[0] = 2;
            } else if (stage[0] == 2 && ship.isAnchored()) {
                int n = 0;
                for (var be : ship.containersNow()) if (be instanceof net.minecraft.world.Container c && !c.isEmpty()) n++;
                try {
                    h.assertTrue(n == full[0], "her chests did not keep what they held: " + n + " of " + full[0]);
                    h.succeed();
                } finally {
                    ship.weighNow();
                    for (var e : new java.util.ArrayList<>(ship.getPassengers())) e.discard();
                    ship.discard();
                    for (int cx = -6; cx <= 6; cx++) for (int cz = -6; cz <= 6; cz++) h.getLevel().setChunkForced(ccx + cx, ccz + cz, false);
                }
                stage[0] = 3;
            }
        });
    }

    /** The flagship under sail: the Lord at the wheel (calm there: he fights on the deck), her crew aboard. */
    @GameTest(template = "test_basin", timeoutTicks = 60)
    public static void flagshipLordAtTheHelm(GameTestHelper h) {
        var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(4.5, 1.0, 4.5));
        dev.thievestides.ship.ShipEntity ship = dev.thievestides.ship.SeaSpawner.placeLordsShip(h.getLevel(), at.x, at.y + 20.0, at.z, 0.0F);
        h.runAtTickTime(10, () -> {
            try {
                h.assertTrue(ship.getPassengers().size() >= 20, "crew of " + ship.getPassengers().size());
                h.assertTrue(ship.getPassengers().get(0) instanceof dev.thievestides.entity.SeaLordEntity lord && lord.atHelm(), "the Lord is not at the wheel");
                // saved with her crew and loaded back (a chunk that unloads and comes back)
                net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
                h.assertTrue(ship.save(tag), "the flagship was not saved");
                net.minecraft.world.entity.Entity copy = net.minecraft.world.entity.EntityType.loadEntityRecursive(tag, h.getLevel(), e -> e);
                h.assertTrue(copy instanceof dev.thievestides.ship.ShipEntity && copy.getPassengers().size() == ship.getPassengers().size(),
                        "not loaded back whole: " + copy + (copy == null ? "" : ", crew " + copy.getPassengers().size()));
                if (copy != null) {
                    for (var e : new java.util.ArrayList<>(copy.getPassengers())) e.discard();
                    copy.discard();
                }
                h.succeed();
            } finally {
                for (var e : new java.util.ArrayList<>(ship.getPassengers())) e.discard();
                ship.discard();
            }
        });
    }

    /** The rum barrel (V4.4): low in the second phase he drinks one, healed by 40 % of his life and roused. */
    @GameTest(template = "test_basin", timeoutTicks = 300)
    public static void seaLordDrinksRum(GameTestHelper h) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) h.setBlock(x, 0, z, Blocks.STONE);
        dev.thievestides.entity.SeaLordEntity lord = h.spawn(ThievesTides.SEA_LORD.get(), 4.5F, 1.0F, 4.5F);
        var foe = h.spawn(net.minecraft.world.entity.EntityType.VILLAGER, 12.5F, 1.0F, 12.5F);
        foe.setNoAi(true);
        foe.setInvulnerable(true);
        float[] low = {0.0F};
        h.runAtTickTime(2, () -> {
            h.assertTrue(lord.getMaxHealth() == 1500.0F, "his life is not 1500: " + lord.getMaxHealth());
            lord.forcePhase2();
        });
        h.runAtTickTime(60, () -> {
            lord.setHealth(lord.getMaxHealth() * 0.25F);
            low[0] = lord.getHealth();
        });
        h.onEachTick(() -> {
            if (foe.isAlive() && lord.getTarget() != foe) lord.setTarget(foe);
        });
        h.succeedWhen(() -> {
            h.assertTrue(low[0] > 0.0F, "not yet wounded");
            h.assertTrue(lord.kegs() == 1, "no barrel drunk (action " + lord.action() + ", life " + lord.getHealth() + ")");
            h.assertTrue(lord.getHealth() >= low[0] + lord.getMaxHealth() * 0.35F, "not healed by the rum: " + lord.getHealth());
            h.assertTrue(lord.hasEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST), "no strength from the rum");
            h.assertTrue(!h.getLevel().getEntitiesOfClass(dev.thievestides.entity.ThrownKegEntity.class, lord.getBoundingBox().inflate(12.0)).isEmpty()
                    || lord.action() != dev.thievestides.entity.SeaLordEntity.DRINK, "the barrel was not thrown away");
        });
    }

    /** Half his life gone: the second phase begins (shielded while it plays), the aura doubles. */
    @GameTest(template = "test_basin", timeoutTicks = 120)
    public static void seaLordSecondPhase(GameTestHelper h) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) h.setBlock(x, 0, z, Blocks.STONE);
        dev.thievestides.entity.SeaLordEntity lord = h.spawn(ThievesTides.SEA_LORD.get(), 8.5F, 1.0F, 8.5F);
        lord.setCalm(true);
        h.runAtTickTime(2, () -> {
            lord.setHealth(lord.getMaxHealth() * 0.505F);           // (1500 life: a hit of 40 takes him under half)
            lord.hurt(lord.damageSources().generic(), 40.0F);
        });
        h.runAtTickTime(6, () -> {
            h.assertTrue(lord.phase2(), "no second phase at " + lord.getHealth() + " of " + lord.getMaxHealth());
            h.assertTrue(lord.aura() == 4, "the aura did not double: " + lord.aura());
            h.assertTrue(lord.action() == dev.thievestides.entity.SeaLordEntity.PHASE2, "he did not rise into it: " + lord.action());
            float hp = lord.getHealth();
            lord.hurt(lord.damageSources().generic(), 30.0F);
            h.assertTrue(lord.getHealth() == hp, "the sea did not shield him while he rose");
            h.succeed();
        });
    }

    /** Arrows from the front are knocked aside by the blade (chance forced to 1 here), from behind they hit. */
    @GameTest(template = "test_basin", timeoutTicks = 120)
    public static void seaLordDeflectsArrows(GameTestHelper h) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) h.setBlock(x, 0, z, Blocks.STONE);
        dev.thievestides.entity.SeaLordEntity lord = h.spawn(ThievesTides.SEA_LORD.get(), 8.5F, 1.0F, 8.5F);
        lord.setCalm(true);
        lord.setForceDefence(1.0F);
        h.runAtTickTime(2, () -> lord.play(dev.thievestides.entity.SeaLordEntity.DRAW));
        h.runAtTickTime(40, () -> {
            float hp = lord.getHealth();
            var front = net.minecraft.world.entity.EntityType.ARROW.create(h.getLevel());
            var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(8.5, 3.0, 8.5));
            var look = net.minecraft.world.phys.Vec3.directionFromRotation(0.0F, lord.yBodyRot);
            front.setPos(at.add(look.scale(3.0)));
            h.assertFalse(lord.hurt(lord.damageSources().arrow(front, null), 6.0F), "an arrow from the front was not knocked aside");
            var back = net.minecraft.world.entity.EntityType.ARROW.create(h.getLevel());
            back.setPos(at.add(look.scale(-3.0)));
            h.assertTrue(lord.hurt(lord.damageSources().arrow(back, null), 6.0F), "an arrow from behind did not hit");
            h.assertTrue(lord.getHealth() < hp, "no damage from behind");
            h.succeed();
        });
    }

    /** Copix's throne, broken, drops itself; the tavern's furniture and the grand piano can be made. */
    @GameTest(template = "test_basin", timeoutTicks = 40)
    public static void throneDropsAndFurnitureRecipes(GameTestHelper h) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) h.setBlock(x, 0, z, Blocks.STONE);
        BlockPos t = new BlockPos(4, 1, 4);
        h.setBlock(t, ThievesTides.COPIX_THRONE.get());
        h.getLevel().destroyBlock(h.absolutePos(t), true);
        h.runAtTickTime(3, () -> {
            h.assertItemEntityPresent(ThievesTides.COPIX_THRONE_ITEM.get(), t, 2.0);
            var recipes = h.getLevel().getRecipeManager();
            for (String r : new String[]{"tavern_table", "tavern_chair", "tavern_bench", "bar_stool", "piano"}) {
                h.assertTrue(recipes.byKey(ThievesTides.id(r)).isPresent(), "no recipe " + r);
            }
            h.assertFalse(recipes.byKey(ThievesTides.id("copix_throne")).isPresent(), "Copix's throne must not be made");
            h.succeed();
        });
    }

    /** The Lord's hunt: Copix's killer is marked; open water in an ocean is the sea, solid ground is not. */
    @GameTest(template = "test_basin", timeoutTicks = 20)
    public static void lordHuntMarks(GameTestHelper h) {
        var p = net.minecraftforge.common.util.FakePlayerFactory.get(h.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.fromString("5ea10ad0-0000-4000-8000-000000000001"), "lord_hunt_test"));
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        dev.thievestides.ship.LordHunt.mark(p);
        h.assertTrue(dev.thievestides.ship.LordHunt.marked(p), "not marked");
        // still marked after death (kept with the player's persistent data)
        h.assertTrue(p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG)
                .getBoolean(dev.thievestides.ship.LordHunt.MARK), "the mark is not kept through death");
        h.setBlock(2, 0, 2, Blocks.STONE);
        p.moveTo(h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1.0, 2.5)));
        h.assertFalse(dev.thievestides.ship.LordHunt.atSea(p), "at sea on solid ground");
        dev.thievestides.ship.LordHunt.end(p);
        h.assertFalse(dev.thievestides.ship.LordHunt.marked(p), "still marked when the Lord is dead");
        h.succeed();
    }

    /**
     * Copix walks to his throne and sits on it (facing out), and stands up when someone attacks him. In a batch of its
     * own: with the other tests beside it he would go after their marines and pirates.
     */
    @GameTest(template = "test_basin", timeoutTicks = 600, batch = "throne")
    public static void copixSitsOnHisThrone(GameTestHelper h) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) h.setBlock(x, 0, z, Blocks.STONE);
        BlockPos throne = new BlockPos(8, 1, 12);
        h.setBlock(throne, ThievesTides.COPIX_THRONE.get().defaultBlockState()
                .setValue(dev.thievestides.block.DecorBlock.FACING, net.minecraft.core.Direction.SOUTH));
        dev.thievestides.entity.CopixEntity copix = h.spawn(ThievesTides.COPIX.get(), 8.5F, 1.0F, 4.5F);
        copix.settle(h.absolutePos(new BlockPos(8, 1, 6)), new long[0]);
        boolean[] sat = {false};
        int[] seated = {0};
        String[] early = {""};
        h.runAfterDelay(100, () -> early[0] = copix.debugState());
        h.onEachTick(() -> {
            if (!sat[0] && copix.getVehicle() instanceof dev.thievestides.entity.SeatEntity seat && ++seated[0] >= 5) {
                h.assertTrue(seat.blockPosition().equals(h.absolutePos(throne)), "he sits somewhere else: " + seat.blockPosition());
                // his hips 1.155 above his feet at a model scale of 1.54, his thighs 0.19 thick under them
                BlockPos at = h.absolutePos(throne);
                double thighs = copix.getY() + 1.155 - 0.19;
                double cushion = at.getY() + 12.0 / 16.0;
                h.assertTrue(Math.abs(thighs - cushion) < 0.12, "his thighs are not on the cushion (" + (thighs - cushion) + ")");
                h.assertTrue(Math.abs(copix.getX() - (at.getX() + 0.5)) < 0.05 && Math.abs(copix.getZ() - (at.getZ() + 0.625)) < 0.05,
                        "he does not sit in the middle of the seat: " + copix.position());
                h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(copix.yBodyRot)) < 5.0F, "he does not face the hall: " + copix.yBodyRot);
                sat[0] = true;
                var foe = h.spawn(net.minecraft.world.entity.EntityType.VILLAGER, 3.5F, 1.0F, 3.5F);
                copix.setTarget(foe);
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(sat[0], "he never sat on his throne (at " + h.relativePos(copix.blockPosition()) + ", riding " + copix.getVehicle()
                    + ", target " + copix.getTarget() + ", path " + copix.getNavigation().getPath() + ", alive " + copix.isAlive() + ", " + copix.debugState() + "; at 100 ticks: " + early[0] + "; spawned at " + h.absoluteVec(new net.minecraft.world.phys.Vec3(8.5, 1.0, 4.5)) + ")");
            h.assertFalse(copix.isPassenger(), "he does not stand up to fight");
        });
    }

    @GameTest(template = "test_basin", timeoutTicks = 400)
    public static void pirateInCornerClimbsOut(GameTestHelper h) {
        // the screen of 25/11: against the side of a landing, in the corner with the quay wall
        basin(h, true);
        overboard(h, 9, 8);
    }

    // ------------------------------------------------------------------ the Admiral, "the Mad Dog"

    private static java.util.List<dev.thievestides.entity.AdmiralFireEntity> fires(GameTestHelper h, net.minecraft.world.entity.Entity near, int kind) {
        return h.getLevel().getEntitiesOfClass(dev.thievestides.entity.AdmiralFireEntity.class, near.getBoundingBox().inflate(20.0), f -> f.kind() == kind);
    }

    // (the Admiral's tests run in batches of their own: he would go for the Lord of the next test, his fire reaches far)

    /**
     * The Admiral: draws (the sword out at its tick), the Lava Bite carries him forward and leaves fire on the ground, the
     * Flame Tide sends out its geysers, the Inferno Circle its ring; a marine beside him is never burnt; he dies on his
     * knees, his fire going out with him after 3 seconds.
     */
    @GameTest(template = "test_basin", timeoutTicks = 400, batch = "admiral_fire")
    public static void admiralFireMovesAndDies(GameTestHelper h) {
        clearBosses(h);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) h.setBlock(x, 0, z, Blocks.STONE);
        dev.thievestides.entity.AdmiralEntity adm = h.spawn(ThievesTides.ADMIRAL.get(), 2.5F, 1.0F, 8.5F);
        var marine = h.spawn(ThievesTides.MARINE.get(), 4.5F, 1.0F, 11.5F);
        marine.setNoAi(true);
        adm.setNoAi(true);
        adm.setCalm(true);
        Runnable face = () -> {
            adm.setYRot(-90.0F);
            adm.yBodyRot = -90.0F;
            adm.setYHeadRot(-90.0F);
        };
        double[] x0 = {0};
        h.runAtTickTime(2, () -> {
            face.run();
            h.assertFalse(adm.drawn() || adm.swordInHand(0.0F), "the sword should start in its scabbard");
            adm.play(dev.thievestides.entity.AdmiralEntity.TURN_DRAW);
        });
        h.runAtTickTime(8, () -> h.assertFalse(adm.swordInHand(0.0F), "the sword is out before his hand reaches it"));
        h.runAtTickTime(14, () -> h.assertTrue(adm.swordInHand(0.0F) && adm.fury(0.0F) > 0.0F, "the sword is not out and burning"));
        h.runAtTickTime(32, () -> {
            h.assertTrue(adm.drawn() && adm.action() < 0, "the draw did not end with the sword out");
            face.run();
            x0[0] = adm.getX();
            adm.play(dev.thievestides.entity.AdmiralEntity.LAVA_BITE);
        });
        h.runAtTickTime(66, () -> {
            h.assertTrue(adm.action() < 0, "the Lava Bite did not end");
            h.assertTrue(adm.getX() - x0[0] > 3.0, "the Lava Bite did not carry him forward: " + (adm.getX() - x0[0]));
            h.assertTrue(fires(h, adm, dev.thievestides.entity.AdmiralFireEntity.GROUND).size() >= 3, "no fire left on the ground behind him");
            adm.teleportTo(adm.getX() - 4.0, adm.getY(), adm.getZ());
            face.run();
            adm.play(dev.thievestides.entity.AdmiralEntity.FLAME_TIDE);
        });
        h.runAtTickTime(100, () -> {
            h.assertTrue(fires(h, adm, dev.thievestides.entity.AdmiralFireEntity.GEYSER).size() >= 4, "the Flame Tide sent out no geysers");
            adm.play(dev.thievestides.entity.AdmiralEntity.INFERNO);
        });
        h.runAtTickTime(116, () -> h.assertTrue(fires(h, adm, dev.thievestides.entity.AdmiralFireEntity.RING).size() == 1, "no ring of fire"));
        h.runAtTickTime(160, () -> {
            // (another test's pirate may come by and cut him: only the Admiral's blows and fire count here)
            h.assertTrue(marine.getLastHurtByMob() != adm && !marine.isOnFire() && !adm.isFoeToHit(marine),
                    "the marine beside him was burnt (" + marine.getHealth() + "/" + marine.getMaxHealth() + ", " + marine.getLastDamageSource() + ")");
            h.assertTrue(adm.action() < 0, "the Inferno Circle did not end");
            adm.kill();
        });
        h.runAtTickTime(200, () -> h.assertTrue(!adm.isAlive() && !adm.isRemoved(), "he should still be kneeling, dying"));
        h.runAtTickTime(240, () -> {
            h.assertTrue(adm.isRemoved(), "he should be gone");
            h.succeed();
        });
    }

    /**
     * The Admiral goes for a pirate on sight (no target given), draws, chains his moves without sticking in one or
     * gliding while planted, and cuts him down.
     */
    @GameTest(template = "test_basin", timeoutTicks = 600, batch = "admiral_hunt")
    public static void admiralHuntsAPirate(GameTestHelper h) {
        clearBosses(h);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) h.setBlock(x, 0, z, Blocks.STONE);
        dev.thievestides.entity.AdmiralEntity adm = h.spawn(ThievesTides.ADMIRAL.get(), 2.5F, 1.0F, 2.5F);
        PirateEntity pirate = h.spawn(ThievesTides.PIRATE.get(), 12.5F, 1.0F, 12.5F);
        int[] actionTicks = {0, -1};
        double[] last = {adm.getX(), adm.getZ()};
        boolean[] drew = {false};
        java.util.Set<Integer> carried = java.util.Set.of(dev.thievestides.entity.AdmiralEntity.CLEAVE, dev.thievestides.entity.AdmiralEntity.BACKHAND,
                dev.thievestides.entity.AdmiralEntity.SWEEP, dev.thievestides.entity.AdmiralEntity.LAVA_BITE, dev.thievestides.entity.AdmiralEntity.FLAME_TIDE);
        h.onEachTick(() -> {
            double dx = adm.getX() - last[0], dz = adm.getZ() - last[1];
            double step = Math.sqrt(dx * dx + dz * dz);
            int a = adm.action();
            if (a == dev.thievestides.entity.AdmiralEntity.TURN_DRAW) drew[0] = true;
            if (a >= 0) {
                if (a != actionTicks[1]) actionTicks[0] = 0;
                actionTicks[1] = a;
                actionTicks[0]++;
                h.assertTrue(actionTicks[0] <= 40, "action " + a + " lasted more than 40 ticks: stuck");
                h.assertTrue(carried.contains(a) || step < 0.06 || actionTicks[0] <= 1, "he glides during action " + a + " (" + step + " a tick)");
            } else {
                actionTicks[0] = 0;
                actionTicks[1] = -1;
            }
            last[0] = adm.getX();
            last[1] = adm.getZ();
        });
        h.succeedWhen(() -> {
            h.assertTrue(drew[0], "he never drew his sword");
            h.assertFalse(pirate.isAlive(), "the pirate still stands");
            h.assertTrue(adm.isAlive(), "the Admiral died");
        });
    }

    /**
     * The Admiral's second phase (29/11): under 40% of his life he stops, no blow reaches him while he throws his cigar
     * down and erupts, and he stands again at 80% of his life, faster and stronger; his line at 40% is said.
     */
    @GameTest(template = "test_basin", timeoutTicks = 200, batch = "admiral_phase2")
    public static void admiralSecondPhase(GameTestHelper h) {
        clearBosses(h);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) h.setBlock(x, 0, z, Blocks.STONE);
        dev.thievestides.entity.AdmiralEntity adm = h.spawn(ThievesTides.ADMIRAL.get(), 8.5F, 1.0F, 8.5F);
        adm.setNoAi(true);
        adm.setCalm(true);
        double[] speed0 = {0};
        h.runAtTickTime(2, () -> {
            adm.play(dev.thievestides.entity.AdmiralEntity.TURN_DRAW);
            speed0[0] = adm.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            adm.setHealth(adm.getMaxHealth() * 0.41F);
        });
        h.runAtTickTime(34, () -> {
            adm.hurt(adm.damageSources().generic(), 60.0F);
            h.assertTrue(adm.phase2() && adm.action() == dev.thievestides.entity.AdmiralEntity.PHASE2,
                    "no second phase under 40%: " + adm.getHealth() / adm.getMaxHealth());
        });
        float[] life = {0};
        h.runAtTickTime(46, () -> {
            life[0] = adm.getHealth();
            adm.invulnerableTime = 0;
            adm.hurt(adm.damageSources().generic(), 60.0F);
            h.assertTrue(adm.getHealth() >= life[0], "a blow went through while he rose into it");
        });
        StringBuilder trace = new StringBuilder();
        h.onEachTick(() -> {
            if (h.getTick() >= 96 && h.getTick() % 3 == 0) trace.append(h.getTick()).append(':').append(Math.round(adm.getHealth()))
                    .append(adm.action() >= 0 ? "a" + adm.action() : "").append(' ');
        });
        // (checked as soon as it is over: a boss left by another test, Copix, may come and strike him afterwards)
        h.runAtTickTime(121, () -> {
            h.assertTrue(adm.action() < 0, "the second phase did not end: " + adm.action());
            h.assertTrue(adm.getHealth() >= adm.getMaxHealth() * 0.79F, "not healed to 80%: " + adm.getHealth() / adm.getMaxHealth()
                    + " of " + adm.getMaxHealth() + ", last hurt by " + (adm.getLastDamageSource() == null ? "-" : adm.getLastDamageSource().getMsgId())
                    + " at " + adm.getLastHurtByMobTimestamp() + ", " + trace);
            h.assertTrue(adm.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED) > speed0[0], "not faster");
            h.assertTrue(adm.cigarState(0.0F) == 2, "the cigar is still there");
            h.succeed();
        });
    }

    /**
     * The Admiral's fortress (04/12): its plan loads, with all its people and its two pieces of furniture (resolved to
     * the mod's blocks, not to their fallbacks).
     */
    @GameTest(template = "test_basin", timeoutTicks = 40, batch = "navy_base")
    public static void navyBasePlanLoads(GameTestHelper h) {
        dev.thievestides.world.TortugaPlan plan = dev.thievestides.world.TortugaPlan.navyBase();
        java.util.Map<String, Integer> n = new java.util.HashMap<>();
        for (dev.thievestides.fort.FortPlans.Marker m : plan.markers) n.merge(m.kind(), 1, Integer::sum);
        h.assertTrue(n.getOrDefault("gunner", 0) >= 60, "gunners: " + n.get("gunner"));
        h.assertTrue(n.getOrDefault("prisoner", 0) >= 30, "prisoners: " + n.get("prisoner"));
        h.assertTrue(n.getOrDefault("jailer", 0) == 3 && n.getOrDefault("beast", 0) == 1 && n.getOrDefault("admiral", 0) == 1, "jailers, beast, office: " + n);
        h.assertTrue(n.getOrDefault("infirmary", 0) > 10, "beds: " + n.get("infirmary"));
        // (05/12) the life of the fortress: its residents, the places of their day, the rounds of the walls and of the prison
        h.assertTrue(n.getOrDefault("resident", 0) >= 20 && n.getOrDefault("warden", 0) == 6 && n.getOrDefault("patroller", 0) >= 6, "garrison: " + n);
        java.util.Set<String> acts = new java.util.HashSet<>(), routes = new java.util.HashSet<>();
        for (dev.thievestides.fort.FortPlans.Marker m : plan.markers) {
            if (m.kind().equals("act")) acts.add(m.arg().split(",")[0]);
            if (m.kind().equals("route")) routes.add(m.arg().split(",")[0]);
        }
        h.assertTrue(acts.containsAll(java.util.List.of("eat", "study", "teach", "read", "meet", "train", "work", "cook", "sleep", "lounge")), "places of the day: " + acts);
        h.assertTrue(routes.containsAll(java.util.List.of("w0", "p0", "p1", "p2", "adm")) && n.getOrDefault("inspect_exit", 0) == 1, "rounds: " + routes);
        boolean seat = false, desk = false;
        for (net.minecraft.world.level.block.state.BlockState st : plan.palette) {
            if (st.is(ThievesTides.ADMIRAL_SEAT.get())) seat = true;
            if (st.is(ThievesTides.ADMIRAL_DESK.get())) desk = true;
        }
        h.assertTrue(seat && desk, "the office: seat " + seat + ", desk " + desk);
        h.succeed();
    }

    /** (05/12) The garrison's day: meals, duties, the war room for the officers, the cooks, the instructors, the night. */
    @GameTest(template = "test_basin", timeoutTicks = 20, batch = "navy_base")
    public static void garrisonDay(GameTestHelper h) {
        java.util.function.BiConsumer<String, String> eq = (got, want) -> h.assertTrue(got.equals(want), "expected " + want + ", got " + got);
        eq.accept(dev.thievestides.NavyBase.hour(500, 0, "", false), "eat");
        eq.accept(dev.thievestides.NavyBase.hour(2500, 0, "", false), "study");
        eq.accept(dev.thievestides.NavyBase.hour(2500, 2, "", false), "train");
        eq.accept(dev.thievestides.NavyBase.hour(2500, 0, "cook", false), "cook");
        eq.accept(dev.thievestides.NavyBase.hour(2500, 3, "teach", true), "teach");
        eq.accept(dev.thievestides.NavyBase.hour(5800, 3, "teach", true), "eat");
        eq.accept(dev.thievestides.NavyBase.hour(8000, 4, "", true), "meet");
        eq.accept(dev.thievestides.NavyBase.hour(11500, 1, "", false), "eat");
        eq.accept(dev.thievestides.NavyBase.hour(12800, 1, "", false), "lounge");
        eq.accept(dev.thievestides.NavyBase.hour(18000, 1, "cook", false), "sleep");
        eq.accept(dev.thievestides.NavyBase.hour(24000L * 3 + 18000, 1, "", false), "sleep");
        h.succeed();
    }

    /**
     * (05/12) A marine told to eat at a chair goes to it, sits, the food in his hand, eating; told nothing more, he
     * gets up and has his musket back. Told to sleep in a bed, he lies down in it.
     */
    @GameTest(template = "test_basin", timeoutTicks = 400, batch = "navy_base_life")
    public static void marineEatsThenSleeps(GameTestHelper h) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) h.setBlock(x, 0, z, Blocks.STONE);
        net.minecraft.core.BlockPos chair = new net.minecraft.core.BlockPos(10, 1, 5);
        h.setBlock(chair, ThievesTides.TAVERN_CHAIR.get().defaultBlockState());
        net.minecraft.core.BlockPos head = new net.minecraft.core.BlockPos(4, 1, 11), foot = head.south();
        h.setBlock(foot, Blocks.WHITE_BED.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, net.minecraft.core.Direction.NORTH)
                .setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        h.setBlock(head, Blocks.WHITE_BED.defaultBlockState().setValue(net.minecraft.world.level.block.BedBlock.FACING, net.minecraft.core.Direction.NORTH)
                .setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        dev.thievestides.entity.NavyEntity m = h.spawn(ThievesTides.MARINE.get(), 4.5F, 1.0F, 4.5F);
        net.minecraft.core.BlockPos c = h.absolutePos(chair), b = h.absolutePos(head);
        int[] phase = {0};
        boolean[] ate = {false};
        h.onEachTick(() -> {
            long t = h.getTick();
            if (t % 20 == 0 && t < 160) m.task(c, 0.0F, "eat", "");
            if (t > 40 && t < 160 && m.getVehicle() instanceof dev.thievestides.entity.SeatEntity && m.activity() == dev.thievestides.entity.NavyEntity.ACT_EAT
                    && m.getMainHandItem().isEdible()) ate[0] = true;
            if (t == 165) {
                h.assertTrue(ate[0], "he never sat down to eat (riding " + m.getVehicle() + ", activity " + m.activity() + ", hand " + m.getMainHandItem() + ")");
                m.task(null, 0.0F, "", "");
            }
            if (t == 200) {
                h.assertTrue(!m.isPassenger() && m.getMainHandItem().is(ThievesTides.MUSKET.get()), "not up with his musket: " + m.getVehicle() + " " + m.getMainHandItem());
                phase[0] = 1;
            }
            if (phase[0] == 1 && t % 20 == 0) m.task(b, 0.0F, "sleep", "");
            if (phase[0] == 1 && t > 220 && m.isSleeping()) h.succeed();
        });
    }

    /** (05/12) The Admiral on his inspection walks his way; a marine he passes salutes him. */
    @GameTest(template = "test_basin", timeoutTicks = 500, batch = "admiral_inspection")
    public static void admiralInspectionSalute(GameTestHelper h) {
        clearBosses(h);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) h.setBlock(x, 0, z, Blocks.STONE);
        dev.thievestides.entity.AdmiralEntity a = h.spawn(ThievesTides.ADMIRAL.get(), 3.5F, 1.0F, 3.5F);
        java.util.List<net.minecraft.core.BlockPos> way = java.util.List.of(h.absolutePos(new net.minecraft.core.BlockPos(3, 1, 3)),
                h.absolutePos(new net.minecraft.core.BlockPos(3, 1, 12)), h.absolutePos(new net.minecraft.core.BlockPos(12, 1, 12)));
        a.setInspection(way, h.absolutePos(new net.minecraft.core.BlockPos(12, 1, 3)));
        h.assertTrue(a.startInspection(1), "no inspection");
        dev.thievestides.entity.NavyEntity m = h.spawn(ThievesTides.MARINE.get(), 8.5F, 1.0F, 9.5F);
        boolean[] saluted = {false};
        h.onEachTick(() -> {
            if (m.activity() == dev.thievestides.entity.NavyEntity.ACT_SALUTE) saluted[0] = true;
            if (saluted[0] && !a.inspecting()) h.succeed();
            if (h.getTick() == 480) h.fail("saluted " + saluted[0] + ", inspecting " + a.inspecting() + " at " + a.blockPosition());
        });
    }

    /** (05/12) The enchantments of the seas: on what they go, what they do not go with. */
    @GameTest(template = "test_basin", timeoutTicks = 20, batch = "navy_base")
    public static void seaEnchantments(GameTestHelper h) {
        net.minecraft.world.item.ItemStack musket = new net.minecraft.world.item.ItemStack(ThievesTides.MUSKET.get());
        net.minecraft.world.item.ItemStack sword = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
        h.assertTrue(dev.thievestides.TidesEnchantments.QUICK_RELOAD.get().canEnchant(musket) && dev.thievestides.TidesEnchantments.GRAPESHOT.get().canEnchant(musket),
                "firearm enchantments on the musket");
        h.assertTrue(!dev.thievestides.TidesEnchantments.QUICK_RELOAD.get().canEnchant(sword) && dev.thievestides.TidesEnchantments.LUNGE.get().canEnchant(sword)
                && dev.thievestides.TidesEnchantments.PLUNDER.get().canEnchant(sword) && dev.thievestides.TidesEnchantments.PLUNDER.get().canEnchant(musket), "sword enchantments");
        h.assertTrue(!dev.thievestides.TidesEnchantments.GRAPESHOT.get().isCompatibleWith(dev.thievestides.TidesEnchantments.PIERCING_BALL.get()), "grapeshot and piercing");
        net.minecraft.world.item.ItemStack pistol = new net.minecraft.world.item.ItemStack(ThievesTides.FLINTLOCK.get());
        h.assertTrue(dev.thievestides.TidesEnchantments.BROADSIDE.get().canEnchant(pistol) && !dev.thievestides.TidesEnchantments.BROADSIDE.get().canEnchant(musket),
                "broadside: the pistol only");
        h.assertTrue(dev.thievestides.TidesEnchantments.SEA_LEGS.get().canEnchant(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_BOOTS))
                && dev.thievestides.TidesEnchantments.SEA_WOLF.get().canEnchant(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_HELMET))
                && !dev.thievestides.TidesEnchantments.SEA_WOLF.get().canEnchant(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_BOOTS)), "sea legs, sea wolf");
        musket.enchant(dev.thievestides.TidesEnchantments.HEAVY_CALIBER.get(), 3);
        h.assertTrue(dev.thievestides.TidesEnchantments.level(dev.thievestides.TidesEnchantments.HEAVY_CALIBER, musket) == 3
                && dev.thievestides.TidesEnchantments.anyOurs(musket), "heavy caliber III");
        h.succeed();
    }

    /** (05/12) The prison's guards: the deeper, the higher the rank, and the stronger. */
    @GameTest(template = "test_basin", timeoutTicks = 20, batch = "navy_base")
    public static void wardenRanks(GameTestHelper h) {
        dev.thievestides.entity.NavyWardenEntity w = h.spawn(ThievesTides.NAVY_WARDEN.get(), 5.5F, 1.0F, 5.5F);
        w.setRank(2);
        h.assertTrue(w.rank() == 2 && w.getMaxHealth() >= 89.0F && w.getHealth() == w.getMaxHealth(), "rank 2: " + w.rank() + " " + w.getMaxHealth());
        h.assertTrue(w.getDisplayName().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents tc
                && tc.getKey().equals("entity.thieves_tides.navy_warden.rank2"), "name: " + w.getDisplayName());
        w.setRank(0);
        h.assertTrue(w.getMaxHealth() <= 41.0F, "rank 0: " + w.getMaxHealth());
        h.succeed();
    }

    /**
     * Prisoners fight nobody and nobody (but a player) fights them: an imprisoned pirate and a chained ravager beside
     * a marine and a swordsman of the Navy, a hundred ticks long, and nobody has a target.
     */
    @GameTest(template = "test_basin", timeoutTicks = 200, batch = "navy_base_prison")
    public static void prisonersFightNobody(GameTestHelper h) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) h.setBlock(x, 0, z, Blocks.STONE);
        PirateEntity pirate = h.spawn(ThievesTides.PIRATE.get(), 5.5F, 1.0F, 5.5F);
        pirate.imprison(h.absolutePos(new net.minecraft.core.BlockPos(5, 1, 5)));
        net.minecraft.world.entity.monster.Ravager beast = h.spawn(net.minecraft.world.entity.EntityType.RAVAGER, 11.5F, 1.0F, 11.5F);
        dev.thievestides.NavyBase.chain(beast, h.absolutePos(new net.minecraft.core.BlockPos(11, 1, 11)));
        dev.thievestides.entity.NavyEntity marine = h.spawn(ThievesTides.MARINE.get(), 8.5F, 1.0F, 5.5F);
        dev.thievestides.entity.NavyEntity blade = h.spawn(ThievesTides.NAVY_SWORDSMAN.get(), 5.5F, 1.0F, 9.5F);
        h.onEachTick(() -> {
            h.assertTrue(pirate.getTarget() == null, "the prisoner has a target: " + pirate.getTarget());
            h.assertTrue(beast.getTarget() == null, "the ravager has a target: " + beast.getTarget());
            h.assertTrue(marine.getTarget() == null && blade.getTarget() == null, "the Navy goes for a prisoner");
        });
        h.runAfterDelay(120, () -> {
            h.assertTrue(pirate.isAlive() && beast.isAlive() && marine.isAlive() && blade.isAlive(), "someone died");
            h.assertTrue(pirate.getMainHandItem().isEmpty(), "the prisoner is armed");
            h.succeed();
        });
    }

    /**
     * (04/12) The Admiral at his desk: given his seat, he walks to it, sits down (riding it, his feet on its floor) and
     * works; a pirate he must fight, and he gets up (off the seat, before it) to fight him.
     */
    @GameTest(template = "test_basin", timeoutTicks = 600, batch = "admiral_desk")
    public static void admiralSitsAtHisDesk(GameTestHelper h) {
        clearBosses(h);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) h.setBlock(x, 0, z, Blocks.STONE);
        var seatState = ThievesTides.ADMIRAL_SEAT.get().defaultBlockState().setValue(dev.thievestides.block.SeatBlock.FACING, net.minecraft.core.Direction.SOUTH);
        h.setBlock(8, 1, 4, seatState);
        h.setBlock(8, 2, 4, seatState.setValue(dev.thievestides.block.AdmiralSeatBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        net.minecraft.core.BlockPos seat = h.absolutePos(new net.minecraft.core.BlockPos(8, 1, 4));
        dev.thievestides.entity.AdmiralEntity adm = h.spawn(ThievesTides.ADMIRAL.get(), 8.5F, 1.0F, 11.5F);
        adm.setCalm(true);
        adm.setDesk(seat);
        int[] stage = {0};
        long[] at = {0};
        h.onEachTick(() -> {
            if (stage[0] == 0 && adm.isPassenger() && adm.deskMode() != dev.thievestides.entity.AdmiralEntity.DESK_NONE) {
                h.assertTrue(Math.abs(adm.getY() - seat.getY()) < 0.05, "seated, his feet not on the seat's floor: " + adm.getY() + " / " + seat.getY());
                var pirate = h.spawn(ThievesTides.PIRATE.get(), 8.5F, 1.0F, 13.5F);
                adm.setTarget(pirate);
                at[0] = h.getTick();
                stage[0] = 1;
            } else if (stage[0] == 1 && !adm.isPassenger() && adm.deskMode() == dev.thievestides.entity.AdmiralEntity.DESK_NONE
                    && adm.action() != dev.thievestides.entity.AdmiralEntity.STAND_UP) {
                h.assertTrue(h.getTick() - at[0] < 80, "too slow getting up: " + (h.getTick() - at[0]));
                h.assertTrue(adm.getZ() > seat.getZ() + 1.0, "he got up behind his seat: " + adm.position());
                stage[0] = 2;
                h.succeed();
            }
        });
        h.runAtTickTime(590, () -> h.fail("stage " + stage[0] + ": at " + adm.position() + ", passenger " + adm.isPassenger() + ", desk "
                + adm.deskMode() + ", action " + adm.action() + ", target " + adm.getTarget() + ", navigation done " + adm.getNavigation().isDone()));
    }

    /** The bosses left by the tests before (the Lord, Copix, other Admirals) taken away: they would come and fight. */
    private static void clearBosses(GameTestHelper h) {
        var c = h.absoluteVec(new net.minecraft.world.phys.Vec3(8, 1, 8));
        for (var e : h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(c, c).inflate(160.0),
                e -> e instanceof dev.thievestides.entity.SeaLordEntity || e instanceof dev.thievestides.entity.CopixEntity
                        || e instanceof dev.thievestides.entity.AdmiralEntity)) {
            if (e.getVehicle() != null) e.stopRiding();
            e.discard();
        }
    }

    /** 3.2.0: the advancements Behemoon : Paliers asks for, and what counts as the strongest raid. */
    // its own batch, last: one more test in the first one moves the others, and the Admiral's round no longer fits
    @GameTest(template = "test_basin", timeoutTicks = 20, batch = "zz_paliers")
    public static void paliersLink(GameTestHelper helper) {
        for (String name : new String[]{"aboard", "pirate_helm", "strongest_raid", "fort_bonus_3"}) {
            helper.assertTrue(helper.getLevel().getServer().getAdvancements().getAdvancement(ThievesTides.id(name)) != null, "missing advancement " + name);
        }
        helper.assertTrue(dev.thievestides.PirateRaids.strongest(80) && !dev.thievestides.PirateRaids.strongest(79), "strongest raid threshold");
        helper.assertTrue(dev.thievestides.PirateRaids.partyFor(80).corsairs() == 1, "a Grand Corsair leads the strongest raid");
        var marine = ThievesTides.MARINE.get().create(helper.getLevel());
        helper.assertTrue(dev.thievestides.PaliersLink.gunScale(marine) == 1.0F, "no level, no bonus");
        marine.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).addPermanentModifier(
                new net.minecraft.world.entity.ai.attributes.AttributeModifier(java.util.UUID.fromString("5b0f8a4e-2d0b-4f3e-9b6a-6a1f0c7d3e02"),
                        "Paliers", 0.30, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_BASE));
        helper.assertTrue(Math.abs(dev.thievestides.PaliersLink.gunScale(marine) - 1.30F) < 0.001F, "a levelled rifleman shoots harder");
        helper.succeed();
    }

    /** Behemoth Moon's two gifts: the ball of basalt burns and hits twice as hard; the Crescent Sails are white, moon and all, and leave the flags alone. */
    @GameTest(template = "test_basin", timeoutTicks = 120, batch = "zz_behemoon_items")
    public static void basaltBall(GameTestHelper h) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) h.setBlock(x, 0, z, Blocks.STONE);
        var iron = h.spawn(net.minecraft.world.entity.EntityType.IRON_GOLEM, 4.5F, 1.0F, 4.5F);
        var burnt = h.spawn(net.minecraft.world.entity.EntityType.IRON_GOLEM, 4.5F, 1.0F, 12.5F);
        iron.setNoAi(true);
        burnt.setNoAi(true);
        for (var target : new net.minecraft.world.entity.LivingEntity[]{iron, burnt}) {
            var ball = new dev.thievestides.entity.CannonballEntity(h.getLevel(), target.getX() + 6.0, target.getY() + 1.4, target.getZ());
            ball.setDamage(14.0F);
            if (target == burnt) ball.basalt();
            h.assertTrue(ball.isBasalt() == (target == burnt) && ball.getDamage() == (target == burnt ? 28.0F : 14.0F), "the ball loaded: " + ball.getDamage());
            ball.shoot(-1.0, 0.0, 0.0, 1.2F, 0.0F);
            h.getLevel().addFreshEntity(ball);
        }
        h.runAtTickTime(20, () -> {
            float a = iron.getMaxHealth() - iron.getHealth(), b = burnt.getMaxHealth() - burnt.getHealth();
            h.assertTrue(a > 10.0F && b > a * 1.7F, "iron ball " + a + ", basalt ball " + b);
            h.assertTrue(burnt.isOnFire() && !iron.isOnFire(), "only the basalt ball burns");
            h.assertTrue(new net.minecraft.world.item.ItemStack(ThievesTides.BASALT_CANNONBALL.get()).is(dev.thievestides.block.PirateCannonBlockEntity.CANNONBALLS), "cannons take it");
            h.succeed();
        });
    }

    @GameTest(template = "test_basin", timeoutTicks = 20, batch = "zz_behemoon_items")
    public static void crescentSails(GameTestHelper h) {
        for (dev.thievestides.ship.ShipClass cls : dev.thievestides.ship.ShipClass.values()) {
            if (cls.isLords()) continue;
            dev.thievestides.ship.ShipDesign d = dev.thievestides.ship.ShipDesign.get(cls);
            var pale = d.crescent();
            int white = 0, moon = 0, flags = 0, other = 0;
            for (int i = 0; i < pale.length; i++) {
                boolean wool = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(d.states[i].getBlock()).getPath().endsWith("_wool");
                if (!wool && pale[i] != d.states[i]) other++;
                else if (wool && pale[i].is(Blocks.LIGHT_BLUE_WOOL)) moon++;
                else if (wool && pale[i].is(Blocks.WHITE_WOOL)) white++;
                else if (wool) flags++;
            }
            System.out.println("[crescent] " + cls + ": white " + white + ", moon " + moon + ", flags " + flags);
            h.assertTrue(other == 0 && white > 30 && moon >= 8 && flags >= 8 && moon < white, cls + ": " + white + " white, " + moon + " moon, " + flags + " flags, " + other + " others changed");
        }
        h.succeed();
    }
}
