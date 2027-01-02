package dev.behemoon.ironworks.chest;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.state.BlockState;
import net.p3pp3rf1y.sophisticatedstorage.block.ChestBlockEntity;

/**
 * The chests placed with the version 1.0.0 are saved as "behemoon_ironworks:chest". What is made under that name is already a
 * chest of Sophisticated Storage (and is saved as such the next time): it only knows how to read what the old one held.
 */
public class FirstVersionChest extends ChestBlockEntity {

    public FirstVersionChest(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("IWItems", Tag.TAG_LIST)) {
            ChestContent.fillFromFirstVersion(this, tag);
        }
    }
}
