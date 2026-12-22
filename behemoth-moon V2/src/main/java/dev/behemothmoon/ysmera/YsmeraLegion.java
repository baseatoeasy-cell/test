package dev.behemothmoon.ysmera;

import static dev.behemothmoon.ysmera.YsmeraCombat.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import dev.behemothmoon.registry.ModCreatures;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;

/** Réutilise les deux types enregistrés par Béhémoon. File d'attente si les points sont obstrués. */
final class YsmeraLegion {
    private final ServerLevel level;
    private final Mob boss;
    private final List<Mob> allies=new ArrayList<>();
    private final List<Gate> orders=new ArrayList<>();
    private record Echo(Spirit request,long expire) {}
    private final List<Echo> openings=new ArrayList<>();
    private long retry;
    YsmeraLegion(Mob boss){this.boss=boss;this.level=(ServerLevel)boss.level();}
    private Mob create(String id){
        EntityType<?> type;
        if(SpectreInfernal.ID.equals(id))type=SpectreRegistry.TYPE.get();
        else {
            var entry=ModCreatures.TYPES.get(new ResourceLocation(id).getPath());
            if(entry==null||!entry.isPresent())throw new IllegalStateException("Entité manquante "+id);
            type=entry.get();
        }
        if(type.create(level) instanceof Mob m)return m;
        throw new IllegalStateException(id+" doit étendre Mob");
    }
    private boolean place(Mob mob,Vec3 at,boolean ground,ServerPlayer aim){
        BlockPos b=BlockPos.containing(at);
        if(!level.getChunkSource().hasChunk(b.getX()>>4,b.getZ()>>4))return false;
        if(ground&&!level.getBlockState(b.below()).isSolidRender(level,b.below()))return false;
        mob.moveTo(at.x,at.y,at.z,boss.getYRot(),0);
        if(!level.getWorldBorder().isWithinBounds(mob.getBoundingBox()) ||
           !level.noCollision(mob,mob.getBoundingBox())||level.containsAnyLiquid(mob.getBoundingBox())||
           !level.getEntities(mob,mob.getBoundingBox(),e->e instanceof LivingEntity&&e.isAlive()).isEmpty())return false;
        mob.setPersistenceRequired();mob.setTarget(aim);
        if(!level.addFreshEntity(mob))return false;
        allies.add(mob);return true;
    }
    private Vec3 relative(double x,double y,double z){
        return boss.position().add(new Vec3(x,y,z).yRot(-boss.getYRot()*(float)Math.PI/180));
    }
    private boolean deploy(Gate g,ServerPlayer aim){
        Mob mage=create(g.id());
        int rank=g.rank().ordinal();
        int side=(g.engraver()?-1:1)*(rank==1?-1:1);
        for(int i=0;i<16;i++){
            double a=side*(i%2==0?1:-1)*Math.ceil(i*.5)*.381;
            Vec3 v=new Vec3(side*(2.+1.733*rank),0,-.427-.693*rank).yRot((float)a);
            Vec3 q=relative(v.x,0,v.z);
            for(int dy:new int[]{0,1,-1,2,-2}){
                Vec3 at=new Vec3(q.x,Math.floor(q.y+.05)+dy,q.z);
                if(place(mage,at,true,aim)){
                    dev.behemothmoon.network.BMNetwork.valSpell(boss,Ysmera.FX_ARRIVAL,List.of(rank,g.engraver()?0:1),List.of(at));
                    return true;
                }
            }
        }
        mage.discard();return false;
    }
    private boolean open(Spirit s,ServerPlayer aim){
        if(!(create(SpectreInfernal.ID) instanceof SpectreInfernal m))throw new IllegalStateException("Spectre incompatible");
        double k=s.index()-.5*(s.total()-1);
        m.call(boss,aim,s.index());
        for(double dz:new double[]{0,1.3,-1.7,2.4}){
            for(double dy:new double[]{0,-1.,1.,-2.}){
                if(place(m,relative(1.998*k,3.701-.587*Math.abs(k)+dy,.737+.324*Math.abs(k)+dz),false,aim))return true;
            }
        }
        m.discard();return false;
    }
    void step(Frame f,Map<UUID,ServerPlayer> players){
        long now=level.getGameTime();
        var group=List.copyOf(players.values());
        if(!f.mages().isEmpty()){orders.addAll(f.mages());retry=now;}
        if(!orders.isEmpty()&&now>=retry){
            orders.removeIf(g->deploy(g,group.isEmpty()?null:group.get((g.engraver()?0:1)%group.size())));
            retry=now+10;
        }
        for(Spirit s:f.spirits())openings.add(new Echo(s,now+20));
        openings.removeIf(q->now>=q.expire || (!group.isEmpty() && open(q.request,
             players.getOrDefault(q.request.enemy(),group.get(q.request.index()%group.size())))));
        allies.removeIf(m->!m.isAlive()||m.isRemoved());
        for(Mob unit:allies){
            if(unit instanceof SpectreInfernal m && (m.getTarget()==null || !m.getTarget().isAlive()
                    || players.get(m.getTarget().getUUID())!=m.getTarget())){
                m.setTarget(group.isEmpty()?null:group.get(m.slot()%group.size()));
            }
        }
    }
    void stop(){
        orders.clear();openings.clear();
        for(Mob m:allies)if(!m.isRemoved())m.discard();
        allies.clear();
    }
}
