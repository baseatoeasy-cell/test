package dev.behemothmoon.worldgen;

import dev.behemothmoon.registry.BehemoonBlocks;
import dev.behemothmoon.registry.ModBlocks;
import dev.behemothmoon.registry.ScarletFarm;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * v2.27.0 - the Drake de Vesh's nest (its sheet: on the top of a mountain or a volcano, a stable ledge to land on and
 * wide air around; Alexandre: after Ice and Fire and, above all, Saint Dragon, of the dimension's blocks). On the summit
 * DrakeNests chose: a ledge of scorched rock 25 blocks across, built down onto the slope where it overhangs;
 * on it a great bowl of charred trunks laid in crossed courses, 21 across and 1 to 4 high, branches thrusting out of
 * it; inside, a bed of scarlet ash strewn with the remains of its prey (skeletons, carcasses, bones) and, among them,
 * a chest of what it brought back; embers of scarlet magma glow in the ledge's edge. The Drake is put on its bed, the
 * nest its anchor: it rests there, flies its rounds over its territory and comes back to it.
 */
public class DrakeNestFeature extends Feature<NoneFeatureConfiguration> {

    public static final ResourceLocation LOOT = new ResourceLocation("behemothmoon", "chests/drake_nest");
    /** Last nest made (for the CI captures). */
    public static volatile BlockPos lastNest;

    public DrakeNestFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos o = context.origin();
        int cell = DrakeNests.TERRITORY;
        BlockPos site = DrakeNests.site(level.getSeed(), Math.floorDiv(o.getX(), cell), Math.floorDiv(o.getZ(), cell),
                context.chunkGenerator(), level.getLevel().getChunkSource().randomState(), level);
        if (site == null || site.getX() >> 4 != o.getX() >> 4 || site.getZ() >> 4 != o.getZ() >> 4) {
            return false;
        }
        int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, site.getX(), site.getZ());
        build(level, new BlockPos(site.getX(), y, site.getZ()), context.random(), true);
        return true;
    }

    /** The nest around its centre c (c.y: the bed's level); with its Drake if drake. */
    public static void build(WorldGenLevel level, BlockPos c, RandomSource random, boolean drake) {
        BlockState rock = BehemoonBlocks.SCORCHED_ROCK.get().defaultBlockState();
        BlockState ash = ModBlocks.SCARLET_ASH.get().defaultBlockState();
        BlockState magma = BehemoonBlocks.SCARLET_MAGMA.get().defaultBlockState();
        BlockState log = BehemoonBlocks.CHARRED_LOG.get().defaultBlockState();
        BlockState planks = BehemoonBlocks.CHARRED_PLANKS.get().defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int ledge = 12;
        // the ledge: air above (18 high), rock under, down onto the slope (at most 10)
        for (int dx = -ledge - 1; dx <= ledge + 1; dx++) {
            for (int dz = -ledge - 1; dz <= ledge + 1; dz++) {
                double r = Math.sqrt(dx * dx + dz * dz) + random.nextDouble() * 0.8;
                if (r > ledge + 0.5) {
                    continue;
                }
                for (int k = 0; k < 18; k++) {
                    p.set(c.getX() + dx, c.getY() + k, c.getZ() + dz);
                    if (!level.getBlockState(p).isAir()) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
                // v2.31.0 - down to the ground (no hanging slab): the rim slopes off (its top one or two blocks lower,
                // rough), and the fill is the wastes' own scorched rock (no grey basalt), ash in the bed
                double rr = Math.sqrt(dx * dx + dz * dz);
                int sink = rr > 10.8 ? 1 + random.nextInt(2) : rr > 10.7 && random.nextInt(3) == 0 ? 1 : 0;
                for (int k = 1; k <= 26; k++) {
                    p.set(c.getX() + dx, c.getY() - k, c.getZ() + dz);
                    BlockState here = level.getBlockState(p);
                    boolean open = here.isAir() || here.canBeReplaced() || !here.getFluidState().isEmpty();
                    if (k > 2 + sink && !open) {
                        break;
                    }
                    if (k <= sink) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                        continue;
                    }
                    BlockState s;
                    if (k == 1 && r <= 6.6) {
                        s = ash; // the bed
                    } else if (k == 1 + sink && r > ledge - 2.2 && random.nextInt(7) == 0) {
                        s = magma; // embers in the edge
                    } else if (k == 1 + sink && random.nextInt(4) == 0) {
                        s = ash;
                    } else {
                        s = rock;
                    }
                    level.setBlock(p, s, 2);
                }
            }
        }
        // the bowl of crossed trunks: course 0 laid round (along the ring), course 1 laid across it, course 2 here and there
        for (int dx = -11; dx <= 11; dx++) {
            for (int dz = -11; dz <= 11; dz++) {
                double r = Math.sqrt(dx * dx + dz * dz);
                if (r <= 6.6 || r > 10.6) {
                    continue;
                }
                double a = Math.atan2(dz, dx);
                boolean roundX = Math.abs(Math.sin(a)) > Math.abs(Math.cos(a)); // the ring's tangent runs along x
                Direction.Axis round = roundX ? Direction.Axis.X : Direction.Axis.Z;
                Direction.Axis across = roundX ? Direction.Axis.Z : Direction.Axis.X;
                double wave = Math.sin(a * 5.0 + c.getX() * 0.1) + random.nextDouble() * 0.8;
                // low on the inside, high on the outside: a bowl
                int high = r > 9.0 ? (wave > 0.6 ? 4 : 3) : r > 7.8 ? (wave > 0.2 ? 3 : 2) : (wave > 0.4 ? 2 : 1);
                for (int k = 0; k < high; k++) {
                    p.set(c.getX() + dx, c.getY() + k, c.getZ() + dz);
                    BlockState s = random.nextInt(9) == 0 ? planks : log.setValue(RotatedPillarBlock.AXIS, k % 2 == 0 ? round : across);
                    level.setBlock(p, s, 2);
                }
            }
        }
        // branches thrust out of the rim, slanting up
        int branches = 10 + random.nextInt(4);
        for (int i = 0; i < branches; i++) {
            double a = (i + random.nextDouble() * 0.6) * Math.PI * 2.0 / branches;
            double cos = Math.cos(a), sin = Math.sin(a);
            Direction.Axis radial = Math.abs(cos) > Math.abs(sin) ? Direction.Axis.X : Direction.Axis.Z;
            int len = 3 + random.nextInt(3);
            int base = 2 + random.nextInt(2);
            for (int k = 0; k < len; k++) {
                double r = 10.0 + k;
                p.set(c.getX() + (int) Math.round(cos * r), c.getY() + base + k / 2, c.getZ() + (int) Math.round(sin * r));
                if (level.getBlockState(p).isAir()) {
                    level.setBlock(p, log.setValue(RotatedPillarBlock.AXIS, radial), 2);
                }
            }
        }
        // the remains of its prey on its bed, and the chest of what it brought back
        BlockState[] remains = {ScarletFarm.SQUELETTE.get().defaultBlockState(), ScarletFarm.CARCASSE.get().defaultBlockState(),
                ScarletFarm.OSSEMENTS.get().defaultBlockState(), ScarletFarm.OSSEMENTS.get().defaultBlockState()};
        for (int i = 0; i < 8; i++) {
            double a = random.nextDouble() * Math.PI * 2.0, r = 3.0 + random.nextDouble() * 3.0;
            p.set(c.getX() + (int) Math.round(Math.cos(a) * r), c.getY(), c.getZ() + (int) Math.round(Math.sin(a) * r));
            if (level.getBlockState(p).isAir()) {
                Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                level.setBlock(p, remains[i % remains.length].setValue(HorizontalDirectionalBlock.FACING, facing), 2);
            }
        }
        for (int i = 0; i < 4; i++) {
            double a = random.nextDouble() * Math.PI * 2.0, r = 3.0 + random.nextDouble() * 3.2;
            p.set(c.getX() + (int) Math.round(Math.cos(a) * r), c.getY(), c.getZ() + (int) Math.round(Math.sin(a) * r));
            if (level.getBlockState(p).isAir()) {
                level.setBlock(p, Blocks.BONE_BLOCK.defaultBlockState(), 2);
            }
        }
        double ca = random.nextDouble() * Math.PI * 2.0;
        p.set(c.getX() + (int) Math.round(Math.cos(ca) * 5.8), c.getY(), c.getZ() + (int) Math.round(Math.sin(ca) * 5.8));
        level.setBlock(p, Blocks.CHEST.defaultBlockState().setValue(net.minecraft.world.level.block.ChestBlock.FACING,
                Direction.fromYRot(Math.toDegrees(ca) + 90.0).getOpposite()), 2);
        net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity.setLootTable(level, random, p.immutable(), LOOT);
        lastNest = c;
        if (!drake) {
            return;
        }
        try {
            // v2.30.0 - the Drake de Vesh is Syrkha now (Alexandre, 15/12): asleep on the bed, the nest as her home
            var d = fr.behemoon.syrkha.SyrkhaModule.DRAGON.get().create(level.getLevel());
            if (d != null) {
                d.moveTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
                net.minecraft.nbt.CompoundTag t = new net.minecraft.nbt.CompoundTag();
                t.putLong("SyrkhaNest", c.asLong());
                t.putBoolean("SyrkhaAsleep", true);
                d.readAdditionalSaveData(t);
                d.setPersistenceRequired();
                d.finalizeSpawn(level, level.getCurrentDifficultyAt(c), net.minecraft.world.entity.MobSpawnType.STRUCTURE, null, null);
                level.addFreshEntityWithPassengers(d);
                dev.behemothmoon.BehemothMoon.LOGGER.info("Behemoth Moon: Drake de Vesh nest at {}", c);
            }
        } catch (RuntimeException failure) {
            dev.behemothmoon.BehemothMoon.LOGGER.warn("Behemoth Moon: no Drake on the nest at {}", c, failure);
        }
    }
}
