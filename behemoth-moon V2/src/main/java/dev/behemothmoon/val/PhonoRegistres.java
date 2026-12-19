package dev.behemothmoon.val;
import java.util.function.Supplier;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;

/** Appeler une fois avec les registres existants avant leur inscription sur le bus du mod. */
public final class PhonoRegistres {
    public static final String ID="phonographe_ilun";
    public static Supplier<PhonoBloc> bloc;
    public static Supplier<BlockItem> objet;
    public static void declarer(DeferredRegister<Block> blocs, DeferredRegister<Item> items,
                                DeferredRegister<BlockEntityType<?>> entites){
        bloc=blocs.register(ID,PhonoBloc::new);
        objet=items.register(ID,()->new BlockItem(bloc.get(),new Item.Properties()));
        PhonoBloc.TYPE=entites.register(ID,()->BlockEntityType.Builder.of(PhonoEntite::new,bloc.get()).build(null));
    }
}
