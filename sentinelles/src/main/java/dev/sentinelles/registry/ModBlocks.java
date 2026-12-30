package dev.sentinelles.registry;

import dev.sentinelles.Sentinelles;
import dev.sentinelles.block.EngineerWorkbenchBlock;
import dev.sentinelles.turret.TurretBlock;
import dev.sentinelles.turret.TurretBlockEntity;
import dev.sentinelles.turret.TurretType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.Map;

public final class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Sentinelles.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Sentinelles.MOD_ID);

    public static final Map<TurretType, RegistryObject<TurretBlock>> TURRETS = new EnumMap<>(TurretType.class);

    static {
        for (TurretType type : TurretType.values()) {
            TURRETS.put(type, BLOCKS.register(type.blockId(), () -> new TurretBlock(type, properties(type))));
        }
    }

    /** Job site of the Sentinel Armorer villager. */
    public static final RegistryObject<EngineerWorkbenchBlock> ENGINEER_WORKBENCH = BLOCKS.register("engineer_workbench",
            () -> new EngineerWorkbenchBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).sound(SoundType.METAL)
                    .strength(3.0F, 6.0F).requiresCorrectToolForDrops().noOcclusion()));

    /** One block entity type shared by all turrets: the block tells the entity which turret it is. */
    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<TurretBlockEntity>> TURRET_ENTITY = BLOCK_ENTITIES.register("turret",
            () -> BlockEntityType.Builder.of(TurretBlockEntity::new,
                    TURRETS.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));

    private static BlockBehaviour.Properties properties(TurretType type) {
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                .requiresCorrectToolForDrops()
                .strength(4.0F, 12.0F)
                .noOcclusion();
        return switch (type) {
            case CROSSBOW -> props.mapColor(MapColor.WOOD).sound(SoundType.WOOD);
            case FROST -> props.mapColor(MapColor.ICE).sound(SoundType.AMETHYST);
            case AQUATIC -> props.mapColor(MapColor.WARPED_NYLIUM).sound(SoundType.METAL).lightLevel(s -> 4);
            case SUPPORT -> props.mapColor(MapColor.GOLD).sound(SoundType.AMETHYST).lightLevel(s -> 7);
            case SCULK -> props.mapColor(MapColor.COLOR_CYAN).sound(SoundType.SCULK_CATALYST).strength(6.0F, 30.0F)
                    .lightLevel(s -> 5);
            case HELIORITE -> props.mapColor(MapColor.GOLD).sound(SoundType.NETHERITE_BLOCK).strength(6.0F, 30.0F)
                    .lightLevel(s -> 9);
            case BALLISTA -> props.mapColor(MapColor.COLOR_RED).sound(SoundType.WOOD).strength(5.0F, 16.0F);
            default -> props.mapColor(MapColor.METAL).sound(SoundType.METAL);
        };
    }

    public static TurretBlock turret(TurretType type) {
        return TURRETS.get(type).get();
    }

    private ModBlocks() {
    }
}
