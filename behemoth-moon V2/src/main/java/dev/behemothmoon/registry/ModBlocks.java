package dev.behemothmoon.registry;

import dev.behemothmoon.BehemothMoon;
import dev.behemothmoon.block.MeteorBeaconBlock;
import dev.behemothmoon.block.MeteorBeaconBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, BehemothMoon.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, BehemothMoon.MOD_ID);

    /** 9 Behemoth Ingots. The strongest base for the Meteor Beacon's pyramid. */
    public static final RegistryObject<Block> BEHEMOTH_BLOCK = BLOCKS.register("behemoth_block",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).requiresCorrectToolForDrops()
                    .strength(50.0F, 1200.0F).sound(SoundType.NETHERITE_BLOCK).lightLevel(state -> 4)));

    public static final RegistryObject<Block> METEOR_BEACON = BLOCKS.register("meteor_beacon",
            () -> new MeteorBeaconBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).requiresCorrectToolForDrops()
                    .strength(5.0F, 1200.0F).sound(SoundType.AMETHYST).lightLevel(state -> 15).noOcclusion()));

    @SuppressWarnings("DataFlowIssue")
    public static final RegistryObject<BlockEntityType<MeteorBeaconBlockEntity>> METEOR_BEACON_ENTITY = BLOCK_ENTITIES.register("meteor_beacon",
            () -> BlockEntityType.Builder.of(MeteorBeaconBlockEntity::new, METEOR_BEACON.get()).build(null));

    private ModBlocks() {
    }
}
