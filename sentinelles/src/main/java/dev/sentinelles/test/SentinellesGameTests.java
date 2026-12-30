package dev.sentinelles.test;

import dev.sentinelles.Sentinelles;
import dev.sentinelles.registry.ModBlocks;
import dev.sentinelles.registry.ModItems;
import dev.sentinelles.turret.TurretBlockEntity;
import dev.sentinelles.turret.TurretInventory;
import dev.sentinelles.turret.TurretType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

/**
 * In-game tests, run on a real Forge server by GitHub Actions ({@code ./gradlew runGameTestServer}), with no other
 * mod installed. They only exist when game tests are enabled; a normal server or client never loads them.
 */
@GameTestHolder(Sentinelles.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SentinellesGameTests {

    private static final String ARENA = "arena";
    private static final BlockPos TURRET = new BlockPos(2, 2, 8);

    private SentinellesGameTests() {
    }

    // =================================================================== helpers

    private static TurretBlockEntity place(GameTestHelper helper, TurretType type, BlockPos pos) {
        return place(helper, type, pos, net.minecraft.core.Direction.UP);
    }

    private static TurretBlockEntity place(GameTestHelper helper, TurretType type, BlockPos pos,
                                           net.minecraft.core.Direction facing) {
        helper.setBlock(pos, ModBlocks.turret(type).defaultBlockState()
                .setValue(dev.sentinelles.turret.TurretBlock.FACING, facing));
        BlockEntity be = helper.getBlockEntity(pos);
        if (!(be instanceof TurretBlockEntity turret)) {
            throw new GameTestAssertException("no turret block entity at " + pos);
        }
        return turret;
    }

    private static void load(TurretBlockEntity turret, ItemStack ammo, boolean fuel) {
        turret.inventory().setStackInSlot(0, ammo);
        if (fuel) {
            turret.inventory().setStackInSlot(TurretInventory.FIRST_FUEL, new ItemStack(Items.COAL, 16));
        }
    }

    private static void power(TurretBlockEntity turret) {
        turret.getCapability(ForgeCapabilities.ENERGY).ifPresent(e -> e.receiveEnergy(Integer.MAX_VALUE, false));
    }

    private static <T extends Mob> T dummy(GameTestHelper helper, EntityType<T> type, BlockPos pos) {
        T mob = helper.spawnWithNoFreeWill(type, pos);
        // some zombies spawn with a random max-health bonus: start every dummy at full health
        mob.setHealth(mob.getMaxHealth());
        return mob;
    }

    private static void assertHurt(LivingEntity entity, String what) {
        if (entity.getHealth() >= entity.getMaxHealth()) {
            throw new GameTestAssertException(what + " was not hurt (in water: " + entity.isInWaterOrBubble()
                    + ", under water: " + entity.isUnderWater() + ")");
        }
    }

    /** Turret state, for failure messages. */
    private static String describe(TurretBlockEntity turret) {
        return turret.type().id() + " status=" + turret.data().get(TurretBlockEntity.DATA_STATUS)
                + " ammo=" + turret.data().get(TurretBlockEntity.DATA_AMMO)
                + " fuel=" + turret.data().get(TurretBlockEntity.DATA_FUEL)
                + " burn=" + turret.data().get(TurretBlockEntity.DATA_BURN_PERMILLE)
                + " energy=" + turret.data().get(TurretBlockEntity.DATA_ENERGY_PERMILLE);
    }

    /** Removes the turret once a test has passed, so it cannot keep shooting into later tests. */
    private static void done(GameTestHelper helper, BlockPos turret) {
        helper.setBlock(turret, Blocks.AIR);
        helper.killAllEntities();
        helper.succeed();
    }

    private static String lastDamage(LivingEntity entity) {
        return entity.getLastDamageSource() == null ? "none"
                : entity.getLastDamageSource().getMsgId() + " by " + entity.getLastDamageSource().getEntity();
    }

    private static void assertUnhurt(LivingEntity entity, String what) {
        if (entity.isAlive() && entity.getHealth() < entity.getMaxHealth()) {
            throw new GameTestAssertException(what + " was hurt but should not have been (" + entity.getHealth() + "/"
                    + entity.getMaxHealth() + ", last damage: " + lastDamage(entity) + ", it stands at " + entity.position()
                    + ", its eyes in " + entity.level().getBlockState(BlockPos.containing(entity.getEyePosition())) + ")");
        }
        if (!entity.isAlive()) {
            throw new GameTestAssertException(what + " died but should not have been shot (" + lastDamage(entity) + ")");
        }
    }

    private static void pool(GameTestHelper helper) {
        for (int x = 5; x <= 12; x++) {
            for (int z = 5; z <= 12; z++) {
                for (int y = 2; y <= 4; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.WATER);
                }
            }
        }
    }

    // =================================================================== recipes

    /** Without Create / Mekanism / Ars / Iron's / Deeper and Darker, every turret must still be craftable. */
    @GameTest(template = ARENA, timeoutTicks = 20, batch = "vanillaRecipesWithoutMods")
    public static void vanillaRecipesWithoutMods(GameTestHelper helper) {
        RecipeManager recipes = helper.getLevel().getRecipeManager();
        RegistryAccess access = helper.getLevel().registryAccess();
        for (TurretType type : TurretType.values()) {
            if (type.fromBehemoon()) {
                // made of Behemoth Moon's materials: nothing without that mod
                if (recipes.byKey(Sentinelles.id(type.blockId())).isPresent()) {
                    throw new GameTestAssertException(type.blockId() + " is craftable although Behemoth Moon is missing");
                }
                continue;
            }
            Item item = ModItems.TURRETS.get(type).get();
            boolean craftable = false;
            for (Recipe<?> recipe : recipes.getRecipes()) {
                if (recipe.getResultItem(access).is(item)) {
                    craftable = true;
                    break;
                }
            }
            if (!craftable) {
                throw new GameTestAssertException("no recipe loaded for " + type.blockId());
            }
        }
        for (Item item : new Item[]{ModItems.TURRET_FRAME.get(), ModItems.BULLETS.get(), ModItems.MORTAR_SHELL.get(),
                ModItems.HARPOON.get(), ModItems.BLANK_MODULE.get(), ModItems.RANGE_MODULE.get(),
                ModItems.SPEED_MODULE.get(), ModItems.DAMAGE_MODULE.get(), ModItems.EFFICIENCY_MODULE.get()}) {
            if (recipes.getRecipes().stream().noneMatch(r -> r.getResultItem(access).is(item))) {
                throw new GameTestAssertException("no recipe loaded for " + item);
            }
        }
        // the modded variants must be switched off, the vanilla fallbacks on
        String[] modded = {"gatling_turret", "mortar_turret", "flak_turret", "aquatic_turret", "tesla_turret",
                "flamethrower_turret",
                "sculk_turret", "frost_turret_ars", "frost_turret_irons", "support_turret_ars"};
        for (String id : modded) {
            if (recipes.byKey(Sentinelles.id(id)).isPresent()) {
                throw new GameTestAssertException(id + " is loaded although its mods are missing");
            }
        }
        for (String id : new String[]{"gatling_turret_vanilla", "tesla_turret_vanilla", "flamethrower_turret_vanilla", "sculk_turret_vanilla",
                "frost_turret_vanilla", "support_turret_vanilla", "aquatic_turret_vanilla"}) {
            if (recipes.byKey(Sentinelles.id(id)).isEmpty()) {
                throw new GameTestAssertException(id + " is missing");
            }
        }
        helper.succeed();
    }

    // =================================================================== weapons

    @GameTest(template = ARENA, timeoutTicks = 200, batch = "crossbowShootsHusk")
    public static void crossbowShootsHusk(GameTestHelper helper) {
        TurretBlockEntity turret = place(helper, TurretType.CROSSBOW, TURRET);
        load(turret, new ItemStack(Items.ARROW, 64), true);
        Mob husk = dummy(helper, EntityType.HUSK, new BlockPos(12, 2, 8));
        helper.succeedWhen(() -> {
            assertHurt(husk, "husk / " + describe(turret));
            done(helper, TURRET);
        });
    }

    /** The kill is credited to a player: the husk must drop XP. */
    @GameTest(template = ARENA, timeoutTicks = 200, batch = "gatlingKillDropsXp")
    public static void gatlingKillDropsXp(GameTestHelper helper) {
        TurretBlockEntity turret = place(helper, TurretType.GATLING, TURRET);
        load(turret, new ItemStack(ModItems.BULLETS.get(), 64), true);
        Mob husk = dummy(helper, EntityType.HUSK, new BlockPos(9, 2, 8));
        helper.succeedWhen(() -> {
            if (husk.isAlive()) {
                throw new GameTestAssertException("husk still alive, health " + husk.getHealth() + " / " + describe(turret));
            }
            List<ExperienceOrb> orbs = helper.getLevel().getEntitiesOfClass(ExperienceOrb.class,
                    new AABB(helper.absolutePos(new BlockPos(9, 2, 8))).inflate(8));
            if (orbs.isEmpty()) {
                throw new GameTestAssertException("no XP dropped; last damage = " + lastDamage(husk)
                        + ", kill credit = " + husk.getKillCredit()
                        + ", doMobLoot = " + helper.getLevel().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT));
            }
            done(helper, TURRET);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 100, batch = "gatlingNeedsFuel")
    public static void gatlingNeedsFuel(GameTestHelper helper) {
        TurretBlockEntity turret = place(helper, TurretType.GATLING, TURRET);
        load(turret, new ItemStack(ModItems.BULLETS.get(), 64), false);
        Mob husk = dummy(helper, EntityType.HUSK, new BlockPos(8, 2, 8));
        helper.runAfterDelay(80, () -> {
            assertUnhurt(husk, "husk / " + describe(turret));
            int status = turret.data().get(TurretBlockEntity.DATA_STATUS);
            if (status != TurretBlockEntity.STATUS_NO_FUEL) {
                throw new GameTestAssertException("status should be 'no fuel' / " + describe(turret));
            }
            done(helper, TURRET);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 100, batch = "teamAllyIsSpared")
    public static void teamAllyIsSpared(GameTestHelper helper) {
        TurretBlockEntity turret = place(helper, TurretType.GATLING, TURRET);
        load(turret, new ItemStack(ModItems.BULLETS.get(), 64), true);
        turret.setOwner(UUID.fromString("00000000-0000-0000-0000-00000000a11e"), "SentinellesTester");
        Mob husk = dummy(helper, EntityType.HUSK, new BlockPos(8, 2, 8));
        Scoreboard scoreboard = helper.getLevel().getScoreboard();
        PlayerTeam team = scoreboard.getPlayerTeam("sentinelles_test");
        if (team == null) {
            team = scoreboard.addPlayerTeam("sentinelles_test");
        }
        scoreboard.addPlayerToTeam("SentinellesTester", team);
        scoreboard.addPlayerToTeam(husk.getScoreboardName(), team);
        Mob enemy = dummy(helper, EntityType.HUSK, new BlockPos(8, 2, 12));
        helper.runAfterDelay(80, () -> {
            assertUnhurt(husk, "allied husk / " + describe(turret));
            assertHurt(enemy, "enemy husk next to it / " + describe(turret));
            done(helper, TURRET);
        });
    }

    /** "Sure shot": a wall between the crossbow and its target, no arrow may be wasted. */
    @GameTest(template = ARENA, timeoutTicks = 100, batch = "wallStopsCrossbow")
    public static void wallStopsCrossbow(GameTestHelper helper) {
        TurretBlockEntity turret = place(helper, TurretType.CROSSBOW, TURRET);
        load(turret, new ItemStack(Items.ARROW, 16), true);
        for (int y = 2; y <= 7; y++) {
            for (int z = 4; z <= 12; z++) {
                helper.setBlock(new BlockPos(6, y, z), Blocks.STONE);
            }
        }
        Mob husk = dummy(helper, EntityType.HUSK, new BlockPos(10, 2, 8));
        helper.runAfterDelay(80, () -> {
            assertUnhurt(husk, "husk behind the wall / " + describe(turret) + " / " + turret.explain(husk));
            if (turret.inventory().countAmmo() != 16) {
                throw new GameTestAssertException("arrows were wasted: " + turret.inventory().countAmmo() + " left");
            }
            done(helper, TURRET);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 300, batch = "mortarHitsHighTarget")
    public static void mortarHitsHighTarget(GameTestHelper helper) {
        TurretBlockEntity turret = place(helper, TurretType.MORTAR, TURRET);
        load(turret, new ItemStack(ModItems.MORTAR_SHELL.get(), 16), true);
        for (int y = 2; y <= 10; y++) {
            helper.setBlock(new BlockPos(11, y, 8), Blocks.STONE);
        }
        Mob husk = dummy(helper, EntityType.HUSK, new BlockPos(11, 11, 8));
        helper.succeedWhen(() -> {
            assertHurt(husk, "husk on the pillar / " + describe(turret));
            done(helper, TURRET);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 200, batch = "teslaChains")
    public static void teslaChains(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 2, 8);
        TurretBlockEntity turret = place(helper, TurretType.TESLA, pos);
        power(turret);
        Mob first = dummy(helper, EntityType.HUSK, new BlockPos(11, 2, 8));
        Mob second = dummy(helper, EntityType.HUSK, new BlockPos(11, 2, 11));
        helper.succeedWhen(() -> {
            assertHurt(first, "first husk / " + describe(turret));
            assertHurt(second, "second husk (chain) / " + describe(turret));
            done(helper, pos);
        });
    }

    /** One bolt goes through the whole line, past an animal that it leaves alone. */
    @GameTest(template = ARENA, timeoutTicks = 200, batch = "ballistaPierces")
    public static void ballistaPierces(GameTestHelper helper) {
        TurretBlockEntity turret = place(helper, TurretType.BALLISTA, TURRET);
        load(turret, new ItemStack(ModItems.BALLISTA_BOLT.get(), 16), true);
        Mob first = dummy(helper, EntityType.HUSK, new BlockPos(7, 2, 8));
        Mob second = dummy(helper, EntityType.HUSK, new BlockPos(9, 2, 8));
        Mob third = dummy(helper, EntityType.HUSK, new BlockPos(11, 2, 8));
        Mob pig = dummy(helper, EntityType.PIG, new BlockPos(13, 2, 8));
        helper.runAfterDelay(35, () -> {
            assertHurt(first, "first husk / " + describe(turret));
            assertHurt(second, "second husk / " + describe(turret));
            assertHurt(third, "third husk / " + describe(turret));
            assertUnhurt(pig, "pig behind them / " + describe(turret));
            if (turret.inventory().countAmmo() != 15) {
                throw new GameTestAssertException("one bolt should have done it: " + turret.inventory().countAmmo() + " left");
            }
            done(helper, TURRET);
        });
    }

    /** The same target: each pulse of the beam is stronger, up to three times the first. */
    @GameTest(template = ARENA, timeoutTicks = 260, batch = "sunGathersStrength")
    public static void sunGathersStrength(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 2, 8);
        TurretBlockEntity turret = place(helper, TurretType.HELIORITE, pos);
        power(turret);
        Mob golem = dummy(helper, EntityType.HUSK, new BlockPos(11, 2, 8));
        golem.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500);
        golem.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
        golem.setHealth(golem.getMaxHealth());
        float[] seen = {golem.getHealth(), 0, 0};
        helper.onEachTick(() -> {
            float lost = seen[0] - golem.getHealth();
            if (lost > 0) {
                if (seen[1] == 0) {
                    seen[1] = lost;
                }
                seen[2] = lost;
                golem.setHealth(golem.getMaxHealth());
            }
            seen[0] = golem.getHealth();
        });
        helper.runAfterDelay(200, () -> {
            if (Math.abs(seen[1] - 18) > 0.6 || Math.abs(seen[2] - 54) > 0.6) {
                throw new GameTestAssertException("first pulse " + seen[1] + ", last " + seen[2] + " / " + describe(turret));
            }
            done(helper, pos);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 200, batch = "supportHealsVillager")
    public static void supportHealsVillager(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 2, 8);
        TurretBlockEntity turret = place(helper, TurretType.SUPPORT, pos);
        power(turret);
        turret.handleButton(1); // heal passive creatures too
        Mob villager = dummy(helper, EntityType.VILLAGER, new BlockPos(10, 2, 8));
        villager.setHealth(8.0F);
        helper.succeedWhen(() -> {
            if (villager.getHealth() <= 8.0F) {
                throw new GameTestAssertException("villager not healed / " + describe(turret));
            }
            done(helper, pos);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 200, batch = "aquaticHitsUnderwater")
    public static void aquaticHitsUnderwater(GameTestHelper helper) {
        pool(helper);
        BlockPos pos = new BlockPos(8, 2, 2);
        TurretBlockEntity turret = place(helper, TurretType.AQUATIC, pos);
        load(turret, new ItemStack(ModItems.HARPOON.get(), 16), false);
        power(turret);
        Mob drowned = dummy(helper, EntityType.DROWNED, new BlockPos(9, 2, 9));
        helper.succeedWhen(() -> {
            assertHurt(drowned, "drowned / " + describe(turret) + " / " + turret.explain(drowned));
            done(helper, pos);
        });
    }

    /** Only the aquatic turret sees through water. */
    @GameTest(template = ARENA, timeoutTicks = 100, batch = "gatlingBlindUnderwater")
    public static void gatlingBlindUnderwater(GameTestHelper helper) {
        pool(helper);
        BlockPos pos = new BlockPos(8, 2, 2);
        TurretBlockEntity turret = place(helper, TurretType.GATLING, pos);
        load(turret, new ItemStack(ModItems.BULLETS.get(), 64), true);
        Mob drowned = dummy(helper, EntityType.DROWNED, new BlockPos(9, 2, 9));
        helper.runAfterDelay(80, () -> {
            assertUnhurt(drowned, "underwater drowned / " + describe(turret));
            done(helper, pos);
        });
    }

    // =================================================================== villager profession

    /** The workbench is a job site, and the turrets are only sold at Expert and Master levels. */
    @GameTest(template = ARENA, timeoutTicks = 20, batch = "armorerTrades")
    public static void armorerTrades(GameTestHelper helper) {
        var poi = net.minecraft.world.entity.ai.village.poi.PoiTypes.forState(
                dev.sentinelles.registry.ModBlocks.ENGINEER_WORKBENCH.get().defaultBlockState());
        if (poi.isEmpty() || poi.get().get() != dev.sentinelles.registry.ModVillagers.WORKBENCH_POI.get()) {
            throw new GameTestAssertException("the engineer workbench is not a job site");
        }
        var levels = net.minecraft.world.entity.npc.VillagerTrades.TRADES
                .get(dev.sentinelles.registry.ModVillagers.SENTINEL_ARMORER.get());
        if (levels == null) {
            throw new GameTestAssertException("no trades for the sentinel armorer");
        }
        Mob villager = dummy(helper, EntityType.VILLAGER, new BlockPos(8, 2, 8));
        java.util.Set<Item> turrets = new java.util.HashSet<>();
        ModItems.TURRETS.values().forEach(r -> turrets.add(r.get()));
        for (int level = 1; level <= 5; level++) {
            var listings = levels.get(level);
            if (listings == null || listings.length == 0) {
                throw new GameTestAssertException("no trades at level " + level);
            }
            boolean sellsTurret = false;
            for (var listing : listings) {
                var offer = listing.getOffer(villager, helper.getLevel().random);
                if (offer != null && turrets.contains(offer.getResult().getItem())) {
                    sellsTurret = true;
                    if (offer.getBaseCostA().getCount() < 20) {
                        throw new GameTestAssertException("turret too cheap: " + offer.getResult());
                    }
                }
            }
            if (sellsTurret != (level >= 4)) {
                throw new GameTestAssertException("level " + level + (sellsTurret ? " sells" : " does not sell") + " turrets");
            }
        }
        done(helper, new BlockPos(8, 2, 2));
    }

    /** An unemployed villager next to a workbench becomes a Sentinel Armorer. */
    @GameTest(template = ARENA, timeoutTicks = 1200, batch = "villagerTakesTheJob")
    public static void villagerTakesTheJob(GameTestHelper helper) {
        BlockPos bench = new BlockPos(8, 2, 8);
        helper.setBlock(bench, dev.sentinelles.registry.ModBlocks.ENGINEER_WORKBENCH.get());
        net.minecraft.world.entity.npc.Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(10, 2, 8));
        helper.succeedWhen(() -> {
            if (villager.getVillagerData().getProfession() != dev.sentinelles.registry.ModVillagers.SENTINEL_ARMORER.get()) {
                throw new GameTestAssertException("profession is " + villager.getVillagerData().getProfession());
            }
            done(helper, bench);
        });
    }

    // =================================================================== flamethrower

    /** Burns the husk, and never places a single fire block (on a flammable wooden floor). */
    @GameTest(template = ARENA, timeoutTicks = 120, batch = "flamethrowerBurnsMobsNotBlocks")
    public static void flamethrowerBurnsMobsNotBlocks(GameTestHelper helper) {
        for (int x = 0; x < 17; x++) {
            for (int z = 0; z < 17; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.OAK_PLANKS);
            }
        }
        BlockPos pos = new BlockPos(4, 2, 8);
        TurretBlockEntity turret = place(helper, TurretType.FLAMETHROWER, pos);
        power(turret);
        Mob husk = dummy(helper, EntityType.HUSK, new BlockPos(9, 2, 8));
        helper.runAfterDelay(100, () -> {
            assertHurt(husk, "husk / " + describe(turret));
            if (!husk.isOnFire() && husk.isAlive()) {
                throw new GameTestAssertException("the husk is not burning");
            }
            for (int x = 0; x < 17; x++) {
                for (int y = 1; y < 8; y++) {
                    for (int z = 0; z < 17; z++) {
                        if (helper.getBlockState(new BlockPos(x, y, z)).is(Blocks.FIRE)) {
                            throw new GameTestAssertException("a fire block appeared at " + x + " " + y + " " + z);
                        }
                    }
                }
            }
            done(helper, pos);
        });
    }

    /** Fire-immune mobs are not targets: no energy is wasted on a blaze. */
    @GameTest(template = ARENA, timeoutTicks = 80, batch = "flamethrowerIgnoresBlaze")
    public static void flamethrowerIgnoresBlaze(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 2, 8);
        TurretBlockEntity turret = place(helper, TurretType.FLAMETHROWER, pos);
        power(turret);
        int energy = turret.data().get(TurretBlockEntity.DATA_ENERGY_K);
        Mob blaze = dummy(helper, EntityType.BLAZE, new BlockPos(8, 2, 8));
        helper.runAfterDelay(60, () -> {
            assertUnhurt(blaze, "blaze");
            if (turret.data().get(TurretBlockEntity.DATA_ENERGY_K) != energy) {
                throw new GameTestAssertException("energy was spent on a fire-immune mob / " + describe(turret));
            }
            done(helper, pos);
        });
    }

    // =================================================================== walls and ceilings

    /** A gatling hanging on a wall (base against the wall, pointing east) shoots a husk in front of it. */
    @GameTest(template = ARENA, timeoutTicks = 160, batch = "gatlingOnWall")
    public static void gatlingOnWall(GameTestHelper helper) {
        for (int y = 2; y <= 7; y++) {
            for (int z = 4; z <= 12; z++) {
                helper.setBlock(new BlockPos(1, y, z), Blocks.STONE);
            }
        }
        BlockPos pos = new BlockPos(2, 5, 8);
        TurretBlockEntity turret = place(helper, TurretType.GATLING, pos, net.minecraft.core.Direction.EAST);
        load(turret, new ItemStack(ModItems.BULLETS.get(), 64), true);
        Mob husk = dummy(helper, EntityType.HUSK, new BlockPos(9, 2, 8));
        helper.succeedWhen(() -> {
            assertHurt(husk, "husk / " + describe(turret) + " / " + turret.explain(husk));
            done(helper, pos);
        });
    }

    /** A crossbow hanging upside down from a ceiling shoots a husk below. */
    @GameTest(template = ARENA, timeoutTicks = 200, batch = "crossbowOnCeiling")
    public static void crossbowOnCeiling(GameTestHelper helper) {
        for (int x = 0; x <= 6; x++) {
            for (int z = 5; z <= 11; z++) {
                helper.setBlock(new BlockPos(x, 8, z), Blocks.STONE);
            }
        }
        BlockPos pos = new BlockPos(3, 7, 8);
        TurretBlockEntity turret = place(helper, TurretType.CROSSBOW, pos, net.minecraft.core.Direction.DOWN);
        load(turret, new ItemStack(Items.ARROW, 64), true);
        Mob husk = dummy(helper, EntityType.HUSK, new BlockPos(10, 2, 8));
        helper.succeedWhen(() -> {
            assertHurt(husk, "husk / " + describe(turret) + " / " + turret.explain(husk));
            done(helper, pos);
        });
    }

    /** A mortar on a wall lobs its shells away from the wall. */
    @GameTest(template = ARENA, timeoutTicks = 300, batch = "mortarOnWall")
    public static void mortarOnWall(GameTestHelper helper) {
        for (int y = 2; y <= 7; y++) {
            for (int x = 4; x <= 12; x++) {
                helper.setBlock(new BlockPos(x, y, 1), Blocks.STONE);
            }
        }
        BlockPos pos = new BlockPos(8, 4, 2);
        TurretBlockEntity turret = place(helper, TurretType.MORTAR, pos, net.minecraft.core.Direction.SOUTH);
        load(turret, new ItemStack(ModItems.MORTAR_SHELL.get(), 16), true);
        Mob husk = dummy(helper, EntityType.HUSK, new BlockPos(8, 2, 12));
        helper.succeedWhen(() -> {
            assertHurt(husk, "husk / " + describe(turret) + " / " + turret.explain(husk));
            done(helper, pos);
        });
    }
}
