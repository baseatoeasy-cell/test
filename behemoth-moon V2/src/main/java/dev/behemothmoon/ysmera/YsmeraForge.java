package dev.behemothmoon.ysmera;

import static dev.behemothmoon.ysmera.YsmeraCombat.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.phys.Vec3;

/**
 * Pont Forge 1.20.1, mappings Mojang. Créer une instance au défi.
 * Envoyer les Frame au client via le réseau de l'arène.
 */
public final class YsmeraForge {
    private static final UUID BOOST = UUID.fromString("6fbc9924-919d-4c3a-983d-75a0cf0137a0");
    private final Mob boss;
    private final ServerLevel level;
    private final YsmeraCombat combat;
    private Phase applied;
    private final YsmeraLegion legion;
    private boolean stopped, shielding, previousFlag;
    private void protect(boolean active){
        if(active==shielding)return;
        if(active)previousFlag=boss.isInvulnerable();
        boss.setInvulnerable(active||previousFlag);
        shielding=active;
    }
    private long prepared=Long.MIN_VALUE;
    private final Map<UUID,ChainTarget> targets=new HashMap<>();
    private boolean loaded(BlockPos p){
        return level.getChunkSource().hasChunk(p.getX()>>4,p.getZ()>>4);
    }
    private void removeTarget(UUID id){
        ChainTarget t=targets.remove(id);if(t!=null)t.discard();
    }
    private final double stormPower;
    public YsmeraForge(Mob owner,double rayBase,double stormBase){
        if(!Double.isFinite(stormBase)||stormBase<0)throw new IllegalArgumentException("Invalid damage");
        boss=owner;level=(ServerLevel)boss.level();stormPower=stormBase;
        combat=new YsmeraCombat(new Base(owner.getMaxHealth(),
            owner.getAttributeValue(Attributes.MOVEMENT_SPEED),
            owner.getAttributeValue(Attributes.ARMOR),rayBase));
        if(boss.getAttribute(Attributes.ATTACK_DAMAGE)==null)
            throw new IllegalArgumentException("Register ATTACK_DAMAGE on Ysmera first");
        legion=new YsmeraLegion(boss);
        update(Phase.I,(double)boss.getHealth()/boss.getMaxHealth());
    }
    private void change(Attribute key,Phase phase){
        AttributeInstance a=Objects.requireNonNull(boss.getAttribute(key));
        a.removeModifier(BOOST);
        if(phase!=null)a.addTransientModifier(new AttributeModifier(BOOST,"Ysmera",
                    phase.factor-1,AttributeModifier.Operation.MULTIPLY_TOTAL));
    }
    private void update(Phase phase,double ratio){
        // (v2.37.0 - her life stays the same from one phase to the next: 2,000, as Alexandre set it)
        for(Attribute attr:List.of(Attributes.MOVEMENT_SPEED,Attributes.ARMOR,Attributes.ATTACK_DAMAGE))change(attr,phase);
        boss.setHealth((float)(ratio*boss.getMaxHealth()));
        applied=phase;
    }
    private void prepare(){
        long now=level.getGameTime();
        if(prepared!=now){
            combat.advance(now,(double)boss.getHealth()/boss.getMaxHealth());
            prepared=now;
        }
    }
    /** Dans hurt, sur le serveur, renvoyer false avant super.hurt si cette méthode vaut true. */
    public boolean invulnerable(){return !stopped && boss.isAlive() && combat.invulnerable(level.getGameTime());}
    private boolean eligible(LivingEntity e){
        return e.level()==level && e.isAlive() && !e.isRemoved() && !(e instanceof net.minecraft.world.entity.player.Player p && (p.isSpectator() || p.isCreative()));
    }
    private Pos floor(double x,double z,double y){
        BlockPos at=BlockPos.containing(x,y,z);
        if(!loaded(at))return null;
        for(int i=4;i>=-5;i--){
            BlockPos p=at.above(i);
            if(level.getBlockState(p.below()).isSolidRender(level,p.below()) &&
                level.getBlockState(p).getCollisionShape(level,p).isEmpty()
                && level.getBlockState(p.above()).getCollisionShape(level,p.above()).isEmpty())
                return new Pos(x,p.getY(),z);
        }
        return null;
    }
    public boolean start(Spell spell,LivingEntity target){
        if(stopped||!boss.isAlive() || (spell==Spell.RAY && (target==null||!eligible(target))))return false;
        prepare();
        return combat.cast(spell,level.getGameTime(),target==null?null:target.getUUID());
    }
    public boolean busy(){if(stopped)return false;prepare();return combat.busy(level.getGameTime());}
    /** Une seule fois par attaque acceptée par la hitbox de l'entrave.
     * validatedDamage doit être établi par la logique de combat serveur.
     * Ne jamais y passer un nombre envoyé par un client. */
    public boolean hitOwnChain(ServerPlayer attacker,UUID captive,double validatedDamage){
        boolean ok=eligible(attacker) && attacker.getUUID().equals(captive) &&
            combat.damage(captive,validatedDamage,level.getGameTime());
        if(ok){
            dev.behemothmoon.network.BMNetwork.valSpell(boss,Ysmera.FX_CHAIN_HIT,List.of(attacker.getId()),List.of());
            if(boss instanceof Ysmera y)y.playAt("tintement",attacker.position());
        }
        return ok;
    }
    public void leave(UUID id){combat.leave(id);removeTarget(id);}
    private static Pos pos(Vec3 v){return new Pos(v.x,v.y,v.z);}
    /** Transmettre tous les participants actifs dans l'arène, pas seulement la cible. */
    public Frame step(Collection<? extends LivingEntity> participants) {
        if(stopped||!boss.isAlive()||boss.level()!=level)throw new IllegalStateException("Call stop() on boss removal");
        prepare();
        Map<UUID,LivingEntity> map=new LinkedHashMap<>();
        for(LivingEntity p:participants)if(eligible(p))map.put(p.getUUID(),p);
        for(Chain c:combat.links()){
            if(c.expires()<=level.getGameTime())continue;
            if(!(map.get(c.owner()) instanceof ServerPlayer p))continue;
            Pos a=c.anchor();
            if(!loaded(BlockPos.containing(a.x(),a.y(),a.z())) ||
                !level.noCollision(p,p.getBoundingBox().move(a.x()-p.getX(),a.y()-p.getY(),a.z()-p.getZ()))){
                combat.leave(p.getUUID());continue;
            }
            if(p.isPassenger())p.stopRiding();
            p.setDeltaMovement(Vec3.ZERO);p.fallDistance=0;
            if(p.distanceToSqr(a.x(),a.y(),a.z())>.0009)
                p.connection.teleport(a.x(),a.y(),a.z(),p.getYRot(),p.getXRot());
        }
        var players=map.values().stream().map(p->new Player(p.getUUID(),pos(p.position()),
                 pos(p.position().add(0,p.getBbHeight()*.63,0)),p instanceof ServerPlayer)).toList();
        Frame f=combat.tick(level.getGameTime(),pos(boss.position()),players,this::floor);
        protect(f.invulnerable());
        if(f.phase()!=applied)update(f.phase(),(double)boss.getHealth()/boss.getMaxHealth());
        if(combat.changing(level.getGameTime())){
            boss.getNavigation().stop();
            boss.setDeltaMovement(0.,Math.min(0.,boss.getDeltaMovement().y),0.);
        }
        legion.step(f,map);
        for(Release r:f.released())removeTarget(r.owner());
        for(Chain c:f.held()){
            var old=targets.get(c.owner());
            if(old==null||old.isRemoved()){
                if(!(map.get(c.owner()) instanceof ServerPlayer captive)){combat.leave(c.owner());continue;}
                var fresh=new ChainTarget(captive,this);
                if(level.addFreshEntity(fresh))targets.put(c.owner(),fresh);
                else combat.leave(c.owner());
            }else old.follow();
        }
        if(f.ray()!=null){
            Ray r=f.ray();
            Pos point=r.destination();
            boss.getLookControl().setLookAt(point.x(),point.y(),point.z(),180f,90f);
            // v2.35.0 - a wall between them stops the ray (the client draws it stopped there too)
            LivingEntity aimed=map.get(r.target());
            Vec3 heart=boss.position().add(0,2.1,0);
            boolean open=level.clip(new net.minecraft.world.level.ClipContext(heart,aimed.position().add(0,aimed.getBbHeight()*.63,0),
                net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,boss)).getType()==net.minecraft.world.phys.HitResult.Type.MISS;
            if(r.hit()&&open){aimed.invulnerableTime=0;aimed.hurt(Ysmera.source(boss),(float)r.damage());}
        }
        for(Player p:players)for(Bolt b:f.impacts()){
            if(b.ground().squaredXZ(p.feet())<=HIT_RADIUS*HIT_RADIUS &&
               Math.abs(p.feet().y()-b.ground().y())<=3.0){
                map.get(p.id()).invulnerableTime=0;
                map.get(p.id()).hurt(Ysmera.source(boss),
                                     (float)(stormPower*f.phase().factor));
                break;
            }
        }
        return f;
    }
    /** Retirer également les objets de rendu côté client au reset ou à la mort. */
    public List<Release> stop(){
        stopped=true;protect(false);legion.stop();
        if(applied!=null)update(null,(double)boss.getHealth()/boss.getMaxHealth());
        for(ChainTarget t:targets.values())t.discard();
        targets.clear();
        return combat.reset();
    }
}
