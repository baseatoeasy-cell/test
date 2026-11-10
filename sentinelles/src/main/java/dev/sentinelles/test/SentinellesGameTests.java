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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/**
 * In-game tests, run on a real Forge server by GitHub Actions ({@code ./gradlew runGameTestServer}), with no other
 * mod installed. They only exist when game tests are enabled; a normal server or client never loads them.
 */
@GameTestHolder(Sentinelles.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SentinellesGameTests {

    private static final String ARENA = "arena";
    private static final BlockPos TURRET = new BlockPos(2, 1, 8);

    private SentinellesGameTests() {
    }

    // =================================================================== helpers

    private static TurretBlockEntity place(GameTestHelper helper, TurretType type, BlockPos pos) {
        helper.setBlock(pos, ModBlocks.turret(type));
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
        return helper.spawnWithNoFreeWill(type, pos);
    }

    private static void assertHurt(LivingEntity entity, String what) {
        if (entity.getHealth() >= entity.getMaxHealth()) {
            throw new GameTestAssertException(what + " was not hurt");
        }
    }

    private static void assertUnhurt(LivingEntity entity, String what) {
        if (entity.isAlive() && entity.getHealth() < entity.getMaxHealth()) {
            throw new GameTestAssertException(what + " was hurt but should not have been");
        }
        if (!entity.isAlive()) {
            throw new GameTestAssertException(what + " died but should not have been shot");
        }
    }

    private static void pool(GameTestHelper helper) {
        for (int x = 5; x <= 12; x++) {
            for (int z = 5; z <= 12; z++) {
                for (int y = 1; y <= 3; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.WATER);
                }
            }
        }
    }

    // =================================================================== recipes

    /** Without Create / Mekanism / Ars / Iron's / Deeper and Darker, every turret must still be craftable. */
    @GameTest(template = ARENA, timeoutTicks = 20)
    public static void vanillaRecipesWithoutMods(GameTestHelper helper) {
        RecipeManager recipes = helper.getLevel().getRecipeManager();
        RegistryAccess access = helper.getLevel().registryAccess();
        for (TurretType type : TurretType.values()) {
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
                "sculk_turret", "frost_turret_ars", "frost_turret_irons", "support_turret_ars"};
        for (String id : modded) {
            if (recipes.byKey(Sentinelles.id(id)).isPresent()) {
                throw new GameTestAssertException(id + " is loaded although its mods are missing");
            }
        }
        for (String id : new String[]{"gatling_turret_vanilla", "tesla_turret_vanilla", "sculk_turret_vanilla",
                "frost_turret_vanilla", "support_turret_vanilla", "aquatic_turret_vanilla"}) {
            if (recipes.byKey(new ResourceLocation(Sentinelles.MOD_ID, id)).isEmpty()) {
                throw new GameTestAssertException(id + " is missing");
            }
        }
        helper.succeed();
    }

    // =================================================================== weapons

    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void crossbowShootsHusk(GameTestHelper helper) {
        TurretBlockEntity turret = place(helper, TurretType.CROSSBOW, TURRET);
        load(turret, new ItemStack(Items.ARROW, 64), true);
        Mob husk = dummy(helper, EntityType.HUSK, new BlockPos(12, 1, 8));
        helper.succeedWhen(() -> assertHurt(husk, "husk"));
    }

    /** The kill is credited to a player: the husk must drop XP. */
    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void gatlingKillDropsXp(GameTestHelper helper) {
        TurretBlockEntity turret = place(helper, TurretType.GATLING, TURRET);
        load(turret, new ItemStack(ModItems.BULLETS.get(), 64), true);
        Mob husk = dummy(helper, EntityType.HUSK, new BlockPos(9, 1, 8));
        helper.succeedWhen(() -> {
            if (husk.isAlive()) {
                throw new GameTestAssertException("husk still alive");
            }
            helper.assertEntityPresent(EntityType.EXPERIENCE_ORB);
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 100)
    public static void gatlingNeedsFuel(GameTestHelper helper) {
        TurretBlockEntity turret = place(helper, TurretType.GATLING, TURRET);
        load(turret, new ItemStack(ModItems.BULLETS.get(), 64), false);
        Mob husk = dummy(helper, EntityType.HUSK, new BlockPos(8, 1, 8));
        helper.runAfterDelay(80, () -> {
            assertUnhurt(husk, "husk");
            int status = turret.data().get(TurretBlockEntity.DATA_STATUS);
            if (status != TurretBlockEntity.STATUS_NO_FUEL) {
                throw new GameTestAssertException("status should be 'no fuel' but is " + status);
            }
            helper.succeed();
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 100)
    public static void teamAllyIsSpared(GameTestHelper helper) {
        TurretBlockEntity turret = place(helper, TurretType.GATLING, TURRET);
        load(turret, new ItemStack(ModItems.BULLETS.get(), 64), true);
        turret.setOwner(UUID.fromString("00000000-0000-0000-0000-00000000a11e"), "SentinellesTester");
        Mob husk = dummy(helper, EntityType.HUSK, new BlockPos(8, 1, 8));
        Scoreboard scoreboard = helper.getLevel().getScoreboard();
        PlayerTeam team = scoreboard.getPlayerTeam("sentinelles_test");
        if (team == null) {
            team = scoreboard.addPlayerTeam("sentinelles_test");
        }
        scoreboard.addPlayerToTeam("SentinellesTester", team);
        scoreboard.addPlayerToTeam(husk.getScoreboardName(), team);
        helper.runAfterDelay(80, () -> {
            assertUnhurt(husk, "allied husk");
            helper.succeed();
        });
    }

    /** "Sure shot": a wall between the crossbow and its target, no arrow may be wasted. */
    @GameTest(template = ARENA, timeoutTicks = 100)
    public static void wallStopsCrossbow(GameTestHelper helper) {
        TurretBlockEntity turret = place(helper, TurretType.CROSSBOW, TURRET);
        load(turret, new ItemStack(Items.ARROW, 16), true);
        for (int y = 1; y <= 6; y++) {
            for (int z = 4; z <= 12; z++) {
                helper.setBlock(new BlockPos(6, y, z), Blocks.STONE);
            }
        }
        Mob husk = dummy(helper, EntityType.HUSK, new BlockPos(10, 1, 8));
        helper.runAfterDelay(80, () -> {
            assertUnhurt(husk, "husk behind the wall");
            if (turret.inventory().countAmmo() != 16) {
                throw new GameTestAssertException("arrows were wasted: " + turret.inventory().countAmmo() + " left");
            }
            helper.succeed();
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 300)
    public static void mortarHitsHighTarget(GameTestHelper helper) {
        TurretBlockEntity turret = place(helper, TurretType.MORTAR, TURRET);
        load(turret, new ItemStack(ModItems.MORTAR_SHELL.get(), 16), true);
        for (int y = 1; y <= 9; y++) {
            helper.setBlock(new BlockPos(11, y, 8), Blocks.STONE);
        }
        Mob husk = dummy(helper, EntityType.HUSK, new BlockPos(11, 10, 8));
        helper.succeedWhen(() -> assertHurt(husk, "husk on the pillar"));
    }

    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void teslaChains(GameTestHelper helper) {
        TurretBlockEntity turret = place(helper, TurretType.TESLA, new BlockPos(4, 1, 8));
        power(turret);
        Mob first = dummy(helper, EntityType.HUSK, new BlockPos(11, 1, 8));
        Mob second = dummy(helper, EntityType.HUSK, new BlockPos(11, 1, 11));
        helper.succeedWhen(() -> {
            assertHurt(first, "first husk");
            assertHurt(second, "second husk (chain)");
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void supportHealsVillager(GameTestHelper helper) {
        TurretBlockEntity turret = place(helper, TurretType.SUPPORT, new BlockPos(8, 1, 8));
        power(turret);
        turret.handleButton(1); // heal passive creatures too
        Mob villager = dummy(helper, EntityType.VILLAGER, new BlockPos(10, 1, 8));
        villager.setHealth(8.0F);
        helper.succeedWhen(() -> {
            if (villager.getHealth() <= 8.0F) {
                throw new GameTestAssertException("villager not healed");
            }
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void aquaticHitsUnderwater(GameTestHelper helper) {
        pool(helper);
        TurretBlockEntity turret = place(helper, TurretType.AQUATIC, new BlockPos(8, 1, 2));
        load(turret, new ItemStack(ModItems.HARPOON.get(), 16), false);
        Mob drowned = dummy(helper, EntityType.DROWNED, new BlockPos(9, 1, 9));
        helper.succeedWhen(() -> assertHurt(drowned, "drowned"));
    }

    /** Only the aquatic turret sees through water. */
    @GameTest(template = ARENA, timeoutTicks = 100)
    public static void gatlingBlindUnderwater(GameTestHelper helper) {
        pool(helper);
        TurretBlockEntity turret = place(helper, TurretType.GATLING, new BlockPos(8, 1, 2));
        load(turret, new ItemStack(ModItems.BULLETS.get(), 64), true);
        Mob drowned = dummy(helper, EntityType.DROWNED, new BlockPos(9, 1, 9));
        helper.runAfterDelay(80, () -> {
            assertUnhurt(drowned, "underwater drowned");
            helper.succeed();
        });
    }
}
