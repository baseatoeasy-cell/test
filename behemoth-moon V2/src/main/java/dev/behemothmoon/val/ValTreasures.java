package dev.behemothmoon.val;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/** v2.32.0 (ChatGPT's commerce V5) - objets de maître. Tout effet est résolu sur le serveur et chaque objet a son propre délai. */
public final class ValTreasures extends Item{
    private static final String MOD="behemothmoon";
    private static final DeferredRegister<Item> REG=DeferredRegister.create(ForgeRegistries.ITEMS,MOD);
    /** v2.32.0 - for the creative tab. */
    public static final List<RegistryObject<Item>> ALL=new ArrayList<>();
    private static final String[] IDS={"faucille_ilun","grelot_prairies","bobine_brume","rosee_cimes","amphore_gue","nacre_racines","diapason_voutes","etau_nomade","lanterne_ronde","encensoir_frondes","sceau_courrier","oculaire_ilun"};
    private static final int[] SECONDS={12,25,65,60,70,110,45,90,40,90,18,200};
    private final int role;
    private ValTreasures(int role){super(new Item.Properties().stacksTo(1).rarity(Rarity.RARE));this.role=role;}
    public static void register(IEventBus bus){
        for(int i=0;i<IDS.length;i++){int j=i;ALL.add(REG.register(IDS[j],()->new ValTreasures(j)));}
        REG.register(bus);
    }
    @Override public void appendHoverText(ItemStack s, Level w,List<Component> lines,TooltipFlag f){
        lines.add(Component.translatable(getDescriptionId()+".tip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
    @Override public InteractionResultHolder<ItemStack> use(Level world, Player user,InteractionHand hand){
        ItemStack held=user.getItemInHand(hand);
        if(user.isSpectator()||user.getCooldowns().isOnCooldown(this))return InteractionResultHolder.fail(held);
        if(world.isClientSide)return InteractionResultHolder.success(held);
        if(!(world instanceof ServerLevel w)||!(user instanceof ServerPlayer p))return InteractionResultHolder.pass(held);
        boolean used=switch(role){
            case 0->plants(w,p,true);
            case 1->highlight(w,p,44,300,1);
            case 2,4,9->aid(w,p,role);
            case 3->plants(w,p,false);
            case 5->{highlight(w,p,32,400,5);effect(p,MobEffects.WATER_BREATHING,1800);yield true;}
            case 6->ore(w,p);
            case 7->repair(p,hand);
            case 8->highlight(w,p,24,240,8);
            case 10->recall(w,p);
            case 11->{
                effect(p,MobEffects.NIGHT_VISION,3600);
                long t=Math.floorMod(w.getDayTime(),24000L);
                p.displayClientMessage(Component.translatable(t<12000?"behemothmoon.val.oculaire.crepuscule":"behemothmoon.val.oculaire.aube",((t<12000?12000:24000)-t+19)/20),true);
                yield true;
            }
            default->false;
        };
        if(!used){
            p.displayClientMessage(Component.translatable(role==7?"behemothmoon.val.etau.usage":"behemothmoon.val.tresor.rien"),true);
            return InteractionResultHolder.fail(held);
        }
        p.getCooldowns().addCooldown(this,20*SECONDS[role]);
        w.sendParticles(ParticleTypes.HAPPY_VILLAGER,p.getX(),p.getY()+1,p.getZ(),8,.37,.45,.37,.02);
        return InteractionResultHolder.consume(held);
    }
    private static void effect(LivingEntity e,MobEffect f,int ticks){
        e.addEffect(new MobEffectInstance(f,ticks,0,false,true,true));
    }
    private static boolean highlight(ServerLevel w,ServerPlayer p,int radius,int duration,int role){
        int n=0;
        for(var e:w.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(radius))){
            if(!e.isAlive()||e instanceof Player||p.distanceToSqr(e)>radius*radius)continue;
            var id=ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
            String key=id==null?"":id.toString();
            if(e instanceof dev.behemothmoon.creature.BehemoonCreature c&&c.species()!=null)key=MOD+":"+c.species().id;
            boolean eligible=switch(role){
                case 1 -> key.equals("behemothmoon:valcorne")||key.equals("behemothmoon:valcorne_petit");
                case 5 -> e instanceof AbstractFish||key.equals("behemothmoon:poisson_de_jade")||key.equals("behemothmoon:deux_rames");
                default -> e instanceof Enemy||e instanceof Mob mob&&mob.getTarget()==p;
            };
            if(eligible){effect(e,MobEffects.GLOWING,duration);if(++n==48)break;}
        }
        return n>0;
    }
    private static boolean aid(ServerLevel w,ServerPlayer p,int role){
        for(var e:w.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(8))){
            if(!e.isAlive()||p.distanceToSqr(e)>64)continue;
            if(e!=p&&!(e instanceof Player&&p.isAlliedTo(e))&&!(role==9&&e instanceof Villager))continue;
            if(role==9){e.removeEffect(MobEffects.POISON);effect(e,MobEffects.REGENERATION,200);}
            else if(role==2)effect(e,MobEffects.SLOW_FALLING,500);
            else effect(e,MobEffects.DOLPHINS_GRACE,700);
        }
        return true;
    }
    private static boolean repair(ServerPlayer p,InteractionHand hand){
        var target=p.getOffhandItem();
        if(hand!=InteractionHand.MAIN_HAND||!target.isDamageableItem()||!target.isDamaged()||!target.getItem().isRepairable(target))return false;
        var gem=ForgeRegistries.ITEMS.getValue(new ResourceLocation(MOD,"selenite_gem"));
        for(ItemStack item:p.getInventory().items)if(!item.isEmpty()&&item.is(gem)){
            if(!p.getAbilities().instabuild)item.shrink(1);
            target.setDamageValue(Math.max(0,target.getDamageValue()-(int)Math.ceil(target.getMaxDamage()*.15)));return true;
        }
        return false;
    }
    private static boolean recall(ServerLevel w,ServerPlayer p){
        int n=0;
        for(var item:w.getEntitiesOfClass(ItemEntity.class,p.getBoundingBox().inflate(16))){
            if(item.getOwner()!=p||item.hasPickUpDelay()||p.distanceToSqr(item)>256)continue;
            int before=item.getItem().getCount();
            item.playerTouch(p);
            if(item.isRemoved()||item.getItem().getCount()<before)n++;
        }
        return n>0;
    }
    private static boolean ore(ServerLevel w,ServerPlayer p){
        int n=0;
        for(BlockPos b:BlockPos.withinManhattan(p.blockPosition(),8,8,8)){
            if(!w.hasChunkAt(b)||!b.closerToCenterThan(p.position(),8))continue;
            ResourceLocation key=ForgeRegistries.BLOCKS.getKey(w.getBlockState(b).getBlock());
            if(key!=null&&key.getNamespace().equals(MOD)&&Set.of("selenite_ore","deep_selenite_ore").contains(key.getPath())){
                w.sendParticles(p,ParticleTypes.END_ROD,false,b.getX()+.5,b.getY()+1,b.getZ()+.5,15,.2,.4,.2,.03);
                var dir=net.minecraft.world.phys.Vec3.atCenterOf(b).subtract(p.getEyePosition()).normalize();
                for(int i=2;i<=7;i++){
                    var q=p.getEyePosition().add(dir.scale(.26*i));
                    w.sendParticles(p,ParticleTypes.END_ROD,false,q.x,q.y,q.z,1,.01,.01,.01,0);
                }
                if(++n==6)break;
            }
        }
        return n>0;
    }
    private static boolean plants(ServerLevel w,ServerPlayer p,boolean reap){
        if(!p.mayBuild()||!(p.pick(5,0,false) instanceof BlockHitResult hit)||hit.getType()!=HitResult.Type.BLOCK)return false;
        int n=0,r=reap?1:2;
        for(BlockPos cur:BlockPos.withinManhattan(hit.getBlockPos(),r,0,r)){
            var pos=cur.immutable();
            if(!w.hasChunkAt(pos)||!w.mayInteract(p,pos)||!pos.closerToCenterThan(p.position(),6))continue;
            BlockState s=w.getBlockState(pos);
            if(!(s.getBlock() instanceof CropBlock crop))continue;
            if(reap&&crop.isMaxAge(s)){
                // Réserver une graine déjà possédée. Le moteur gère le butin et les événements de récolte.
                Item seed=crop.asItem();
                ItemStack reserve=p.getInventory().items.stream().filter(a->!a.isEmpty()&&a.is(seed)).findFirst().orElse(ItemStack.EMPTY);
                if(reserve.isEmpty()||!p.gameMode.destroyBlock(pos))continue;
                if(!w.getBlockState(pos).isAir()||!crop.getStateForAge(0).canSurvive(w,pos))continue;
                if(w.setBlock(pos,crop.getStateForAge(0),3)){
                    if(!p.getAbilities().instabuild)reserve.shrink(1);n++;
                }
            }else if(!reap&&!crop.isMaxAge(s)&&crop.isValidBonemealTarget(w,pos,s,false)){
                if(!p.mayUseItemAt(pos,net.minecraft.core.Direction.UP,p.getMainHandItem()))continue;
                crop.performBonemeal(w,w.getRandom(),pos,s);n++;if(n>=8)break;
            }
        }
        return n>0;
    }
}
