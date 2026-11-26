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
     * The Lord of the Seas fighting (the bug of 26/11: stuck in a cut, then gliding): no action outlasts its length,
     * he never moves while an action plays, and he walks again between cuts until his foe falls.
     */
    @GameTest(template = "test_basin", timeoutTicks = 400)
    public static void seaLordFightsWithoutSticking(GameTestHelper h) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) h.setBlock(x, 0, z, Blocks.STONE);
        dev.thievestides.entity.SeaLordEntity lord = h.spawn(ThievesTides.SEA_LORD.get(), 2.5F, 1.0F, 2.5F);
        var foe = h.spawn(net.minecraft.world.entity.EntityType.VILLAGER, 13.5F, 1.0F, 13.5F);
        int[] actionTicks = {0};
        double[] last = {lord.getX(), lord.getZ()};
        boolean[] moved = {false};
        h.onEachTick(() -> {
            if (lord.getTarget() != foe && foe.isAlive()) lord.setTarget(foe);
            double dx = lord.getX() - last[0], dz = lord.getZ() - last[1];
            double step = Math.sqrt(dx * dx + dz * dz);
            if (lord.action() >= 0) {
                actionTicks[0]++;
                h.assertTrue(actionTicks[0] <= 30, "an action lasted more than 30 ticks: stuck");
                h.assertTrue(step < 0.06 || actionTicks[0] <= 1, "he glides while acting (" + step + " a tick)");
            } else {
                actionTicks[0] = 0;
                if (step > 0.02) moved[0] = true;
            }
            last[0] = lord.getX();
            last[1] = lord.getZ();
        });
        h.succeedWhen(() -> {
            h.assertTrue(moved[0], "he never walked");
            h.assertFalse(foe.isAlive(), "the foe still stands");
            h.assertTrue(lord.action() < 0, "an action is still playing");
        });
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
}
