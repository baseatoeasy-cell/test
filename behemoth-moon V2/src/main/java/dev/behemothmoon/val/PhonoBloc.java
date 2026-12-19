package dev.behemothmoon.val;
import java.util.function.*;
import net.minecraft.core.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class PhonoBloc extends BaseEntityBlock {
    /** Raccorder le fournisseur du registre avant de construire la première entité de bloc. */
    public static Supplier<BlockEntityType<PhonoEntite>> TYPE;
    public static Consumer<PhonoEntite> OUVRIR=p->{}, AUDIO=p->{}, QUITTER=p->{};
    private static final VoxelShape FORME=Shapes.or(
        Block.box(0,0,0,16,7.5,16),Block.box(3,7.5,3,13,16,13));
    public PhonoBloc(){
        super(BlockBehaviour.Properties.of().strength(2.5F).sound(SoundType.WOOD).noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH));
    }
    protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BlockStateProperties.HORIZONTAL_FACING);}
    public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,c.getHorizontalDirection().getOpposite());}
    public RenderShape getRenderShape(BlockState b){return RenderShape.ENTITYBLOCK_ANIMATED;}
    public VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c){return FORME;}
    public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new PhonoEntite(p,s);}
    public InteractionResult use(BlockState s,Level l,BlockPos p,Player joueur,InteractionHand main,BlockHitResult r){
        if(main!=InteractionHand.MAIN_HAND)return InteractionResult.PASS;
        if(l.isClientSide && l.getBlockEntity(p) instanceof PhonoEntite e)OUVRIR.accept(e);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){
        return createTickerHelper(t,TYPE.get(),(world,pos,state,be)->be.tick());
    }
}
