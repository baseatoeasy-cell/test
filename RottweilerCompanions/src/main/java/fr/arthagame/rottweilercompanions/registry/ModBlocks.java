package fr.arthagame.rottweilercompanions.registry;

import fr.arthagame.rottweilercompanions.RottweilerCompanions;
import fr.arthagame.rottweilercompanions.block.KennelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, RottweilerCompanions.MOD_ID);
    public static final RegistryObject<Block> ROTTWEILER_KENNEL = BLOCKS.register("rottweiler_kennel",
            () -> new KennelBlock(Block.Properties.copy(Blocks.SPRUCE_PLANKS).strength(2.0F, 3.0F).noOcclusion()));
    private ModBlocks() {}
}
